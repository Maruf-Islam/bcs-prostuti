# বিসিএস প্রস্তুতি

বিসিএস প্রিলিমিনারির (২০০ নম্বর, ১০ বিষয়) জন্য ব্যক্তিগত, সম্পূর্ণ অফলাইন অ্যান্ড্রয়েড অ্যাপ।
মূল লক্ষ্য একটাই: **প্রতিদিনের রুটিন ধরে রাখা আর দিনের সব কাজ শেষ করা।**

## অ্যাপ কী করে
- **আজ** — খুললেই আজকের চেকলিস্ট: আগে করুন → বকেয়া → আবশ্যিক → অন্যান্য। এক ট্যাপে টিক।
  "আজ ১৪টির মধ্যে ৭টি শেষ" আর অগ্রগতির রিং।
- **আবশ্যিক (প্রতিদিন):** ৫টি নতুন ইংরেজি শব্দ (অর্থ, সমার্থক, বিপরীত); ৩টি মুখস্থ টপিক (সমাস, সন্ধি, বাগধারা…
  রাউন্ড-রবিনে) — প্রতিটিতে ৫–১০টি আইটেম + নিজেকে যাচাই; একটি ইংরেজি গ্রামার টপিক; সাহিত্যের একটি যুগ
  (বাংলা ও ইংরেজি পালাক্রমে)।
- **অন্যান্য:** বাংলাদেশ বিষয়াবলির একটি অধ্যায় এবং বাকি বিষয়গুলোর একটি করে অধ্যায় ("প্রতিদিন কয়টি বিষয়" সেটিং)।
  টিক দিলে তবেই পরের অধ্যায় আসে।
- **বকেয়া:** টিক না দেওয়া কাজ পরদিন ওপরে চলে যায় — ১ দিন হলুদ, ২ দিন কমলা, ৩+ দিন লাল ও স্থায়ী নোটিফিকেশন।
  কাজ জমে পাহাড় হয় না: একই বিষয়ের পুরনো কাজ শেষ না হলে নতুন আসে না।
- **নোটিফিকেশন:** সকাল ৭টা ("আজকের টাস্ক: ১৪টি"), বিকেল ৩টা ও রাত ৯টা (শুধু কিছু বাকি থাকলে, নাম ধরে)।
- **দিনের হিসাব:** রাতে ছোট কার্ড — কী হলো, কী কালকে যাবে, আর "কাল কোনটা আগে করবেন?"
- **অগ্রগতি:** "শেষ ৭ দিনের মধ্যে ৫ দিন" ধারাবাহিকতা, এক দিন বাদ পড়লেও ধারা ভাঙে না, মাসিক ক্যালেন্ডার,
  বিষয়ভিত্তিক অধ্যায়।
- **সেটিংস:** পরীক্ষার তারিখ (কাউন্টডাউন), নোটিফিকেশনের সময়, প্রতিদিনের পরিমাণ, থিম, ব্যাকআপ/রিস্টোর।
- পরের ধাপে: বই থেকে কনটেন্ট (ফেজ ২), পরীক্ষা (৩), দিনে ২৪টি MCQ + ভুল প্রশ্ন ব্যাংক (৪), হোম-স্ক্রিন উইজেট (৫) …

## প্রথমবার সেটআপ (Arch Linux)
```bash
sudo pacman -S --needed jdk21-openjdk android-tools android-udev github-cli
sudo usermod -aG adbusers $USER          # লগআউট/লগইন করার পর কাজ করবে
# Android SDK: ~/Android/Sdk/cmdline-tools/latest (scripts নিজেরাই খুঁজে নেয়)
gh auth login                            # একবার, GitHub-এ আপলোডের জন্য
```
ফোনে: সেটিংস → About phone → Build number-এ ৭ বার ট্যাপ → Developer options → **USB debugging** চালু।
USB লাগিয়ে "Allow USB debugging?"-এ Always allow দিন। তারপর `adb devices`-এ ফোন দেখা যাবে।

অ্যাপ ইনস্টলের পর ফোনে: **সেটিংস → সেটআপ চেকলিস্ট**-এর তিনটাই ✓ করুন (নোটিফিকেশন, সঠিক সময়ে অ্যালার্ম,
ব্যাটারি অপ্টিমাইজেশন বন্ধ)। Xiaomi/Realme/Oppo হলে Autostart চালু ও ব্যাটারি "No restrictions",
Samsung হলে "Never sleeping apps"-এ যোগ করুন — নইলে নোটিফিকেশন বন্ধ হয়ে যেতে পারে।

