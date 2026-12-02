"""বাখরাবাদ গ্যাস ডিস্ট্রিবিউশন কোম্পানি লিমিটেড — সহকারী ব্যবস্থাপক (জেনারেল) ২০১৭, পরীক্ষা ৩০.০৩.২০১৭, আইবিএ (ঢাবি).
Eminent পেট্রোবাংলা জব সলিউশন, book pp. 99–107, but the PDF has only pp. 99–101 (PDF 60R–61) → Q1–27 only
(user rule: questions on pages missing from the PDF are skipped)."""
EXAM = "পেট্রোবাংলা: বাখরাবাদ গ্যাস সহকারী ব্যবস্থাপক (জেনারেল) ২০১৭"
BOOK = "Eminent পেট্রোবাংলা জব সলিউশন"
PAGE = 99
_P = {100: (9, 16), 101: (17, 27)}
PAGES = {q: p for p, (a, b) in _P.items() for q in range(a, b + 1)}
SKIPPED, LOW = {}, {}
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
SPB, V = "বানান শুদ্ধি", "Synonym"
Q = [
 (1, BN, "সমার্থক শব্দ", "'নৃপতি' শব্দের অর্থ কী?", ["রাজা", "স্বামী", "নাপিত", "মাতবর"], "A",
  "নৃপতি = রাজা (আরও: রাজ্যপাল, নরপাল, দণ্ডপাল, নরেশ, ভূপ, ভূপতি, নরপতি, ভূপাল, মহীপাল, নরেন্দ্র, ক্ষিতিপ, প্রজাধিপ, নৃপ, সম্রাট, মহীপতি, ক্ষিতীশ)।"),
 (2, BN, SPB, "কোন বানানটি শুদ্ধ?", ["নিরত", "নিরাস", "নিবিড়", "সবগুলোই"], "D",
  "তিনটিই শুদ্ধ: নিরত = বিরত/নিযুক্ত, নিরাস = প্রত্যাখ্যান, নিবিড় = ঘন।"),
 (3, BN, "এককথায় প্রকাশ", "এক কথায় প্রকাশ করুন: 'যে নারীর হিংসা নেই'", ["অহিংস", "অবলা", "প্রিয়ংবদা", "অনসূয়া"], "D",
  "যে নারীর অসূয়া (হিংসা) নেই – অনসূয়া। আরও: অন্য কারও প্রতি আসক্ত হয় না যে নারী – অনন্যা; পতি-পুত্র নেই যার – অবীরা; স্বামী বিদেশে থাকে যার – প্রোষিতভর্তৃকা; নিজে বর বরণ করে – স্বয়ংবরা; স্বামী ও পুত্র জীবিত – বীরা; হাসি সুন্দর – সুস্মিতা; প্রিয় কথা বলে – প্রিয়ংবদা; সন্তান বাঁচে না – মৃতবৎসা।"),
 (4, BN, "শব্দের অর্থ", "'চয়ন' শব্দের অর্থ কী?", ["কঠিন", "স্বপ্ন", "সুন্দর", "সম্ভার"], "D",
  "চয়ন = সংগ্রহ/সম্ভার। আরও: কুক্কুট = মোরগ, ক্রোশ = তিন কিলোমিটার (প্রায়), দৌবারিক = দারোয়ান, বাতুল = উন্মাদ, মৃগয়া = হরিণ শিকার।"),
 (5, BN, SPB, "শুদ্ধ বানান কোনটি?", ["মাধ্যাকর্ষণ", "মধ্যাকর্ষণ", "মাধ্যাকর্ষন", "মধ্যাকর্ষন"], "A",
  "শুদ্ধ বানান 'মাধ্যাকর্ষণ' (মাধ্যা, মূর্ধন্য ণ)। আরও: প্রাণপণ, আহ্নিক, নিষ্প্রাণ, বন্দ্যোপাধ্যায়, মধ্যাহ্ন, বীণাপাণি, ক্ষুৎপিপাসা।"),
 (6, BN, SPB, "কোন বানানটি শুদ্ধ?", ["শ্মশাণ", "শ্মশান", "শ্মাশান", "শশ্মান"], "B",
  "শুদ্ধ বানান 'শ্মশান' (দন্ত্য ন)। আরও: শাশ্বত, আহ্নিক, জ্যেষ্ঠ, স্বতঃস্ফূর্ত, পার্শ্ব, ধ্বংস, বৈশিষ্ট্য।"),
 (7, BN, SPB, "কোন বানানটি শুদ্ধ?", ["গোধূলী", "গোধুলি", "গোধূলি", "গোধুলি (বইয়ে B-এর মতোই ছাপা)"], "C",
  "শুদ্ধ বানান 'গোধূলি' (ধূ-তে দীর্ঘ ঊ, লি-তে হ্রস্ব ই)। আরও: অনিষ্ট, তিতিক্ষা, স্ফুটনাঙ্ক, সাফল্য, মনোযোগ, যক্ষ্মা, মরীচিকা।"),
]
LOW[8] = (BN, "শব্দের অর্থ", "'প্রসূন' শব্দের অর্থ কী?", ["বন", "বৃক্ষ", "পুষ্প", "ফল"], "C",
          "বইয়ের উত্তর 'C & D': প্রসূন অর্থ ফুল, মুকুল, ফল (বাংলা একাডেমি আধুনিক বাংলা অভিধান) — তাই পুষ্প ও ফল দুটিই।",
          "দুটি সঠিক অপশন (C ও D) — একটি বেছে নিন বা 'প্রশ্ন/অপশন সম্পাদনা' করুন।")
