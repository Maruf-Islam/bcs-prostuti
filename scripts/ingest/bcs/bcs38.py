"""৩৮তম বিসিএস প্রিলিমিনারি (২৯.১২.২০১৭, সেট ১, কোড: সুরমা, পূর্ণমান ২০০).
From 'Question Bank/40-10 BCS Question Bank -Porikha.com-.pdf' pp. 40– (Professor's Job Solution), answer key = margin box.
Rows: (no, subjectKey, topic, question, [ক,খ,গ,ঘ], answer, ref[, explanation])"""
EXAM, BCS = "৩৮তম বিসিএস", 38
BOOK = "Professor's Job Solution"
SKIPPED, LOW = {}, {}
NONE = " কোনো অপশন সঠিক নয় — 'প্রশ্ন/অপশন সম্পাদনা' দিয়ে সঠিক উত্তর বসান।"
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
M, MOD = "বাংলা সাহিত্য: মধ্যযুগ", "বাংলা সাহিত্য: আধুনিক যুগ"
LOW[6] = (BN, "বানান শুদ্ধি", "কোনটি শুদ্ধ বানান?", ["স্বায়ত্ত্বশাসন", "সায়ত্তশাসন", "সায়ত্ত্বশাসন", "স্বায়ত্বশাসন"], "ক", "",
          "বইয়ের উত্তর 'Note': চারটি অপশনই অশুদ্ধ; শুদ্ধ বানান 'স্বায়ত্তশাসন'।" + NONE)
