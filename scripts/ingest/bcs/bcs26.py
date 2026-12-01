"""২৬তম বিসিএস প্রিলিমিনারি (৩১.১২.২০০৪, সেট ১, কোড: রজনীগন্ধা, সময় ২ ঘণ্টা, পূর্ণমান ২০০).
From 'Question Bank/40-10 BCS Question Bank -Porikha.com-.pdf' pp. 209– (Professor's Job Solution), answer key = margin box.
Rows: (no, subjectKey, topic, question, [ক,খ,গ,ঘ], answer, ref[, explanation])"""
EXAM, BCS = "২৬তম বিসিএস", 26
BOOK = "Professor's Job Solution"
SKIPPED, LOW = {}, {}
NONE = " কোনো অপশন সঠিক নয় — 'প্রশ্ন/অপশন সম্পাদনা' দিয়ে সঠিক উত্তর বসান।"
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
M, MOD, CH = "বাংলা সাহিত্য: মধ্যযুগ", "বাংলা সাহিত্য: আধুনিক যুগ", "বাংলা সাহিত্য: প্রাচীন যুগ (চর্যাপদ)"
RT, NZ, PP = "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর", "বাংলা সাহিত্য: কাজী নজরুল ইসলাম", "বাংলা সাহিত্য: সাময়িকপত্র"
EL = "English Literature"
LOW[9] = (BN, "ধাতু", "'যা কিছু হারায় গিন্নী বলেন, কেষ্টা বেটাই চোর' — এখানে 'হারায়' কোন ধাতু?", ["প্রযোজ্য ধাতু", "ভাববাচ্যের ধাতু", "সংযোগমূলক ধাতু", "নাম ধাতু"], "ক", "",
          "বইয়ের উত্তর-কী ফাঁকা; ব্যাখ্যায় বলা 'সঠিক হবে প্রযোজক ধাতু' — অপশন ক-তে 'প্রযোজ্য' ছাপা। অপশন সংশোধন করুন।")
