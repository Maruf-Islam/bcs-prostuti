"""৩৭তম বিসিএস প্রিলিমিনারি (৩০.০৯.২০১৬, সেট ১, কোড: চিত্রা, পূর্ণমান ২০০).
From 'Question Bank/40-10 BCS Question Bank -Porikha.com-.pdf' pp. 64– (Professor's Job Solution), answer key = margin box.
Rows: (no, subjectKey, topic, question, [ক,খ,গ,ঘ], answer, ref[, explanation])"""
EXAM, BCS = "৩৭তম বিসিএস", 37
BOOK = "Professor's Job Solution"
SKIPPED, LOW = {}, {}
NONE = " কোনো অপশন সঠিক নয় — 'প্রশ্ন/অপশন সম্পাদনা' দিয়ে সঠিক উত্তর বসান।"
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
M, MOD, CH = "বাংলা সাহিত্য: মধ্যযুগ", "বাংলা সাহিত্য: আধুনিক যুগ", "বাংলা সাহিত্য: প্রাচীন যুগ (চর্যাপদ)"
EL = "English Literature"
LOW[4] = (BN, MOD, "ভাষা আন্দোলনভিত্তিক প্রথম পত্রিকার সম্পাদকের নাম কী?", ["মুনীর চৌধুরী", "হাসান হাফিজুর রহমান", "শামসুর রাহমান", "গাজীউল হক"], "খ", "",
          "বইয়ের উত্তর 'Note': ভাষা আন্দোলনভিত্তিক প্রথম সংকলন (পত্রিকা নয়) 'একুশে ফেব্রুয়ারি'-র সম্পাদক হাসান হাফিজুর রহমান; প্রশ্নের 'পত্রিকা' শব্দটি নিয়ে সন্দেহ। যাচাই করুন।")