Q += [
 (9, BN, "শব্দের অর্থ", "'শকট' শব্দের অর্থ কী?", ["গাড়ি", "মাছ", "ময়ূর", "গরু"], "A",
  "শকট = গাড়ি। আরও: স্বাক্ষর = দস্তখত, সাক্ষর = অক্ষরজ্ঞানসম্পন্ন, আদ্যোপান্ত = আগাগোড়া, প্রাকার = প্রাচীর, দেউল = দেবালয়, ঊর্ণনাভ = মাকড়সা, উষ্ণীষ = পাগড়ি, অপাঙ্গ = দৃষ্টিকোণ, তাম্বুল = পান।"),
 (10, BN, "বাগধারা", "নিরর্থক অপব্যয় প্রকাশ করে কোনটি?", ["মশা মারতে কামান দাগা", "ভস্মে ঘি ঢালা", "অধিক সন্ন্যাসিতে গাজন নষ্ট", "গরু মেরে জুতা দান"], "B",
  "ভস্মে ঘি ঢালা = নিরর্থক অপব্যয়। আরও: নবমী দশা = মূর্ছা, ডাকে ওঠা = নষ্ট হওয়া, কোলাব্যাঙ = বাকসর্বস্ব, ভেড়াকান্ত = শ্রেষ্ঠ বোকা, ডাকাবুকো = নির্ভীক।"),
 (11, E, "Verb", "My uncle considered ____ his business, when it was running really low.", ["sell", "selling", "to sell", "to be selling"], "B",
  "Consider-এর পর verb + ing (gerund): considered selling। এমন আরও: admit, appreciate, discuss, delay, deny, finish, miss, keep, mention, mind, enjoy, avoid, complete, stop, postpone।"),
 (12, E, "Conditional Sentence", "I would have lent you my laptop if you ____ me.", ["Could ask", "would have asked", "Could of asked", "had asked"], "D",
  "Third conditional: If + S + past perfect (had + V3), S + would/could/might + have + V3 → if you had asked me।"),
]
LOW[13] = (E, "Sentence Completion", "The low calorie version of the Coca Cola was developed at the ____ of weight conscious individuals.", ["awareness", "opinion", "caprice", "behest"], "C",
           "বইয়ের উত্তর C (caprice = খেয়াল/আবদার): ওজন-সচেতন মানুষের আবদারের প্রেক্ষিতে কম ক্যালরির কোকাকোলা তৈরি। Awareness = সচেতনতা, Opinion = মত, Behest = কারও নির্দেশ/অনুরোধ।",
           "'at the behest of' (কারও অনুরোধে) প্রচলিত ইডিয়ম — D বেশি সঠিক মনে হয়; যাচাই করুন।")
