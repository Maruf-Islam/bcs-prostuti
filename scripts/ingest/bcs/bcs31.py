"""৩১তম বিসিএস প্রিলিমিনারি (২৭.০৫.২০১১, সেট ১, সময় ১ ঘণ্টা, পূর্ণমান ১০০).
From 'Question Bank/40-10 BCS Question Bank -Porikha.com-.pdf' pp. 155– (Professor's Job Solution), answer key = margin box.
Rows: (no, subjectKey, topic, question, [ক,খ,গ,ঘ], answer, ref[, explanation])"""
EXAM, BCS = "৩১তম বিসিএস", 31
BOOK = "Professor's Job Solution"
SKIPPED, LOW = {}, {}
NONE = " কোনো অপশন সঠিক নয় — 'প্রশ্ন/অপশন সম্পাদনা' দিয়ে সঠিক উত্তর বসান।"
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
M, MOD, CH = "বাংলা সাহিত্য: মধ্যযুগ", "বাংলা সাহিত্য: আধুনিক যুগ", "বাংলা সাহিত্য: প্রাচীন যুগ (চর্যাপদ)"
RT, NZ, PP = "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর", "বাংলা সাহিত্য: কাজী নজরুল ইসলাম", "বাংলা সাহিত্য: সাময়িকপত্র"
EL = "English Literature"
LOW[16] = (BN, "বানান শুদ্ধি", "নিচের কোন বানানটি শুদ্ধ?", ["নিশিথিনী", "নিশীথীনি", "নিশিথীনী", "নিশীথিনী"], "ঘ", "",
           "অপশন গ জলছাপে আংশিক ঢাকা — অনুমানে পড়া হয়েছে। সঠিক উত্তর 'নিশীথিনী' (ঘ) নিশ্চিত।")