Q = [
 (1, BN, "বাগধারা", "কোনটি বাগধারা বোঝায়?", ["চৈত্র সংক্রান্তি", "পৌষ সংক্রান্তি", "শিরে সংক্রান্তি", "শিব-সংক্রান্তি"], "গ", "", "শিরে সংক্রান্তি — আসন্ন বিপদ।"),
 (2, BN, "শব্দের প্রকারভেদ", "কোনটি মৌলিক শব্দ?", ["মানব", "গোলাপ", "একাঙ্ক", "ধাতব"], "খ", ""),
 (3, BN, MOD, "বাংলা সাহিত্যের ইতিহাস বিষয়ক গ্রন্থসমূহের মধ্যে কোনটি ড. মুহম্মদ শহীদুল্লাহ্‌র লেখা?", ["বঙ্গভাষা ও সাহিত্য", "বাঙ্গালা সাহিত্যের ইতিহাস", "বাংলা সাহিত্যের ইতিবৃত্ত", "বাংলা সাহিত্যের কথা"], "ঘ", ""),
 (5, BN, "বানান শুদ্ধি", "নিচের কোন বানানগুচ্ছের সবগুলো বানানই অশুদ্ধ?", ["নিক্কণ, সুচগ্র, অনুর্ধ্ব", "অনুর্বর ঊর্ধ্বগামী, শুদ্ধাশুদ্ধি", "ভুরিভুরি, ভুঁড়িওয়ালা, মাতৃস্বসা", "রানি, বিকিরণ, দুরতিক্রম্য"], "ক", "", "শুদ্ধ: নিক্বণ, সূচ্যগ্র, অনূর্ধ্ব।"),
 (6, BN, MOD, "বাংলাদেশে 'গ্রাম থিয়েটার'-এর প্রবর্তক কে?", ["মমতাজউদদীন আহমদ", "আব্দুল্লাহ আল মামুন", "সেলিম আল দীন", "রামেন্দু মজুমদার"], "গ", ""),
 (7, BN, "শব্দের অর্থ", "'সমভিব্যাহারে' শব্দটির অর্থ কী?", ["একাগ্রতায়", "সমান ব্যবহারে", "সম ভাবনায়", "একযোগে"], "ঘ", ""),
 (8, BN, M, "শৃঙ্গার রসকে বৈষ্ণব পদাবলিতে কী রস বলে?", ["ভাবরস", "মধুর রস", "প্রেমরস", "লীলারস"], "খ", ""),
 (9, BN, CH, "ড. মুহম্মদ শহীদুল্লাহ্‌ সম্পাদিত চর্যাপদ বিষয়ক গ্রন্থের নাম কী?", ["Buddhist Mystic Songs", "চর্যাগীতিকা", "চর্যাগীতিকোষ", "হাজার বছরের পুরাণ বাংলা ভাষায় বৌদ্ধগান ও দোহা"], "ক", "", "১৯৬০ সালে প্রকাশিত।"),
 (10, BN, "বাংলা সাহিত্য: লোকসাহিত্য", "'পূর্ববঙ্গ গীতিকা'র লোকপালাসমূহের সংগ্রাহক কে?", ["দক্ষিণারঞ্জন মিত্র মজুমদার", "হরপ্রসাদ শাস্ত্রী", "চন্দ্রকুমার দে", "দীনেশচন্দ্র সেন"], "গ", "", "সম্পাদনা দীনেশচন্দ্র সেন (১৯২৬)।"),
 (11, BN, CH, "'চর্যাচর্যবিনিশ্চয়'-এর অর্থ কী?", ["কোনটি চর্যাগান, আর কোনটি নয়", "কোনটি আচরণীয়, আর কোনটি নয়", "কোনটি চরাচরের, আর কোনটি নয়", "কোনটি আচার্যের, আর কোনটি নয়"], "খ", ""),
 (12, BN, M, "'গোরক্ষ বিজয়' কাব্য কোন ধর্মমতের কাহিনি অবলম্বনে লেখা?", ["শৈবধর্ম", "বৌদ্ধ সহজযান", "নাথধর্ম", "কোনোটি নয়"], "গ", "", "শেখ ফয়জুল্লাহ রচিত।"),
 (13, BN, M, "শাক্ত পদাবলির জন্য বিখ্যাত—", ["রামনিধি গুপ্ত", "দাশরথি রায়", "এন্টনি ফিরিঙ্গি", "রামপ্রসাদ সেন"], "ঘ", ""),
 (14, BN, MOD, "'অলৌকিক ইস্টিমার' গ্রন্থের রচয়িতা কে?", ["হুমায়ুন আজাদ", "হেলাল হাফিজ", "আসাদ চৌধুরী", "রফিক আজাদ"], "ক", "", "হুমায়ুন আজাদের প্রথম কাব্যগ্রন্থ (১৯৭৩)।"),
 (15, BN, "পারিভাষিক শব্দ", "'Custom' শব্দের পরিভাষা কোনটি যথার্থ?", ["আইন", "প্রথা", "শুল্ক", "রাজস্বনীতি"], "খ", ""),
 (16, BN, "বাংলা সাহিত্য: কাজী নজরুল ইসলাম", "কাজী নজরুল ইসলাম তাঁর কবিতায় 'কালাপাহাড়'-কে স্মরণ করেছেন কেন?", ["ব্রাহ্মণ্যযুগে নব মুসলিম ছিলেন বলে", "ইসলামের গুণকীর্তন করেছিলেন বলে", "প্রাচীন বাংলার বিদ্রোহী ছিলেন বলে", "প্রচলিত ধর্ম ও সংস্কার-বিদ্বেষী ছিলেন বলে"], "ঘ", "", "'সাম্যবাদী' কাব্যের 'মানুষ' কবিতা।"),
 (17, BN, MOD, "'প্রদীপ নিবিয়া গেল!'—এ বিখ্যাত বর্ণনা কোন উপন্যাসের?", ["বঙ্কিমচন্দ্রের 'বিষবৃক্ষ'", "রবীন্দ্রনাথের 'চোখের বালি'", "বঙ্কিমচন্দ্রের 'কপালকুণ্ডলা'", "রবীন্দ্রনাথের 'যোগাযোগ'"], "গ", ""),
 (18, BN, MOD, "'মাতৃভাষায় যাহার ভক্তি নাই সে মানুষ নহে।'—কার উক্তি?", ["মীর মশাররফ হোসেনের", "ইসমাইল হোসেন সিরাজীর", "রবীন্দ্রনাথ ঠাকুরের", "কাজী নজরুল ইসলামের"], "ক", ""),
 (19, BN, "বর্ণ ও ধ্বনি", "বর্গের কোন বর্ণসমূহের ধ্বনি মহাপ্রাণধ্বনি?", ["তৃতীয় বর্ণ", "দ্বিতীয় ও চতুর্থ বর্ণ", "প্রথম ও দ্বিতীয় বর্ণ", "দ্বিতীয় ও তৃতীয় বর্ণ"], "খ", ""),
 (20, BN, "উপসর্গ", "'কদাকার' শব্দটি কোন উপসর্গযোগে গঠিত?", ["দেশি উপসর্গযোগে", "বিদেশি উপসর্গযোগে", "সংস্কৃত উপসর্গযোগে", "কোনোটি নয়"], "ক", "", "দেশি উপসর্গ 'কদ'।"),
]
LOW[21] = (BN, "ছন্দ", "যুক্তাক্ষর এক মাত্রা এবং বদ্ধাক্ষরও এক মাত্রা গণনা করা হয় কোন ছন্দে?", ["মাত্রাবৃত্ত", "অক্ষরবৃত্ত", "মুক্তক", "স্বরবৃত্ত"], "ঘ", "",
           "বইয়ের ব্যাখ্যা: প্রশ্নে 'যুক্তাক্ষর'-এর স্থলে হবে 'মুক্তাক্ষর' (স্বরবৃত্তে মুক্তাক্ষর ও বদ্ধাক্ষর দুটোই এক মাত্রা)। প্রশ্ন সংশোধন করুন।")
