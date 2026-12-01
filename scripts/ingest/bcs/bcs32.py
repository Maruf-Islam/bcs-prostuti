"""৩২তম বিসিএস (বিশেষ: মুক্তিযোদ্ধা, মহিলা, উপজাতি) কারিগরি ও পেশাগত প্রিলিমিনারি (০৩.০৩.২০১২, সেট ১, কোড: চামেলী, সময় ১ ঘণ্টা, পূর্ণমান ১০০).
All 100 questions are general-subject (no professional part) → all included.
From 'Question Bank/40-10 BCS Question Bank -Porikha.com-.pdf' pp. 146– (Professor's Job Solution), answer key = margin box.
Rows: (no, subjectKey, topic, question, [ক,খ,গ,ঘ], answer, ref[, explanation])"""
EXAM, BCS = "৩২তম বিসিএস (বিশেষ)", 32
BOOK = "Professor's Job Solution"
SKIPPED, LOW = {}, {}
NONE = " কোনো অপশন সঠিক নয় — 'প্রশ্ন/অপশন সম্পাদনা' দিয়ে সঠিক উত্তর বসান।"
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
M, MOD, CH = "বাংলা সাহিত্য: মধ্যযুগ", "বাংলা সাহিত্য: আধুনিক যুগ", "বাংলা সাহিত্য: প্রাচীন যুগ (চর্যাপদ)"
RT, NZ, PP = "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর", "বাংলা সাহিত্য: কাজী নজরুল ইসলাম", "বাংলা সাহিত্য: সাময়িকপত্র"
EL = "English Literature"
Q = [
 (1, BN, "সমার্থক শব্দ", "'বৃক্ষ' শব্দের সমার্থক শব্দ কোনটি?", ["কলাপী", "নীরধি", "বিটপী", "অবনি"], "গ", ""),
 (2, BN, "পারিভাষিক শব্দ", "'Subconscious' শব্দটির বাংলা পারিভাষিক শব্দ হলো—", ["অর্ধচেতন", "অবচেতন", "চেতনাহীন", "চেতনাপ্রবাহ"], "খ", ""),
 (3, BN, "শব্দের উৎস", "কোনটি ইংরেজি শব্দ?", ["ম্যাজেন্টা", "পিস্তল", "আলমারি", "কমা"], "ঘ", "", "ম্যাজেন্টা ইতালীয়, পিস্তল ও আলমারি পর্তুগিজ।"),
 (4, BN, "বাংলা সাহিত্য: অন্ধকার যুগ", "'শূন্যপুরাণ' রচনা করেছেন—", ["রামাই পণ্ডিত", "শ্রীকর নন্দী", "বিজয় গুপ্ত", "লোচন দাস"], "ক", ""),
 (5, BN, "উপসর্গ", "কোন শব্দ গঠনে বাংলা উপসর্গ ব্যবহৃত হয়েছে?", ["পরাকাষ্ঠা", "অভিব্যক্তি", "পরিশ্রান্ত", "অনাবৃষ্টি"], "ঘ", "", "বাংলা উপসর্গ 'অনা'।"),
 (6, BN, MOD, "'পালামৌ' ভ্রমণকাহিনীটি কার রচনা?", ["শরৎচন্দ্র চট্টোপাধ্যায়", "সুনীল গঙ্গোপাধ্যায়", "সঞ্জীবচন্দ্র চট্টোপাধ্যায়", "তারাশঙ্কর বন্দ্যোপাধ্যায়"], "গ", ""),
 (7, BN, "সমাস", "'আলোছায়া' পদটি কোন সমাসের অন্তর্গত?", ["দ্বন্দ্ব সমাস", "অব্যয়ীভাব সমাস", "তৎপুরুষ সমাস", "কর্মধারয় সমাস"], "ক", ""),
 (8, BN, "শব্দের প্রকারভেদ", "কোনটি সাধিত শব্দ নয়?", ["পানসা", "ফুলেল", "গোলাপ", "হাতল"], "গ", ""),
 (9, BN, MOD, "'দিবারাত্রির কাব্য' কার লেখা উপন্যাস?", ["তারাশঙ্কর বন্দ্যোপাধ্যায়", "শ্রীকুমার বন্দ্যোপাধ্যায়", "ঈশানচন্দ্র বন্দ্যোপাধ্যায়", "মানিক বন্দ্যোপাধ্যায়"], "ঘ", ""),
 (10, BN, NZ, "কাজী নজরুল ইসলাম রচিত গল্প কোনটি?", ["পদ্মরাগ", "পদ্মগোখরা", "পদ্মাপুরাণ", "পদ্মাবতী"], "খ", ""),
]
Q += [
 (11, BN, MOD, "'আনোয়ারা' গ্রন্থটি কার রচনা?", ["কাজী এমদাদুল হক", "মীর মশাররফ হোসেন", "মোহাম্মদ নজিবর রহমান", "ইসমাইল হোসেন সিরাজী"], "গ", "", "১৯১৪।"),
 (12, BN, "বাংলা সাহিত্য: ছদ্মনাম ও উপাধি", "'বীরবল' ছদ্মনামে কে লিখতেন?", ["রবীন্দ্রনাথ ঠাকুর", "মুনীর চৌধুরী", "সমরেশ বসু", "প্রমথ চৌধুরী"], "ঘ", ""),
 (13, BN, "বানান শুদ্ধি", "কোনটি শুদ্ধ বানান?", ["আকাংখা", "আকাঙ্ক্ষা", "আকাঙ্খা", "আকাংক্ষা"], "খ", ""),
 (14, BN, "সমার্থক শব্দ", "কোনটি 'বাতাস' শব্দের সমার্থক নয়?", ["পাবক", "মারুত", "পবন", "অনিল"], "ক", "", "পাবক = অগ্নি।"),
 (15, BN, "বর্ণ ও ধ্বনি", "ভাষার ক্ষুদ্রতম একক কোনটি?", ["বর্ণ", "শব্দ", "অক্ষর", "ধ্বনি"], "ঘ", ""),
 (16, BN, "বাক্য", "'মা ছিল না বলে কেউ তার চুল বেঁধে দেয়নি।' এটি একটি—", ["জটিল বাক্য", "যৌগিক বাক্য", "সরল বাক্য", "মিশ্র বাক্য"], "গ", ""),
 (17, BN, "বাগধারা", "'গাছপাথর' বাগধারাটির অর্থ—", ["ভূমিকা করা", "হিসাব-নিকাশ", "অসম্ভব বস্তু", "বাড়াবাড়ি করা"], "খ", ""),
 (18, BN, MOD, "'তুমি অধম, তাই বলিয়া আমি উত্তম হইব না কেন?' এই প্রবাদটির রচয়িতা কে?", ["মীর মশাররফ হোসেন", "রোকেয়া সাখাওয়াত হোসেন", "বঙ্কিমচন্দ্র চট্টোপাধ্যায়", "রবীন্দ্রনাথ ঠাকুর"], "গ", "", "'কপালকুণ্ডলা'।"),
 (19, BN, MOD, "ভাষা আন্দোলন বিষয়ক উপন্যাস কোনটি?", ["আরেক ফাল্গুন", "জীবন ঘষে আগুন", "নন্দিত নরকে", "পিঙ্গল আকাশ"], "ক", "", "জহির রায়হান (১৯৬৯)।"),
 (20, BN, MOD, "মুক্তিযুদ্ধনির্ভর রচনা কোনটি?", ["এইসব দিন রাত্রি", "নূরলদীনের সারা জীবন", "একাত্তরের দিনগুলি", "সৎ মানুষের খোঁজে"], "গ", "", "জাহানারা ইমাম।"),
 (21, E, "Synonym", "Choose the correct synonym for — 'Extempore'", ["Planned", "Improvise", "Impromtu", "Immediate"], "গ", ""),
 (22, E, "Synonym", "Choose the correct synonym for — 'Menacing'.", ["Encouraging", "Alarming", "Promising", "Auspicious"], "খ", ""),
 (23, E, "Antonym", "Choose the correct antonym for — 'Oblige'.", ["Bind", "Require", "Bother", "Censure"], "গ", ""),
 (24, E, "Antonym", "Choose the correct antonym for — 'Cynical'.", ["Pessimistic", "Gullible", "Equivocal", "Liberal"], "খ", ""),
 (25, E, "Degree", "Select the alternative which best expresses the meaning of the given sentence : \"We were no more surprised than Rahman.\"", ["We were less surprised than Rahman.", "We were all surprised.", "Rahman was less surprised than us.", "We were as surprised as Rahman."], "ঘ", ""),
 (26, E, "Sentence Correction", "Select the alternative which best expresses the meaning of the given sentence : \"Not once has our neighbour invited us into his house.\"", ["Our neighbour has invited us into his house not once but many times.", "Our neighbour has never invited us into his house.", "Occasionally our neighbour has invited us into his house.", "Our neighbour has not always invited us into his house."], "খ", ""),
 (27, E, "Verb", "Choose a suitable word/phrase to fill in the blanks : Travellers — their reservation well in advance if they want to visit the St. Martins island.", ["had better to get", "had to better get", "had better get", "had better got"], "গ", ""),
 (28, E, "Clause", "Choose a suitable word/phrase to fill in the blanks : After food has been dried or canned — for later consumption.", ["it should be stored", "that it should be stored", "should be stored", "which should be stored"], "ক", ""),
 (29, E, "Idioms & Phrases", "Choose the word/phrase that best retains the meaning of the underlined phrase : Despite being a brilliant scientist, he does not seem to <u>get his ideas across</u>.", ["make his ideas understood", "get his ideas down pat", "summarise his ideas", "put together his ideas"], "ক", ""),
 (30, E, "Synonym", "Choose the word that best retains the meaning of the underlined word : What may be considered <u>courteous</u> in one culture may be arrogant in another.", ["flimsy", "coarse", "gracious", "friendly"], "গ", ""),
 (31, E, "Sentence Correction", "Identify the incorrect word/phrase : <u>Every</u> man or woman <u>should</u> vote <u>for</u> the candidate of <u>their</u> choice.", ["Every", "should", "for", "their"], "ঘ", "", "Every + singular noun ⇒ his/her।"),
 (32, E, "Sentence Correction", "Identify the incorrect word/phrase : A doctor may be able <u>to diagnose</u> a problem <u>perfect</u>, but he may not able to find a drug <u>to which</u> the patient <u>will respond</u>.", ["to diagnose", "perfect", "to which", "will respond"], "খ", "", "perfect → perfectly (adverb)।"),
]
LOW[40] = (E, "Idioms & Phrases", "To 'raise ones brows' indicate—", ["annoyance", "disapproval", "indifference", "surprise"], "ঘ", "",
           "বইয়ের উত্তর 'খ, ঘ' — raise one's brows দিয়ে disapproval ও surprise দুটোই বোঝায়; দুটি অপশন সঠিক। 'surprise' বসানো হয়েছে, প্রয়োজনে সম্পাদনা করুন।")
