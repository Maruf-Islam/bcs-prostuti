"""২৭তম বিসিএস প্রিলিমিনারি (১৮.১১.২০০৫, সেট ১, কোড: শাপলা, সময় ১ ঘণ্টা, পূর্ণমান ১০০).
From 'Question Bank/40-10 BCS Question Bank -Porikha.com-.pdf' pp. 197– (Professor's Job Solution), answer key = margin box.
Rows: (no, subjectKey, topic, question, [ক,খ,গ,ঘ], answer, ref[, explanation])"""
EXAM, BCS = "২৭তম বিসিএস", 27
BOOK = "Professor's Job Solution"
SKIPPED, LOW = {}, {}
NONE = " কোনো অপশন সঠিক নয় — 'প্রশ্ন/অপশন সম্পাদনা' দিয়ে সঠিক উত্তর বসান।"
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
M, MOD, CH = "বাংলা সাহিত্য: মধ্যযুগ", "বাংলা সাহিত্য: আধুনিক যুগ", "বাংলা সাহিত্য: প্রাচীন যুগ (চর্যাপদ)"
RT, NZ, PP = "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর", "বাংলা সাহিত্য: কাজী নজরুল ইসলাম", "বাংলা সাহিত্য: সাময়িকপত্র"
EL = "English Literature"
Q = [
 (1, BN, MOD, "কোনটি উপন্যাস?", ["নতুন চাঁদ", "কন্যাকুমারী", "গড্ডলিকা", "নেমেসিস"], "খ", "", "আবদুর রাজ্জাক।"),
 (2, BN, M, "লৌকিক কাহিনীর প্রথম রচয়িতা কে?", ["আলাওল", "কোরেশী মগন", "দৌলত কাজী", "সৈয়দ সুলতান"], "গ", ""),
 (3, BN, PP, "সাপ্তাহিক 'সুধাকর'-এর সম্পাদক কে?", ["মুন্সি মোহাম্মদ রিয়াজউদ্দিন আহমদ", "মুন্সি মোহাম্মদ মেহের উল্লা", "শেখ আব্দুর রহিম", "ইসমাইল হোসেন সিরাজী"], "গ", ""),
 (4, BN, PP, "মাসিক মোহাম্মদী কোন সালে প্রকাশিত হয়?", ["১৯২৬", "১৯২৭", "১৯২৮", "১৯২৯"], "খ", "", "৬ নভেম্বর ১৯২৭ নতুনভাবে 'মাসিক মোহাম্মদী'।"),
 (5, BN, PP, "কোন পত্রিকাটি ১৯২৩ সালে প্রকাশিত হয়?", ["কালিকলম", "প্রগতি", "কল্লোল", "সবুজপত্র"], "গ", ""),
 (6, BN, PP, "ঢাকা থেকে প্রকাশিত হয় কোন পত্রিকাটি?", ["অরণি", "পরিচয়", "নবশক্তি", "ক্রান্তি"], "ঘ", ""),
 (7, BN, "শব্দের উৎস", "গ্রিক শব্দ কোনটি?", ["তুফান", "লুঙ্গী", "কুশন", "দাম"], "ঘ", ""),
 (8, BN, "উপসর্গ", "বাংলা ভাষায় কয়টি খাঁটি বাংলা উপসর্গ আছে?", ["উনিশ", "কুড়ি", "একুশ", "বাইশ"], "গ", ""),
 (9, BN, RT, "'শিশুরাজ্যে এই মেয়েটি একটি ছোটখাট বর্গির উপদ্রব বলিলেই হয়।' রবীন্দ্রনাথ ঠাকুরের কোন গল্পের সংলাপ?", ["একরাত্রি", "শুভা", "সমাপ্তি", "পোস্টমাস্টার"], "গ", ""),
 (10, BN, MOD, "বাংলা সাহিত্যের প্রথম ইতিহাস গ্রন্থ কোনটি?", ["বাঙ্গালা সাহিত্যের ইতিহাস", "বঙ্গভাষা ও সাহিত্য", "বাংলা সাহিত্যের কথা", "বাংলা সাহিত্যের রূপরেখা"], "খ", "", "দীনেশচন্দ্র সেন (১৮৯৬)।"),
 (11, BN, MOD, "কত খ্রিষ্টাব্দে শরৎচন্দ্র চট্টোপাধ্যায় কলকাতা বিশ্ববিদ্যালয়ের 'জগত্তারিণী' পদক লাভ করেন?", ["১৯১৬", "১৯২৩", "১৯৩৩", "১৯০৩"], "খ", ""),
 (12, BN, MOD, "রাজা রামমোহন রচিত বাংলা ব্যাকরণের নাম কি?", ["মাগধীয় ব্যাকরণ", "গৌড়িয়া ব্যাকরণ", "মাতৃভাষা ব্যাকরণ", "ভাষা ও ব্যাকরণ"], "খ", ""),
 (13, BN, "প্রত্যয়", "'মেছো' শব্দের প্রকৃতি-প্রত্যয় কি?", ["মাছ + ও", "মেছ + ও", "মাছি + উয়া > ও", "মাছ + উয়া > ও"], "ঘ", ""),
 (14, BN, "সন্ধি", "কোন সন্ধিটি নিপাতনে সিদ্ধ?", ["বাক্‌ + দান = বাগদান", "উৎ + ছেদ = উচ্ছেদ", "পর + পর = পরস্পর", "সম + সার = সংসার"], "গ", ""),
 (15, BN, MOD, "বাংলা মৌলিক নাটকের যাত্রা শুরু হয় কোন নাট্যকারের হাতে?", ["মধুসূদন দত্ত", "দীনবন্ধু মিত্র", "জ্যোতিন্দ্রনাথ ঠাকুর", "রামনারায়ণ তর্করত্ন"], "ঘ", ""),
 (16, BN, "সমাস", "প্রত্যক্ষ কোনো বস্তুর সাথে পরোক্ষ কোনো বস্তুর তুলনা করলে প্রত্যক্ষ বস্তুটিকে বলা হয় —।", ["উপমিত", "উপমান", "উপমেয়", "রূপক"], "গ", ""),
 (17, BN, MOD, "'পাখি সব করে রব রাতি পোহাইল' পঙ্‌ক্তির রচয়িতা —।", ["রামনারায়ণ তর্করত্ন", "বিহারী লাল", "কৃষ্ণচন্দ্র মজুমদার", "মদনমোহন তর্কালংকার"], "ঘ", ""),
 (18, BN, MOD, "'আমি কিংবদন্তীর কথা বলছি'—এর রচয়িতা কে?", ["সিকান্দার আবু জাফর", "আবু জাফর ওবায়দুল্লাহ", "ফররুখ আহমদ", "আহসান হাবীব"], "খ", ""),
 (19, BN, MOD, "'জীবনে জ্যাঠামি ও সাহিত্যে ন্যাকামি' সহ্য করতে পারতেন না—", ["বঙ্কিমচন্দ্র", "সৈয়দ মুজতবা আলী", "প্রমথ চৌধুরী", "প্রমথনাথ বিশী"], "গ", ""),
 (20, BN, "পদ প্রকরণ", "'এ মাটি সোনার বাড়া'—এ উদ্ধৃতিতে 'সোনা' কোন অর্থে ব্যবহার করা হয়েছে?", ["বিশেষণের অতিশায়ন", "রূপবাচক বিশেষণ", "উপাদান বাচক বিশেষণ", "বিধেয় বিশেষণ"], "ক", ""),
]
Q += [
 (21, E, "Conditional Sentence", "What would have happened if—?", ["The bridge is broken", "The bridge would break", "The bridge had broken", "The bridge had been broken"], "গ", ""),
 (22, E, "Idioms & Phrases", "Explain the meaning of 'Bring to pass'.", ["Cause to destroy", "Cause to happen", "Cause to carry out", "Cause to convince"], "খ", ""),
 (23, E, "Appropriate Prepositions", "Which of the following sentences is the correct one?", ["Paper is made of wood", "Paper is made from wood", "Paper is made by wood", "Paper is made on wood"], "খ", ""),
 (24, E, "Synonym", "The word <u>bounty</u> is closest in meaning to", ["generosity", "familiar", "dividing line", "sympathy"], "ক", ""),
 (25, E, "Voice Change", "Give the correct passive form of 'My teacher embodies all the good qualities'.", ["All the good qualities are embodied by my teacher.", "All the good qualities are embodied in my teacher.", "All the good qualities are embodied to my teacher.", "All the good qualities are embodied on my teacher."], "খ", ""),
 (26, E, "Narration", "Choose the correct indirect speech— She asked me, 'Are you happy in your new job?'", ["She asked me if I was happy in my new job", "She asked me if I have been happy in my new job", "She asked me whether I am happy in my new job", "She asked me if I had been happy in my new job"], "ক", ""),
 (27, E, "Vocabulary", "The meaning of the word 'obese' is —", ["very fat", "ugly", "tardy", "obnoxious"], "ক", ""),
 (28, E, "Substitution", "A person who writes about his own life writes—", ["a diary", "a biography", "an autobiography", "a chronicle"], "গ", ""),
 (29, E, "WH Question", "Which of the following sentences is correct?", ["Why have you done this?", "Why you had done this?", "Why you have done this?", "Why did you done this?"], "ক", ""),
 (30, E, "Appropriate Prepositions", "What will be the correct preposition to complete the sentence? 'I am not good— translation'", ["in", "about", "with", "at"], "ঘ", ""),
 (31, E, "Interchange of Parts of Speech", "Which is the noun of the word 'beautiful'", ["Beauty", "Beautify", "Beauteous", "Beautifully"], "ক", ""),
 (32, E, "Appropriate Prepositions", "Fill in the blank with appropriate perposition. 'Hurry up! we have to go — five minutes.'", ["in", "on", "by", "for"], "গ", ""),
 (33, E, "Structural Sentences (Simple-Complex-Compound)", "Identify the imperative sentence.", ["I shall go to college", "Matin is singing a song", "Stand up", "It has been raining since morning"], "গ", ""),
 (34, E, "Vocabulary", "Fill in the gap with the suitable word : To stay healthy, we must plan to have a balanced—", ["diet", "food", "drink", "environment"], "ক", ""),
]
Q += [
 (35, E, "Group Verbs", "The rich should not look down — the poor.", ["at", "for", "towards", "upon"], "ঘ", ""),
 (36, E, "Verb", "I took a map with me, as I didn't want to — my way on the journey.", ["loose", "lose", "lost", "loss"], "খ", ""),
 (37, E, "Appropriate Prepositions", "Every driver must be held — his own actions.", ["responsible for", "responsible to", "liable to", "blamed for"], "ক", ""),
 (38, E, "Idioms & Phrases", "'Through thick and thin' means", ["under all conditions", "to make thick and thin", "not clear in understanding", "of great density"], "ক", ""),
 (39, E, "Phrases", "'Prior to' means", ["after", "before", "immediately", "during the period of"], "খ", ""),
 (40, E, "Vocabulary", "Nobody knocked him down; it was an—", ["incident", "occurrence", "accident", "event"], "গ", ""),
 (41, MA, "ধারা", "১² + ২² + ৩² + ......... + ৫০² = কত?", ["৩৫৭২৫", "৪২৯২৫", "৪৫৫০০", "৪৭২২৫"], "খ", "", "৫০ × ৫১ × ১০১ / ৬ = ৪২৯২৫।"),
 (42, MA, "লাভ-ক্ষতি", "৪ টাকায় ৫টি করে কিনে ৫ টাকায় ৪টি করে বিক্রয় করলে শতকরা কত লাভ হবে?", ["৪৫%", "৪৮.৫০%", "৫২.৭৫%", "৫৬.২৫%"], "ঘ", "", "২০টির ক্রয়মূল্য ১৬, বিক্রয়মূল্য ২৫ ⇒ ৯/১৬ × ১০০।"),
]
# RESUME: Q43 onward — next page to read: 203
