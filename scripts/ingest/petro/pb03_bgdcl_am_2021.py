"""বাখরাবাদ গ্যাস ডিস্ট্রিবিউশন কোম্পানি লিমিটেড — সহকারী ব্যবস্থাপক (সাধারণ) ২০২১, পরীক্ষা ১৬.১০.২০২১, বিজনেস ফ্যাকাল্টি (ঢাবি).
Eminent পেট্রোবাংলা জব সলিউশন, book pp. 24–31 (PDF 23–26). Part I MCQ Q1–30 only; Part II written (Q31+) skipped."""
EXAM = "পেট্রোবাংলা: বাখরাবাদ গ্যাস সহকারী ব্যবস্থাপক (সাধারণ) ২০২১"
BOOK = "Eminent পেট্রোবাংলা জব সলিউশন"
PAGE = 24
_P = {25: (7, 10), 26: (11, 16), 27: (17, 21), 28: (22, 27), 29: (28, 30)}
PAGES = {q: p for p, (a, b) in _P.items() for q in range(a, b + 1)}
SKIPPED, LOW = {}, {}
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
Q = [
 (1, BN, "দ্বিরুক্ত শব্দ", "ধ্বন্যাত্মক শব্দদ্বিত্ব কোনটি?", ["বাড়াবাড়ি", "ঝিকিমিকি", "পটাপট", "পায়ে পায়ে"], "C",
  "শব্দদ্বিত্ব তিন ধরনের: অনুকার দ্বিত্ব (আম-টাম, ঘর-টর, ছাগল-টাগল), ধ্বন্যাত্মক দ্বিত্ব — প্রাকৃতিক ধ্বনির অনুকরণে (কুট কুট, টুং টাং; মাঝে স্বরধ্বনি এলে: খপাখপ, গবাগব, দমাদম, পটাপট) এবং পুনরাবৃত্ত দ্বিত্ব (জ্বর জ্বর, পর পর, হাতে হাতে, জোরে জোরে)।"),
 (2, BN, "লিঙ্গ", "কোন শব্দের নারীবাচক শব্দ হয় না?", ["শিক্ষক", "গুরু", "বাঘ", "সভাপতি"], "D",
  "কিছু শব্দ কেবল পুরুষবাচক: সভাপতি, কৃতদার, অকৃতদার, কবিরাজ, ঢাকী, যোদ্ধা। নিত্য স্ত্রীবাচক: সতীন, সৎমা, এয়ো, দাই, সধবা। শিক্ষক – শিক্ষিকা, গুরু – গুরুপত্নী, বাঘ – বাঘিনি।"),
 (3, BN, "বাচ্য ও উক্তি", "কাজটা ভালো দেখায় না — এটি কোন বাচ্যের উদাহরণ?", ["কর্তৃবাচ্য", "কর্মবাচ্য", "ভাববাচ্য", "কর্মকর্তৃবাচ্য"], "D",
  "যে বাক্যে কর্মপদই কর্তৃস্থানীয় হয়ে বাক্য গঠন করে তা কর্মকর্তৃবাচ্য: সুতি কাপড় অনেক দিন টেকে; বাঁশি বাজে এ মধুর লগনে; কাজটা ভালো দেখায় না। কর্তৃবাচ্য: ছাত্ররা অঙ্ক করছে; কর্মবাচ্য: শিকারি কর্তৃক বাঘ নিহত হয়েছে; ভাববাচ্য: আমার খাওয়া হলো না।"),
 (4, BN, "প্রত্যয়", "নিচের কোনটি তদ্ধিত প্রত্যয়?", ["ছাপা + খানা", "জন + অক", "রাঁধ + উনি", "কাঁদ + না"], "A",
  "শব্দের সাথে যুক্ত প্রত্যয় তদ্ধিত: 'খানা' বিদেশি তদ্ধিত প্রত্যয় — ছাপা + খানা = ছাপাখানা, বৈঠক + খানা = বৈঠকখানা। ধাতুর সাথে যুক্ত প্রত্যয় কৃৎ: √জন্‌ + অক = জনক, √রাঁধ + উনি = রাঁধুনি, √কাঁদ + না = কান্না।"),
 (5, BN, "বর্ণ ও ধ্বনি", "বাংলা ভাষায় মৌলিক ব্যঞ্জনধ্বনির সংখ্যা কত?", ["৩০", "৩২", "৩৭", "৩৯"], "A",
  "ভাষার ক্ষুদ্রতম একক ধ্বনি। বাংলা ভাষায় মৌলিক ধ্বনি ৩৭টি: মৌলিক স্বরধ্বনি ৭টি এবং মৌলিক ব্যঞ্জনধ্বনি ৩০টি।"),
 (6, BN, "বাংলা ভাষা ও ব্যাকরণ পরিচিতি", "রূপতত্ত্বের অন্তর্ভুক্ত কোনটি?", ["প্রতিশব্দ", "বাগধারা", "ক্রিয়াবিশেষণ", "উক্তি"], "C",
  "রূপতত্ত্বের আলোচ্য: বিশেষ্য, সর্বনাম, বিশেষণ, ক্রিয়া, ক্রিয়াবিশেষণ ইত্যাদি। ধ্বনিতত্ত্ব: সন্ধি, বাগ্‌যন্ত্র, উচ্চারণ; বাক্যতত্ত্ব: উক্তি, যতিচিহ্ন, বাচ্য; অর্থতত্ত্ব: প্রতিশব্দ, বিপরীত শব্দ, শব্দজোড়, বাগধারা।"),
 (7, BN, "বাংলা ভাষা ও ব্যাকরণ পরিচিতি", "কোনটি ভাষাবংশের নাম নয়?", ["আফ্রিকীয়", "দ্রাবিড়ীয়", "ইন্দো-ইউরোপীয়", "হিস্পানি"], "D",
  "ভাষাবংশ: ইন্দো-ইউরোপীয়, চীনা-তিব্বতীয়, আফ্রিকীয়, সেমীয়-হেমীয়, দ্রাবিড়ীয়, অস্ট্রো-এশীয় ইত্যাদি। বাংলা ইন্দো-ইউরোপীয় পরিবারের (নিকটতম আত্মীয় অসমিয়া ও ওড়িয়া)। হিস্পানি (স্প্যানিশ) একটি ভাষা, ভাষাবংশ নয়।"),
 (8, BN, "উপভাষা", "বাংলাদেশের উত্তর-পশ্চিমাঞ্চলে প্রচলিত উপভাষার নাম কী?", ["পশ্চিমী", "পূর্বী", "বরেন্দ্রি", "রাঢ়ি"], "C",
  "উত্তর-পশ্চিম অঞ্চল – বরেন্দ্রি; মধ্য ও দক্ষিণ অঞ্চল – বঙ্গালি; পূর্ব অঞ্চল, ত্রিপুরা ও বরাক – পূর্বী; রংপুর অঞ্চল (ও বিহারের পূর্ব, পশ্চিমবঙ্গের উত্তর) – কামরূপী; পশ্চিমবঙ্গ – রাঢ়ি; পশ্চিমবঙ্গের পশ্চিম ও ঝাড়খণ্ডের পূর্ব – ঝাড়খণ্ডি।"),
 (9, E, "Verb", "The deadline was nearby, so Mrs. Jamila had her students ____ their essays.", ["completing", "to complete", "complete", "completed"], "C",
  "Causative have-এর পর doer (ব্যক্তি) থাকলে main verb base form (had her students complete), receiver (বস্তু) থাকলে past participle (had the car repaired)। Make/let-এর পর base form; get + doer + to-infinitive (got Rahim to do); help-এর পর base form বা to + V1।"),
 (10, E, "Appropriate Prepositions", "My husband asked him if he'd ever been convicted ____ a crime.", ["of", "with", "on", "by"], "A",
  "আদালতে আনুষ্ঠানিকভাবে কাউকে দোষী সাব্যস্ত করলে convicted of। আরও: penalty for, relieve of, obliged to, solution to, proficiency in।"),
 (11, E, "Pronoun", "Rashed, two of ____ brothers attend primary school, wishes to be a school teacher after his graduation.", ["them", "which", "whom", "whose"], "D",
  "Whose possessive-এর মতো কাজ করে, পরে noun বসে (whose brothers) — Rashed সম্পর্কে বাড়তি তথ্য দিচ্ছে।"),
 (12, E, "Antonym", "Antonym of FALLACY is:", ["Truth", "Abandon", "Oblique", "Freedom"], "A",
  "Fallacy = মিথ্যা/ভ্রান্ত ধারণা (false, fake) → বিপরীত Truth (সত্য)। Abandon = ত্যাগ করা (relinquish), Oblique = বক্র (curved), Freedom = স্বাধীনতা (emancipation)।"),
 (13, E, "Idioms & Phrases", "What is the meaning of idiom 'pour cold water on'?", ["Discourage", "Encourage", "To be calm", "Deceive"], "A",
  "Pour cold water on = কোনো কিছুর সমালোচনা করে নিরুৎসাহিত করা। আরও: for good = স্থায়ীভাবে, milk and water = দুর্বল/ভীরু, apple of one's eye = অতি প্রিয়, bring to book = তিরস্কার করা।"),
 (14, E, "Correct Spelling", "Choose the word that is spelled correctly?", ["Anniversary", "Aniverssary", "Aniversary", "Anniversarry"], "A",
  "শুদ্ধ বানান Anniversary (বার্ষিকী)। আরও: Misspell, Achieve, Ascertain, Accessories, Cigarette, Adversity।"),
 (15, E, "Voice Change", "Passive Voice of 'They held a meeting very early'.", ["A meeting is held by them very early.", "A meeting will be held by them very early.", "A meeting was hold by them very early.", "A meeting was held by them very early."], "D",
  "বাক্যটি past indefinite: object (a meeting) subject হয়, এরপর was + V3 (held) + by them + বাকি অংশ → A meeting was held by them very early।"),
 (16, E, "Synonym", "Synonym of ENCROACH is –", ["spread out", "infest", "weaken", "trespass"], "D",
  "Encroach = সীমালঙ্ঘন/অনধিকার প্রবেশ করা → Trespass। Spread out = ছড়িয়ে পড়া (deploy), Infest = উপদ্রব করা (bother, molest), Weaken = দুর্বল করা (impair)।"),
 (17, MA, "বৃত্ত", "If the ratio of the area of a sector to the area of the circle is 3:5, what is the ratio of the length of the arc in the sector to the circumference of the circle?", ["3/5", "2/7", "1/3", "1/2"], "A",
  "বৃত্তকলার ক্ষেত্রফল/বৃত্তের ক্ষেত্রফল = (θ/360°)πr²/πr² = θ/360° = 3/5। চাপের দৈর্ঘ্য/পরিধি = (θ/360°)2πr/2πr = θ/360° = 3/5।"),
 (18, MA, "দ্বিঘাত সমীকরণ ও রাশি", "x² − (a + b)x + ab = 0; x = ?", ["a, b", "a", "b", "ab"], "A",
  "x² − ax − bx + ab = 0 ⇒ x(x − a) − b(x − a) = 0 ⇒ (x − a)(x − b) = 0 ⇒ x = a অথবা x = b।"),
 (19, MA, "লাভ-ক্ষতি", "When a plot is sold for Tk. 18,700, the owner loses 15%. At what price must that plot be sold in order to gain 15%?", ["Tk. 21,000", "Tk. 22,500", "Tk. 25,300", "Tk. 25,800"], "C",
  "১৫% ক্ষতিতে বিক্রয়মূল্য ৮৫: ক্রয়মূল্য = 18,700 × 100/85 = 22,000 টাকা। ১৫% লাভে বিক্রয়মূল্য = 22,000 × 115/100 = 25,300 টাকা।"),
 (20, MA, "সময় ও দূরত্ব", "Two bikes start at the same time from two destinations 300 km apart and travel towards each other. If they cross each other at a distance of 130 km from one of the destinations, what is the ratio of their speeds?", ["17:13", "7:3", "1:3", "2:3"], "A",
  "একই সময়ে চলায় দূরত্বের অনুপাত = বেগের অনুপাত। একটি যায় 130 km, অন্যটি 300 − 130 = 170 km → বেগের অনুপাত 17 : 13 (বা 13 : 17; অপশনে আছে 17:13)।"),
 (21, MA, "ক্ষেত্রফল", "The total cost of flooring a room at Tk. 8.50 per square meter is Tk. 510. If the length of the room is 8m, what is its breadth?", ["7.5 m", "8.5 m", "10.5 m", "12.5 m"], "A",
  "ক্ষেত্রফল = 510 ÷ 8.50 = 60 বর্গমিটার। প্রস্থ = 60 ÷ 8 = 7.5 মিটার।"),
 (22, MA, "শতকরা", "A worker union contract specifies a 6% salary increase plus a Tk. 450 bonus for each worker. For a worker, this is equivalent to 8% salary increase. What was this worker's salary before the new contract?", ["21,500", "22,000", "22,500", "23,500"], "C",
  "আগের বেতন x: 1.06x + 450 = 1.08x ⇒ 0.02x = 450 ⇒ x = 22,500 টাকা।"),
 (23, MA, "বীজগাণিতিক সূত্রাবলি", "4x = 52, x² − 5² = ?", ["81", "9", "144", "12"], "C",
  "4x = 52 ⇒ x = 13। x² − 5² = 169 − 25 = 144।"),
 (24, I, "দেশ পরিচিতি", "How many cantons (states) are there in Switzerland?", ["10", "15", "25", "26"], "D",
  "সুইজারল্যান্ড ইউরোপীয় ইউনিয়নের বাইরের ইউরোপীয় রাষ্ট্র; রাজধানী বার্ন, বৃহত্তম নগরী জুরিখ; মোট ক্যান্টন (প্রদেশ) ২৬টি।"),
 (25, I, "দেশ পরিচিতি", "Which among the following is popular as Windy City?", ["Venice", "Chicago", "New York", "Tokyo"], "B",
  "শিকাগো 'বাতাসের শহর' (Windy City) ও 'উদ্যানের শহর'। আরও উপনাম: সাত পাহাড়ের শহর – রোম, মোটর গাড়ির শহর – ডেট্রয়েট, প্রাসাদের শহর – কলকাতা, গোলাপী শহর – জয়পুর, স্বর্ণনগরী – জোহানেসবার্গ, চির বসন্তের শহর – কিটো, পৃথিবীর ছাদ – পামির মালভূমি, সম্মেলনের শহর – জেনেভা, পবিত্র শহর – ভ্যাটিকান সিটি।"),
]
LOW[26] = (I, "বিশ্ব ইতিহাস", "Who was the first Governor General of India?", ["Warren Hastings", "William Bentinck", "Lord Dalhousie", "Lord Canning"], "A",
           "বইয়ের উত্তর A: ওয়ারেন হেস্টিংস ১৭৭২ সালে বাংলার গভর্নর, ১৭৭৩ সালের রেগুলেটিং অ্যাক্টে বাংলার (ফোর্ট উইলিয়ামের) প্রথম গভর্নর জেনারেল; দ্বৈতশাসন বিলুপ্ত ও রাজস্ব বোর্ড স্থাপন করেন। লর্ড উইলিয়াম বেন্টিঙ্ক ১৮২৯ সালে সতীদাহ প্রথা রহিত করেন এবং ১৮৩৩ সালের চার্টার অ্যাক্টে ভারতের প্রথম গভর্নর জেনারেল হন। লর্ড ডালহৌসি – প্রথম রেলপথ (১৮৫৪), বিধবা বিবাহ আইন (১৮৫৬); লর্ড ক্যানিং – প্রথম ভাইসরয় (১৮৫৮)।",
           "বাংলার প্রথম গভর্নর জেনারেল ওয়ারেন হেস্টিংস হলেও 'ভারতের প্রথম গভর্নর জেনারেল' লর্ড উইলিয়াম বেন্টিঙ্ক (B) — বইয়ের A সন্দেহজনক। যাচাই করে সঠিক অপশনে চাপ দিন।")
