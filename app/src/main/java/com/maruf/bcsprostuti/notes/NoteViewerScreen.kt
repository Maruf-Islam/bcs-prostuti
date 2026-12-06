package com.maruf.bcsprostuti.notes

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.ui.components.Stamp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.File

/**
 * `window.BcsNoteBridge` behind `window.notebookAppApi` (see [NoteHtml.BRIDGE_JS]): the note's state JSON is kept in
 * kv["note.state.<id>"]. JavaScript calls arrive on a WebView binder thread, so blocking DB reads are fine here.
 */
class NoteBridge(private val store: NoteStore, private val id: String, private val scope: CoroutineScope) {
    @JavascriptInterface fun getState(): String? = runBlocking(Dispatchers.IO) { store.state(id) }
    @JavascriptInterface fun setState(json: String?) {
        if (json == null || json.length > MAX_STATE) return
        scope.launch(Dispatchers.IO) { store.setState(id, json) }
    }
    @JavascriptInterface fun ready() = Unit

    companion object {
        const val MAX_STATE = 2_000_000
    }
}

/** Each note gets its own origin so localStorage / IndexedDB of two notes never mix. */
fun noteOrigin(id: String) = "https://${id.lowercase()}.local.bcsnotes"

/** Interactive HTML reader: JS + DOM storage on, file/content access off, external links open in the browser. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NoteViewerScreen(c: AppContainer, id: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var meta by remember { mutableStateOf<NoteMeta?>(null) }
    var html by remember { mutableStateOf<String?>(null) }
    var web by remember { mutableStateOf<WebView?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }
    LaunchedEffect(id, reloadKey) {
        withContext(Dispatchers.IO) {
            val m = c.notes.get(id)
            meta = m
            html = m?.let { c.notes.readHtml(it) }
            if (m != null) c.notes.opened(id)
        }
    }
    BackHandler { if (web?.canGoBack() == true) web?.goBack() else onBack() }
    val base = noteOrigin(id) + "/"

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text(meta?.title ?: "Note", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Stamp("Reset", onClick = { confirmReset = true }, modifier = Modifier.padding(end = 4.dp))
            IconButton(onClick = { web?.reload() ?: run { reloadKey++ } }) { Icon(Icons.Filled.Refresh, "Reload") }
            Stamp("Browser", onClick = { html?.let { openInBrowser(context, id, it) } })
        }
        val page = html
        if (meta == null || page == null) {
            Text(if (meta == null) "Loading…" else "The note file is missing.", modifier = Modifier.padding(20.dp))
            return@Column
        }
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    addJavascriptInterface(NoteBridge(c.notes, id, c.scope), "BcsNoteBridge")
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val url = request.url
                            val internal = url.host == Uri.parse(base).host || url.scheme == "about" || url.scheme == "data" || url.scheme == "javascript"
                            if (internal) return false
                            // links leave the app; sub-resources (CDN fonts/icons) are not affected by this hook
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            return true
                        }
                    }
                    loadDataWithBaseURL(base, NoteHtml.withBridge(page), "text/html", "UTF-8", null)
                    web = this
                }
            },
            update = { },
            onRelease = { it.destroy() },
        )
    }

    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("Reset this note?") },
        text = { Text("Clears your answers, flipped cards and progress saved inside this note.") },
        confirmButton = {
            TextButton(onClick = {
                confirmReset = false
                c.scope.launch(Dispatchers.IO) {
                    c.notes.clearState(id)
                    withContext(Dispatchers.Main) {
                        WebStorage.getInstance().deleteOrigin(noteOrigin(id))
                        web?.evaluateJavascript("try{localStorage.clear();sessionStorage.clear()}catch(e){}", null)
                        web?.loadDataWithBaseURL(base, NoteHtml.withBridge(html ?: ""), "text/html", "UTF-8", null)
                    }
                }
            }) { Text("Reset") }
        },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
    )
}

/** Fallback: hand the HTML to the phone's browser through a FileProvider copy in cache/notes. */
private fun openInBrowser(context: android.content.Context, id: String, html: String) {
    runCatching {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val f = File(dir, "$id.html").apply { writeText(html) }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", f)
        context.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "text/html")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
