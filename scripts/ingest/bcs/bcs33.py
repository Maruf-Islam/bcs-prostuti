"""৩৩তম বিসিএস প্রিলিমিনারি (০১.০৬.২০১২, সেট ১, কোড: চামেলী, সময় ১ ঘণ্টা, পূর্ণমান ১০০).
From 'Question Bank/40-10 BCS Question Bank -Porikha.com-.pdf' pp. 137– (Professor's Job Solution), answer key = margin box.
Rows: (no, subjectKey, topic, question, [ক,খ,গ,ঘ], answer, ref[, explanation])"""
EXAM, BCS = "৩৩তম বিসিএস", 33
BOOK = "Professor's Job Solution"
SKIPPED, LOW = {}, {}
NONE = " কোনো অপশন সঠিক নয় — 'প্রশ্ন/অপশন সম্পাদনা' দিয়ে সঠিক উত্তর বসান।"
B, I, E, BN, MA, MN, S, C, G, ET = "bangladesh", "international", "english", "bangla", "math", "mental", "science", "ict", "geography", "ethics"
M, MOD, CH = "বাংলা সাহিত্য: মধ্যযুগ", "বাংলা সাহিত্য: আধুনিক যুগ", "বাংলা সাহিত্য: প্রাচীন যুগ (চর্যাপদ)"
RT, NZ, PP = "বাংলা সাহিত্য: রবীন্দ্রনাথ ঠাকুর", "বাংলা সাহিত্য: কাজী নজরুল ইসলাম", "বাংলা সাহিত্য: সাময়িকপত্র"
EL = "English Literature"
LOW[9] = (BN, "বাক্যশুদ্ধি", "কোন বাক্যটি শুদ্ধ?", ["তোমার গোপন কথা শোনা আমার পক্ষে সম্ভব নয়।", "দরিদ্রতা আমাদের প্রধান সমস্যা।", "সলজ্জিত হাসি হেসে মেয়েটি উত্তর দিল।", "সর্ব বিষয়ে বাহুল্যতা বর্জন করা উচিত।"], "খ", "",
          "বইয়ের উত্তর 'খ'; তবে ব্যাকরণবিদদের মতে 'দরিদ্রতা' শব্দটিও অশুদ্ধ (শুদ্ধ: দারিদ্র্য) — সেক্ষেত্রে কোনো অপশনই পুরোপুরি শুদ্ধ নয়। যাচাই করুন।")
