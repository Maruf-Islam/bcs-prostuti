"""৩০তম বিসিএস প্রিলিমিনারি (৩০.০৭.২০১০, সেট ১, সময় ১ ঘণ্টা, পূর্ণমান ১০০).
From 'Question Bank/40-10 BCS Question Bank -Porikha.com-.pdf' pp. 165– (Professor's Job Solution), answer key = margin box.
Rows: (no, subjectKey, topic, question, [ক,খ,গ,ঘ], answer, ref[, explanation])"""
EXAM, BCS = "৩০তম বিসিএস", 30
BOOK = "Professor's Job Solution"
SKIPPED, LOW = {}, {}
NONE = " কোনো অপশন সঠিক নয় — 'প্রশ্ন/অপশন সম্পাদনা' দিয়ে সঠিক উত্তর বসান।"
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
M, MOD, CH = "বাংলা সাহিত্য: মধ্যযুগ", "বাংলা সাহিত্য: আধুনিক যুগ", "বাংলা সাহিত্য: প্রাচীন যুগ (চর্যাপদ)"
RT, NZ, PP = "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর", "বাংলা সাহিত্য: কাজী নজরুল ইসলাম", "বাংলা সাহিত্য: সাময়িকপত্র"
EL = "English Literature"
LOW[19] = (BN, MOD, "'পাহাড়তলী' গ্রামে জন্মগ্রহণ করেন—", ["মুকুন্দরাম চক্রবর্তী", "সৈয়দ শামসুল হক", "শামসুর রাহমান", "সেলিম আলদীন"], "গ", "",
           "বইয়ের উত্তর 'Note': শামসুর রাহমানের পৈতৃক নিবাস নরসিংদীর রায়পুরার 'পাড়াতলী' গ্রামে (জন্ম পুরান ঢাকায়) — প্রশ্নে 'পাহাড়তলী' ছাপা। প্রচলিত উত্তর 'গ' বসানো হয়েছে; প্রশ্ন সংশোধন করুন।")