LOW[42] = (E, "Voice Change", "\"Who planted this tree here\"? The correct passive voice of this sentence is—", ["By whom the tree was planted here?", "Who the tree had been planted hereby?", "The tree was planted here by whom?", "By whom had the tree been planted here?"], "ক", "",
           "বইয়ের উত্তর 'Note': সঠিক passive 'By whom was this tree planted here?' — অপশনে নেই।" + NONE)
LOW[43] = (E, "Noun", "Fraility the name is women. Here 'Fraility' is :", ["A noun", "An adjective", "An adverb", "A verb"], "ক", "",
           "বইয়ের উত্তর 'Note': 'Fraility' বলে কোনো শব্দ নেই; 'Frailty, thy name is woman' (Hamlet) হলে Frailty = noun (ক)। প্রশ্ন সংশোধন করুন।")
LOW[54] = (E, "Idioms & Phrases", "Cassandra is a night owl, so she doesn't usually get up untill about :", ["11 a.m", "11 p.m", "7 a.m", "7 p.m"], "ক", "",
           "বইয়ের উত্তর 'ক' (night owl রাত জাগে, তাই দেরিতে ওঠে); অন্য গাইডে (Expert Job English) প্রশ্নটি দ্ব্যর্থক বলা হয়েছে। যাচাই করুন।")
