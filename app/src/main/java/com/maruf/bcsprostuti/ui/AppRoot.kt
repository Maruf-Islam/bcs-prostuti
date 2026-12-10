package com.maruf.bcsprostuti.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.BuildConfig
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.exam.ExamScreen
import com.maruf.bcsprostuti.exam.ExamViewModel
import com.maruf.bcsprostuti.exam.QuizMode
import com.maruf.bcsprostuti.exam.QuizScreen
import com.maruf.bcsprostuti.exam.QuizViewModel
import com.maruf.bcsprostuti.mistakes.MistakeScreen
import com.maruf.bcsprostuti.mistakes.MistakeViewModel
import com.maruf.bcsprostuti.settings.SettingsScreen
import com.maruf.bcsprostuti.settings.SettingsViewModel
import com.maruf.bcsprostuti.settings.SetupChecklist
import com.maruf.bcsprostuti.stats.ProgressScreen
import com.maruf.bcsprostuti.stats.ProgressViewModel
import com.maruf.bcsprostuti.tasks.TaskDetailScreen
import com.maruf.bcsprostuti.tasks.TaskDetailViewModel
import com.maruf.bcsprostuti.tasks.TodayScreen
import com.maruf.bcsprostuti.tasks.TodayViewModel
import kotlinx.coroutines.Dispatchers
import com.maruf.bcsprostuti.ui.components.dotCanvas
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("today", "Today", Icons.Filled.Home),
    Tab("exams", "Exams", Icons.Filled.Edit),
    Tab("notes", "Notes", Icons.AutoMirrored.Filled.List),
    Tab("progress", "Progress", Icons.Filled.DateRange),
    Tab("settings", "Settings", Icons.Filled.Settings),
)