Q = [
 (1, BN, CH, "চর্যাপদ কোন ছন্দে লেখা?", ["অক্ষরবৃত্ত", "মাত্রাবৃত্ত", "স্বরবৃত্ত", "অমিত্রাক্ষর ছন্দ"], "খ", ""),
 (2, BN, M, "কবিওয়ালা ও শায়েরের উদ্ভব ঘটে কখন?", ["আঠারো শতকের শেষার্ধে ও উনিশ শতকের প্রথমার্ধে", "ষোড়শ শতকের শেষার্ধে ও সপ্তদশ শতকের প্রথমার্ধে", "সপ্তদশ শতকের শেষার্ধে ও সপ্তদশ শতকের প্রথমার্ধে", "উনিশ শতকের শেষার্ধে ও বিংশ শতকের প্রথমার্ধে"], "ক", ""),
 (3, BN, M, "কবি গানের প্রথম কবি কে?", ["গোঁজলা গুই", "হরু ঠাকুর", "ভবানী ঘোষ", "নিতাই বৈরাগী"], "ক", ""),
 (4, BN, MOD, "'কেন পান্থ ক্ষান্ত হও হেরি দীর্ঘ পথ?'— কার লেখা?", ["কৃষ্ণচন্দ্র মজুমদার", "ঈশ্বরচন্দ্র গুপ্ত", "কামিনী রায়", "যতীন্দ্রমোহন বাগচী"], "ক", "", "'সদ্ভাবশতক'।"),
 (5, BN, MOD, "কোন চরণটি সঠিক?", ["ধন ধান্যে পুষ্পে ভরা", "ধন্য ধান্যে পুষ্পে ভরা", "ধণ্যে ধান্যে পুষ্প ভরা", "ধন্যে ধান্য পুষ্পে ভরা"], "ক", "", "দ্বিজেন্দ্রলাল রায়।"),
 (6, BN, "বানান শুদ্ধি", "কোন বানানটি শুদ্ধ নয়?", ["দরিদ্রতা", "উপযোগিতা", "শ্রদ্ধাঞ্জলি", "উর্দ্ধ"], "ঘ", "", "শুদ্ধ: ঊর্ধ্ব।"),
 (7, BN, "বিপরীতার্থক শব্দ", "'গৃহী' শব্দের বিপরীতার্থক শব্দ—", ["সংসারী", "সধর্মী", "সংস্থিতি", "সন্ন্যাসী"], "ঘ", ""),
 (8, BN, "পারিভাষিক শব্দ", "Excise duty-র পরিভাষা কোনটি?", ["অতিরিক্ত কর", "আবগারি শুল্ক", "অর্পিত দায়িত্ব", "অতিরিক্ত কর্তব্য"], "খ", ""),
 (10, BN, "বাক্য", "'তুমি আসবে বলে হে স্বাধীনতা সখিনা বিবির কপাল ভাঙল।'— এটি কোন বাক্য?", ["সরল", "মিশ্র বা জটিল", "যৌগিক", "সংযুক্ত"], "খ", ""),
 (11, BN, "সমার্থক শব্দ", "কোনটি 'অগ্নি'-র সমার্থক শব্দ নয়?", ["পাবক", "বৈশ্বানর", "সর্বশুচি", "প্রজ্বলিত"], "ঘ", ""),
 (12, BN, "বানান শুদ্ধি", "কোনটি সঠিক বানান?", ["নিশিথিনী", "নীশিথিনী", "নিশীথিনী", "নিশিথিনি"], "গ", ""),
 (13, BN, "বাক্য", "কোনটি 'কোলন'?", [";", ":", "=", "“ ”"], "খ", "", "বইয়ে কোলন চিহ্নটি বিসর্গের (ঃ) মতো ছাপা।"),
 (14, BN, PP, "বাংলা সাহিত্যের অন্যতম বিশিষ্ট পত্রিকা 'কল্লোল' কত সালে প্রথম প্রকাশিত হয়?", ["১৯২৩ সালে", "১৯২৪ সালে", "১৯২৫ সালে", "১৯২৭ সালে"], "ক", ""),
 (15, BN, MOD, "কোন গ্রন্থটি সুকান্ত ভট্টাচার্য কর্তৃক রচিত?", ["হরতাল", "পালাবদল", "উত্তীর্ণ পঞ্চাশে", "অনিশ্চিত স্বদেশ"], "ক", ""),
 (16, BN, "বাগধারা", "'ঢাকের কাঠি' বাগধারার অর্থ কি?", ["কপট ব্যক্তি", "ঘনিষ্ঠ সম্পর্ক", "হতভাগ্য", "মোসাহেব"], "ঘ", ""),
 (17, BN, MOD, "বঙ্কিমচন্দ্র চট্টোপাধ্যায়ের 'বিষবৃক্ষ' উপন্যাসের চরিত্র কোনটি?", ["কুন্দনন্দিনী", "শ্যামাসুন্দরী", "বিমলা", "রোহিনী"], "ক", ""),
 (18, BN, "বানান শুদ্ধি", "কোন বানানটি শুদ্ধ?", ["পিপিলিকা", "পিপীলিকা", "পীপিলিকা", "পিপিলীকা"], "খ", ""),
 (19, BN, RT, "গীতাঞ্জলির ইংরেজি অনুবাদ সম্পাদনা করেছেন—", ["এজরা পাউন্ড", "টি.এস.এলিয়ট", "ডবলিউ. বি. ইয়েটস", "কীটস"], "গ", ""),
 (20, BN, MOD, "'The Origin and Development of Bengali Language' গ্রন্থটি রচনা করেছেন—", ["ড. মুহম্মদ শহীদুল্লাহ", "ড. সুনীতিকুমার চট্টোপাধ্যায়", "হরপ্রসাদ শাস্ত্রী", "স্যার জর্জ গ্রিয়ারসন"], "খ", "", "১৯২৬।"),
 (21, E, "Appropriate Prepositions", "Pick appropriate preposition for the following sentence : Noureen will discuss the issue with Nasir — phone.", ["in", "over", "by", "on"], "খ", ""),
 (22, E, "Appropriate Prepositions", "Put appropriate preposition for the sentence below : Some writers sink — oblivion in course of time.", ["on", "from", "under", "into"], "ঘ", ""),
 (23, E, "Idioms & Phrases", "'Call to mind' means —", ["fantasize", "attend", "remember", "request"], "গ", ""),
 (24, E, "Group Verbs", "'Pass away' means—", ["disappear", "die", "erase", "fall"], "খ", ""),
 (25, E, "Synonym", "Pick the word that is synonymous with 'authoritarian'.", ["autocratic", "senior", "elderly", "potential"], "ক", ""),
]
LOW[41] = (B, "বাংলাদেশের সংবিধান", "বাংলাদেশের সংবিধানে এখন পর্যন্ত কতটি সংশোধনী আনা হয়েছে?", ["১৭", "১৫", "২০", "১৯"], "খ", "",
           "বইয়ের উত্তর 'Note': বর্তমানে ১৭টি (সপ্তদশ সংশোধনী ৮ জুলাই ২০১৮); পরীক্ষার সময় (জুন ২০১২) ছিল ১৫টি — 'খ' বসানো হয়েছে। প্রশ্নটি সময়নির্ভর, যাচাই করুন।")