Q += [
 (22, BN, "বিপরীতার্থক শব্দ", "নিচের কোনটি অশুদ্ধ?", ["অহিংস—সহিংস", "প্রসন্ন—বিষণ্ণ", "দোষী—নির্দোষী", "নিষ্পাপ—পাপিনী"], "গ", "", "শুদ্ধ: দোষী—নির্দোষ।"),
 (23, BN, "বাংলা সাহিত্য: সাময়িকপত্র", "'কল্লোল' পত্রিকার প্রথম সম্পাদকের নাম কী?", ["বুদ্ধদেব বসু", "দীনেশরঞ্জন দাশ", "সজনীকান্ত দাস", "প্রেমেন্দ্র মিত্র"], "খ", "", "১৯২৩ সালে কলকাতা থেকে প্রকাশিত।"),
 (24, BN, "শব্দের অর্থ", "'আমি এ কথা, এ ব্যথা, সুখব্যাকুলতা কাহার চরণতলে দিব নিছনি।'—রবীন্দ্রনাথের এ গানে 'নিছনি' কী অর্থে ব্যবহৃত হয়েছে?", ["অপমাদন অর্থে", "পূজা অর্থে", "বিলানো অর্থে", "উপহার অর্থে"], "খ", ""),
 (25, BN, MOD, "'ধর্ম সাধারণ লোকের সংস্কৃতি, আর সংস্কৃতি শিক্ষিত মার্জিত লোকের ধর্ম।'— কে বলেছেন?", ["মোতাহের হোসেন চৌধুরী", "রামেন্দ্রসুন্দর ত্রিবেদী", "প্রমথ চৌধুরী", "কাজী আব্দুল ওদুদ"], "ক", "", "'সংস্কৃতি-কথা' (১৯৫৮)।"),
 (26, BN, "বাক্যশুদ্ধি", "কোন বাক্যটি শুদ্ধ?", ["আপনি স্বপরিবারে আমন্ত্রিত।", "তার কথা শুনে আমি আশ্চর্যান্বিত হলাম।", "তোমার পরশ্রীকাতরতায় আমি মুগ্ধ।", "সেদিন থেকে তিনি সেখানে আর যায় না।"], "খ", ""),
 (27, BN, "পারিভাষিক শব্দ", "Ode কী?", ["শোককবিতা", "পত্রকাব্য", "খণ্ড কবিতা", "কোরাসগান"], "ঘ", "", "Ode কোরাসে গাওয়ার জন্য রচিত; Elegy = শোককবিতা।"),
 (28, BN, MOD, "মুহম্মদ আবদুল হাই রচিত ধ্বনিবিজ্ঞান বিষয়ক গ্রন্থের নাম কী?", ["বাংলা ধ্বনিবিজ্ঞান", "আধুনিক বাংলা ধ্বনিবিজ্ঞান", "ধ্বনিবিজ্ঞানের কথা", "ধ্বনিবিজ্ঞান ও বাংলা ধ্বনিতত্ত্ব"], "ঘ", "", "১৯৬৪।"),
 (29, BN, "সমাস", "'জলে-স্থলে' কী সমাস?", ["সমার্থক দ্বন্দ্ব", "বিপরীতার্থক দ্বন্দ্ব", "অলুক দ্বন্দ্ব", "একশেষ দ্বন্দ্ব"], "গ", ""),
 (30, BN, "বর্ণ ও ধ্বনি", "'ঔ' কোন ধরনের স্বরধ্বনি?", ["যৌগিক স্বরধ্বনি", "তালব্য স্বরধ্বনি", "মিলিত স্বরধ্বনি", "কোনোটি নয়"], "ক", ""),
 (31, BN, "সমাস", "'বিস্ময়াপন্ন' সমস্ত পদটির সঠিক ব্যাসবাক্য কোনটি?", ["বিস্ময় দ্বারা আপন্ন", "বিস্ময়ে আপন্ন", "বিস্ময়কে আপন্ন", "বিস্ময়ে যে আপন্ন"], "গ", "", "দ্বিতীয়া তৎপুরুষ।"),
 (32, BN, MOD, "কবি কায়কোবাদ রচিত 'মহাশ্মশান' কাব্যের ঐতিহাসিক পটভূমি ছিল—", ["পলাশীর যুদ্ধ", "তৃতীয় পানিপথের যুদ্ধ", "১৮৫৭ সালের সিপাহী বিদ্রোহ", "ছিয়াত্তরের মন্বন্তর"], "খ", ""),
 (33, BN, MOD, "সৈয়দ মুস্তফা সিরাজের গ্রন্থ কোনটি?", ["রহু চণ্ডালের হাড়", "কৈবর্ত খণ্ড", "ফুল বউ", "অলীক মানুষ"], "ঘ", ""),
 (34, BN, "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর", "রবীন্দ্রনাথ ঠাকুরের 'গীতাঞ্জলি' কাব্য প্রকাশিত হয় কত সনে?", ["১৯১০", "১৯১১", "১৯১২", "১৯১৩"], "ক", ""),
 (35, BN, MOD, "'আসাদের শার্ট' কবিতার লেখক কে?", ["আল মাহমুদ", "আব্দুল মান্নান সৈয়দ", "অমিয় চক্রবর্তী", "শামসুর রাহমান"], "ঘ", "", "'নিজ বাসভূমে' (১৯৭০)।"),
 (36, E, "Number", "Which of the following words is in singular form?", ["formulae", "agenda", "oases", "radius"], "ঘ", ""),
 (37, E, "Subject-Verb Agreement", "Choose the correct sentence :", ["All of it depend on you", "All of it are depending on you", "All of it depends on you", "All of it are depended on you"], "গ", ""),
 (38, E, "Structural Sentences (Simple-Complex-Compound)", "\"A rolling stone gathers no moss\" The complex form of the sentence is—", ["Since a stone is rolling, it gathers no moss.", "Though a stone rolls, it gathers no moss.", "A stone what rolls gathers no moss.", "A stone that rolls gathers no moss."], "ঘ", ""),
 (39, E, "Vocabulary", "A chart was <u>appended</u> to the report. Here 'appended' means—", ["changed", "removed", "joined", "shortened"], "গ", ""),
 (40, E, "Adverb", "The mother sat <u>vigilantly</u> beside the sick baby. Here 'vigilantly' is—", ["a noun", "an adverb", "an adjective", "none of the three"], "খ", ""),
 (41, E, "Vocabulary", "The new offer of job was <u>alluring</u>. Here 'alluring' means—", ["unexpected", "tempting", "disappointing", "ordinary"], "খ", ""),
 (44, E, "Verb", "Education is <u>enlightening</u>. Here 'enlightening' is—:", ["A gerund", "A participle", "An infinitive", "A finite verb"], "খ", ""),
 (45, E, "Appropriate Prepositions", "Choose the appropriate prepositions in the blank of the following sentence : The family doesn't feel — going outing this season.", ["in", "on", "like", "of"], "গ", ""),
 (46, E, "Verb", "Fill in the blank with appropriate use of tense : I couldn't mend the computer myself, so I — at a shop.", ["had it mended", "had it mend", "did it mend", "had mended"], "ক", "", "Causative: have + object + past participle।"),
 (47, E, "Articles", "Use the appropriate article— I saw — one-eyed man when I was walking on the road.", ["a", "an", "the", "no article is needed"], "ক", "", "One-এর উচ্চারণ 'ওয়ান', তাই 'a'।"),
 (48, E, "Vocabulary", "The word 'omnivorous' means :", ["eating all types of food", "eating only fruits", "eating only meat", "eating grass and plants only"], "ক", ""),
 (49, E, "Idioms & Phrases", "Complete the following sentence choosing the appropriate option : It's raining cats and dogs, so—", ["Watch out for falling animals.", "Make sure you take an umbrella.", "Keep your pets inside.", "Keep the windows open."], "খ", ""),
 (50, E, "Idioms & Phrases", "The phrase 'Achilles' heel' means :", ["A strong point", "A weak point", "A permanent solution", "A serious idea"], "খ", ""),
 (51, E, "Phrases", "He worked <u>with all sincerity</u>. The underlined phrase is—", ["A noun phrase", "An adjective phrase", "An infinitive phrase", "An adverbial phrase"], "ঘ", ""),
 (52, E, "Clause", "This is the book <u>I lost</u>. Here 'I lost' is—", ["A noun clause", "An adverbial clause", "An adjective clause", "None of the three"], "গ", ""),
 (53, E, "Synonym", "Which do you think is the nearest in meaning to 'proviso' :", ["sanction", "substitute", "stipulation", "directive"], "গ", ""),
 (55, E, "Antonym", "Select the word that is the most closely opposite in meaning to the capitalized word : DELETERIOUS", ["toxic", "spurious", "harmless", "lethal"], "গ", ""),
 (56, E, EL, "\"Gerontion\" is a poem by—", ["T.S. Eliot", "W.B.Yeats", "Mathew Arnold", "Robert Browning"], "ক", ""),
 (57, E, EL, "Fill in the blank. '—' is Shakespeare's last play.", ["As You Like It", "Macbeth", "Tempest", "Othello"], "গ", ""),
]
# RESUME: Q58 onward — next page to read: 71