Q = [
 (1, BN, "বানান শুদ্ধি", "কোন শব্দটি শুদ্ধ বানানে লেখা হয়েছে?", ["শূণ্য", "ত্রিভুজ", "পূন্য", "ভূবন"], "খ", ""),
 (2, BN, "বাক্যশুদ্ধি", "কোনটিতে অপপ্রয়োগ ঘটেছে?", ["জবাবদিহি", "মিথস্ক্রিয়া", "একত্রিত", "গৌরবিত"], "গ", "", "শুদ্ধ: একত্র।"),
 (3, BN, "বর্ণ ও ধ্বনি", "বাংলা ভাষায় ব্যবহৃত মৌলিক স্বরধ্বনি কয়টি?", ["৭টি", "৮টি", "৬টি", "১১টি"], "ক", ""),
 (4, BN, "শব্দের উৎস", "'বাবা' কোন ভাষা থেকে আগত শব্দ?", ["সংস্কৃত", "হিন্দি", "অহমিয়া", "তুর্কি"], "ঘ", ""),
 (5, BN, "পারিভাষিক শব্দ", "'Null and Void'-এর বাংলা পরিভাষা কোনটি?", ["বাতিল", "পালাবদল", "মামুলি", "নিরপেক্ষ"], "ক", ""),
 (7, BN, "শব্দের প্রকারভেদ", "'গিন্নি' কোন শ্রেণির শব্দ?", ["দেশি", "বিদেশি", "তদ্ভব", "অর্ধ-তৎসম"], "ঘ", ""),
 (8, BN, "প্রত্যয়", "'শ্রদ্ধা' শব্দের সঠিক প্রকৃতি-প্রত্যয় কোনটি?", ["শ্রৎ + √ধা + অ + আ", "শ্রৎ + √ধা + আ", "শ্র + √ধা + আ", "শ্র + √ধা + আ"], "ক", ""),
 (9, BN, "সমাস", "'পুষ্পসৌরভ' কোন সমাসের উদাহরণ?", ["তৎপুরুষ", "কর্মধারয়", "অব্যয়ীভাব", "বহুব্রীহি"], "ক", "", "পুষ্পের সৌরভ — ষষ্ঠী তৎপুরুষ।"),
 (10, BN, "সমার্থক শব্দ", "'সূর্য' শব্দের সমার্থ শব্দ কোনটি?", ["অর্ণব", "অর্ক", "প্রসূন", "পল্লব"], "খ", ""),
 (11, BN, "বর্ণ ও ধ্বনি", "'হ্ম' যুক্তবর্ণটি কিভাবে গঠিত হয়েছে?", ["হ্‌ + ম", "ক্‌ + ষ", "ষ্‌ + ম", "ম্‌ + হ"], "ক", ""),
 (12, BN, "সন্ধি", "'সদ্যোজাত' শব্দের শুদ্ধ সন্ধিবিচ্ছেদ কোনটি?", ["সৎ + জাত", "সদ্যো + জাত", "সদ্যঃ + জাত", "সদ্য + জাত"], "গ", ""),
 (13, BN, "বিপরীতার্থক শব্দ", "'ব্যক্ত' শব্দের বিপরীতার্থক শব্দ কোনটি?", ["ত্যক্ত", "গ্রাহ্য", "দৃঢ়", "গূঢ়"], "ঘ", ""),
 (14, BN, "প্রত্যয়", "বাংলা কৃৎ-প্রত্যয় সাধিত শব্দ কোনটি?", ["চামার", "ধারালো", "মোড়ক", "পোষ্টাই"], "গ", "", "√মুড়্‌ + অক = মোড়ক।"),
 (15, BN, "বাক্য", "কোনটি সার্থক বাক্যের গুণ নয়?", ["আকাঙ্ক্ষা", "যোগ্যতা", "আসক্তি", "আসত্তি"], "গ", ""),
 (16, BN, M, "গঠনরীতিতে 'শ্রীকৃষ্ণকীর্তন' কাব্য মূলত—", ["পদাবলি", "ধামালি", "প্রেমগীতি", "নাটগীতি (নাট্যগীতি)"], "ঘ", ""),
 (17, BN, "বাংলা সাহিত্য: প্রাচীন যুগ (চর্যাপদ)", "'সন্ধ্যাভাষা' কোন সাহিত্যকর্মের সঙ্গে যুক্ত?", ["চর্যাপদ", "পদাবলি", "মঙ্গলকাব্য", "রোমান্সকাব্য"], "ক", ""),
 (18, BN, M, "দৌলত উজির বাহরাম খান কোন অঞ্চলের অধিবাসী ছিলেন?", ["ফরিদপুর", "সিলেট", "কৃষ্ণনগর", "চট্টগ্রাম"], "ঘ", ""),
 (19, BN, M, "'চন্দ্রাবতী' কী?", ["নাটক", "কাব্য", "পদাবলী", "পালাগান"], "খ", "", "আরাকান রাজসভার অমাত্য কোরেশী মাগন ঠাকুর রচিত কাব্য।"),
 (20, BN, M, "'বিদ্যাপতি' কোন রাজসভার কবি ছিলেন?", ["রোসাঙ্গ", "কৃষ্ণনগর", "বিক্রমপুর", "মিথিলা"], "ঘ", ""),
 (21, BN, MOD, "কোনটি বিদ্যাসাগরের আত্মজীবনীমূলক লেখা?", ["আত্মচরিত", "আত্মকথা", "আত্মজিজ্ঞাসা", "আমার কথা"], "ক", ""),
 (22, BN, MOD, "রোকেয়া সাখাওয়াত হোসেনের 'মতিচূর' কোন ধরনের রচনা?", ["প্রবন্ধ", "উপন্যাস", "নাটক", "আত্মজীবনী"], "ক", ""),
 (23, BN, MOD, "কোনটি জসীমউদ্দীনের রচনা?", ["গাজী মিয়াঁর বস্তানী", "হাঁসুলী বাঁকের উপকথা", "ভাওয়াল গড়ের উপাখ্যান", "ঠাকুরবাড়ির আঙিনা"], "ঘ", ""),
 (24, BN, "বাংলা সাহিত্য: লোকসাহিত্য", "'আমার ঘরের চাবি পরের হাতে'—গানটির রচয়িতা কে?", ["লালন শাহ্‌", "হাসন রাজা", "পাগলা কানাই", "রাধারমণ দত্ত"], "ক", ""),
 (25, BN, MOD, "মুক্তিযুদ্ধের পটভূমিতে রচিত কাব্যগ্রন্থ কোনটি?", ["নেকড়ে অরণ্য", "বন্দী শিবির থেকে", "নিষিদ্ধ লোবান", "প্রিয়যোদ্ধা প্রিয়তম"], "খ", "", "শামসুর রাহমান (১৯৭২)।"),
 (26, BN, "বাংলা সাহিত্য: কাজী নজরুল ইসলাম", "কাজী নজরুল ইসলামের 'অগ্নি-বীণা' কাব্যের প্রথম কবিতা কোনটি?", ["আগমনী", "কোরবানী", "প্রলয়োল্লাস", "বিদ্রোহী"], "গ", ""),
]
EL = "English Literature"
Q += [
 (27, BN, MOD, "দীনবন্ধু মিত্রের 'নীল-দর্পণ' নাটক প্রথম কোথা থেকে প্রকাশিত হয়?", ["কলকাতা", "ঢাকা", "লন্ডন", "মুর্শিদাবাদ"], "খ", "", "১৮৬০ সালে ঢাকা থেকে।"),
 (28, BN, "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর", "কোনটি রবীন্দ্রনাথ ঠাকুরের কাব্যগ্রন্থ?", ["শেষলেখা", "শেষপ্রশ্ন", "শেষকথা", "শেষদিন"], "ক", "", "শেষ কাব্যগ্রন্থ 'শেষলেখা' (১৯৪১)।"),
 (29, BN, MOD, "'নদী ও নারী' উপন্যাসের রচয়িতা কে?", ["কাজী আবদুল ওদুদ", "আবুল ফজল", "রশীদ করীম", "হুমায়ুন কবির"], "ঘ", ""),
 (30, BN, "বাংলা সাহিত্য: ছদ্মনাম ও উপাধি", "'বীরবল' কোন লেখকের ছদ্মনাম?", ["আবু ইসহাক", "সুনীল গঙ্গোপাধ্যায়", "প্রমথনাথ বিশী", "প্রমথ চৌধুরী"], "ঘ", ""),
 (31, BN, MOD, "মুনীর চৌধুরীর 'মুখরা রমণী বশীকরণ' একটি—", ["উপন্যাস", "ছোটগল্প", "প্রবন্ধ", "অনুবাদ নাটক"], "ঘ", "", "শেক্সপিয়রের 'The Taming of the Shrew'-এর অনুবাদ।"),
 (32, BN, "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর", "'চন্দরা' চরিত্রের স্রষ্টা কে?", ["বুদ্ধদেব বসু", "রবীন্দ্রনাথ ঠাকুর", "মীর মশাররফ হোসেন", "সৈয়দ শামসুল হক"], "খ", "", "'শাস্তি' গল্প।"),
 (33, BN, "বাংলা সাহিত্য: সাময়িকপত্র", "'পূর্বাশা' পত্রিকার সম্পাদক কে ছিলেন?", ["কাজী নজরুল ইসলাম", "শাহাদাৎ হোসেন", "সঞ্জয় ভট্টাচার্য", "সুধীন্দ্রনাথ দত্ত"], "গ", ""),
 (34, BN, MOD, "কে ফোর্ট উইলিয়াম কলেজের শিক্ষক ছিলেন?", ["হরপ্রসাদ শাস্ত্রী", "রামরাম বসু", "দেবেন্দ্রনাথ ঠাকুর", "অক্ষয়কুমার দত্ত"], "খ", ""),
 (35, BN, MOD, "কত সালে 'মেঘনাদবধ কাব্য' প্রথম প্রকাশিত হয়?", ["১৮৬০", "১৮৬৫", "১৮৫৯", "১৮৬১"], "ঘ", ""),
 (36, E, EL, "Who is the author of 'Man and Superman'?", ["G.B. Shaw", "Thomas Hardy", "Ernest Hemingway", "Charles Dickens"], "ক", ""),
 (37, E, EL, "The most famous satirist in English literature is —", ["Jonathan Swift", "Alexander Pope", "Joseph Addison", "Richard Steel"], "ক", ""),
 (38, E, "Number", "What is the plural form of the word 'louse'?", ["louses", "lice", "lices", "licess"], "খ", ""),
 (39, E, "Appropriate Prepositions", "Choose the correct sentence :", ["He refrained to take any drastic action", "He refrained on taking any drastic action", "He refrained in taking any drastic action", "He refrained from taking any drastic action"], "ঘ", ""),
 (40, E, "Synonym", "Which word is closest in meaning to 'Franchise'?", ["utility", "frankness", "privilege", "superficial"], "গ", ""),
 (41, E, "Idioms & Phrases", "'Once in a blue moon' means—", ["always", "very rarely", "nearly", "hourly"], "খ", ""),
 (42, E, EL, "'Jacobean Period' of English Literature refers to —", ["1558 – 1603", "1625 – 1649", "1603 – 1625", "1649 – 1660"], "গ", ""),
 (43, E, "Verb", "A <u>retired</u> officer lives next door. Here, the underlined word is used as a/an :", ["Gerund", "adverb", "preposition", "participle"], "ঘ", ""),
 (44, E, "Appropriate Prepositions", "Choose the appropriate preposition in the blank of the following sentence : Eight men were concerned — the plot.", ["at", "with", "in", "for"], "ঘ", "", "বইয়ের উত্তর 'for' (concerned for = উদ্বিগ্ন)।"),
 (45, E, "Tense", "Fill in the gap with the right tense : When water — it turns into ice.", ["will freeze", "freezes", "would freeze", "froze"], "খ", ""),
]
LOW[57] = (E, "Vocabulary", "The literary term 'euphemism' means—", ["vague idea", "in offensive expression", "a sonnet", "wise saying"], "খ", "",
           "সঠিক উত্তর 'inoffensive expression' — অপশনে 'in offensive' (দুই শব্দে) ছাপা, যার অর্থ উল্টো। অপশন সংশোধন করুন।")
