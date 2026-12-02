"""বাখরাবাদ গ্যাস ডিস্ট্রিবিউশন কোম্পানি লিমিটেড — সহকারী ব্যবস্থাপক (হিসাব/রাজস্ব/নিরীক্ষা) ২০২১, পরীক্ষা ১৬.১০.২০২১, বিজনেস ফ্যাকাল্টি (ঢাবি).
Eminent পেট্রোবাংলা জব সলিউশন, book pp. 175–182 (PDF 68–72L). General part Q1–9 only; Q10–30 'Subjective' (accounting/
finance/marketing — post-specific) and Part II written are skipped (user rule: only general-subject questions)."""
EXAM = "পেট্রোবাংলা: বাখরাবাদ গ্যাস সহকারী ব্যবস্থাপক (হিসাব) ২০২১"
BOOK = "Eminent পেট্রোবাংলা জব সলিউশন"
PAGE = 175
PAGES = {7: 176, 8: 176, 9: 176}
SKIPPED = {n: "হিসাববিজ্ঞান/ফিন্যান্স/মার্কেটিং (পদ-সংশ্লিষ্ট বিষয়)" for n in range(10, 31)}
LOW = {}
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
Q = [
 (1, BN, "কারক", "'সংসারে আসিয়া এই পরম <u>সুখে</u> বঞ্চিত রহিলাম।' রেখাঙ্কিত অংশটির কারক নির্ণয় করুন:", ["অপাদান কারক", "করণ কারক", "অধিকরণ কারক", "কর্ম কারক"], "A",
  "যা থেকে কিছু বিচ্যুত, গৃহীত, জাত, বিরত, বঞ্চিত, আরম্ভ, দূরীভূত ও রক্ষিত হয় এবং যা দেখে কেউ ভীত হয় — অপাদান কারক। 'সুখে বঞ্চিত' — সুখ থেকে বঞ্চিত, তাই অপাদানে সপ্তমী (এ) বিভক্তি।"),
 (2, BN, "বর্ণ ও ধ্বনি", "যুক্তব্যঞ্জনটি বিশ্লেষণ করুন: 'হ্ম'", ["ক্ + ষ + ম", "ঞ + জ", "হ্ + ম", "ম্ + ম"], "C",
  "হ্ম = হ্ + ম (ব্রাহ্মণ)। আরও: ক্ষ্ম = ক্ + ষ + ম (লক্ষ্মী), জ্ঞ = জ্ + ঞ, ঞ্জ = ঞ্ + জ, হ্ন = হ্ + ন, হৃ = হ্ + ঋ, হু = হ্ + উ, ষ্ণ = ষ্ + ণ, ক্ষ = ক্ + ষ, ঙ্ক = ঙ্ + ক, ত্র = ত্ + র।"),
 (3, E, "Appropriate Prepositions", "Nothing must be allowed to ____ our search for the truth.", ["interfered upon", "interfered into", "interfered with", "interfered from"], "C",
  "Interfere (হস্তক্ষেপ করা)-এর সাথে preposition with — আমাদের সত্য অনুসন্ধানে কোনো কিছুকে হস্তক্ষেপ করতে দেওয়া যাবে না। (অপশনগুলো বইয়ে 'interfered …' রূপে ছাপা; বাক্যে সঠিক রূপ 'interfere with'।)"),
 (4, E, "Antonym", "Antonym of ABRIDGE is–", ["Subdue", "Augment", "Encourage", "Tacit"], "B",
  "Abridge = সংক্ষিপ্ত করা → বিপরীত Augment (বৃদ্ধি করা)। Subdue = দমন করা, Encourage = উৎসাহিত করা, Tacit = মৌন, নির্বাক।"),
 (5, MA, "অসমতা", "|3x − 4| > 20. Which of the following choices is not possible value for x?", ["−5.3", "8.2", "−5.4", "8.1"], "A",
  "3x − 4 > 20 ⇒ x > 8; অথবা 3x − 4 < −20 ⇒ x < −16/3 ≈ −5.33। −5.3 > −5.33, তাই −5.3 সম্ভব নয়; −5.4, 8.1, 8.2 সম্ভব।"),
 (6, MA, "লাভ-ক্ষতি", "A trader marked the selling price of an article at 10% above the cost price. At the time of selling, he allows certain discount and suffers a loss of 1%. He allowed a discount of –", ["10%", "10.5%", "11%", "12.5%"], "A",
  "ক্রয়মূল্য 100 ⇒ তালিকামূল্য 110; ১% ক্ষতিতে বিক্রয়মূল্য 99। ছাড় = (110 − 99)/110 × 100 = 10%।"),
 (7, I, "বিশ্ব ইতিহাস", "Japan captured Manchuria in:", ["1931", "1929", "1930", "1939"], "A",
  "উত্তর-পূর্ব এশিয়ার ঐতিহাসিক অঞ্চল মাঞ্চুরিয়া ১৮ সেপ্টেম্বর ১৯৩১ জাপান আক্রমণ করে দখল করে; ১৯৩২ সালে সেখানে 'মাঞ্চুকুয়ো' নামে পুতুল রাষ্ট্র প্রতিষ্ঠা করে।"),
 (8, B, "পুরস্কার ও সম্মাননা", "Which world leader has been honored with the SDG Progress award?", ["Yoshihide Suga", "Scott Morrison", "Jacinda Ardern", "Sheikh Hasina"], "D",
  "টেকসই উন্নয়ন লক্ষ্যমাত্রা অর্জনে ২০১৫–২০২০ সময়ে বিভিন্ন সূচকে এগিয়ে থাকায় ২০২১ সালে প্রধানমন্ত্রী শেখ হাসিনা 'এসডিজি প্রগ্রেস অ্যাওয়ার্ড' পান — জাতিসংঘের SDSN, Global Masters of Development Practice ও কলম্বিয়া বিশ্ববিদ্যালয়ের আর্থ ইনস্টিটিউট যৌথভাবে দেয়।"),
 (9, C, "ইনপুট-আউটপুট ও সফটওয়্যার", "In MS Word, CTRL + E will result in:", ["Table", "Centre alignment", "Exit from MS Word", "Underline"], "B",
  "Ctrl + E = Center; Ctrl + L = Left; Ctrl + R = Right; Ctrl + J = Justify; Ctrl + N = নতুন ডকুমেন্ট; Ctrl + H = Replace; Ctrl + F = Find; Ctrl + U = Underline।"),
]