Q = [
 (1, BN, MOD, "বাংলা গদ্যের জনক কে?", ["ঈশ্বরচন্দ্র বিদ্যাসাগর", "বঙ্কিমচন্দ্র চট্টোপাধ্যায়", "উইলিয়াম কেরী", "রবীন্দ্রনাথ ঠাকুর"], "ক", ""),
 (2, BN, MOD, "'আনন্দমঠ' উপন্যাসের লেখক কে?", ["বঙ্কিমচন্দ্র চট্টোপাধ্যায়", "তারাশঙ্কর বন্দ্যোপাধ্যায়", "শরৎচন্দ্র চট্টোপাধ্যায়", "আনন্দমোহন বাগচী"], "ক", ""),
 (3, BN, NZ, "'বিদ্রোহী' কবিতা কোন কাব্যের অন্তর্গত?", ["দোলনচাঁপা", "বিষের বাঁশী", "সাম্যবাদী", "অগ্নিবীণা"], "ঘ", ""),
 (4, BN, MOD, "তাম্বুলখানা গ্রামে জন্মেছিলেন কোন কবি?", ["জসীমউদ্দীন", "ফররুখ আহমদ", "আবুল হাসান", "শহীদ কাদরী"], "ক", "", "ফরিদপুর, ১ জানুয়ারি ১৯০৩।"),
 (5, BN, RT, "'ছিন্নপত্রে'র অধিকাংশ পত্র কাকে উদ্দেশ্য করে লেখা?", ["ইন্দিরা দেবী", "কাদম্বরী দেবী", "মৃণালিনী দেবী", "মৈত্রেয়ী দেবী"], "ক", ""),
 (6, BN, MOD, "মাইকেল মধুসূদন দত্তের 'বীরাঙ্গনা কাব্য' কোন ধরনের কাব্য?", ["মহাকাব্য", "সনেট", "পত্রকাব্য", "গীতিকাব্য"], "গ", ""),
 (7, BN, M, "আলাওলের 'তোহফা' কোন ধরনের কাব্য?", ["আত্মজীবনী", "প্রণয়কাব্য", "নীতিকাব্য", "জঙ্গনামা"], "গ", ""),
 (8, BN, "শব্দের উৎস", "'উজবুক' শব্দটি কোন ভাষা থেকে বাংলা ভাষায় এসেছে?", ["ফার্সি", "তুর্কি", "পর্তুগিজ", "আরবি"], "খ", ""),
 (9, BN, "সমাস", "সমাসবদ্ধ শব্দ 'আনত' কোন সমাসের উদাহরণ?", ["বহুব্রীহি", "কর্মধারয়", "সুপসুপা", "অব্যয়ীভাব"], "ঘ", "", "ঈষৎ নত = আনত।"),
 (10, BN, "বাংলা সাহিত্য: ছদ্মনাম ও উপাধি", "অশোক সৈয়দ কার ছদ্মনাম?", ["আবদুল মান্নান সৈয়দ", "সৈয়দ আজিজুল হক", "আবু সয়ীদ আইয়ুব", "সৈয়দ শামসুল হক"], "ক", ""),
 (11, BN, "সন্ধি", "সন্ধি-সাধিত শব্দ 'পরস্পর' কোন ধরনের সন্ধির দৃষ্টান্ত?", ["ব্যঞ্জন ধ্বনি", "স্বরধ্বনি", "নিপাতনে সিদ্ধ", "বিসর্গ সন্ধি"], "গ", ""),
 (12, BN, "সমার্থক শব্দ", "'অদিতি' শব্দের সমার্থক শব্দ নয় কোনটি?", ["পৃথ্বী", "নীর", "ক্ষিতি", "অবনী"], "খ", ""),
 (13, BN, M, "'পরাগলী মহাভারত' খ্যাত গ্রন্থের অনুবাদকের নাম কী?", ["সঞ্জয়", "কবীন্দ্র পরমেশ্বর", "শ্রীকর নন্দী", "কাশীরাম দাস"], "খ", ""),
 (14, BN, MOD, "'বটতলার উপন্যাস' গ্রন্থের লেখকের নাম কী?", ["দিলারা হাশেম", "রাজিয়া খান", "রিজিয়া রহমান", "সেলিনা হোসেন"], "খ", ""),
 (15, BN, "পারিভাষিক শব্দ", "Quarterly শব্দের অর্থ কী?", ["সাপ্তাহিক", "পাক্ষিক", "ষান্মাসিক", "ত্রৈমাসিক"], "ঘ", ""),
 (17, BN, "সমার্থক শব্দ", "শিখণ্ডী শব্দের অর্থ কী?", ["কবুতর", "কোকিল", "খরগোশ", "ময়ূর"], "ঘ", ""),
 (18, BN, "অলংকার", "সাহিত্যে অলঙ্কার প্রধানত কত প্রকার?", ["৩", "২", "৪", "৫"], "খ", "", "শব্দালঙ্কার ও অর্থালঙ্কার।"),
 (19, BN, "বাংলা সাহিত্য: লোকসাহিত্য", "গাড়ি চলে না, চলে না, না রে...... গানের গীতিকার কে?", ["সঞ্জীব চৌধুরী", "বাপ্পা মজুমদার", "শাহ আবদুল করিম", "দাশরথি রায়"], "গ", ""),
 (20, BN, MOD, "অধ্যাপক আহমদ শরীফের মৃত্যুসন কোনটি?", ["১৯৯৭", "১৯৯৮", "১৯৯৯", "২০০০"], "গ", ""),
 (21, E, "Synonym", "Choose the one that best expresses the meaning of the given word : Sporadic —", ["Consistent", "Uniform", "Frequent", "Scattered"], "ঘ", ""),
 (22, E, "Synonym", "Choose the one that best expresses the meaning of the given word : Omnipotent —", ["Feeble", "Supreme", "Impotent", "Vulnerable"], "খ", ""),
 (23, E, "Antonym", "Choose the word opposite in meaning to the given word : Repeal —", ["Abolish", "Enact", "Annul", "Nullify"], "খ", ""),
]
Q += [
 (24, E, "Antonym", "Choose the word opposite in meaning to the given word : Equity —", ["Uprightness", "Justice", "Integrity", "Bias"], "ঘ", ""),
 (25, E, "Substitution", "Choose the one which can be substituted for the given words : A formal composition or speech expressing high praise of somebody —", ["elegy", "eulogy", "caricature", "exaggeration"], "খ", ""),
 (26, E, "Vocabulary", "The word 'Shrug' indicating doubt or indifference is associated with —", ["shoulders", "head", "forehead", "eyebrows"], "ক", ""),
 (27, E, "Vocabulary", "Fill in the blank : He is quite — in dealing with people.", ["unsubtle", "imprudent", "diplomatic", "impolite"], "গ", ""),
 (28, E, "Conjunctions", "Fill in the blank : They suffered much— tornado had hit their village.", ["until", "since", "as if", "let alone"], "খ", ""),
 (29, E, "Sentence Correction", "One of the four sentences given below is grammatically wrong. Choose the wrong sentence :", ["The land is belonged to an old lady.", "They parted from one another suddenly.", "The leader expressed himself forcibly.", "Mother bought me an icecream."], "ক", ""),
 (30, E, "Sentence Correction", "One of the four sentences given below is grammatically wrong. Choose the wrong sentence :", ["He was always arguing with his brother.", "His failure resulted for lack of attention.", "When will you write to him about your plan?", "Who was the boy you were all laughing at?"], "খ", "", "result from + cause।"),
 (31, E, "Correct Spelling", "Choose the correctly spelt word :", ["Volantory", "Volantary", "Voluntary", "Voluntory"], "গ", ""),
 (32, E, "Correct Spelling", "Choose the correctly spelt word :", ["Accilerate", "Accelerate", "Accelerrate", "Accilarate"], "খ", ""),
 (33, E, "Correct Spelling", "Choose the correctly spelt word :", ["Tsunami", "Sunami", "Suname", "Sunamee"], "ক", ""),
 (34, E, "Group Verbs", "While living in poverty, the poet had to — a great deal of sufferings.", ["see through", "put up with", "pass by", "fall back"], "খ", ""),
 (35, E, "Appropriate Prepositions", "Wordsworth introduced the readers — a new kind of poetry.", ["with", "at", "to", "by"], "গ", ""),
 (36, E, "Phrases", "— his earlier study, the Professor's new study indicates a general warning trend in global weather.", ["In contrast of", "In contrast to", "In contrast by", "In contrast as"], "খ", ""),
 (37, E, "Idioms & Phrases", "Only those who are not serious to their success work by — and starts.", ["long odds", "against time", "every inch", "fits"], "ঘ", ""),
 (38, E, "Synonym", "Choose the word that best fits the underlined word : 'One day women will have what has so long been denied them — leisure, money and <u>room</u> to themselves'.", ["Space", "Liberty", "Office", "Capacity"], "ক", "", "Virginia Woolf।"),
 (39, E, "Synonym", "Choose the word that best fits the underlined word : Crafty men <u>condemn</u> studies, simple men admire them and wise men use them.", ["Denounce", "Laud", "Compliment", "Acclaim"], "ক", ""),
 (40, E, "Idioms & Phrases", "To end in smoke —", ["To create fire", "To go through suffering", "To come to nothing", "To see fire"], "গ", ""),
 (41, B, "সংস্কৃতি ও ঐতিহ্য", "বাংলাদেশের লোকশিল্প জাদুঘর কোথায় অবস্থিত?", ["ময়নামতি", "সোনারগাঁ", "ঢাকা", "পাহাড়পুর"], "খ", ""),
 (42, B, "জনসংখ্যা", "জাতিসংঘের জনসংখ্যা সংক্রান্ত রিপোর্ট ১৯৯৪ অনুযায়ী জনসংখ্যার দিক দিয়ে বাংলাদেশের স্থান কত?", ["সপ্তম", "নবম", "একাদশ", "ত্রয়োদশ"], "খ", ""),
 (43, B, "প্রতিষ্ঠান ও সংস্থা", "ঢাকা বিশ্ববিদ্যালয় কবে প্রতিষ্ঠিত হয়?", ["১৯২১", "১৯২৫", "১৯২৯", "১৯৩৩"], "ক", ""),
 (44, B, "বাংলাদেশের সংবিধান", "বাংলাদেশের সংবিধানের কত অনুচ্ছেদ অনুযায়ী বাংলাদেশ সরকারি কর্ম কমিশন গঠিত হয়?", ["১৩৭", "১৩৮", "১৪৭", "১৫০"], "ক", ""),
 (45, B, "মধ্যযুগের বাংলা", "কে বাংলার সাল গণনা শুরু করেন?", ["লক্ষ্মণ সেন", "ইলিয়াস শাহ", "বিজয় সেন", "আকবর"], "ঘ", ""),
 (46, B, "সংস্কৃতি ও ঐতিহ্য", "গম্ভীরা বাংলাদেশের কোন অঞ্চলের লোকসঙ্গীত?", ["চট্টগ্রাম", "রাংগামাটি", "চাঁপাইনবাবগঞ্জ", "জামালপুর"], "গ", ""),
]
# RESUME: Q47 onward — next page to read: 159