Q += [
 (14, E, "Sentence Completion", "Although Asif is not a/an ____, he cannot keep a regular job and relocates quite often.", ["vagrant", "stupid", "imbecile", "arrogant"], "A",
  "Although দিয়ে যুক্ত দুই অংশ বিপরীত ধারণা দেয়: সে ভবঘুরে (vagrant) না হলেও নিয়মিত চাকরি ধরে রাখতে পারে না, প্রায়ই স্থান বদলায়। Stupid = নির্বোধ, Imbecile = জড়বুদ্ধি, Arrogant = উদ্ধত।"),
 (15, E, "Group Verbs", "If you don't know what the word means, look it ____ ____ a dictionary.", ["up; from", "in; from", "up; in", "for; in"], "C",
  "Dictionary-তে শব্দ খোঁজা = look up; কোনো কিছুর মধ্যে বোঝাতে in → look it up in a dictionary।"),
 (16, E, "Sentence Completion", "The speaker failed to ____ the crowd.", ["collaborate", "stimulate", "speculate", "articulate"], "B",
  "Stimulate = উদ্দীপ্ত করা — বক্তা জনতাকে উদ্দীপ্ত করতে ব্যর্থ হয়েছিলেন।"),
 (17, E, "Determiners & their usages with Nouns", "There were ____ guests than I expected.", ["less", "lesser", "fewer", "few"], "C",
  "Few/fewer বসে plural countable noun-এর আগে, little/less uncountable noun-এর আগে; guests ও than থাকায় fewer। (বইয়ে 'The were' ছাপা।)"),
 (18, E, "Sentence Completion", "Even though she appeared ____, my teacher was a very kind woman.", ["livid", "lucid", "austere", "allure"], "C",
  "Austere = কঠোর — শিক্ষিকাকে কঠোর মনে হলেও তিনি কোমল প্রকৃতির ছিলেন। Livid = নীল-ধূসর/অতি রাগান্বিত, Lucid = স্পষ্ট, Allure = প্রলুব্ধ করা।"),
 (19, E, "Sentence Completion", "The missile launch is sure to ____ the relationship between the two countries.", ["end", "rupture", "rift", "subjugate"], "B",
  "Rupture = সম্পর্কচ্ছেদ করা/ফাটল ধরানো (verb)। End = শেষ করা, Rift = ফাটল (noun), Subjugate = দমন করা।"),
 (20, E, "Sentence Completion", "He ____ so hard that there is no way he can fail.", ["pleaded", "toiled", "swayed", "persuaded"], "B",
  "Toil = কঠোর পরিশ্রম করা। Plead = ওকালতি করা, Sway = দোলানো, Persuade = প্ররোচিত করা।"),
 (21, E, V, "Choose the word that is closest in meaning with the word underlined: <u>Burgeon</u>", ["Concise", "Flourish", "Unanimous", "Beautiful"], "B",
  "Burgeon = বিকশিত হওয়া → Flourish (বেড়ে ওঠা)। Concise = সংক্ষিপ্ত, Unanimous = একমত।"),
 (22, E, V, "Choose the word that is closest in meaning with the word underlined: <u>Semblance</u>", ["Impression", "Dismantle", "Concise", "Disparate"], "A",
  "Semblance = সাদৃশ্য/আভাস → Impression (ছাপ/আভাস)। Dismantle = টুকরো টুকরো করা, Disparate = অসম।"),
 (23, E, V, "Choose the word that is closest in meaning with the word underlined: <u>Inundate</u>", ["Inconsistent", "Unpleasant", "Submerge", "Obtrusive"], "C",
  "Inundate = প্লাবিত করা/ডুবানো → Submerge। Inconsistent = সামঞ্জস্যহীন, Obtrusive = অনধিকার চর্চাপ্রবণ।"),
 (24, E, V, "Choose the word that is closest in meaning with the word underlined: <u>Inexplicable</u>", ["Massive", "Conducing", "Excess", "Perplexing"], "D",
  "Inexplicable = ব্যাখ্যাতীত, জটিল → Perplexing (হতবুদ্ধিকর)। Massive = বিশাল, Conducing = সহায়ক। (বইয়ে 'Preplexing' ছাপা।)"),
 (25, E, V, "Choose the word that is closest in meaning with the word underlined: <u>Humility</u>", ["Bravery", "Modesty", "Insult", "Severe"], "B",
  "Humility = বিনয় → Modesty। Bravery = সাহস, Insult = অপমান, Severe = কঠোর।"),
 (26, MA, "ভগ্নাংশ", "Which fraction has the smallest value?", ["8/(3⁴×7³)", "27/(3⁵×7³)", "12/(3³×7³)", "2/(3³×7²)"], "A",
  "সব ভগ্নাংশকে হর 3⁵ × 7³ করে লবগুলো তুলনা: A = 8 × 3 = 24, B = 27, C = 12 × 9 = 108, D = 2 × 9 × 7 = 126 → সবচেয়ে ছোট A।"),
 (27, MA, "সমীকরণ", "Mina has 3 Taka more than Babu has, but 5 Taka less than Shelly has. If Mina has x taka, how much money Shelly and Babu have altogether?", ["2x − 8", "2x − 5", "2x − 2", "2x + 2"], "D",
  "বাবু = x − 3, শেলি = x + 5; একত্রে (x − 3) + (x + 5) = 2x + 2 টাকা।"),
]
