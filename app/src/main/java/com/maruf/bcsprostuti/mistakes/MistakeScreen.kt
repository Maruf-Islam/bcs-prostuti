package com.maruf.bcsprostuti.mistakes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.maruf.bcsprostuti.ui.components.EmptyState
import com.maruf.bcsprostuti.ui.components.ScreenHeader

/** Phase 4: mistake bank (web-artifact compatible import/export, SRS [1,1,3,7,21]) + 24 hourly MCQs. */
@Composable
fun MistakeScreen() {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("ভুল প্রশ্ন ব্যাংক")
        EmptyState(
            "ভুল প্রশ্ন ব্যাংক ফেজ ৪-এ আসছে",
            "আপনার ওয়েব ভুল প্রশ্ন ব্যাংকের JSON এখানে ইমপোর্ট হবে (নতুন / রিভিশন চলছে / আয়ত্তে), " +
                "আর দিনে ২৪টি MCQ নোটিফিকেশন আগের ভুলগুলো বেশি করে ফিরিয়ে আনবে।",
        )
    }
}