Q = [
 (1, BN, CH, "বাংলা ভাষার আদি নিদর্শন চর্যাপদ আবিষ্কৃত হয় কত সালে?", ["২০০৭", "১৯০৭", "১৯০৯", "১৯১৬"], "খ", ""),
 (2, BN, "বাংলা সাহিত্য: ছদ্মনাম ও উপাধি", "নিচের কোনটি শরৎচন্দ্র চট্টোপাধ্যায়ের ছদ্মনাম?", ["বীরবল", "ভিমরুল", "অনিলা দেবী", "যাযাবর"], "গ", ""),
 (3, BN, MOD, "'আধ্যাত্মিকা' উপন্যাসের লেখক কে?", ["প্যারীচাঁদ মিত্র", "বঙ্কিমচন্দ্র চট্টোপাধ্যায়", "দামোদর বন্দ্যোপাধ্যায়", "শরৎচন্দ্র চট্টোপাধ্যায়"], "ক", ""),
 (4, BN, "শব্দের অর্থ", "'অনীক' শব্দের অর্থ—", ["সূর্য", "সমুদ্র", "যুদ্ধক্ষেত্র", "সৈনিক"], "ঘ", ""),
 (5, BN, "সমাস", "জ্যোৎস্নারাত কোন্‌ সমাসের দৃষ্টান্ত?", ["মধ্যপদলোপী কর্মধারয়", "ষষ্ঠী তৎপুরুষ", "পঞ্চমী তৎপুরুষ", "উপমান কর্মধারয়"], "ক", "", "জ্যোৎস্না শোভিত রাত।"),
 (6, BN, "পারিভাষিক শব্দ", "Anatomy শব্দের অর্থ—", ["সাদৃশ্য", "স্নায়ুতন্ত্র", "শারীরবিদ্যা", "অঙ্গ-সঞ্চালন"], "গ", ""),
 (7, BN, CH, "কোন্‌ কবি নিজেকে বাঙালি বলে পরিচয় দিয়েছেন?", ["গোবিন্দ দাস", "কায়কোবাদ", "কাহ্ন পা", "ভুসুকু পা"], "ঘ", "", "'আজি ভুসুকু বঙ্গালী ভইলী'।"),
 (8, BN, "সমার্থক শব্দ", "'আফতাব' শব্দের সমার্থ কোন্‌টি?", ["অর্ণব", "রাতুল", "অর্ক", "জলধি"], "গ", ""),
 (9, BN, "সন্ধি", "বাগাড়ম্বর শব্দের সন্ধি-বিচ্ছেদ—", ["বাগ + অম্বর", "বাগ + আড়ম্বর", "বাক্‌ + অম্বর", "বাক্‌ + আড়ম্বর"], "ঘ", ""),
 (10, BN, MOD, "'সকালে উঠিয়া আমি মনে মনে বলি, সারাদিন আমি যেন ভাল হয়ে চলি'— এই চরণদ্বয়ের লেখক—", ["রবীন্দ্রনাথ ঠাকুর", "কুসুমকুমারী দাস", "মদনমোহন তর্কালঙ্কার", "কৃষ্ণচন্দ্র মজুমদার"], "গ", ""),
 (11, BN, "বাংলা সাহিত্য: লোকসাহিত্য", "'ঠাকুরমার ঝুলি' কী জাতীয় রচনার সংকলন?", ["রূপকথা", "ছোটগল্প", "গ্রাম্যগীতিকা", "রূপকথা-উপকথা"], "ক", "", "দক্ষিণারঞ্জন মিত্র মজুমদার (১৯০৭)।"),
 (12, BN, "ছন্দ", "বাংলা ভাষায় ছন্দ প্রধানত কত প্রকার?", ["২", "৪", "৩", "৫"], "গ", ""),
 (13, BN, MOD, "'কাঁঠালপাড়া'য় জন্মগ্রহণ করেন কোন্‌ লেখক?", ["শরৎচন্দ্র চট্টোপাধ্যায়", "প্রভাত মুখোপাধ্যায়", "কাজী ইমদাদুল হক", "বঙ্কিমচন্দ্র চট্টোপাধ্যায়"], "ঘ", ""),
 (14, BN, "বর্ণ ও ধ্বনি", "নিচের কোন্‌টি অঘোষ অল্পপ্রাণ ধ্বনি?", ["ভ", "ঠ", "ফ", "চ"], "ঘ", ""),
 (15, BN, "উপসর্গ", "'অপ' কী ধরনের উপসর্গ?", ["সংস্কৃত", "বাংলা", "বিদেশি", "মিশ্র"], "ক", ""),
 (16, BN, MOD, "নিচের কোন্‌টি মীর মশাররফ হোসেনের জন্ম-মৃত্যু সাল?", ["১৮৪৭-১৯১১", "১৮৫২-১৯১২", "১৮৫৭-১৯১১", "১৮৪৭-১৯১২"], "ক", ""),
 (17, BN, RT, "রবীন্দ্রনাথের 'সোনার তরী' কবিতা কোন্‌ ছন্দে রচিত?", ["স্বরবৃত্ত", "অক্ষরবৃত্ত", "মন্দাক্রান্তা", "মাত্রাবৃত্ত"], "ঘ", ""),
 (18, BN, "প্রত্যয়", "'সাহচর্য' শব্দের শুদ্ধ গঠন কোন্‌টি?", ["সহ + চর + র্য", "সহচর + ৎ ফলা", "সহচর + য", "কোনটিই নয়"], "গ", ""),
]
LOW[31] = (E, "Sentence Correction", "One of the four sentences given is grammatically wrong. That alternative is your answer :—", ["He has no desire for fame.", "I intend going to Rajshahi.", "He is too miserly to part with his money.", "He has invited me for dinnner."], "খ", "",
           "বইয়ের উত্তর 'Note': intend-এর পর infinitive (I intend to go) — তাই 'খ'। তবে 'invited me for dinner' (হবে to dinner, বানানও 'dinnner' ছাপা) নিয়েও প্রশ্ন আছে। যাচাই করুন।")
