package com.maruf.bcsprostuti.sync

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.maruf.bcsprostuti.BuildConfig
import com.maruf.bcsprostuti.content.ConfigRepository
import com.maruf.bcsprostuti.data.KvDao
import com.maruf.bcsprostuti.data.KvEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** The latest GitHub release of the public updates repo (only the fields we use). */
@Serializable
data class Release(
    val tag_name: String = "",
    val name: String? = null,
    val body: String? = null,
    val html_url: String = "",
    val assets: List<ReleaseAsset> = emptyList(),
)

@Serializable
data class ReleaseAsset(val name: String = "", val browser_download_url: String = "", val size: Long = 0)

/**
 * Self-update without a server: latest.json in config.json → updateRepo (raw file, written by publish_public.sh; the
 * GitHub releases API as fallback, no token). A newer tag than
 * BuildConfig.VERSION_NAME shows a banner in Settings (+ badge on the Settings tab); "Download & Update" saves the APK
 * in cache/updates and hands it to the package installer through the FileProvider. The APK must be signed with the
 * same key as the installed app (scripts/publish_public.sh uploads the one update.sh built).
 */
class AppUpdater(
    private val context: Context, private val kv: KvDao, private val config: ConfigRepository,
    private val notifier: com.maruf.bcsprostuti.notify.Notifier? = null,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }

    /** A release newer than this app, remembered from the last check (null = up to date / never checked). */
    fun observeAvailable(): Flow<Release?> = kv.observe(KEY_LATEST).map { e ->
        e?.value?.let { runCatching { json.decodeFromString(Release.serializer(), it) }.getOrNull() }
            ?.takeIf { SyncPlan.isNewer(it.tag_name, BuildConfig.VERSION_NAME) }
    }

    /**
     * Looks for a newer release. With [notify], a newer version is announced once per tag with a notification carrying
     * the GitHub release link (kv `update.notified` = the last tag announced).
     */
    suspend fun check(notify: Boolean = true): Result<Release?> = withContext(Dispatchers.IO) {
        runCatching {
            val repo = config.config.value.updateRepo.trim()
            require(repo.isNotEmpty()) { "No update repo set" }
            // latest.json (written by publish_public.sh) is a plain file: no API rate limit (60/h per IP, shared by
            // everyone behind the same ISP address); the releases API is only the fallback
            val r = runCatching {
                json.decodeFromString(Release.serializer(), String(Http.get("https://raw.githubusercontent.com/$repo/main/latest.json"), Charsets.UTF_8))
                    .also { require(it.tag_name.isNotBlank()) }
            }.getOrElse {
                val text = String(Http.get("https://api.github.com/repos/$repo/releases/latest", accept = "application/vnd.github+json"), Charsets.UTF_8)
                json.decodeFromString(Release.serializer(), text)
            }
            kv.put(KvEntry(KEY_LATEST, json.encodeToString(Release.serializer(), r)))
            kv.put(KvEntry(KEY_CHECKED, java.time.Instant.now().toString()))
            r.takeIf { SyncPlan.isNewer(it.tag_name, BuildConfig.VERSION_NAME) }?.also { new ->
                if (notify && notifier != null && kv.get(KEY_NOTIFIED)?.value != new.tag_name) {
                    notifier.showUpdate(new.tag_name, BuildConfig.VERSION_NAME, new.html_url, apkOf(new)?.browser_download_url)
                    kv.put(KvEntry(KEY_NOTIFIED, new.tag_name))
                }
            }
        }
    }

    /** On app open: check again only if the last check is older than [hours] (the badge + notification stay fresh). */
    suspend fun checkIfStale(hours: Long = 6) {
        val last = kv.get(KEY_CHECKED)?.value?.let { runCatching { java.time.Instant.parse(it) }.getOrNull() }
        if (last == null || last.isBefore(java.time.Instant.now().minusSeconds(hours * 3600))) check()
    }

    fun apkOf(r: Release): ReleaseAsset? = r.assets.firstOrNull { it.name.endsWith(".apk") }

    /** Download the release APK into cache/updates (replacing older ones). */
    suspend fun download(r: Release): File = withContext(Dispatchers.IO) {
        val asset = apkOf(r) ?: throw IllegalStateException("This release has no APK")
        val dir = File(context.cacheDir, "updates").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        File(dir, "bcs-prostuti-${r.tag_name}.apk").apply { writeBytes(Http.get(asset.browser_download_url, maxBytes = 200 * 1024 * 1024)) }
    }

    /** Opens the system installer (or, first time, the "allow from this source" screen). */
    fun install(apk: File) {
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun openInBrowser(r: Release) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.html_url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    companion object {
        const val KEY_LATEST = "update.latest"
        const val KEY_CHECKED = "update.checkedAt"
        const val KEY_NOTIFIED = "update.notified"
    }
}
