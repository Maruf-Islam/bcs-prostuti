package com.maruf.bcsprostuti.quotes

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.ui.components.Alpana
import com.maruf.bcsprostuti.ui.components.EmptyState
import com.maruf.bcsprostuti.ui.components.StitchCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QuotesViewModel(private val c: AppContainer) : ViewModel() {
    val query = MutableStateFlow("")
    val quotes: StateFlow<List<Quote>> = combine(c.quotes.observe(), query) { all, q ->
        if (q.isBlank()) all else all.filter { listOf(it.text, it.meaning, it.author, it.topic).any { f -> f.contains(q, ignoreCase = true) } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(q: Quote) = viewModelScope.launch(Dispatchers.IO) { c.quotes.upsert(q) }
    fun delete(id: String) = viewModelScope.launch(Dispatchers.IO) { c.quotes.delete(id) }
    fun export(uri: android.net.Uri) = viewModelScope.launch(Dispatchers.IO) {
        val text = c.quotes.exportText(c.quotes.all())
        c.app.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(text) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotesScreen(vm: QuotesViewModel, onBack: () -> Unit) {
    val list by vm.quotes.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Quote?>(null) }
    var revise by remember { mutableStateOf(false) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(vm::export) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("উক্তি (লিখিত পরীক্ষার জন্য)") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                windowInsets = WindowInsets(0, 0, 0, 0),
            )
            if (revise && list.isNotEmpty()) {
                Revision(list, onDone = { revise = false })
                return@Column
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query, onValueChange = { vm.query.value = it }, singleLine = true,
                    label = { Text("খুঁজুন") }, modifier = Modifier.weight(1f),
                )
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { revise = true }, enabled = list.isNotEmpty()) { Text("রিভিশন") }
                OutlinedButton(onClick = { exporter.launch("quotes.json") }, enabled = list.isNotEmpty()) { Text("এক্সপোর্ট") }
                Spacer(Modifier.weight(1f))
                Text("${Bn.num(list.size)}টি", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.CenterVertically))
            }
            if (list.isEmpty() && query.isBlank()) {
                EmptyState("কোনো উক্তি নেই", "নিচের + বোতাম দিয়ে উক্তি, তার অর্থ ও কার উক্তি লিখে রাখুন। অ্যাপ খোলার সময় একটি করে দেখাবে।")
            }
            LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp)) {
                items(list, key = { it.id }) { q ->
                    StitchCard(Modifier.padding(vertical = 6.dp).clickable { editing = q }) {
                        Text("“${q.text}”", style = MaterialTheme.typography.titleMedium, fontStyle = FontStyle.Italic)
                        if (q.author.isNotBlank()) Text("— ${q.author}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        if (q.meaning.isNotBlank()) Text(q.meaning, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                        if (q.topic.isNotBlank()) Text("#${q.topic}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        if (!revise) {
            FloatingActionButton(
                onClick = { editing = Quote(id = QuoteStore.newId(), text = "") },
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            ) { Icon(Icons.Filled.Add, contentDescription = "উক্তি যোগ করুন") }
        }
    }

    editing?.let { q ->
        var text by remember(q.id) { mutableStateOf(q.text) }
        var meaning by remember(q.id) { mutableStateOf(q.meaning) }
        var author by remember(q.id) { mutableStateOf(q.author) }
        var topic by remember(q.id) { mutableStateOf(q.topic) }
        val isNew = list.none { it.id == q.id }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (isNew) "নতুন উক্তি" else "উক্তি সম্পাদনা") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(text, { text = it }, label = { Text("উক্তি") }, minLines = 2)
                    OutlinedTextField(meaning, { meaning = it }, label = { Text("অর্থ / ব্যাখ্যা") }, minLines = 2)
                    OutlinedTextField(author, { author = it }, label = { Text("কার উক্তি") }, singleLine = true)
                    OutlinedTextField(topic, { topic = it }, label = { Text("বিষয় (যেমন: শিক্ষা, দুর্নীতি)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = text.isNotBlank(), onClick = {
                    vm.save(q.copy(text = text.trim(), meaning = meaning.trim(), author = author.trim(), topic = topic.trim()))
                    editing = null
                }) { Text("সেভ") }
            },
            dismissButton = {
                Row {
                    if (!isNew) TextButton(onClick = { vm.delete(q.id); editing = null }) { Text("মুছুন") }
                    TextButton(onClick = { editing = null }) { Text("বাতিল") }
                }
            },
        )
    }
}

/** Flashcards: the quote first, tap to see author and meaning. */
@Composable
private fun Revision(list: List<Quote>, onDone: () -> Unit) {
    val deck = remember { list.shuffled() }
    var i by remember { mutableStateOf(0) }
    var shown by remember { mutableStateOf(false) }
    val q = deck[i]
    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${Bn.num(i + 1)}/${Bn.num(deck.size)}", style = MaterialTheme.typography.labelLarge)
        StitchCard(Modifier.padding(vertical = 16.dp).heightIn(min = 220.dp).clickable { shown = true }) {
            Text("“${q.text}”", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.size(12.dp))
            if (shown) {
                if (q.author.isNotBlank()) Text("— ${q.author}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                if (q.meaning.isNotBlank()) Text(q.meaning, style = MaterialTheme.typography.bodyLarge)
            } else {
                Text("কার উক্তি, অর্থ কী? মনে করে তারপর ট্যাপ করুন", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onDone) { Text("শেষ") }
            Button(onClick = { if (i < deck.size - 1) { i++; shown = false } else onDone() }) { Text(if (i < deck.size - 1) "পরের" else "শেষ করুন") }
        }
    }
}

/** Opening screen: a random quote (tap or wait to continue). */
@Composable
fun QuoteSplash(q: Quote, onDone: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .clickable(onClick = onDone)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Alpana(size = 96.dp, petals = 12)
        Spacer(Modifier.size(28.dp))
        Text("“${q.text}”", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary)
        if (q.author.isNotBlank()) {
            Spacer(Modifier.size(10.dp))
            Text("— ${q.author}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
        }
        if (q.meaning.isNotBlank()) {
            Spacer(Modifier.size(14.dp))
            Text(q.meaning, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.size(32.dp))
        Text("বিসিএস প্রস্তুতি", style = MaterialTheme.typography.titleLarge)
    }
}
