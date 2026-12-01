# شارو اے آئی اسٹوڈیو — مکمل اردو سیٹ اپ اور استعمال کی گائیڈ

**Sharu AI Studio** ایک جدید اینڈرائیڈ AI ایجنٹ ایپ ہے جو **انگلش**، **اردو** اور **رومن اردو** تینوں زبانوں کو سمجھتی ہے اور مرحلہ وار ٹاسک مکمل کرتی ہے۔

---

## 1. ایپ کی اہم خصوصیات

- **ایجنٹ ڈیش بورڈ (Home / ہوم)**: نیا ٹاسک شروع کریں، مائیکروفون سے وائس ٹاسک دیں، جاری ٹاسک کو **Pause / Resume / Stop** کریں، اور ورک اسپیس فائلز دیکھیں۔
- **ایجنٹ چیٹ (Agent / ایجنٹ)**: ایجنٹ سے بات چیت کریں، وضاحتی سوالات کا جواب دیں، اور **Voice Mode** یا **Auto TTS** آن کریں۔
- **ٹاسک ہسٹری (Tasks / ٹاسکس)**: تمام ٹاسکس کی پروگریس (0% تا 100%)، وقت، مراحل اور مکمل رپورٹس دیکھیں، یا کسی بھی ٹاسک پر کلک کر کے تفصیلی رپورٹ کھولیں۔
- **ورک اسپیس (Files / فائلز)**: نئی فائل بنائیں، موبائل سے فائل اپ لوڈ کریں، محفوظ (Protected) فائلز کو اجازت کے بعد ایڈٹ یا ڈیلیٹ کریں، اور رپورٹ شیئر/ایکسپورٹ کریں۔
- **ٹولز (Tools / ٹولز)**: مقامی ٹولز (File Analysis, Document Creation, Data Analysis, Code Review, Project Management, Summarization) فعال ہیں، جبکہ بیرونی API والے ٹولز کنفیگر ہونے تک `"Tool not configured yet."` دکھاتے ہیں۔
- **حفاظتی کنٹرول (Safety Gate)**: اہم فائلز حذف کرنے، ای میل بھیجنے، پبلش کرنے یا اکاؤنٹ سیٹنگز بدلنے سے پہلے ایپ آپ سے واضح اجازت طلب کرتی ہے۔

---

## 2. AI ماڈل اور API کنفیگریشن (سیٹ اپ)

1. **لائیو Gemini AI کے لیے**: AI Studio اینڈرائیڈ ایپس میں Gemini استعمال کرنے کے لیے **Firebase (Firebase AI Logic)** درکار ہوتا ہے۔ فی الحال Firebase فعال نہ ہونے کی وجہ سے کلاؤڈ AI جوابات واضح **Sample Mode** میں آتے ہیں۔
2. **کسٹم بیک اینڈ (HTTPS Proxy) کے لیے**:
   - **Settings → AI Model Connection** میں جائیں۔
   - اپنا محفوظ `https://` بیک اینڈ URL درج کریں اور **Test Connection** دبائیں۔
   - اپنی خفیہ API Keys صرف بیک اینڈ سرور یا AI Studio **Secrets** میں رکھیں، ایپ کے کوڈ میں کبھی نہ لکھیں (`.env.example` میں صرف نمونے کے نام موجود ہیں)۔
3. **وائس ایجنٹ (Urdu Voice Input / TTS)**:
   - مائیکروفون بٹن دبانے پر `RECORD_AUDIO` کی اجازت دیں۔
   - اردو آواز کے لیے اینڈرائیڈ ڈیوائس پر Google Speech Services اور Urdu (`ur-PK`) TTS پیک انسٹال ہونا ضروری ہے۔

---

## 3. ڈیٹا بیس (Room SQLite)

ایپ میں مقامی ڈیٹا محفوظ رکھنے کے لیے **`sharu_ai_studio.db`** استعمال ہوتی ہے جس میں 7 ٹیبلز ہیں:
- `user_accounts` (صارف پروفائل)
- `agent_tasks` (ٹاسکس اور مراحل)
- `chat_messages` (چیٹ ہسٹری)
- `session_memory` (موجودہ ٹاسک کا سیاق و سباق)
- `workspace_files` (فائل ریکارڈ)
- `tool_configs` (ٹول پرمیشنز اور اسٹیٹس)
- `agent_settings` (زبان، سیفٹی اور ماڈل سیٹنگز)

آپ **Settings → Clear Task History & Session Memory** سے کسی بھی وقت ہسٹری اور سیشن میموری صاف کر سکتے ہیں۔

---

## 4. سورس کوڈ ایکسپورٹ اور APK بنانے کا طریقہ

1. **AI Studio سے ایکسپورٹ**:
   - AI Studio کے **Settings** مینیو سے **Export as ZIP** منتخب کریں (اور محفوظ کرتے وقت فائل کا نام `Sharu_AI_Studio_Final.zip` رکھ دیں) یا **Push to GitHub** استعمال کریں۔
2. **Android Studio میں APK بنانا**:
   - ZIP ان زپ کر کے **Android Studio** میں کھولیں۔
   - ٹیسٹنگ APK کے لیے: **Build → Build Bundle(s) / APK(s) → Build APK(s)** (`app/build/outputs/apk/debug/app-debug.apk`)۔
   - ٹرمینل کمانڈ: `./gradlew :app:assembleDebug` یا `gradle :app:assembleDebug`۔
   - فون پر انسٹال کرنے کے لیے: `adb install -r app/build/outputs/apk/debug/app-debug.apk` یا APK فون میں کاپی کر کے انسٹال کریں۔
