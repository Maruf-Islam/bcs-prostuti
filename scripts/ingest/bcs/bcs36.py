"""৩৬তম বিসিএস প্রিলিমিনারি (০৮.০১.২০১৬, সেট ১, কোড: সোনালু/সোনালচাঁপা, পূর্ণমান ২০০).
From 'Question Bank/40-10 BCS Question Bank -Porikha.com-.pdf' pp. 88– (Professor's Job Solution), answer key = margin box.
NOTE: book page 66 (Q10–20) is missing from the PDF (p. 88 = book p. 65, p. 89 = book p. 67).
Rows: (no, subjectKey, topic, question, [ক,খ,গ,ঘ], answer, ref[, explanation])"""
EXAM, BCS = "৩৬তম বিসিএস", 36
BOOK = "Professor's Job Solution"
SKIPPED, LOW = {}, {}
NONE = " কোনো অপশন সঠিক নয় — 'প্রশ্ন/অপশন সম্পাদনা' দিয়ে সঠিক উত্তর বসান।"
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
M, MOD, CH = "বাংলা সাহিত্য: মধ্যযুগ", "বাংলা সাহিত্য: আধুনিক যুগ", "বাংলা সাহিত্য: প্রাচীন যুগ (চর্যাপদ)"
RT, NZ, PP = "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর", "বাংলা সাহিত্য: কাজী নজরুল ইসলাম", "বাংলা সাহিত্য: সাময়িকপত্র"
EL = "English Literature"
for n in range(10, 21):
    SKIPPED[n] = "বইয়ের পৃ. ৬৬ PDF-এ নেই (প্রশ্ন ১০–২০)"
LOW[36] = (E, "Appropriate Prepositions", "Professor Razzak was a scholar — refute. (Fill in the gap)", ["in", "of", "after", "by"], "খ", "",
           "বইয়ের উত্তর 'Note': 'refute' (verb) এর আগে preposition বসে না; শব্দটি 'repute' হলে উত্তর 'of' (a scholar of repute)। প্রশ্ন সংশোধন করুন।")