Q += [
 (46, E, "Antonym", "Which one is the correct antonym of 'frugal'?", ["Extraordinary", "spendthrift", "economical", "authentic"], "খ", ""),
 (47, E, "Idioms & Phrases", "Choose the meaning of the idiom— 'Take the bull by the horns'.", ["To challenge the enemy with courage", "Force the enemy to submit", "Out of one's wit", "Surrender before the enemy"], "ক", ""),
 (48, E, "Determiners & their usages with Nouns", "Fill in the blank with the correct quantifier. I still have — money.", ["a few", "quite a few", "many", "a little"], "ঘ", ""),
 (49, E, "Structural Sentences (Simple-Complex-Compound)", "Select the right compound structure of the sentence : \"Though he is poor, he is honest\".", ["He is poor and honest", "As he is poor, he is honest", "He is poor but honest", "Since he is poor, he is honest"], "গ", ""),
 (50, E, EL, "Where do the following lines occur in? 'Alone, alone, all, all alone, Alone on a wide, wide sea ......'", ["The Rime of the Ancient Mariner", "Kubla Khan", "The Nightingle", "The Dungeon"], "ক", ""),
 (51, E, EL, "'For God's sake hold your tongue, and let me love.' This line is written by—", ["Emily Dickinson", "T.S. Eliot", "Mathew Arnold", "John Donne"], "ঘ", ""),
 (52, E, "Verb", "Fill in the blank : Tourists — their reservations well in advance if they want to fly to Cox's Bazar.", ["better to had get", "had better to get", "had better got", "had better get"], "ঘ", ""),
 (53, E, "Adverb", "The sun went <u>down</u>. The underlined word is used here as a/an :", ["preposition", "adverb", "noun", "conjunction"], "খ", ""),
 (54, E, "Number", "Which one of the following words is in singular form?", ["agenda", "oases", "radius", "formulae"], "গ", ""),
 (55, E, "Voice Change", "Identify the right passive voice of 'It is impossible to do this'.", ["Doing this is impossible", "This is impossible to be done", "This is must be done", "This can't be done"], "খ", ""),
 (56, E, EL, "Of the following authors, who wrote an epic?", ["John Milton", "Jane Mansfield", "William Cowper", "William Shakespeare"], "ক", ""),
 (58, E, "Noun", "'Mutton' is a/an", ["Common noun", "Abstract noun", "Material noun", "Proper noun"], "গ", ""),
 (59, E, "Verb", "<u>Reading</u> is an excellent habit. Here, the underlined word is a —", ["Verbal noun", "Participle", "Verb", "Gerund"], "ঘ", ""),
 (60, E, "Pronoun", "Which one of the following words is an example of a distributive pronoun?", ["such", "either", "that", "any"], "খ", ""),
 (61, E, EL, "Who is not a Victorian poet?", ["Mathew Arnold", "Alexander Pope", "Robert Browning", "Alfred Tennyson"], "খ", ""),
 (62, E, "Substitution", "A speech of too many words is called —", ["A big speech", "Maiden speech", "An unimportant speech", "A verbose speech"], "ঘ", ""),
 (63, E, "Clause", "'Strike while the iron is hot' is an example of—", ["Noun clause", "Adjective clause", "Adverbial clause", "Subordinate clause"], "গ", ""),
 (64, E, EL, "The play 'The Spanish Tragedy' is written by —", ["Thomas Kyd", "Christopher Marlowe", "Shakespeare", "Ben Jonson"], "ক", ""),
 (65, E, EL, "Who among the following Indian English writers is a famous novelist?", ["Gayatri Chakravorty Spivak", "R.K. Narayan", "Nissim Ezekiel", "Kamala Das"], "খ", ""),
 (66, E, "Vocabulary", "The word 'Panegyric' means", ["Criticism", "elaborate praise", "curse", "high sound"], "খ", ""),
 (67, E, "Correct Spelling", "Select the correctly spelt word :", ["heterogeneous", "hetarogeneous", "hetrogeneous", "hetroganeous"], "ক", ""),
 (68, E, "Preposition", "'Among' is a preposition that is used when — people are involved.", ["two", "more than two", "two or more than two", "four only"], "খ", ""),
 (69, E, EL, "Which period is known as 'The golden age of English literature'?", ["The Victorian age", "The Elizabeth I age", "The Restoration age", "The Eighteenth Century"], "খ", ""),
]
LOW[83] = (B, "বাংলাদেশের অর্থনীতি", "বাংলাদেশ ইকোনমিক রিভিউ, ২০১৬ অনুসারে বাংলাদেশের শিশু মৃত্যুর হার (প্রতি হাজার জীবিত জন্মে)—", ["২৫", "২৭", "২৯", "৩১"], "ক", "",
           "বইয়ের উত্তর 'Note': ২০১৬ রিভিউ অনুযায়ী ৩০, ২০১৮ অনুযায়ী ২৮।" + NONE)
