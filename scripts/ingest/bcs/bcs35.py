"""৩৫তম বিসিএস প্রিলিমিনারি (০৬.০৩.২০১৫, সেট ১, কোড: চামেলি, পূর্ণমান ২০০).
From 'Question Bank/40-10 BCS Question Bank -Porikha.com-.pdf' pp. 107– (Professor's Job Solution), answer key = margin box.
Rows: (no, subjectKey, topic, question, [ক,খ,গ,ঘ], answer, ref[, explanation])"""
EXAM, BCS = "৩৫তম বিসিএস", 35
BOOK = "Professor's Job Solution"
SKIPPED, LOW = {}, {}
NONE = " কোনো অপশন সঠিক নয় — 'প্রশ্ন/অপশন সম্পাদনা' দিয়ে সঠিক উত্তর বসান।"
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
M, MOD, CH = "বাংলা সাহিত্য: মধ্যযুগ", "বাংলা সাহিত্য: আধুনিক যুগ", "বাংলা সাহিত্য: প্রাচীন যুগ (চর্যাপদ)"
RT, NZ, PP = "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর", "বাংলা সাহিত্য: কাজী নজরুল ইসলাম", "বাংলা সাহিত্য: সাময়িকপত্র"
EL = "English Literature"
LOW[10] = (BN, "পদ প্রকরণ", "'লবণ' শব্দের বিশেষ্য কোনটি?", ["নোনতা", "লবণাক্ত", "লাবণ্য", "ললিত"], "গ", "",
           "বইয়ের উত্তর 'Note': 'লবণ' নিজেই বিশেষ্য (ক্ষারযুক্ত দ্রব্য বা নুন), এর বিশেষণ 'লবণাক্ত' — প্রশ্নটি ত্রুটিপূর্ণ। প্রচলিত উত্তর 'লাবণ্য' বসানো হয়েছে; যাচাই করুন।")
LOW[23] = (BN, RT, "রবীন্দ্রনাথ ঠাকুরের পূর্বপুরুষের আদিবসতি কোথায় ছিল?", ["খুলনার দক্ষিণ ডিহি", "যশোরের কেশবপুর", "ছোটনাগপুর মালভূমি", "কুষ্টিয়ার শিলাইদহ"], "ক", "",
           "বইয়ের উত্তর 'Note': জাতীয় তথ্য বাতায়ন অনুযায়ী আদি নিবাস খুলনার রূপসা উপজেলার পিঠাভোগ গ্রাম — অপশনে নেই; কাছাকাছি 'খুলনার দক্ষিণ ডিহি' বসানো হয়েছে। যাচাই করুন।")
