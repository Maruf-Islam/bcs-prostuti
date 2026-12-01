"""সিলেট গ্যাস ফিল্ডস লিমিটেড — সহকারী ব্যবস্থাপক (জেনারেল) ২০২১, পরীক্ষা ০১.১০.২০২১, বিজনেস ফ্যাকাল্টি (ঢাবি).
Eminent পেট্রোবাংলা জব সলিউশন, book pp. 50–55 (PDF 36–38). Part I MCQ Q1–20; Part II written (Q21+) skipped."""
EXAM = "পেট্রোবাংলা: সিলেট গ্যাস ফিল্ডস সহকারী ব্যবস্থাপক (জেনারেল) ২০২১"
BOOK = "Eminent পেট্রোবাংলা জব সলিউশন"
PAGE = 50
_P = {51: (7, 9), 52: (10, 15), 53: (16, 20)}
PAGES = {q: p for p, (a, b) in _P.items() for q in range(a, b + 1)}
SKIPPED, LOW = {}, {}
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
Q = [
 (1, I, "পুরস্কার ও সম্মাননা", "The Nobel Prize was introduced in –", ["1850", "1890", "1901", "1945"], "C",
  "আলফ্রেড নোবেলের উইল মোতাবেক ১৯০১ সাল থেকে পাঁচ বিষয়ে নোবেল পুরস্কার দেওয়া হয়: পদার্থবিজ্ঞান, রসায়ন, সাহিত্য, চিকিৎসাবিজ্ঞান ও শান্তি। অর্থনীতিতে পুরস্কার ১৯৬৯ সাল থেকে — সুইডেনের কেন্দ্রীয় ব্যাংক 'সেভেরিজেস রিক্সব্যাংক'-এর অর্থায়নে।"),
 (2, B, "রাজনীতি ও শাসনব্যবস্থা", "ECNEC stands for –", ["Executive Committee of the National Economic Council", "Executive Council of the National Economic Council", "Executive Council of the National Economic Committee", "Executive Committee of the National Economic Community"], "A",
  "ECNEC = Executive Committee of the National Economic Council (জাতীয় অর্থনৈতিক কাউন্সিলের নির্বাহী কমিটি) — প্রকল্প অনুমোদনের সর্বোচ্চ সিদ্ধান্ত গ্রহণকারী পরিষদ; সভাপতি প্রধানমন্ত্রী, বিকল্প সভাপতি অর্থমন্ত্রী; প্রতিষ্ঠা ১৯৮২।"),
 (3, B, "বাংলাদেশের অর্থনীতি", "Which of the following is formed to finance different development projects from the country's foreign exchange reserves?", ["Bangladesh Infrastructure Development Fund", "Bangladesh Infrastructure Finance Fund", "Bangladesh Development Fund", "Bangladesh Unnoyon Fund"], "A",
  "বৈদেশিক মুদ্রার রিজার্ভ থেকে উন্নয়ন প্রকল্পে অর্থায়নের জন্য ১৫ মার্চ ২০২১ 'বাংলাদেশ অবকাঠামো উন্নয়ন তহবিল' (Bangladesh Infrastructure Development Fund) গঠিত হয়; বার্ষিক বিনিয়োগ লক্ষ্য ২ বিলিয়ন ডলার (প্রায় ১৭,০০০ কোটি টাকা); আপাতত বিদ্যুৎ ও বন্দর উন্নয়নে।"),
 (4, S, "পদার্থবিজ্ঞান", "What is the density of pure water?", ["4 g/cm³", "1 g/cm³", "6 g/cm³", "9 g/cm³"], "B",
  "বিশুদ্ধ পানির ঘনত্ব 1 g/cm³ (1000 kg/m³)। 4°C তাপমাত্রায় পানির ঘনত্ব সবচেয়ে বেশি; এর বেশি বা কম তাপমাত্রায় ঘনত্ব কমে।"),
 (5, G, "দুর্যোগ ব্যবস্থাপনা", "Which government program in Bangladesh was awarded with the 'Smith Tumsaroch Fund award 1998' for saving people from disaster?", ["SPFMSP", "NSSS", "SSPS", "CPP"], "D",
  "বাংলাদেশ সরকার ও বাংলাদেশ রেড ক্রিসেন্ট সোসাইটির যৌথ উদ্যোগে ১৯৭৩ সালে গঠিত ঘূর্ণিঝড় প্রস্তুতি কর্মসূচি (Cyclone Preparedness Programme – CPP) দুর্যোগে হাজারো মানুষের জীবন বাঁচানোর জন্য থাইল্যান্ড থেকে 'Smith Tumsaroch Fund Award 1998' পায়।"),
 (6, B, "পুরস্কার ও সম্মাননা", "'The United Nations Champions of the Earth' award was given to Prime Minister Sheikh Hasina in recognition of her initiatives to address –", ["Poverty", "Inequality", "Climate Change", "Child Mortality"], "C",
  "জলবায়ু পরিবর্তন মোকাবিলায় ভূমিকার জন্য ২০১৫ সালে UNEP শেখ হাসিনাকে 'Champions of the Earth' দেয়। আরও: প্ল্যানেট ৫০:৫০ চ্যাম্পিয়ন (২০১৬, UN Women), মাদার অব হিউম্যানিটি (২০১৭), ভ্যাকসিন হিরো (২০১৯, GAVI), এসডিজি অগ্রগতি পুরস্কার (২০২১, SDSN), এমডিজি পুরস্কার (২০১০), হুপে বোয়ানি শান্তি পুরস্কার (১৯৯৮, ইউনেস্কো)।"),
 (7, G, "দেশ ও অঞ্চল", "The Great Victoria Desert is located in –", ["Canada", "North America", "Australia", "West Africa"], "C",
  "গ্রেট ভিক্টোরিয়া মরুভূমি অস্ট্রেলিয়ায়। আরও: সাহারা (বৃহত্তম উষ্ণ মরু) ও কালাহারি – আফ্রিকা; সিরিয়ান – মধ্যপ্রাচ্য; গ্রেট বেসিন – উত্তর আমেরিকা; পাতাগোনিয়ান – আর্জেন্টিনা-চিলি; চিহুয়াহুয়ান ও সোনোরান – যুক্তরাষ্ট্র-মেক্সিকো; থর – ভারত-পাকিস্তান; গিবসন – অস্ট্রেলিয়া; তাকলামাকান – চীন; বৃহত্তম শীতল মরু – অ্যান্টার্কটিকা।"),
]
LOW[8] = (B, "শক্তি ও খনিজ সম্পদ", "The largest solar power station of Bangladesh is situated in –", ["Cox's Bazar", "Rampal", "Sandwip", "Potuakhali"], "A",
          "বইয়ের উত্তর: ময়মনসিংহ — দেশের সর্ববৃহৎ (৫০ মেগাওয়াট) সৌরবিদ্যুৎ কেন্দ্র ময়মনসিংহের গৌরীপুর উপজেলার সুতিয়াখালীতে। দেশের প্রথম সৌরবিদ্যুৎ কেন্দ্র নরসিংদীর রায়পুরার দুর্গম চরাঞ্চলে; সরকারিভাবে প্রথম কাপ্তাইয়ে। প্রথম বায়ুবিদ্যুৎ কেন্দ্র ফেনীর সোনাগাজীতে।",
          "সঠিক উত্তর (ময়মনসিংহ) অপশনে নেই — কোনো অপশন সঠিক নয়। 'প্রশ্ন/অপশন সম্পাদনা' দিয়ে ঠিক করুন।")