Q = [
 (1, BN, "বর্ণ ও ধ্বনি", "'বন্ধন' শব্দের সঠিক অক্ষর বিন্যাস কোনটি?", ["ব+ন্+ধ+ন্", "বন্+ধন্", "ব+ন্ধ+ন", "বান্+ধন্"], "খ", "", "অক্ষর = syllable; বর্ণ নয়।"),
 (2, BN, "বর্ণ ও ধ্বনি", "বাংলা বর্ণমালায় অর্ধমাত্রার বর্ণ কয়টি?", ["৭টি", "৯টি", "১০টি", "৮টি"], "ঘ", "", "ঋ, খ, গ, ণ, থ, ধ, প, শ।"),
 (3, BN, "বর্ণ ও ধ্বনি", "'বিজ্ঞান' শব্দের যুক্তবর্ণের সঠিক রূপ কোনটি?", ["জ+ঞ", "ঞ+গ", "ঞ+জ", "গ+ঞ"], "ক", ""),
 (4, BN, "প্রত্যয়", "নিচের কোন শব্দটি প্রত্যয়যোগে গঠিত হয়নি?", ["সভাসদ", "শুভেচ্ছা", "ফলবান", "তন্বী"], "খ", "", "শুভ + ইচ্ছা — সন্ধিসাধিত শব্দ।"),
 (5, BN, "সমাস", "বহুব্রীহি সমাসবদ্ধ পদ কোনটি?", ["জনশ্রুতি", "অনমনীয়", "খাসমহল", "তপোবন"], "খ", "", "নেই নমন যার = অনমনীয় (নঞ্‌ বহুব্রীহি)।"),
 (6, BN, "পদ প্রকরণ", "নিচের কোনটি বিশেষ্য পদ?", ["জাত", "গৈরিক", "উদ্ধত", "গাম্ভীর্য"], "ঘ", ""),
 (7, BN, "বানান শুদ্ধি", "নিচের কোন শব্দে ণত্ব বিধি অনুসারে 'ণ'-এর ব্যবহার হয়েছে?", ["কল্যাণ", "প্রবণ", "নিক্বণ", "বিপণি"], "খ", "", "প্র উপসর্গের পর প-বর্গ থাকলে 'ন' → 'ণ'; বাকিগুলো স্বভাবত 'ণ'।"),
 (8, BN, "বাক্য", "'মিথ্যাবাদীকে সবাই অপছন্দ করে'— বাক্যটিকে নেতিবাচক বাক্যে রূপান্তর করলে হয়—", ["মিথ্যাবাদীকে সবাই পছন্দ করে", "মিথ্যাবাদীকে সবাই পছন্দ না করে পারে না", "মিথ্যাবাদীকে কেউ পছন্দ করে না", "মিথ্যাবাদীকে কেউ অপছন্দ করে না"], "গ", ""),
 (9, BN, "পারিভাষিক শব্দ", "'Null and Void'-এর বাংলা পরিভাষা কী?", ["বাতিল", "পালাবদল", "মামুলি", "নিরপেক্ষ"], "ক", ""),
 (21, BN, MOD, "'বিষাদ সিন্ধু' একটি—", ["গবেষণা গ্রন্থ", "ধর্মবিষয়ক প্রবন্ধ", "ইতিহাস আশ্রয়ী উপন্যাস", "আত্মজীবনী"], "গ", "", "মীর মশাররফ হোসেন।"),
 (22, BN, M, "মধ্যযুগের শেষ কবি ভারতচন্দ্র রায়গুণাকর কত সালে মৃত্যুবরণ করেন?", ["১৭৫৬", "১৭৫২", "১৭৬০", "১৭৬২"], "গ", ""),
 (23, BN, M, "'তোহফা' কাব্যটি কে রচনা করেন?", ["দৌলত কাজী", "মাগন ঠাকুর", "সাবিরিদ খান", "আলাওল"], "ঘ", ""),
 (24, BN, M, "এন্টনি ফিরিঙ্গি কী জাতীয় সাহিত্যের রচয়িতা?", ["কবিগান", "পুঁথি সাহিত্য", "নাথ সাহিত্য", "বৈষ্ণব পদ সাহিত্য"], "ক", ""),
 (25, BN, MOD, "'রাজা প্রতাপাদিত্য চরিত্র' গ্রন্থটির প্রণেতা—", ["উইলিয়াম কেরি", "গোলকনাথ শর্মা", "রামরাম বসু", "হরপ্রসাদ রায়"], "গ", ""),
 (26, BN, PP, "'ইয়ং বেঙ্গল' গোষ্ঠীর মুখপত্ররূপে কোন পত্রিকা প্রকাশিত হয়?", ["বঙ্গদূত", "জ্ঞানান্বেষণ", "জ্ঞানাঙ্কুর", "সংবাদ প্রভাকর"], "খ", ""),
 (27, BN, PP, "হরিনাথ মজুমদার সম্পাদিত পত্রিকার নাম—", ["অবকাশ রঞ্জিকা", "বিবিধার্থ সংগ্রহ", "কাব্য প্রকাশ", "গ্রামবার্তা প্রকাশিকা"], "ঘ", "", "১৮৬৩, কুমারখালি।"),
 (28, BN, MOD, "নিচের কোনটি ভ্রমণসাহিত্য বিষয়ক গ্রন্থ নয়?", ["চার ইয়ারী কথা", "পালামৌ", "দৃষ্টিপাত", "দেশে বিদেশে"], "ক", "", "'চার ইয়ারী কথা' প্রমথ চৌধুরীর গল্পগ্রন্থ।"),
 (29, BN, MOD, "নিচের যে উপন্যাসে গ্রামীণ সমাজ জীবনের চিত্র প্রাধান্য লাভ করেনি—", ["গণদেবতা", "পদ্মানদীর মাঝি", "সীতারাম", "পথের পাঁচালী"], "গ", ""),
 (30, BN, RT, "নিচের কোন চরিত্র দুটি রবীন্দ্রনাথের 'ঘরে বাইরে' উপন্যাসের?", ["বিহারী-বিনোদিনী", "নিখিলেস-বিমলা", "মধুসূদন-কুমুদিনী", "অমিত-লাবণ্য"], "খ", ""),
 (31, BN, NZ, "কোনটি কাজী নজরুল ইসলামের উপন্যাস?", ["রিক্তের বেদন", "সর্বহারা", "আলেয়া", "কুহেলিকা"], "ঘ", ""),
 (32, BN, MOD, "কোনটি মাইকেল মধুসূদন দত্তের পত্রকাব্য?", ["ব্রজাঙ্গনা", "বিলাতের পত্র", "বীরাঙ্গনা", "হিমালয়"], "গ", ""),
 (33, BN, RT, "'একখানি ছোট ক্ষেত আমি একেলা'— রবীন্দ্রনাথ ঠাকুরের কোন কবিতার চরণ?", ["সোনার তরী", "চিত্রা", "মানসী", "বলাকা"], "ক", ""),
 (34, BN, MOD, "'আমি কিংবদন্তীর কথা বলছি'— কবিতাটি কার লেখা?", ["শামসুর রাহমান", "আল মাহমুদ", "আবুল ফজল", "আবু জাফর ওবায়দুল্লাহ"], "ঘ", ""),
 (35, BN, MOD, "কোনটি শওকত ওসমানের রচনা নয়?", ["চৌরসন্ধি", "ক্রীতদাসের হাসি", "ভেজাল", "বনি আদম"], "গ", "", "'ভেজাল' সুকান্ত ভট্টাচার্যের কবিতা।"),
 (37, E, EL, "'David Copperfield' is a/an—novel.", ["Victorian", "Eligabethan", "Romantic", "Modern"], "ক", ""),
]
LOW[58] = (E, "Interchange of Parts of Speech", "Verb of 'Number' is—", ["number", "enumerate", "numbering", "numerical"], "ক", "",
           "বইয়ের উত্তর 'ক' (number নিজেই verb); তবে 'enumerate'-ও verb (number-এর synonym) — দুটি অপশন সম্ভব। যাচাই করুন।")