Q += [
 (33, E, "Sentence Correction", "Identify the incorrect word/phrase : According to experts a good way <u>to</u> <u>improve</u> listening skills is <u>by</u> <u>watch</u> television, specially news and documentaries.", ["to", "improve", "by", "watch"], "ঘ", "", "by + gerund: watching।"),
 (34, MN, "অ্যানালজি", "Choose the pair of words that expresses a relationship similar to that of the given pair : Words : writer", ["Laws : policeman", "Butter : baker", "Chalk : black board", "Joy : emotion"], "খ", ""),
 (35, MN, "অ্যানালজি", "Choose the pair of words that expresses a relationship similar to that of the given pair : Patron : support", ["spouse : divorce", "Artist : imitation", "Counselor : advice", "Restaurant : customer"], "গ", ""),
 (36, MN, "অ্যানালজি", "Choose the pair of words that expresses a relationship similar to that of the given pair : Heart : human", ["Wall : brick", "Hand : child", "Kitchen : house", "Engine : car"], "ঘ", ""),
 (37, E, "Idioms & Phrases", "Choose the meaning of the given expression : \"No news is good news\"", ["It is likely that we expect bad news.", "It is likely to have bad news.", "It is likely that nothing bad has happened.", "It is unlikely that nothing bad has happpend."], "গ", ""),
 (38, E, "Idioms & Phrases", "Choose the meaning of the given expression : A bird in hand is worth two in the bush.", ["Take what you have got readily available rather than expecting better in the future.", "The seen is better than the unseen.", "Promises are better than actuals.", "It is no good beating about the bush."], "ক", ""),
 (39, E, EL, "The sentence 'Who would have thought Shylock was so unkind' expresses —", ["hyperbole", "interrogation", "command", "wonder"], "ঘ", ""),
 (41, B, "খেলাধুলা", "প্রথম বাংলাদেশী এভারেস্ট বিজয়ী মুসা ইব্রাহীম কোন সালে মাউন্ট এভারেস্ট শৃঙ্গে আরোহণ করেন?", ["২০০৮", "২০১১", "২০০৯", "২০১০"], "ঘ", "", "২৩ মে ২০১০।"),
 (42, B, "বাংলাদেশ ও প্রতিবেশী", "তামাবিল সীমান্তের সাথে ভারতের কোন শহরটি অবস্থিত?", ["করিমগঞ্জ", "খোয়াই", "পেট্রাপল", "ডাউকি"], "ঘ", ""),
 (43, B, "প্রতিষ্ঠান ও সংস্থা", "BTRC-এর ইংরেজি পূর্ণরূপ কোনটি?", ["Bangladesh Telephone Regulatory Commission", "Bangladesh Telecommunication Regulatory Commission", "Bangladesh Telecom Regulatory Commission", "Bangladesh Telephone and Telegraph Regulatory Commission"], "খ", ""),
 (44, B, "যোগাযোগ ও অবকাঠামো", "বাংলাদেশ রেলওয়ের সর্ববৃহৎ কারখানা কোথায়?", ["চট্টগ্রাম", "পাকশি", "সৈয়দপুর", "আখাউড়া"], "গ", ""),
 (45, B, "বাংলাদেশের অর্থনীতি", "বাংলাদেশের White gold কোনটি?", ["ইলিশ", "পাট", "রূপা", "চিংড়ি"], "ঘ", ""),
 (46, B, "সীমানা ও ভৌগোলিক অবস্থান", "বাংলাদেশের কোন জেলাটি বাংলাদেশ-ভারত সীমান্তের মধ্যে নয়?", ["পঞ্চগড়", "সাতক্ষীরা", "হবিগঞ্জ", "কক্সবাজার"], "ঘ", ""),
 (47, B, "কৃষি", "'সোনালিকা' ও 'আকবর' বাংলাদেশের কৃষি ক্ষেত্রে কিসের নাম?", ["উন্নত কৃষি যন্ত্রপাতির নাম", "উন্নত জাতের ধানের নাম", "দুটি কৃষি বিষয়ক বেসরকারি সংস্থার নাম", "উন্নত জাতের গমের নাম"], "ঘ", ""),
 (48, B, "প্রতিষ্ঠান ও সংস্থা", "'আলোকিত মানুষ চাই'— এটি কোন প্রতিষ্ঠানের শ্লোগান?", ["জাতীয় গ্রন্থ কেন্দ্র", "বিশ্বসাহিত্য কেন্দ্র", "সুশাসনের জন্য নাগরিক", "পাবলিক লাইব্রেরী"], "খ", ""),
 (49, B, "জাতীয় দিবস ও প্রতীক", "বাংলাদেশের জাতীয় পতাকার দৈর্ঘ্য-প্রস্থের অনুপাত কোনটি?", ["৮ : ৫", "১০ : ৬", "১১ : ৮", "১১ : ৭"], "খ", ""),
 (50, B, "কৃষি", "কোন জেলায় চা-বাগান বেশি?", ["সিলেট", "হবিগঞ্জ", "মৌলভীবাজার", "বান্দরবান"], "গ", ""),
 (51, I, "দেশ পরিচিতি", "জনসংখ্যার ভিত্তিতে বৃহত্তর মুসলিম রাষ্ট্র কোনটি?", ["পাকিস্তান", "সৌদি আরব", "মিশর", "ইন্দোনেশিয়া"], "ঘ", ""),
 (52, I, "আন্তর্জাতিক সংগঠন", "রেডক্রসের সদর দপ্তর কোথায় অবস্থিত?", ["প্যারিস", "লন্ডন", "নিউইয়র্ক", "জেনেভা"], "ঘ", ""),
 (53, I, "বিশ্ব ইতিহাস", "'জুলিয়াস সীজার' কেন বিখ্যাত?", ["রোমান সম্রাট হিসেবে", "বর্ণবাদ বিরোধী হিসেবে", "ব্রিটেনের রাজা হিসেবে", "আমেরিকার প্রেসিডেন্ট হিসেবে"], "ক", ""),
]
# RESUME: Q54 onward — next page to read: 151