Q = [
 (1, BN, "বানান শুদ্ধি", "\"<u>পুরষ্কার</u>-বিতরণী অনুষ্ঠানের পরিবেশ এত <u>অপরিস্কার</u>\"।—বাক্যটির নিম্নরেখ পদে ষ/স ব্যবহারে—", ["প্রথমটি অশুদ্ধ, দ্বিতীয়টি শুদ্ধ", "প্রথমটি শুদ্ধ, দ্বিতীয়টি অশুদ্ধ", "দুটোই অশুদ্ধ", "দুটোই শুদ্ধ"], "গ", "", "শুদ্ধ: পুরস্কার, অপরিষ্কার।"),
 (2, BN, "বানান শুদ্ধি", "নিচের কোন বানানটি শুদ্ধ?", ["মনীষী", "মনিষি", "মনীষি", "মনিষী"], "ক", ""),
 (3, BN, "বাক্যশুদ্ধি", "কোন বাক্যটি শুদ্ধ?", ["দৈন্যতা সর্বদা মহত্বের পরিচায়ক নয়", "দৈন্য সর্বদা মহত্বের পরিচায়ক নয়", "দৈন্যতা সর্বদা মহত্ত্বের পরিচায়ক নয়", "দৈন্য সর্বদা মহত্ত্বের পরিচায়ক নয়"], "ঘ", ""),
 (4, BN, "পারিভাষিক শব্দ", "'Consumer goods'-এর উপযুক্ত বাংলা পরিভাষা কী?", ["ভোক্তার কল্যাণ", "ভোগ্যপণ্য", "ক্রয়কৃত পণ্য", "ক্রেতার গুণাগুণ"], "খ", ""),
 (5, BN, "সমার্থক শব্দ", "'জল' শব্দের সমার্থক নয় কোনটি?", ["সলিল", "উদক", "জলধি", "নীর"], "গ", "", "জলধি = সমুদ্র।"),
 (6, BN, "বিপরীতার্থক শব্দ", "কোন শব্দজোড় বিপরীতার্থক নয়?", ["অনুলোম-প্রতিলোম", "নশ্বর-শাশ্বত", "গরিষ্ঠ-লঘিষ্ঠ", "হৃষ্ট-পুষ্ট"], "ঘ", ""),
 (7, BN, "শব্দের অর্থ", "'পরশ্ব' শব্দটির অর্থ কী?", ["পরশু", "পরের ধন", "কোকিল", "পার্শ্ববর্তী"], "ক", ""),
 (8, BN, "বর্ণ ও ধ্বনি", "বাংলা ভাষায় মৌলিক স্বরধ্বনির সংখ্যা কত?", ["৭টি", "৯টি", "১১টি", "১৩টি"], "ক", ""),
 (9, BN, "শব্দের প্রকারভেদ", "বাংলা ভাষায় শব্দ সাধন হয় না নিম্নোক্ত কোন উপায়ে?", ["সমাস দ্বারা", "লিঙ্গ পরিবর্তন দ্বারা", "উপসর্গ যোগে", "ক, খ ও গ তিন উপায়েই হয়"], "খ", ""),
 (11, BN, "বাক্য", "কোনটি বাক্যের বৈশিষ্ট্য নয়?", ["যোগ্যতা", "আকাঙ্ক্ষা", "আসক্তি", "আসত্তি"], "গ", ""),
 (12, BN, "প্রত্যয়", "নিচের কোন শব্দটি প্রত্যয়সাধিত?", ["প্রলয়", "খণ্ডিত", "নিশ্বাস", "অনুপম"], "খ", "", "√খণ্ড + ত (ক্ত)।"),
 (13, BN, "সন্ধি", "'দ্বৈপায়ন' শব্দের শুদ্ধ সন্ধিবিচ্ছেদ কোনটি?", ["দ্বীপ + আয়ন", "দ্বীপ + অয়ন", "দ্বিপ + অনট", "দ্বীপ + অনট"], "খ", ""),
 (14, BN, "সমাস", "'জজ সাহেব' কোন সমাসের উদাহরণ?", ["দ্বিগু", "কর্মধারয়", "দ্বন্দ্ব", "বহুব্রীহি"], "খ", "", "যিনি জজ তিনিই সাহেব।"),
 (15, BN, "ধ্বনি পরিবর্তন", "নিচের কোনটি ধ্বনি-পরিবর্তনের উদাহরণ নয়?", ["প্রাতিপদিক", "অভিশ্রুতি", "অপিনিহিতি", "ধ্বনি-বিপর্যয়"], "ক", ""),
 (16, BN, CH, "সবচেয়ে বেশি চর্যাপদ পাওয়া গেছে কোন কবির?", ["লুইপা", "শবরপা", "ভুসুকুপা", "কাহ্নপা"], "ঘ", "", "কাহ্নপা — ১৩টি পদ।"),
 (17, BN, CH, "বাংলা সাহিত্যের প্রাচীন যুগের নিদর্শন কোনটি?", ["নিরঞ্জনের রুষ্মা", "দোহাকোষ", "গুপিচন্দ্রের সন্ন্যাস", "ময়নামতির গান"], "খ", ""),
 (18, BN, M, "\"তাম্বুল রাতুল হইল অধর পরশে।\"—অর্থ কী?", ["ঠোঁটের পরশে পান লাল হল", "পানের পরশে ঠোঁট লাল হল", "অস্তাচলগামী সূর্যের আভায় মুখ রক্তিম দেখা গেল", "অস্তাচলগামী সূর্য ও মুখ একই রকম লাল হয়ে গেল"], "ক", "", "আলাওলের 'পদ্মাবতী'।"),
 (19, BN, M, "'হপ্তপয়কর' কার রচনা?", ["সৈয়দ আলাওল", "জৈনুদ্দিন", "দীনবন্ধু মিত্র", "অমিয় দেব"], "ক", ""),
 (20, BN, M, "মঙ্গলকাব্যের কবি নন কে?", ["কানাহরি দত্ত", "মানিক দত্ত", "ভারতচন্দ্র", "দাশু রায়"], "ঘ", "", "দাশু রায় পাঁচালী গানের কবি।"),
 (21, BN, PP, "'সমাচার দর্পণ' পত্রিকার সম্পাদক ছিলেন—", ["জন ক্লার্ক মার্শম্যান", "জর্জ আব্রাহাম গ্রিয়ার্সন", "উইলিয়াম কেরি", "ডেভিড হেয়ার"], "ক", ""),
 (22, BN, MOD, "কোনটি ঈশ্বরচন্দ্র বিদ্যাসাগরের আত্মজীবনী?", ["স্মৃতি কথামালা", "আত্মচরিত", "আত্মকথা", "আমার কথা"], "খ", ""),
 (24, BN, MOD, "'তেল নুন লকড়ি' কার রচিত গ্রন্থ?", ["প্রবোধচন্দ্র সেন", "প্রমথনাথ বিশি", "প্রমথ চৌধুরী", "প্রদ্যুম্ন মিত্র"], "গ", ""),
 (25, BN, MOD, "বাংলা সাহিত্যে প্রথম সার্থক ট্রাজেডি নাটক কোনটি?", ["কৃষ্ণকুমারী", "শর্মিষ্ঠা", "সধবার একাদশী", "নীলদর্পণ"], "ক", ""),
 (26, BN, MOD, "'কপালকুণ্ডলা' কোন প্রকৃতির রচনা?", ["রোমান্সমূলক উপন্যাস", "বিয়োগান্তক নাটক", "ঐতিহাসিক উপন্যাস", "সামাজিক উপন্যাস"], "ক", ""),
]
Q += [
 (27, BN, RT, "কোনটি রবীন্দ্ররচনার অন্তর্গত নয়?", ["\"কালের যাত্রার ধ্বনি শুনিতে কি পাও?\"", "\"অগ্নিগ্রাসী বিশ্বত্রাসি জাগুক আবার আত্মদান।\"", "\"প্রাণের মানুষ আছে প্রাণে তাই হেরি তায় সকল খানে\"", "\"কি আঁচল বিছায়েছ বটের মূলে নদীর কূলে।\""], "খ", ""),
 (28, BN, M, "দ্রৌপদী কে?", ["রামায়ণে সীতার সহচরী", "মহাভারতে দুর্যোধনের স্ত্রী", "রামায়ণে লক্ষ্মণের প্রণয়প্রার্থী নারী", "মহাভারতে পাঁচ ভাইয়ের একক স্ত্রী"], "ঘ", ""),
 (29, BN, MOD, "'মিলির হাতে স্টেনগান'— গল্পটি কার লেখা?", ["আখতারুজ্জামান ইলিয়াস", "শহীদুল জহির", "শওকত ওসমান", "শওকত আলী"], "ক", "", "'দুধেভাতে উৎপাত' গল্পগ্রন্থ।"),
 (30, BN, MOD, "'অসমাপ্ত আত্মজীবনী' কার রচিত গ্রন্থ?", ["বঙ্গবন্ধু শেখ মুজিবুর রহমান", "শেখ হাসিনা", "মওলানা আবদুল হামিদ খান ভাসানী", "এ. কে. ফজলুল হক"], "ক", ""),
 (31, BN, "বাংলা সাহিত্য: লোকসাহিত্য", "\"প্রাণের বান্ধব রে বুড়ি হইলাম তোর কারণে।\"—গানটির গীতিকার কে?", ["শাহ আবদুল করিম", "রাধারমন", "শেখ ওয়াহিদ", "কুদ্দুস বয়াতি"], "গ", ""),
 (32, B, "সংস্কৃতি ও ঐতিহ্য", "'মাটির ময়না' চলচ্চিত্রের নির্মাতা কে?", ["আলমগীর কবির", "হুমায়ূন আহমেদ", "তারেক মাসুদ", "শেখ নিয়ামত আলী"], "গ", "", "মুক্তি ২০০২।"),
 (33, BN, MOD, "'হুলিয়া' কবিতা কার রচনা?", ["আবুল হাসান", "আবুল হোসেন", "মহাদেব সাহা", "নির্মলেন্দু গুণ"], "ঘ", "", "'প্রেমাংশুর রক্ত চাই'।"),
 (34, BN, MOD, "নিচের কোন সাহিত্যিক আততায়ীর হাতে ঢাকায় মৃত্যুবরণ করেন?", ["আবুল হাসান", "হুমায়ুন কবির", "সোমেন চন্দ", "কল্যাণ মিত্র"], "গ", "", "৮ মার্চ ১৯৪২।"),
 (35, BN, MOD, "নিম্নোক্ত কোন উপন্যাসে বাংলাদেশে মুক্তিযুদ্ধোত্তর সময়ের চিত্র অঙ্কিত হয়েছে?", ["দেবেশ রায়ের 'তিস্তাপাড়ের বৃত্তান্ত'", "সুনীল গঙ্গোপাধ্যায়ের 'পূর্ব-পশ্চিম'", "শীর্ষেন্দু মুখোপাধ্যায়ের 'যাও পাখি'", "অভিজিৎ সেনের 'রহুচণ্ডালের হাড়'"], "খ", ""),
 (36, E, "Vocabulary", "Cricket enjoys a huge— in Bangladesh.", ["follow on", "fall out", "follow", "following"], "ঘ", ""),
 (37, E, EL, "Who wrote the following lines : \"all at once I saw/a crowd, a host of golden daffodils\"?", ["Wordsworth", "Herrick", "Shelley", "Keats"], "ক", "", "'I Wandered Lonely As a Cloud'।"),
 (38, E, "Synonym", "What would be the right synonym for \"initiative\"?", ["apathy", "indolence", "enterprise", "activity"], "গ", ""),
 (39, E, "Verb", "Which of the following words can be used as a verb?", ["Mister", "Master", "Mistress", "Mastery"], "খ", ""),
 (40, E, EL, "Who among the following writers is not a Nobel Laureate?", ["T.S. Eliot", "Toni Morrison", "Grahame Greene", "William Faulkner"], "গ", ""),
 (41, E, "Voice Change", "The correct passive form of \"You must shut these doors\" is—", ["These must be shut doors", "Shut the doors you must", "Shut must be the doors", "These doors must be shut"], "ঘ", ""),
 (42, E, "Vocabulary", "The film was directed in the director's usual— style.", ["confusion", "idiosyncratic", "personifying", "purifying"], "খ", ""),
 (43, E, "Determiners & their usages with Nouns", "Which word is the determiner in the sentence \"Will it take much time?\"", ["will", "take", "much", "time"], "গ", ""),
 (44, E, EL, "The play Arms and the Man is by—", ["James Joyce", "Samuel Beckett", "Arthur Miller", "George Bernard Shaw"], "ঘ", ""),
 (45, E, "Adjective", "'He was a rather <u>disagreeable</u> man.' Here the underlined word is a/an—", ["Noun", "Adjective", "Adverb", "Preposition"], "খ", ""),
 (46, E, "Conditional Sentence", "This could have worked if I— been more far-sighted.", ["had", "have", "might", "would"], "ক", ""),
 (47, E, EL, "The 'climax' of a plot is what happens—", ["in the beginning", "at the end", "at the height", "in the confrontation"], "গ", ""),
 (48, E, "Vocabulary", "Choose the pair of words that expresses a relationship similar to that of \"Harm : Damage\"—", ["Sweet : Sour", "Injure : Incapacitate", "Stout : Weak", "Hook : Crook"], "খ", ""),
]
Q += [
 (49, E, EL, "Othello is a Shakespeare's play about—", ["A Jew", "A Roman", "A Turk", "A Moor"], "ঘ", ""),
 (50, E, "Vocabulary", "In the 18th Century the Mughal Empire begun to—", ["discriminate", "disintegrate", "differentiate", "dislocate"], "খ", ""),
 (51, E, "Vocabulary", "Being fat does not necessarily kill you, but it— the risk that you will suffer from nasty diseases.", ["increases", "emphasizes", "encourages", "involves"], "ঘ", ""),
 (52, E, EL, "The poem \"Isle of Innisfree\" is written by—", ["Dylan Thomas", "Ezra Pound", "W.H. Auden", "W.B. Yeats"], "ঘ", ""),
 (53, E, EL, "Riders to the Sea is—", ["an epic poem", "a novella", "a one-act play", "a theatrical adaptation of a poem"], "গ", "", "J.M. Synge।"),
 (54, E, "Vocabulary", "\"It is time to review the <u>protocol</u> on testing nuclear weapons\". Here the underlined word means—", ["Record of rules", "Summary of rules", "Procedures", "Problems"], "ক", ""),
 (55, E, "Determiners & their usages with Nouns", "— amazing song haunted me for a long time.", ["These", "Those", "Thus", "That"], "ঘ", ""),
 (56, E, "Vocabulary", "Let us beging by looking at the <u>minutes</u> of the meeting. Here the underlined word means—", ["time record", "time frame", "written record", "written analysis"], "গ", ""),
 (57, E, "Vocabulary", "The noise level in Dhaka city has increased <u>exponentially</u>. Here the underlined word means—", ["amazingly", "shockingly", "steadily", "rapidly"], "ঘ", ""),
 (58, E, EL, "Which of the following writers belong to the Elizabethan period?", ["Christopher Marlowe", "Alexander Pope", "John Dryden", "Samuel Beckett"], "ক", ""),
 (59, E, "Vocabulary", "Women are too often— by family commitments.", ["confused", "controlled", "contaminated", "constrained"], "ঘ", ""),
 (60, E, EL, "\"To be, or not be, that is the question\"— is a famous dialogue from—", ["Othello", "Romeo and Juliet", "Hamlet", "Macbeth"], "গ", ""),
 (61, E, EL, "Class relations and societal conflict is the key understanding of—", ["Feminism", "Formalism", "Structuralism", "Marxism"], "ঘ", ""),
 (62, E, "Vocabulary", "Societies living in the <u>periphery</u> are always ignored. Here the underlined word means—", ["offshore areas", "marginal areas", "remote places", "backward regions"], "খ", ""),
 (63, E, "Idioms & Phrases", "The idiom \"A stitch in time saves nine\"— refers the importance of—", ["saving lives", "timely action", "saving time", "time tailoring"], "খ", ""),
 (64, E, "Appropriate Prepositions", "Which is the correct sentence?", ["He insisted on seeing her", "He insisted for seeing her", "He insisted in seeing her", "He insisted to be seeing her"], "ক", ""),
 (65, E, "Foreign Phrases", "The phrase \"nouveau riche\" means—", ["Riche rich", "Well off", "New high class", "New rich"], "ঘ", ""),
 (66, E, "Antonym", "What would be the best antonym of \"hibernate\"?", ["dormancy", "liveliness", "sluggishness", "democracy"], "খ", ""),
 (67, E, "Noun", "I am in the process of collecting <u>material</u> for my story. The underlined word is a/an—", ["Verb", "Adjective", "Adverb", "Noun"], "ঘ", ""),
 (68, E, "Adjective", "Depression is often <u>hereditary</u>. The underlined word is a/an—", ["Adverb", "Adjective", "Noun", "Verb"], "খ", ""),
]
# RESUME: Q69 onward — next page to read: 113