Q = [
 (1, BN, "পারিভাষিক শব্দ", "Ballad কি?", ["লোকগীতি", "লোকগাথা", "গীতিকা", "গাথা"], "গ", ""),
 (2, BN, M, "'শাহনামা' মৌলিক গ্রন্থটি কার?", ["মালিক জয়সী", "ফেরদৌসী", "সৈয়দ হামজা", "কাজী দৌলত উজির বাহরাম খাঁ"], "খ", ""),
 (3, BN, MOD, "ড. মুহম্মদ শহীদুল্লাহর বাংলা সাহিত্যের ইতিহাস গ্রন্থের নাম—", ["বঙ্গভাষা ও সাহিত্য", "বাংলা সাহিত্যের কথা", "বাঙ্গালা সাহিত্যের ইতিহাস", "বাংলা সাহিত্যের ইতিবৃত্ত"], "খ", ""),
 (4, BN, "শব্দের উৎস", "'চৌ-হদ্দি' শব্দটি কোন কোন ভাষার শব্দ মিলে হয়েছে?", ["বাংলা + ফারসি", "সংস্কৃত + ফারসি", "ফারসি + আরবি", "সংস্কৃত + আরবি"], "গ", ""),
 (5, BN, M, "'রূপ লাগি আঁখি ঝুরে গুণে মন ভোর' কার রচনা?", ["চণ্ডিদাস", "জ্ঞানদাস", "বিদ্যাপতি", "লোচনদাস"], "খ", ""),
 (6, BN, MOD, "'সাজাহান' নাটকের প্রথম রচয়িতা কে?", ["ক্ষীরোদপ্রসাদ বিদ্যাবিনোদ", "তুলসী লাহিড়ি", "দ্বিজেন্দ্রলাল রায়", "বলাইচাঁদ মুখোপাধ্যায়"], "গ", ""),
 (7, BN, MOD, "'নেমেসিস' নাটকে নূরুল মোমেন কোন বিষয়কে তুলে ধরেছেন?", ["দ্বিতীয় বিশ্বযুদ্ধ", "উনপঞ্চাশের মন্বন্তর", "বায়ান্নর ভাষা আন্দোলন", "একাত্তরের মুক্তিযুদ্ধ"], "খ", ""),
 (8, BN, M, "ভারতচন্দ্র রায়গুণাকর কোন রাজসভার কবি?", ["আরাকান রাজসভা", "কৃষ্ণনগর রাজসভা", "রাজা গণেশের রাজসভা", "লক্ষ্মণ সেনের রাজসভা"], "খ", ""),
 (10, BN, "বাংলা সাহিত্য: লোকসাহিত্য", "'মহুয়া' পালাটির রচয়িতা—", ["দ্বিজ কানাই", "মনসুর বয়াতী", "নয়নচাঁদ ঘোষ", "দ্বিজ ঈশান"], "ক", ""),
 (11, BN, MOD, "ফোর্ট উইলিয়াম কলেজে বাংলা বিভাগ খোলা হয়—", ["১৮০০ সালে", "১৮০১ সালে", "১৮০২ সালে", "১৮০৪ সালে"], "খ", ""),
 (12, BN, MOD, "কে সর্বপ্রথম বাংলা টাইপ সহযোগে বাংলা ব্যাকরণ মুদ্রণ করেন?", ["স্যার উইলিয়াম জোনস্‌", "স্যার উইলিয়াম ক্যারী", "রাজীব লোচন মুখোপাধ্যায়", "ব্রাসি হ্যালহেড"], "ঘ", "", "'A Grammar of the Bengal Language' (১৭৭৮)।"),
 (13, BN, PP, "'তত্ত্ববোধিনী' পত্রিকার সম্পাদক ছিলেন—", ["ঈশ্বরচন্দ্র গুপ্ত", "অক্ষয়কুমার দত্ত", "প্যারিচাঁদ মিত্র", "বঙ্কিমচন্দ্র চট্টোপাধ্যায়"], "খ", ""),
 (14, BN, MOD, "কোনটি দীনবন্ধু মিত্রের রচনা?", ["কমলে কামিনী", "চক্ষুদান", "বিধবা বিবাহ", "ভদ্রার্জুন"], "ক", ""),
 (15, BN, MOD, "কোন গ্রন্থটি মহাকাব্য?", ["অবকাশ রঞ্জিনী", "বৃত্রসংহার", "বিরহ বিলাপ", "বীরাঙ্গনা কাব্য"], "খ", ""),
 (16, BN, MOD, "'বত্রিশ সিংহাসন' কার রচনা?", ["মৃত্যুঞ্জয় বিদ্যালঙ্কার", "রামরাম বসু", "বিদ্যাসাগর", "রাজীব লোচন মুখোপাধ্যায়"], "ক", ""),
 (17, BN, MOD, "'ঠকচাচা' চরিত্রটি কোন উপন্যাসে?", ["হুতোম প্যাঁচার নক্সা", "আলালের ঘরের দুলাল", "সধবার একাদশী", "বুড়ো শালিকের ঘাড়ে রোঁ"], "খ", ""),
 (18, BN, MOD, "'উদাসীন পথিকের মনের কথা' কোন জাতীয় রচনা?", ["নাটক", "কাব্য", "আত্মজৈবনিক উপন্যাস", "গীতি কবিতার সংকলন"], "গ", ""),
]
LOW[23] = (BN, NZ, "'দারিদ্র্য' কবিতাটি নজরুল ইসলামের কোন কাব্যের অন্তর্ভুক্ত?", ["সাম্যবাদী", "বিষের বাঁশী", "সিন্ধু হিন্দোল", "নতুন চাঁদ"], "গ", "",
           "বইয়ের উত্তর-কী 'ক' (সাম্যবাদী), কিন্তু বইয়ের ব্যাখ্যাতেই 'সিন্ধু-হিন্দোল' (১৯২৭) — সুপরিচিত তথ্য অনুযায়ী 'গ' বসানো হয়েছে। যাচাই করুন।")