Q += [
 (27, I, "দেশ পরিচিতি", "The currency of Ethiopia is –", ["Dobra", "Dong", "Rand", "Birr"], "D",
  "ইথিওপিয়ার মুদ্রা বির। আরও: আফগানিস্তান – আফগানি, নেপাল – রুপি, জাপান – ইয়েন, উত্তর/দক্ষিণ কোরিয়া – ওন, রাশিয়া – রুবল, কাজাখস্তান – তেঙ্গে, তুর্কমেনিস্তান – মানাত, তুরস্ক – লিরা, জর্জিয়া – লারি, পোল্যান্ড – জলটি, নরওয়ে – ক্রোন, হাইতি – গুর্দ, ভিয়েতনাম – ডং; ডোবরা – সাও টোমে ও প্রিন্সিপে, র‍্যান্ড – দক্ষিণ আফ্রিকা।"),
 (28, I, "খেলাধুলা", "Who has won the US Open 2021 men's singles title?", ["Daniil Medvedev", "Dominic Thiem", "Novak Djokovic", "Roger Federer"], "A",
  "ইউএস ওপেন ২০২১ পুরুষ একক চ্যাম্পিয়ন দানিল মেদভেদেভ (ফাইনালে জোকোভিচকে হারিয়ে)। বইয়ের আপডেট (গ্র্যান্ড স্লাম ২০২৩): অস্ট্রেলিয়ান, ফরাসি ও ইউএস ওপেন – নোভাক জোকোভিচ, উইম্বলডন – কার্লোস আলকারাজ।"),
]
LOW[29] = (I, "সাম্প্রতিক বিষয়াবলি", "Who is the current Prime Minister of Japan?", ["Noda Yoshihiko", "Fumio Kishida", "Yoshihide Suga", "Shinzo Abe"], "B",
           "পরীক্ষার সময় (১৬.১০.২০২১) জাপানের প্রধানমন্ত্রী ফুমিও কিশিদা (লিবারেল ডেমোক্রেটিক পার্টি; দায়িত্ব নেন ৪ অক্টোবর ২০২১)। তার আগে ইয়োশিহিদে সুগা ও শিনজো আবে।",
           "'বর্তমান' প্রধানমন্ত্রী সময়ের সাথে বদলায় — কিশিদার পর শিগেরু ইশিবা (২০২৪) ও পরে সানায়ে তাকাইচি (২০২৫) — এখনকার জন্য কোনো অপশন সঠিক নাও হতে পারে।")
Q += [
 (30, I, "পুরস্কার ও সম্মাননা", "Who won the Nobel Prize 2021 in literature?", ["Louise Gluck", "Abdulrazak Gurnah", "Olga Tokarczuk", "Kazuo Ishiguro"], "B",
  "২০২১ সালে সাহিত্যে নোবেল পান তানজানিয়ায় জন্ম নেওয়া ব্রিটিশ ঔপন্যাসিক আবদুলরাজাক গুরনাহ। লুইস গ্লিক – ২০২০, ওলগা তোকারচুক – ২০১৮, কাজুও ইশিগুরো – ২০১৭। (বইয়ের আপডেট: ২০২৩ সালে সাহিত্যে নোবেল জন ফসে, নরওয়ে।)"),
]