Q += [
 (9, B, "শিল্প ও বাণিজ্য", "The regulatory authority of economic zones in Bangladesh is –", ["BEZA", "BEPZA", "BIDA", "BSEC"], "A",
  "অর্থনৈতিক অঞ্চল প্রতিষ্ঠা, লাইসেন্স প্রদান, পরিচালনা ও নিয়ন্ত্রণের ক্ষমতাপ্রাপ্ত প্রতিষ্ঠান BEZA (Bangladesh Economic Zones Authority) — প্রধানমন্ত্রীর কার্যালয়ের অধীন, প্রতিষ্ঠা ২০১০।"),
 (10, B, "যোগাযোগ ও অবকাঠামো", "The biggest land port of Bangladesh is –", ["Chattogram", "Benapole", "Hilli", "Tamabil"], "B",
  "দেশের সর্ববৃহৎ স্থলবন্দর বেনাপোল — যশোরের শার্শা উপজেলায়; সংলগ্ন ভারতীয় অংশের স্থলবন্দর পেট্রাপোল।"),
 (11, B, "জনসংখ্যা", "Population census takes place in Bangladesh after every –", ["5 years", "7 years", "8 years", "10 years"], "D",
  "বাংলাদেশে জনশুমারি ও গৃহগণনা (আগে আদমশুমারি) প্রতি দশ বছর পর পর হয়। ষষ্ঠ জনশুমারি (১৫–২১ জুন ২০২২, প্রথম ডিজিটাল): জনসংখ্যা ১৬,৫১,৫৮,৬১৬, নারী-পুরুষ অনুপাত ১০০ : ৯৮, ঘনত্ব ১১১৯, বৃদ্ধির হার ১.২২%, সাক্ষরতা ৭৪.৬৬%।"),
 (12, B, "শিল্প ও বাণিজ্য", "The Uttara EPZ is located at –", ["Chittagong", "Mongla", "Nilphamari", "Uttara"], "C",
  "সরকারি ইপিজেড ৮টি: চট্টগ্রাম, ঢাকা, মোংলা, ঈশ্বরদী, উত্তরা, কুমিল্লা, আদমজী, কর্ণফুলী। প্রথম ইপিজেড চট্টগ্রাম (১৯৮৩); প্রথম বেসরকারি KEPZ; একমাত্র কৃষিভিত্তিক উত্তরা ইপিজেড — নীলফামারীতে।"),
 (13, B, "শক্তি ও খনিজ সম্পদ", "At present, how many gas fields are operated by Sylhet Gas Fields Limited?", ["1", "5", "7", "8"], "B",
  "সিলেট গ্যাস ফিল্ডস লিমিটেড পেট্রোবাংলার অধীন সরকারি গ্যাস কোম্পানি (প্রতিষ্ঠা ১৯৮২); সিলেট বিভাগের পাঁচটি গ্যাসক্ষেত্র পরিচালনা করে।"),
 (14, B, "শক্তি ও খনিজ সম্পদ", "The largest gas field in Bangladesh is located at –", ["Brahmanbaria", "Habiganj", "Cox's Bazar", "Moulvibazar"], "A",
  "দেশের সর্ববৃহৎ তিতাস গ্যাসক্ষেত্র ব্রাহ্মণবাড়িয়ায় — আবিষ্কার ১৯৬২, উৎপাদন শুরু ১৯৬৮; ঢাকায় মূলত এখান থেকেই গ্যাস সরবরাহ হয়।"),
 (15, I, "বিশ্ব ইতিহাস", "Which American President was in power for 12 consecutive years?", ["Richard Nixon", "John F. Kennedy", "Ronald Reagan", "Franklin D. Roosevelt"], "D",
  "ফ্র্যাঙ্কলিন ডি রুজভেল্ট ৪ বার প্রেসিডেন্ট নির্বাচিত হয়ে ১২ বছর ক্ষমতায় ছিলেন; মহামন্দা মোকাবিলায় 'নিউ ডিল'। রিচার্ড নিক্সন – ওয়াটারগেট কেলেঙ্কারি; রোনাল্ড রিগ্যান – সাবেক অভিনেতা; হ্যারি ট্রুম্যান – ১৯৪৫ সালে জাপানে পারমাণবিক বোমা নিক্ষেপের নির্দেশদাতা; আব্রাহাম লিংকন – দাসপ্রথার অবসান, গেটিসবার্গ ভাষণ।"),
 (16, C, "ইন্টারনেট ও ই-কমার্স", "MOOC stands for –", ["Moving Operation Outlet Center", "Master Operation Outlet Centre", "Massive Online Open Courses", "Massive Open Online Courses"], "D",
  "MOOC = Massive Open Online Course — ওয়েবের মাধ্যমে অনির্দিষ্ট সংখ্যক অংশগ্রহণকারীর জন্য উন্মুক্ত অনলাইন কোর্স; যাত্রা শুরু ২০০৮ সালে।"),
 (17, I, "আন্তর্জাতিক সংগঠন", "Which international organization works for refugee settlements?", ["WHO", "Red Cross", "UNHCR", "ILO"], "C",
  "UNHCR (United Nations High Commissioner for Refugees) শরণার্থী নিয়ে কাজ করে, সদর দপ্তর জেনেভা। UNDP – উন্নয়ন (নিউইয়র্ক), UNFPA – জনসংখ্যা (নিউইয়র্ক), ILO – শ্রম (জেনেভা), WHO – স্বাস্থ্য (জেনেভা)।"),
 (18, I, "দেশ পরিচিতি", "Which of the following is known as the City of Love?", ["Las Vegas", "Paris", "Prague", "Tokyo"], "B",
  "ভালোবাসার শহর প্যারিস। আরও: সাত পাহাড়ের শহর – রোম, মোটর গাড়ির শহর – ডেট্রয়েট, প্রাসাদের শহর – কলকাতা, গোলাপী শহর – জয়পুর, স্বর্ণনগরী – জোহানেসবার্গ, চির বসন্তের শহর – কিটো, সম্মেলনের শহর – জেনেভা, পবিত্র শহর – ভ্যাটিকান সিটি।"),
 (19, B, "সাম্প্রতিক বাংলাদেশ", "Presidents from how many countries physically joined Bangladesh's Independence golden Jubilee and Bangabandhu Sheikh Mujibur Rahman's birth centenary celebrations?", ["2", "3", "4", "5"], "A",
  "মুজিব জন্মশতবর্ষ ও স্বাধীনতার সুবর্ণজয়ন্তীতে সশরীরে আসেন দুই দেশের প্রেসিডেন্ট — নেপালের বিদ্যাদেবী ভান্ডারি ও মালদ্বীপের ইব্রাহিম মোহাম্মদ সোলিহ। এছাড়া ভারত, শ্রীলঙ্কা ও ভুটানের প্রধানমন্ত্রী (নরেন্দ্র মোদি, মাহিন্দা রাজাপাকসে, লোটে শেরিং) আসেন।"),
 (20, B, "পুরস্কার ও সম্মাননা", "In 2019, which government project in Bangladesh received the award of Best Citizen Engagement Project's of Asia?", ["Community Clinic", "Polio Vaccination", "333 Call Center", "Metro Rail"], "C",
  "সরকারের a2i প্রকল্পের '৩৩৩ কল সেন্টার' উদ্যোগ এশিয়ার সেরা সিটিজেন এনগেজমেন্ট প্রকল্প হিসেবে ২০১৯ সালে 'GovInsider Innovation Award' পায়।"),
]