## বিল্ড, ইনস্টল, আপডেট
| কাজ | কমান্ড |
|---|---|
| বিল্ড | `scripts/build.sh` |
| টেস্ট | `scripts/test.sh` |
| ইনস্টল (আগে ব্যাকআপ নেয়) | `scripts/install.sh` |
| **আপডেট — সব এক কমান্ডে** | `scripts/update.sh` |
| ব্যাকআপ / রিস্টোর | `scripts/backup.sh` / `scripts/restore.sh backups/<file>.json` |
| পুরনো সংস্করণে ফেরা | `scripts/rollback.sh v1.3` |
| কনটেন্ট ফোনে পাঠানো | `scripts/push-content.sh` |
| কনটেন্ট যাচাই | `scripts/validate.py` |

`update.sh` ক্রমানুসারে করে: ফোন থেকে ব্যাকআপ → টেস্ট → সংস্করণ বাড়ানো → বিল্ড → ইনস্টল (USB বা Wi-Fi) →
অ্যাপ চালু হচ্ছে কিনা যাচাই → git commit + tag → GitHub-এ push + Release (APK সহ)।
সাধারণ নিয়ম: "Claude, X বদলাও" → `scripts/update.sh`।

### কেবল ছাড়া (Wi-Fi) ইনস্টল
ফোন ও ল্যাপটপ একই Wi-Fi-তে থাকলে: ফোনে Developer options → **Wireless debugging** চালু →
"Pair device with pairing code"।
```bash
scripts/wifi.sh pair 192.168.0.105:37123 123456     # পেয়ারিং স্ক্রিনের IP:port আর কোড (একবারই)
scripts/wifi.sh connect 192.168.0.105:41234         # Wireless debugging স্ক্রিনের IP:port
```
ঠিকানাটা সেভ থাকে; এরপর `update.sh` নিজেই Wi-Fi-তে যুক্ত হয়। ফোন রিস্টার্ট হলে port বদলায় — আবার `connect` দিন।

### GitHub থেকে সরাসরি ইনস্টল
প্রতিটি সংস্করণের APK থাকে রিপোর **Releases**-এ। ফোনের ব্রাউজারে খুলে APK ডাউনলোড করে ইনস্টল করুন।

## কনটেন্ট
সব কনটেন্ট `content/`-এ JSON/CSV হিসেবে থাকে, কোডে নয়। নিজের শব্দের তালিকা দিতে
`content/vocab/words.csv` বানান (হেডার: `word,meaning_bn,synonyms,antonyms`; একাধিক শব্দ `;` দিয়ে আলাদা)।
তারপর `scripts/update.sh`। অথবা ফোনে সেটিংস → কনটেন্ট → ফাইল থেকে ইমপোর্ট।
ফরম্যাট ও নিয়মের পুরো বিবরণ `CLAUDE.md`-তে। বই/PDF কখনো GitHub-এ যায় না।

## ফাইলগুলো
- `CLAUDE.md` — কোড, ডেটা স্কিমা, কনটেন্টের নিয়ম (Claude Code-এর জন্য)
- `DECISIONS.md` — অস্পষ্ট জায়গায় নেওয়া সিদ্ধান্ত
- `CHANGELOG.md` — প্রতিটি সংস্করণে কী বদলেছে
- `content/INGEST_LOG.md`, `content/REVIEW.md` — কনটেন্ট যোগের খাতা ও যাচাইয়ের তালিকা
- ফন্ট: Tiro Bangla ও Hind Siliguri (SIL Open Font License, `docs/fonts/`)

## Updates for friends (English)
The app can update itself and its shared content from a **public** GitHub repo (the code repo stays private).
1. One-time: `gh repo create Maruf-Islam/bcs-prostuti-updates --public --description "BCS Prostuti shared content and app releases" --add-readme`
2. After `scripts/update.sh`: `scripts/publish_public.sh` — mirrors the shareable `content/` (never `content/mistakes/`), writes
   `manifest.json` with SHA-256 hashes, pushes, and attaches the APK to a release.
3. On any phone: Settings → Updates & Sync → "Sync Content Now" / "Download & Update". Each user's mistakes, entries,
   progress, note answers and settings stay on their phone.

## Community library: notes, quotes and imported MCQs everyone adds (English)
Uploads need a small free database (GitHub can't take uploads without a secret token inside the app):
1. Sign in at https://supabase.com (GitHub login works) → New project (free plan, any region near Bangladesh, e.g. Singapore).
2. SQL Editor → New query → paste `scripts/community/supabase.sql` → Run (projects set up before the MCQ table also run
   `scripts/community/supabase_questions.sql`).
3. Project Settings → API Keys → copy the **Project URL** and the **publishable** (or legacy `anon`) key — both are public
   by design; the SQL only allows reading and adding rows.
4. Put them in `content/config.json` → `"community": {"url": "https://<ref>.supabase.co", "key": "<key>"}`, raise `"version"`,
   then `scripts/update.sh` (and `scripts/publish_public.sh` so friends' apps get the new config).
After that, a note imported or a quote added on any phone reaches everyone within ~6 hours (or at once with "Sync Content
Now"); the same note file or quote is refused the second time with "already exists". Delete spam in Supabase → Table Editor.