Q += [
 (20, BN, PP, "'পূর্বাশা' পত্রিকার সম্পাদক ছিলেন—", ["মুন্সী মেহেরুল্লা", "সঞ্জয় ভট্টাচার্য", "কামিনী রায়", "মোজাম্মেল হক"], "খ", ""),
 (21, E, "Synonym", "Choose the one that best expresses the meaning of the given word : IMPROVEMENT", ["Promotion", "Advancement", "Betterment", "Preference"], "গ", ""),
 (22, E, "Synonym", "Choose the one that best expresses the meaning of the given word : AMICABLE", ["Interesting", "Loving", "Affectionate", "Friendly"], "ঘ", ""),
 (23, E, "Antonym", "Choose the word opposite in meaning to the given word : LIABILITY", ["Treasure", "Debt", "Assets", "Property"], "গ", ""),
 (24, E, "Antonym", "Choose the word opposite in meaning to the given word : HATE", ["Admire", "Abhor", "Concern", "Loathe"], "ক", ""),
 (25, E, "Substitution", "Choose the one which can be substituted for the given words : A song embodying religious and sacred emotions —", ["Lyric", "Ode", "Hymn", "Ballad"], "গ", ""),
 (26, E, "Substitution", "Choose the one which can be substituted for the given words : Time after twilight and before night —", ["Evening", "Dawn", "Dusk", "Eclipse"], "গ", ""),
 (27, E, "Vocabulary", "Parliamentary democracy demands discipline and — to the rules.", ["adherence", "respectful", "knowledge", "awareness"], "ক", ""),
 (28, E, "Vocabulary", "Reason is the highest faculty — on human by their creator.", ["entrusted", "endowed", "bestowed", "conferred"], "গ", ""),
 (29, E, "Right Form of Verb", "Rishan walks as if he — lame.", ["is", "had been", "has", "were"], "ঘ", ""),
 (30, E, "Sentence Correction", "One of the four sentences given is grammatically wrong. That alternative is your answer :—", ["Neither you nor I am in a sound position.", "Laziness is detrimental for success.", "He begged the favour of my granting him leave.", "Your action is not in conformity with the law."], "খ", "", "বইয়ের নোট: detrimental to success।"),
 (32, E, "Idioms & Phrases", "To keep one's head —", ["to save oneself", "to be self respectful", "to keep calm", "None of these"], "গ", ""),
 (33, E, "Idioms & Phrases", "To put the cart before the horse —", ["to offer a person what he cannot eat", "to force a person to do something", "to raise obstacle", "to reverse the natural order of things"], "ঘ", ""),
 (34, E, "Idioms & Phrases", "To read between the lines —", ["to concentrate", "to suspect", "to read carefully", "to grasp the hidden meaning"], "ঘ", ""),
 (35, E, "Voice Change", "Select the one which best expresses the same sentence in Passive voice : I know him.", ["He is known by me.", "He was known to me.", "He has been known by me.", "He is known to me."], "ঘ", ""),
 (36, E, "Voice Change", "Select the one which best expresses the same sentence in Active voice : A lion may be helped even by a little mouse.", ["A little mouse may even help a lion.", "Even a little mouse may help a lion.", "A little mouse can even help a lion.", "Even a little mouse ought to help a lion."], "খ", ""),
 (37, E, "Correct Spelling", "Choose the correctly spelt word :—", ["Liesure", "Leisure", "Leasure", "Lesiure"], "খ", ""),
 (38, E, "Correct Spelling", "Choose the correctly spelt word :—", ["Superceed", "Superseed", "Supercede", "Supersede"], "ঘ", ""),
 (39, E, "Idioms & Phrases", "The horror movie scared them out of their—", ["wits", "seats", "lives", "funds"], "ক", ""),
 (40, E, "Substitution", "The people who carry a coffin at a funeral are called —", ["undertakers", "supporters", "pallbearers", "mourners"], "গ", ""),
 (41, B, "মধ্যযুগের বাংলা", "বখতিয়ার খিলজি বাংলা জয় করেন কোন্‌ সালে?", ["১২১২", "১২০০", "১২০৪", "১২১১"], "গ", ""),
 (42, B, "প্রাচীন জনপদ", "প্রাচীন চন্দ্রদ্বীপের বর্তমান নাম কি?", ["মালদ্বীপ", "সন্দ্বীপ", "হাতিয়া", "বরিশাল"], "ঘ", ""),
]
LOW[57] = (I, "আন্তর্জাতিক সংগঠন", "কবে রেডক্রস প্রতিষ্ঠিত হয়?", ["১৮৬৪ সালে", "১৮৬৮ সালে", "১৮৬৬ সালে", "১৮৬১ সালে"], "ক", "",
           "বইয়ের উত্তর 'Note': রেডক্রস প্রতিষ্ঠিত হয় ৯ ফেব্রুয়ারি ১৮৬৩ — অপশনে নেই।" + NONE)