Q += [
 (38, E, EL, "'Elegy Written in a Country Churchyard' is written by—", ["William Wordsworth", "Thomas Gray", "John Keats", "W. B. Yeats"], "খ", ""),
 (39, E, "Appropriate Prepositions", "John Smith is good — Mathematics. (Fill in the gap)", ["at", "in", "of", "after"], "ক", ""),
 (40, E, EL, "Shakespeare's 'Measure for Measure' is a successful—", ["tragedy", "comedy", "tragi-comedy", "melodrama"], "খ", ""),
 (41, E, "Tense", "Teacher said, 'The earth — round the sun.'", ["moves", "moved", "has moved", "will be moving"], "ক", "", "চিরন্তন সত্য — Present Indefinite।"),
 (42, E, EL, "The romantic age in English literature began with the publication of —.", ["Preface to Shakespeare", "Preface to Lyrical Ballads", "Preface to Ancient Mariners", "Preface to Dr. Johnson"], "খ", "", "১৭৯৮।"),
 (43, E, "English Grammar", "In English grammar, —— deals with formation of sentences.", ["Morphology", "Etymology", "Syntax", "Semantics"], "গ", ""),
 (44, E, EL, "Which of the following books is written by Thomas Hardy?", ["Vanity Fair", "The Return of the Native", "Pride and Prejudice", "Oliver Twist"], "খ", ""),
 (45, E, "Appropriate Prepositions", "He insisted — there. (Fill in the gap)", ["on my going", "is to go", "over going", "to go"], "ক", ""),
 (46, E, "Idioms & Phrases", "The idiom 'A stitch in time saves nine'—refers to the importance of—", ["saving lives", "timely action", "saving time", "time tailoring"], "খ", ""),
 (47, E, EL, "'Frailty thy name is woman'— is a famous dialogue from.", ["Christopher Marlowe", "John Webstar", "W. Shakespeare", "T. S. Eliot"], "গ", "", "Hamlet।"),
 (48, E, EL, "The poem 'The Solitary Reaper' is written by—", ["W. H. Auden", "W. Wordsworth", "W.B. Yeats", "Ezra Pound"], "খ", ""),
 (49, E, EL, "'The Merchant of Venice' is a Shakespearean play about—", ["a Jew", "a Moor", "a Roman", "a Turk"], "ক", ""),
 (50, E, "Antonym", "What would be the right antonym for 'initiative'?", ["apathy", "indolence", "enterprise", "activity"], "ক", ""),
 (51, E, EL, "The play 'Candida' is by—", ["James Joyce", "Shakespeare", "G. B. Shaw", "Arthur Miller"], "গ", ""),
 (52, E, EL, "Which of the following writers belongs to the romantic period in English literature?", ["A. Tennyson", "Alexander Pope", "John Dryden", "S.T. Coleridge"], "ঘ", ""),
 (53, E, "Conditional Sentence", "This could have worked if I — been more cautious.", ["had", "have", "might", "would"], "ক", ""),
 (54, E, EL, "The Climax of a plot is what happens—", ["in the beginning", "at the height", "at the end", "in the confrontation"], "খ", ""),
 (55, E, EL, "London town is found a living being in the works of—", ["Thomas Hardy", "Charles Dickens", "W. Congreve", "D. H. Lawrence"], "খ", ""),
 (56, E, "Appropriate Prepositions", "I have been living in Dhaka—2000.", ["since", "from", "after", "till"], "ক", ""),
 (57, E, "Antonym", "Give the antonym of the word 'transitory'.", ["temporary", "permanent", "transparent", "short-lived"], "খ", ""),
 (59, E, EL, "'Child is the father of man' is taken from the poem of—", ["W. Wordsworth", "S. T. Coleridge", "P.B. Shelley", "A.C. Swinburne"], "ক", "", "'My Heart Leaps Up When I Behold'।"),
 (60, E, "Subject-Verb Agreement", "Slow and steady — the race. (Fill in the gap)", ["win", "wins", "has won", "won"], "খ", ""),
]
# RESUME: Q61 onward — next page to read: 93