Q += [
 (70, E, "Narration", "Which one in the correct indirect narration? \"Why have you beaten my dog\"? he said to me.", ["He demanded me why had I beaten his dog", "He asked me why I have had beaten his dog", "He enquired me why had I had beaten his dog", "He demanded of me why I had beaten his dog"], "ঘ", ""),
 (71, B, "প্রাচীন জনপদ", "প্রাচীন বাংলার হরিকেল জনপদ অঞ্চলভুক্ত এলাকা—", ["রাজশাহী", "দিনাজপুর", "খুলনা", "চট্টগ্রাম"], "ঘ", ""),
 (72, B, "মধ্যযুগের বাংলা", "নিচের মোগল সম্রাটদের মধ্যে কে প্রথম আত্মজীবনী লিখেছিলেন?", ["আকবর", "বাবর", "শাহজাহান", "হুমায়ুন"], "খ", ""),
 (73, B, "পাকিস্তান আমল ও স্বাধিকার আন্দোলন", "ঐতিহাসিক ছয় দফা ঘোষণা করা হয় ১৯৬৬ সালের—", ["ফেব্রুয়ারিতে", "মে মাসে", "জুলাই মাসে", "আগস্টে"], "ক", ""),
 (74, B, "মুক্তিযুদ্ধ", "মুজিবনগর সরকারের ত্রাণ ও পুনর্বাসন মন্ত্রী কে ছিলেন?", ["ক্যাপ্টেন এম মনসুর আলী", "তাজউদ্দীন আহমদ", "এ. এইচ. এম কামারুজ্জামান", "খন্দকার মোশতাক আহমদ"], "গ", ""),
 (75, B, "ভাষা আন্দোলন", "কিসের ভিত্তিতে পূর্ব বাংলায় ভাষা আন্দোলন হয়েছিল?", ["দ্বি-জাতি তত্ত্ব", "সামাজিক চেতনা", "অসাম্প্রদায়িকতা", "বাঙালি জাতীয়তাবাদ"], "ঘ", ""),
 (76, B, "পাকিস্তান আমল ও স্বাধিকার আন্দোলন", "১৯৫৪ সালের পূর্ববাংলা প্রাদেশিক পরিষদ নির্বাচনে যুক্ত ছিলেন না—", ["শেরে বাংলা এ কে ফজলুল হক", "হোসেন শহীদ সোহরাওয়ার্দী", "মাওলানা আবদুল হামিদ খান ভাসানী", "নবাব স্যার সলিমুল্লাহ"], "ঘ", ""),
 (77, B, "কৃষি", "জুম চাষ হয়—", ["বরিশালে", "ময়মনসিংহে", "খাগড়াছড়িতে", "দিনাজপুরে"], "গ", ""),
 (78, B, "পার্বত্য চট্টগ্রাম ও নৃগোষ্ঠী", "চাকমা জনগোষ্ঠীর লোকসংখ্যা সর্বাধিক—", ["রাঙ্গামাটি জেলায়", "খাগড়াছড়ি জেলায়", "বান্দরবান জেলায়", "সিলেট জেলায়"], "ক", ""),
 (79, B, "জনসংখ্যা", "বাংলাদেশের প্রথম আদমশুমারি হয়—", ["১৯৭৯ সালে", "১৯৭২ সালে", "১৯৭৩ সালে", "১৯৭৪ সালে"], "ঘ", ""),
 (80, B, "বাংলাদেশের অর্থনীতি", "বাংলাদেশে মোট দেশজ উৎপাদনে কৃষিখাতের অবদান—", ["নিয়মিতভাবে বৃদ্ধি পাচ্ছে", "অনিয়মিতভাবে বৃদ্ধি পাচ্ছে", "ক্রমহ্রাসমান", "অপরিবর্তিত থাকছে"], "গ", ""),
 (81, B, "বাংলাদেশের অর্থনীতি", "বাংলাদেশের অন্যতম বিশেষায়িত ব্যাংক—", ["বাংলাদেশ কৃষি ব্যাংক", "সোনালী ব্যাংক", "অগ্রণী ব্যাংক", "রূপালী ব্যাংক"], "ক", ""),
 (82, B, "বাংলাদেশের সংবিধান", "গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধানের কোন ধারায় সকল নাগরিককে আইনের দৃষ্টিতে সমতার কথা বলা হয়েছে?", ["ধারা ২৬", "ধারা ২৭", "ধারা ২৮", "ধারা ২৯"], "খ", ""),
 (84, B, "বাংলাদেশের অর্থনীতি", "৭ম পঞ্চবার্ষিকী পরিকল্পনা মেয়াদে প্রতিবছর বাংলাদেশের গড় প্রকৃত জিডিপি প্রবৃদ্ধি অর্জনের লক্ষ্যমাত্রা—", ["৭.০০%", "৭.১২%", "৭.৩০%", "৭.৪০%"], "ঘ", ""),
 (85, B, "বাংলাদেশের অর্থনীতি", "২০১৫-১৬ অর্থবছরে বাংলাদেশের গড় মূল্যস্ফীতি ছিল—", ["৫.৯২%", "৬.০%", "৬.৪১%", "৬.৪৩%"], "ক", ""),
 (86, B, "শক্তি ও খনিজ সম্পদ", "বাংলাদেশে বিদ্যুৎ উৎপাদনে জ্বালানি হিসেবে সর্বাধিক ব্যবহৃত হয়—", ["ফার্নেস অয়েল", "কয়লা", "প্রাকৃতিক গ্যাস", "ডিজেল"], "গ", ""),
]
# RESUME: Q87 onward — next page to read: halves.py "Question Bank/40-10 BCS Question Bank -Porikha.com-.pdf" 49 … 150 1 0.03 0.97 0.03 0.97