Q += [
 (43, B, "জাতীয় দিবস ও প্রতীক", "গণপ্রজাতন্ত্রী বাংলাদেশের মনোগ্রামে কতটি তারকা চিহ্ন রয়েছে?", ["৪টি", "৫টি", "৬টি", "২টি"], "ক", ""),
 (44, B, "প্রতিষ্ঠান ও সংস্থা", "বাংলাদেশের নদী গবেষণা ইনস্টিটিউট কোথায়?", ["ফরিদপুর", "চাঁদপুর", "চট্টগ্রাম", "নারায়ণগঞ্জ"], "ক", ""),
 (45, B, "পর্যটন", "সাগরকন্যা কোন্‌ এলাকার ভৌগোলিক নাম?", ["টেকনাফ", "কক্সবাজার", "পটুয়াখালী", "খুলনা"], "গ", "", "কুয়াকাটা (পটুয়াখালী)।"),
 (46, B, "বিচার বিভাগ", "বাংলাদেশের নির্বাহী বিভাগ থেকে বিচার বিভাগ কবে পৃথক করা হয়?", ["৩১-১০-০৭", "১-১১-০৭", "৩-১১-০৭", "১-১০-০৭"], "খ", ""),
 (47, B, "পাকিস্তান আমল ও স্বাধিকার আন্দোলন", "৬-দফা দাবি কোথায় উত্থাপিত হয়?", ["ঢাকা", "লাহোর", "দিল্লি", "চট্টগ্রাম"], "খ", ""),
 (48, B, "শিল্প ও বাণিজ্য", "দেশের প্রথম ঔষধ পার্ক কোথায় স্থাপিত হচ্ছে?", ["গজারিয়া", "গাজীপুর", "সাভার", "ভালুকা"], "ক", ""),
 (49, B, "খেলাধুলা", "ক্রিকেটে বাংলাদেশ কোন্‌ সালে টেস্ট মর্যাদা পায়?", ["১৯৯৮", "১৯৯৯", "২০০০", "২০০১"], "গ", ""),
 (50, B, "জাতীয় দিবস ও প্রতীক", "বাংলাদেশের জাতীয় ফল কোনটি?", ["আম", "কাঁঠাল", "কলা", "পেঁপে"], "খ", ""),
 (51, I, "আন্তর্জাতিক সংগঠন", "ষোড়শ সার্ক সম্মেলন কোথায় অনুষ্ঠিত হয়?", ["ঢাকা", "কাঠমাণ্ডু", "থিম্পু", "মালে"], "গ", ""),
 (52, I, "আন্তর্জাতিক অর্থনৈতিক প্রতিষ্ঠান", "বিশ্বের সবচেয়ে বড় অর্থনৈতিক জোট কোনটি?", ["EU", "WTO", "NATO", "FIFA"], "খ", ""),
 (53, S, "বিজ্ঞানী ও আবিষ্কার", "আলফ্রেড নোবেল কি আবিষ্কার করেন?", ["ডিনামাইট", "বিদ্যুৎ", "পোলিও টিকা", "কয়লা"], "ক", ""),
 (54, I, "আন্তর্জাতিক সংগঠন", "নিম্নের কোন্‌ দেশটি G-8 এর সদস্য নয়?", ["জাপান", "যুক্তরাজ্য", "ফ্রান্স", "সুইডেন"], "ঘ", ""),
 (55, I, "দেশ পরিচিতি", "হাজার হ্রদের দেশ কোন্‌টি?", ["নরওয়ে", "ফিনল্যান্ড", "ইন্দোনেশিয়া", "জাপান"], "খ", ""),
 (56, I, "দেশ পরিচিতি", "কোথায় সেনাবাহিনী নেই?", ["সুদান", "সাইপ্রাস", "মালদ্বীপ", "ভুটান"], "গ", "", "মালদ্বীপের কোনো স্থলবাহিনী নেই (বইয়ের তথ্য)।"),
 (58, I, "আন্তর্জাতিক দিবস", "বিশ্ব মানবাধিকার দিবস কবে পালিত হয়?", ["২৬ জুন", "১ আগস্ট", "১ মে", "১০ ডিসেম্বর"], "ঘ", ""),
 (59, I, "খেলাধুলা", "FIFA প্রতিষ্ঠিত হয় কবে?", ["১৯০৪", "১৯২৪", "১৯১৪", "১৯০৫"], "ক", ""),
 (60, I, "দেশ পরিচিতি", "কিরগিজস্তানের রাজধানী কোথায়?", ["বিশকেক", "আলমাআতা", "আশখাবাদ", "উলানবাটো"], "ক", ""),
 (61, S, "রসায়ন", "রাসায়নিক অগ্নিনির্বাপক কাজ করে অগ্নিতে—", ["হাইড্রোজেন সরবরাহ করে", "নাইট্রোজেন সরবরাহ করে", "অক্সিজেন সরবরাহ করে", "অক্সিজেন সরবরাহে প্রতিবন্ধকতা সৃষ্টি করে"], "ঘ", ""),
 (62, G, "দুর্যোগ ব্যবস্থাপনা", "গ্রিন হাউজ ইফেক্টের পরিণতিতে বাংলাদেশের সবচেয়ে গুরুতর ক্ষতি কী হবে?", ["বৃষ্টিপাত কমে যাবে", "নিম্নভূমি নিমজ্জিত হবে", "উত্তাপ অনেক বেড়ে যাবে", "সাইক্লোনের প্রবণতা বাড়বে"], "খ", ""),
 (63, S, "রসায়ন", "সংকর ধাতু পিতলের উপাদান—", ["তামা ও টিন", "তামা ও দস্তা", "তামা ও নিকেল", "তামা ও সিসা"], "খ", ""),
 (64, S, "পদার্থবিজ্ঞান", "বৈদ্যুতিক পাখা ধীরে ধীরে ঘুরলে বিদ্যুত খরচ—", ["কম হয়", "খুব কম হয়", "একই হয়", "বেশি হয়"], "গ", "", "বইয়ের ব্যাখ্যা অনুযায়ী (পুরনো রেগুলেটর)।"),
]
# RESUME: Q65 onward — next page to read: 171
