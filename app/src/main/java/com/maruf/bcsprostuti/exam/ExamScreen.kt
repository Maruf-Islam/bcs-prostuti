package com.maruf.bcsprostuti.exam

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.maruf.bcsprostuti.ui.components.EmptyState
import com.maruf.bcsprostuti.ui.components.ScreenHeader

/** Phase 3: topic exams, grammar tests from previous BCS questions, period exams, chapter exams, history. */
@Composable
fun ExamScreen() {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("পরীক্ষা")
        EmptyState(
            "পরীক্ষা ফেজ ৩-এ আসছে",
            "এখন মুখস্থ টাস্কের ভেতরে \"নিজেকে যাচাই: উত্তর লুকান\" দিয়ে অনুশীলন করুন। " +
                "প্রশ্নব্যাংক যোগ হলে এখানে টপিক, গ্রামার, সাহিত্য ও অধ্যায়ের পরীক্ষা আর ফলাফলের ইতিহাস থাকবে।",
        )
    }
}