@Composable
fun AppRoot(c: AppContainer, openTab: Flow<String>) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var whatsNew by remember { mutableStateOf<String?>(null) }
    // Opening screen: a random quote from the user's উক্তি list (skipped when there are none).
    var splash by remember { mutableStateOf<com.maruf.bcsprostuti.quotes.Quote?>(null) }
    var splashChecked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        splash = withContext(Dispatchers.IO) { c.quotes.random() }
        splashChecked = true
        if (splash != null) { kotlinx.coroutines.delay(3500); splash = null }
    }

    // Always come back to আজ when opened from a notification (Settings for the app-update one).
    LaunchedEffect(Unit) {
        openTab.collect { r ->
            nav.navigate(r) {
                popUpTo(nav.graph.findStartDestination().id) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    // App update: re-check on open if the last check is > 6 h old (Settings badge + a notification with the GitHub link)
    LaunchedEffect(Unit) {
        if (c.settings.current().autoSync) withContext(Dispatchers.IO) { runCatching { c.updater.checkIfStale() } }
    }

    // "নতুন কী" once after an update.
    LaunchedEffect(Unit) { whatsNew = withContext(Dispatchers.IO) { WhatsNew.pending(c) } }

    // Ask for notification permission on first open (Android 13+).
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val updateAvailable = c.updater.observeAvailable().collectAsState(initial = null).value != null
    // switch to a bottom-bar tab (also used by buttons that open a tab, e.g. Today's "Notes")
    val goTab: (String) -> Unit = { r ->
        nav.navigate(r) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (TABS.any { it.route == route }) androidx.compose.foundation.layout.Column {
                androidx.compose.material3.HorizontalDivider(thickness = 1.5.dp, color = com.maruf.bcsprostuti.ui.theme.BcsTheme.colors.ink)
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { goTab(tab.route) },
                            icon = {
                                if (tab.route == "settings" && updateAvailable) androidx.compose.material3.BadgedBox(badge = { androidx.compose.material3.Badge() }) { Icon(tab.icon, contentDescription = null) }
                                else Icon(tab.icon, contentDescription = null)
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                        )
                    }
                }
            }
        },
    ) { padding ->
        val dots = com.maruf.bcsprostuti.ui.theme.BcsTheme.colors.dots
        NavHost(nav, startDestination = "today", modifier = Modifier.padding(padding).dotCanvas(dots)) {
            composable("today") {
                val knobs by c.settings.knobs.collectAsState()
                if (knobs.routineId == com.maruf.bcsprostuti.weekly.Week.ROUTINE_ID) {
                    val vm: com.maruf.bcsprostuti.weekly.WeeklyTodayViewModel =
                        viewModel(factory = viewModelFactory { initializer { com.maruf.bcsprostuti.weekly.WeeklyTodayViewModel(c) } })
                    com.maruf.bcsprostuti.weekly.WeeklyTodayScreen(
                        vm,
                        onOpenRevision = { week -> nav.navigate("revision/$week") },
                        onOpenEntries = { nav.navigate("my-entries") },
                        onStartExam = { id -> nav.navigate("quiz/${QuizMode.MEMORIZE}?taskId=$id") },
                        onStartReview = { id -> nav.navigate("quiz/${QuizMode.REVIEW}?taskId=$id") },
                        setupCard = { SetupChecklist(compact = true) },
                    )
                } else {
                    val vm: TodayViewModel = viewModel(factory = viewModelFactory { initializer { TodayViewModel(c) } })
                    TodayScreen(vm, onOpenTask = { nav.navigate("task/$it") }, setupCard = { SetupChecklist(compact = true) })
                }
            }
            composable("revision/{week}", arguments = listOf(navArgument("week") { type = NavType.LongType })) { e ->
                val week = e.arguments?.getLong("week") ?: 0L
                val vm: com.maruf.bcsprostuti.weekly.RevisionViewModel = viewModel(
                    key = "revision-$week",
                    factory = viewModelFactory { initializer { com.maruf.bcsprostuti.weekly.RevisionViewModel(c, week) } },
                )
                com.maruf.bcsprostuti.weekly.RevisionHubScreen(vm, onBack = { nav.popBackStack() }, onOpenEntries = { nav.navigate("my-entries") })
            }
            composable("notes") {
                // Notes tab: Study Notes (HTML) + Subject Notes + Quotes
                val notesVm: com.maruf.bcsprostuti.notes.NotesViewModel =
                    viewModel(factory = viewModelFactory { initializer { com.maruf.bcsprostuti.notes.NotesViewModel(c) } })
                val subjectNotesVm: com.maruf.bcsprostuti.notes.SubjectNotesViewModel =
                    viewModel(factory = viewModelFactory { initializer { com.maruf.bcsprostuti.notes.SubjectNotesViewModel(c) } })
                val quotesVm: com.maruf.bcsprostuti.quotes.QuotesViewModel =
                    viewModel(factory = viewModelFactory { initializer { com.maruf.bcsprostuti.quotes.QuotesViewModel(c) } })
                com.maruf.bcsprostuti.notes.NotesHub(notesVm, quotesVm, subjectNotesVm, onOpen = { id -> nav.navigate("note/$id") })
            }
            composable("note/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                com.maruf.bcsprostuti.notes.NoteViewerScreen(c, e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
            }
            composable("my-entries") {
                val vm: com.maruf.bcsprostuti.weekly.MyEntriesViewModel =
                    viewModel(factory = viewModelFactory { initializer { com.maruf.bcsprostuti.weekly.MyEntriesViewModel(c) } })
                com.maruf.bcsprostuti.weekly.MyEntriesScreen(vm, onBack = { nav.popBackStack() })
            }
            composable("task/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                val id = e.arguments?.getLong("id") ?: 0L
                val vm: TaskDetailViewModel = viewModel(factory = viewModelFactory { initializer { TaskDetailViewModel(c, id) } })
                TaskDetailScreen(vm, onBack = { nav.popBackStack() }, onStartQuiz = { mode, taskId -> nav.navigate("quiz/$mode?taskId=$taskId") })
            }
            composable("exams") {
                val vm: ExamViewModel = viewModel(factory = viewModelFactory { initializer { ExamViewModel(c) } })
                ExamScreen(
                    vm,
                    onStartQuiz = { mode, taskId, subject ->
                        nav.navigate("quiz/$mode?taskId=$taskId&subject=${android.net.Uri.encode(subject ?: "")}")
                    },
                    onOpenBank = { exam -> nav.navigate("bank/$exam") },
                    onOpenMistakes = { nav.navigate("mistakes") },
                    onCustomExam = { nav.navigate("custom-exam") },
                )
            }
            composable("custom-exam") {
                val vm: com.maruf.bcsprostuti.exam.CustomExamViewModel =
                    viewModel(factory = viewModelFactory { initializer { com.maruf.bcsprostuti.exam.CustomExamViewModel(c) } })
                com.maruf.bcsprostuti.exam.CustomExamScreen(vm, onBack = { nav.popBackStack() }, onStart = { nav.navigate("quiz/${QuizMode.CUSTOM}") })
            }
            composable(
                "bank/{exam}?subject={subject}&topic={topic}",
                arguments = listOf(
                    navArgument("exam") { type = NavType.StringType },
                    navArgument("subject") { type = NavType.StringType; defaultValue = "" },
                    navArgument("topic") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { e ->
                val exam = e.arguments?.getString("exam") ?: "all"
                val subject = e.arguments?.getString("subject")?.takeIf { it.isNotBlank() }
                val topic = e.arguments?.getString("topic")?.takeIf { it.isNotBlank() }
                val vm: com.maruf.bcsprostuti.bank.BankViewModel = viewModel(
                    key = "bank-$exam-$subject-$topic",
                    factory = viewModelFactory { initializer { com.maruf.bcsprostuti.bank.BankViewModel(c, exam, subject, topic) } },
                )
                val enc = { v: String -> android.net.Uri.encode(v) }
                com.maruf.bcsprostuti.bank.BankScreen(
                    vm,
                    onBack = { nav.popBackStack() },
                    onOpen = { name ->
                        if (subject == null) nav.navigate("bank/$exam?subject=${enc(name)}")
                        else nav.navigate("bank/$exam?subject=${enc(subject)}&topic=${enc(name)}")
                    },
                    onPractice = {
                        nav.navigate("quiz/${QuizMode.PRACTICE}?taskId=0&subject=${enc(subject ?: "")}&topic=${enc(topic ?: "")}&exam=$exam")
                    },
                )
            }
            composable("mistakes") {
                val vm: MistakeViewModel = viewModel(factory = viewModelFactory { initializer { MistakeViewModel(c) } })
                MistakeScreen(vm, onStartReview = { taskId -> nav.navigate("quiz/${QuizMode.REVIEW}?taskId=$taskId") }, onBack = { nav.popBackStack() })
            }
            composable(
                "quiz/{mode}?taskId={taskId}&subject={subject}&topic={topic}&exam={exam}",
                arguments = listOf(
                    navArgument("mode") { type = NavType.StringType },
                    navArgument("taskId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("subject") { type = NavType.StringType; defaultValue = "" },
                    navArgument("topic") { type = NavType.StringType; defaultValue = "" },
                    navArgument("exam") { type = NavType.StringType; defaultValue = "all" },
                ),
            ) { e ->
                val mode = e.arguments?.getString("mode") ?: QuizMode.PRACTICE
                val taskId = e.arguments?.getLong("taskId") ?: 0L
                val subject = e.arguments?.getString("subject")?.takeIf { it.isNotBlank() }
                val topic = e.arguments?.getString("topic")?.takeIf { it.isNotBlank() }
                val exam = e.arguments?.getString("exam") ?: "all"
                val vm: QuizViewModel = viewModel(factory = viewModelFactory { initializer { QuizViewModel(c, mode, taskId, subject, topic, exam) } })
                QuizScreen(vm, onBack = { nav.popBackStack() })
            }
            composable("progress") {
                val vm: ProgressViewModel = viewModel(factory = viewModelFactory { initializer { ProgressViewModel(c) } })
                ProgressScreen(vm)
            }
            composable("settings") {
                val vm: SettingsViewModel = viewModel(factory = viewModelFactory { initializer { SettingsViewModel(c) } })
                SettingsScreen(vm, onShowWhatsNew = {
                    scope.launch { whatsNew = withContext(Dispatchers.IO) { WhatsNew.current(c) } }
                }, updatesCard = { com.maruf.bcsprostuti.sync.UpdatesCard(c) })
            }
        }
    }

    splash?.let { q ->
        androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            com.maruf.bcsprostuti.quotes.QuoteSplash(q, onDone = { splash = null })
        }
    }

    whatsNew?.takeIf { splash == null && splashChecked }?.let { text ->
        AlertDialog(
            onDismissRequest = { whatsNew = null },
            title = { Text("What's new — version ${BuildConfig.VERSION_NAME}") },
            text = {
                androidx.compose.foundation.layout.Column(Modifier.verticalScroll(rememberScrollState())) {
                    com.maruf.bcsprostuti.ui.components.MarkdownText(text)
                }
            },
            confirmButton = { TextButton(onClick = { whatsNew = null }) { Text("OK") } },
        )
    }
}