Q += [
 (19, BN, MOD, "'তাজকেরাতুল আওলিয়া' অবলম্বনে 'তাপসমালা' কে রচনা করেন?", ["মুন্সী আব্দুল লতিফ", "কাজী আকরাম হোসেন", "গিরিশচন্দ্র সেন", "শেখ আব্দুল জব্বার"], "গ", ""),
 (20, BN, MOD, "কোন নাটকটি সেলিম আল দীনের?", ["মুনতাসীর ফ্যান্টাসী", "পায়ের আওয়াজ পাওয়া যায়", "কবর", "বহুব্রীহি"], "ক", ""),
 (21, BN, MOD, "আন্তর্জাতিক মাতৃভাষা দিবস কোন সালে স্বীকৃত হয়?", ["১৯৯৮", "১৯৯৯", "২০০০", "২০০১"], "খ", ""),
 (22, BN, MOD, "বাংলা একাডেমি কোন সালে প্রতিষ্ঠিত হয়?", ["১৯৫৪ সালে", "১৯৫৫ সালে", "১৯৫৬ সালে", "১৯৫৭ সালে"], "খ", ""),
 (24, BN, "শব্দের উৎস", "কোন শব্দটি ফারসি?", ["মুসাফির", "তকদির", "পেরেশান", "মজলুম"], "গ", ""),
 (25, BN, "উপসর্গ", "উপসর্গ কোনটি?", ["অতি", "থেকে", "চেয়ে", "দ্বারা"], "ক", ""),
 (26, BN, "শব্দের উৎস", "দাপ্তরিক কোন শব্দটি ইংরেজি ভাষা থেকে আগত?", ["আইন", "দাখিল", "এজেন্ট", "মুচলেকা"], "গ", ""),
 (27, BN, MOD, "'নেমেসিস' কোন জাতীয় রচনা?", ["কাব্য", "নাটক", "উপন্যাস", "গীতি কবিতা"], "খ", ""),
 (28, BN, RT, "'তোমার সৃষ্টির পথ রেখেছ আকীর্ণ করি'— রবীন্দ্রনাথের কোন কাব্যের কবিতা?", ["পূরবী", "শেষলেখা", "আকাশ প্রদীপ", "সেঁজুতি"], "খ", ""),
 (29, BN, MOD, "'জয়গুন' কোন উপন্যাসের চরিত্র?", ["জননী", "সূর্য-দীঘল বাড়ী", "সারেং বৌ", "হাজার বছর ধরে"], "খ", ""),
 (30, BN, "সমাস", "'নবান্ন' শব্দটি কোন প্রক্রিয়ায় গঠিত?", ["সমাস", "সন্ধি", "প্রত্যয়", "উপসর্গ"], "ক", ""),
 (31, BN, "শব্দের অর্থ", "কোনটির অর্থ পক্ক অর্থে প্রকাশ পায়?", ["পাকা বাড়ি", "পাকা রং", "পাকা কাজ", "পাকা আম"], "ঘ", ""),
 (32, BN, MOD, "'পাখি সব করে রব রাতি পোহাইল'— পঙ্‌ক্তির রচয়িতা কে?", ["মদনমোহন তর্কালংকার", "রামনারায়ণ তর্করত্ন", "বিহারীলাল চক্রবর্তী", "কৃষ্ণচন্দ্র মজুমদার"], "ক", ""),
 (33, BN, "বাংলা সাহিত্য: ছদ্মনাম ও উপাধি", "'বনফুল' কার ছদ্মনাম?", ["প্রমথ চৌধুরী", "বলাইচাঁদ মুখোপাধ্যায়", "যতীন্দ্রমোহন বাগচী", "মোহিতলাল মজুমদার"], "খ", ""),
 (34, BN, NZ, "কাজী নজরুল ইসলামের উপন্যাস কোনটি?", ["মৃত্যুক্ষুধা", "আলেয়া", "ঝিলিমিলি", "মধুমালা"], "ক", ""),
 (35, BN, "বাক্য", "'যে-ই তার দর্শন পেলাম, সে-ই আমরা প্রস্থান করলাম।' — এটি কোন জাতীয় বাক্য?", ["সরল বাক্য", "যৌগিক বাক্য", "মৌলিক বাক্য", "মিশ্র বাক্য"], "ঘ", ""),
 (36, BN, "সমাস", "'লাঠালাঠি' — এটি কোন সমাস?", ["প্রাদি সমাস", "ব্যতিহার বহুব্রীহি সমাস", "তৎপুরুষ সমাস", "কর্মধারয় সমাস"], "খ", ""),
 (37, BN, RT, "'ভানুসিংহ ঠাকুরের পদাবলী'— এর রচয়িতা কে?", ["ভানু বন্দ্যোপাধ্যায়", "চণ্ডীদাস", "রবীন্দ্রনাথ ঠাকুর", "ভারতচন্দ্র চট্টোপাধ্যায়"], "গ", ""),
 (38, BN, "উপসর্গ", "প্র, পরা, অপ—", ["বাংলা উপসর্গ", "সংস্কৃত উপসর্গ", "বিদেশী উপসর্গ", "উপসর্গ স্থানীয় অব্যয়"], "খ", ""),
]
Q += [
 (39, BN, "বচন", "টা, টি, খানা ইত্যাদি—", ["পদাশ্রিত নির্দেশক", "প্রকৃতি", "বিভক্তি", "উপসর্গ"], "ক", ""),
 (40, BN, NZ, "কাজী নজরুল ইসলাম কোন কবিতা রচনার জন্য কারাবরণ করেন?", ["বিদ্রোহী", "প্রলয়োল্লাস", "আনন্দময়ীর আগমনে", "নারী"], "গ", ""),
 (41, E, "Subject-Verb Agreement", "Choose the correct sentence.", ["Everybody have gone there.", "Everybody are gone there.", "Everybody has gone there.", "Everybody has went there."], "গ", ""),
 (42, E, "Appropriate Prepositions", "Choose the correct sentence.", ["The train is running in time.", "The train is running on time.", "The train is running with time.", "The train is running to time."], "খ", ""),
 (43, E, "Appropriate Prepositions", "Choose the correct preposition. My brother has no interest — music.", ["for", "in", "with", "at"], "খ", ""),
 (44, E, "Right Form of Verb", "Fill in the blank with right option. I am looking forward — you.", ["to seeing", "seeing", "to see", "to have seen"], "ক", ""),
 (45, E, "Voice Change", "Choose the correct form (passive) of— 'Who will do the work?'", ["Who will be done the work?", "Who will done the work?", "By whom will the work be done?", "Whom will the work be done?"], "গ", ""),
 (46, E, "Tense", "Choose the correct sentence.", ["I have looked for a good doctor before I met you.", "I had looked for a good doctor before I met you.", "I looked for a good doctor before I had met you.", "I am looking for a good doctor before meeting you."], "খ", ""),
 (47, E, "Appropriate Prepositions", "Fill in the blank with correct preposition. He is devoid — commonsense.", ["of", "from", "introduction", "at"], "ক", "", "অপশন গ বইয়ে 'introduction' ছাপা।"),
 (48, E, "Conjunctions", "Select the right word. He ran fast lest he — miss the train.", ["can", "should", "could", "has"], "খ", ""),
 (49, E, "Subject-Verb Agreement", "The Arabian Nights — still a great favourite.", ["has", "are", "is", "were"], "গ", ""),
 (50, E, "Group Verbs", "Choose the correct preposition. The police is looking — the case.", ["after", "on", "up", "into"], "ঘ", ""),
 (51, E, "Correct Spelling", "Choose the correct spelling.", ["ascertain", "assertain", "asertain", "asartain"], "ক", ""),
 (52, E, "Sentence Correction", "Select the correct sentence.", ["The man was tall who stole my bag.", "The man stole my bag who was tall.", "The man who stole my bag was tall.", "The man was tall who is stealing tall my bag."], "গ", ""),
 (53, E, "Tense", "Complete the sentence with the correct verb from : 'Neela — her hand when she was cooking dinner.", ["is burning", "burnt", "will burn", "was burning"], "খ", ""),
 (54, E, "Group Verbs", "Choose the correct preposition. The tree has been blown— by the storm.", ["away", "up", "off", "out"], "ক", ""),
 (55, E, "Voice Change", "Identify the correct passive form of 'He is going to open a shop.'", ["He is being gone to open a shop", "A shop is being gone opened by him", "A shop will be opened by him", "A shop is going to be opened by him"], "ঘ", ""),
 (56, E, "Synonym", "Identify the correct synonym for the word 'Magnanimous.'", ["generous", "unkind", "revengeful", "friendly"], "ক", ""),
]
Q += [
 (57, E, "Group Verbs", "Fill in the blank with the correct phrase : — your shoes before entering the mosque.", ["put out", "put off", "put away", "put on"], "খ", ""),
 (58, E, "Conditional Sentence", "Fill in the blank with the correct phrase : He — arrested if he had tried to leave the country.", ["would", "could be", "would have been", "must be"], "গ", ""),
 (59, E, "Vocabulary", "Choose the right word to fill the blank : Two of the children have to sleep in one bed, but the other three have — ones.", ["different", "separate", "complete", "lonely"], "খ", ""),
 (60, E, "Vocabulary", "Choose the right word to fill the blank : The Democratic party's candidate —defeat in the small hours of the morning.", ["consented", "agreed", "accepted", "granted"], "গ", ""),
 (61, E, "Vocabulary", "The proper function of the press is surely to ... the man in the street with facts.", ["equip", "deliver", "proffer", "provide"], "ঘ", ""),
 (62, E, "Adverb", "Choose the right word to fill the blank : Since his retirement, Mr. Chowdhury, who was a teacher, — has written four novels.", ["usually", "presently", "already", "formerly"], "ঘ", ""),
 (63, E, "Appropriate Prepositions", "Choose the right word to fill the blank : I should appreciate it if you could complete this work — Thursday.", ["till", "untill", "upto", "by"], "ঘ", ""),
 (64, E, "Vocabulary", "Choose the right word to fill the blank : It will be your task to make sure the — of traffic is maintained without interruption.", ["circulation", "flow", "current", "procession"], "খ", ""),
 (65, E, "Vocabulary", "'Paediatric' relates to the treatment of :", ["Adults", "Children", "Women", "Old people"], "খ", ""),
 (66, E, "Vocabulary", "The word 'ecological' is related to —:", ["Demography", "Pollution", "Atmosphere", "Environment"], "ঘ", ""),
 (67, E, "Correct Spelling", "The correct spelling is —:", ["Humorious", "Humorous", "Humourius", "Humurious"], "খ", ""),
 (68, E, "Vocabulary", "A 'pilgrim' is a person who undertakes a journey to a—", ["Mosque", "A new country", "Holy place", "Bazar"], "গ", ""),
 (69, E, "Substitution", "A person who writes about his own life writes —", ["A biography", "A diary", "A chronicle", "An autobiography"], "ঘ", ""),
 (70, E, "Idioms & Phrases", "What is the meaning of 'White Elephant'?", ["An elephant of white colour", "A hoarder", "A black marketer", "A very costly or troublesome possession"], "ঘ", ""),
 (71, E, "Vocabulary", "If we want concrete proof, we are looking for—.", ["Building material", "Something to cover a path", "Clear evidence", "A cement Mixer"], "গ", ""),
 (72, E, "Group Verbs", "The lights have been blown — by the strong wind.", ["Out", "Away", "Up", "Off"], "ক", ""),
 (73, E, "Tense", "As the sun—, I decided to go out.", ["Has shone", "Shine", "Shines", "Was shining"], "ঘ", ""),
 (74, E, "Idioms & Phrases", "Maiden speech means —.", ["Late speech", "Early speech", "Final speech", "First speech"], "ঘ", ""),
 (75, E, "Idioms & Phrases", "'Out and out' means—.", ["Not at all", "Brave", "Thoroughly", "Whole heatedly"], "গ", ""),
]
# RESUME: Q76 onward — next page to read: 216 (right col bottom) / 217