Q += [
 (26, E, "Vocabulary", "The word 'permissive' implies —", ["humble", "law-abiding", "liberal", "submissive"], "গ", ""),
 (27, E, "Pronoun", "Pick the correct part to fill in the gap of the following sentence : Each of the sons followed — father's trade.", ["their", "her", "whose", "his"], "ঘ", ""),
 (28, E, "Subject-Verb Agreement", "'Subject-Verb Agreement' refers to —", ["person only", "number, person and gender", "number and person", "number only"], "গ", ""),
 (29, E, "Sentence Correction", "The only error in the sentence \"One of the recommendation made by the committee was accepted by the authorities\" is —", ["recommendation", "was", "accepted by", "committee"], "ক", "", "One of the-এর পর plural noun: recommendations।"),
 (30, E, "Articles", "'The French' refers to —", ["the French people", "the French language", "the French manners", "the French society"], "ক", ""),
 (31, E, "Vocabulary", "If a person cannot stop taking drugs, he or she is —", ["attached to them", "committed to them", "addicted to them", "devoted to them"], "গ", ""),
 (32, E, "Vocabulary", "The word 'officialese' means —", ["plural number of official", "language used in offices", "plural number of office", "vague expressions"], "খ", ""),
 (33, E, "Vocabulary", "The verb 'succumb' means —", ["achieve", "submit", "win", "conquer"], "খ", ""),
 (34, E, "Right Form of Verb", "Fill in the blank with the appropriate part :— We look forward — a response from you.", ["to receiving", "to receive", "in receiving", "for receiving"], "ক", ""),
 (35, E, EL, "If a part of a speech or writing breaks the theme, it is called—", ["pomposity", "digression", "exaggeration", "anti-climax"], "খ", ""),
 (36, E, "Idioms & Phrases", "The expression 'take into account' means —", ["count numbers", "consider", "think seriously", "asses"], "খ", ""),
 (37, E, "Translations", "Choose the best translation of 'কর্তৃপক্ষ তাকে তিরস্কার করলো' from the alternatives below—", ["The authorities criticised him.", "The authorities took him to book.", "The authorities gave reins to him.", "The authorities took him to task."], "ঘ", ""),
 (38, E, "Vocabulary", "\"Such claim needs to be tested empirically\" suggest that—", ["The test should be based on assumption.", "The test should be based on idea.", "The test should be based on experience.", "The test should be based on calculation."], "গ", ""),
 (39, E, "Idioms & Phrases", "The idiom \"put up with\" means —", ["stay together", "tolerate", "keep trust", "protect"], "খ", ""),
 (40, E, "Sentence Correction", "In many ways, riding a bicycle is similar to —", ["driving a car", "when one drives a car", "the driving of a car", "when we drive a car"], "ক", "", "বইয়ের উত্তর-কী 'ক'; ব্যাখ্যা: riding-এর সাথে মিল রেখে driving।"),
 (42, B, "ভূপ্রকৃতি ও নদনদী", "পূর্বাশা দ্বীপের অপর নাম কি?", ["নিঝুম দ্বীপ", "সন্দ্বীপ", "দক্ষিণ তালপট্টি", "কুতুবদিয়া"], "গ", ""),
 (43, B, "মুক্তিযুদ্ধ", "মুজিবনগর কোন জেলায় অবস্থিত?", ["যশোর", "কুষ্টিয়া", "মেহেরপুর", "চুয়াডাঙ্গা"], "গ", ""),
 (44, B, "পর্যটন", "বাংলাদেশের সেন্টমার্টিন দ্বীপ কোন জেলায়?", ["ভোলা", "নোয়াখালী", "চট্টগ্রাম", "কক্সবাজার"], "ঘ", ""),
 (45, B, "বাংলাদেশের অর্থনীতি", "বাংলাদেশের সর্বাধিক বৈদেশিক মুদ্রা অর্জনকারী বিষয় কি?", ["প্রবাসী শ্রমিক", "পাট", "রেডিমেড গার্মেন্টস", "চামড়া"], "গ", ""),
 (46, B, "সংস্কৃতি ও ঐতিহ্য", "'শালবন বিহার' কোথায়?", ["গাজীপুর", "মধুপুর", "রাজবাড়ী", "কুমিল্লার ময়নামতি পাহাড়ের পাশে"], "ঘ", ""),
 (47, B, "সংস্কৃতি ও ঐতিহ্য", "'সাবাস বাংলাদেশ' ভাস্কর্যটি কোথায় অবস্থিত?", ["টিএসসি মোড়ে", "ঢাকা বিশ্ববিদ্যালয়ে", "রেসকোর্স ময়দানে", "রাজশাহী বিশ্ববিদ্যালয়ে"], "ঘ", "", "স্থপতি নিতুন কুণ্ডু।"),
 (48, B, "খেলাধুলা", "এশিয়া কাপ ক্রিকেট, ২০১২ কোন স্টেডিয়ামে অনুষ্ঠিত হয়?", ["বঙ্গবন্ধু জাতীয় স্টেডিয়াম", "শেরে বাংলা জাতীয় স্টেডিয়াম", "বাংলাদেশ আর্মি স্টেডিয়াম", "রাজশাহী স্টেডিয়াম"], "খ", ""),
]
# RESUME: Q49 onward — next page to read: 141
