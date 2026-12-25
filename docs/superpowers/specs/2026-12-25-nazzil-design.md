# وثيقة تصميم تطبيق «نزّل» (Nazzil)

> التاريخ: 2026-12-25 · الحالة: معتمد للتنفيذ · الإصدار: 1.0.0

## 1. الرؤية

**«نزّل»** واجهة أندرويد عربية أنيقة لمحرّك `yt-dlp`: لصق رابط، فهم المطلوب، ثم الحصول على الملف بأفضل جودة ممكنة — دون أن يرى المستخدم طرفية أو أوامر. تحت السطح يحتفظ التطبيق بعمق `yt-dlp` كاملاً: اختيار التنسيقات، الترجمات، SponsorBlock، القوائم، الأرشيف، تحديد الأجزاء، الشبكة والأداء.

- **الشعار:** «من رابط… إلى ملفك.»
- **الاسم:** نزّل / Nazzil — الحزمة `com.saqr.nazzil`.
- **مبدأ التصميم:** بسيط في الوجه، غني في التفاصيل. الإعدادات المتقدمة موجودة لكنها لا تعترض الطريق الافتراضي.

## 2. الأهداف وغير الأهداف

### أهداف
1. تنزيل الفيديو والصوت من الروابط المدعومة في `yt-dlp` (أكثر من 1000 موقع) بجودة قابلة للاختيار.
2. واجهة عربية RTL افتراضية + إنجليزية، Material 3، بهوية بصرية مميزة.
3. تغطية عملية لمزايا `yt-dlp` الأكثر قيمة عبر واجهة عربية مبسطة.
4. قائمة تنزيلات دائمة مع إيقاف مؤقت/استئناف/إعادة محاولة وسجل أخطاء مفهوم.
5. تشغيل محلي بالكامل: بلا حسابات، بلا خادم، بلا تتبّع، بلا إعلانات.
6. تحديث محرك `yt-dlp` من داخل التطبيق مع تحقق واسترجاع آمن.
7. جودة هندسية: منطق نقي مغطى باختبارات JVM، بناء قابل للتكرار، توثيق واضح.

### غير أهداف (الإصدار 1.0)
- iOS أو سطح مكتب.
- تنزيل ملفات محمية بـ DRM أو تجاوز قيود مدفوعة.
- مزامنة سحابية أو حسابات.
- تنزيل مباشر إلى بطاقة SD خارجية أو مجلدات خارج `Download/` العام (قيد أندرويد الحديث).
- معالجة دفعات ضخمة من قوائم التشغيل (>100 عنصر في شاشة التحليل)؛ «كل القائمة» تعمل رغم ذلك على كامل القائمة.
- محرّر قوائم انتظار متقدّم (إعادة ترتيب يدوي) أو جدولة زمنية.
- بث مباشر/تسجيل بث حي غير مضمون (يتبع دعم `yt-dlp`).

## 3. القيود والافتراضات

- **أندرويد:** `minSdk 26`، `compileSdk/targetSdk 36`، Kotlin 2.2.10، AGP 9.3.1، JVM 17.
- **المحرك:** `io.github.junkfood02.youtubedl-android` 0.18.1 (`library`, `ffmpeg`, `aria2c`) من Maven Central؛ يتضمن Python 3.12، `yt-dlp` 2025.11.12 مدمجاً، FFmpeg، QuickJS، aria2c.
- **الكتابة:** الحفظ داخل `Download/<مجلد فرعي>` العام (افتراضياً `Download/Nazzil`). يتطلب `WRITE_EXTERNAL_STORAGE` على API 26–28 فقط، و`requestLegacyExternalStorage` على API 29، و`extractNativeLibs=true` + `useLegacyPackaging=true` للمحرك.
- **الترخيص:** youtubedl-android و FFmpeg برخص GPL؛ التطبيق يُنشر تحت GPL-3.0 مع ملف `NOTICE` وإشعارات الطرف الثالث.
- **الجهاز المستهدف للاختبار:** محاكي API 35 x86_64 (AVD `sakina_api35`)؛ تُبنى حزم ABI منفصلة لكل معمارية.
- **قيود عملية:** قد ترفض يوتيوب الطلبات من عناوين IP معينة (bot check)؛ يُختبر النجاح على مصادر بديلة موثوقة عند الحاجة، ويبقى تصنيف الخطأ واضحاً للمستخدم.
- **لا شبكة إلا للتنزيل/التحليل/تحديث المحرك**؛ لا اتصال بأي خدمة تابعة لنا.

## 4. القرارات التقنية

| المجال | القرار | السبب |
|---|---|---|
| الواجهة | Jetpack Compose + Material 3، نشاط واحد `AppCompatActivity` | حداثة، RTL أصلي، تحكم كامل بالهوية، دعم locales لكل تطبيق |
| المحرك | `youtubedl-android` 0.18.1 | يحزم Python + yt-dlp + FFmpeg + QuickJS + aria2c كـ AAR جاهزة؛ البديل (تضمين Python يدوياً) عبء ضخم |
| التحليل | `execute` مع `-J --flat-playlist` وتحليل JSON بأنفسنا | `getInfo` في المكتبة محدود ولا يدعم القوائم |
| التخزين | `SQLiteOpenHelper` + `SharedPreferences` | صفر تبعيات إضافية، كافٍ تماماً لحجم البيانات |
| التنزيل | `DownloadService` أمامية من نوع `dataSync` + طابور coroutines | استمرار التنزيل عند إخفاء التطبيق، إشعار تقدم، تحكم بالإيقاف/الاستئناف |
| التنقل | حالة في `MainViewModel` (تابات + شاشات كاملة) | بلا مكتبة تنقل؛ أقل تعقيداً وأسرع |
| JSON | `kotlinx.serialization` 1.9.0 (يُختبر توافقه مع AGP 9؛ البديل تحليل `JsonElement` يدوياً) | كود أنظف؛ البديل جاهز |
| الصور | Coil 2.7.0 | تحميل صور مصغرة مع تخزين مؤقت |
| اللغة | عربية افتراضية ثم إنجليزية عبر `AppCompatDelegate.setApplicationLocales` | تبديل فوري دون إعادة تشغيل يدوية |
| الخطوط | Alexandria (عناوين) + IBM Plex Sans Arabic (نصوص) | هوية عربية حديثة، رخصة OFL |

### لماذا لا Room/Hilt/WorkManager/Navigation/DataStore؟
الحالة كلها في الذاكرة عبر `StateFlow` ومصدر حقيقة واحد (SQLite/SharedPreferences)؛ الطابور يعمل داخل خدمة أمامية. إضافة هذه المكتبات تزيد زمن البناء وحجم التطبيق بلا مكسب ملموس.

## 5. تجربة المستخدم

### 5.1 خريطة التنقل
- **البداية:** شاشة تهيئة المحرك (الشعار + المرحلة + رسالة خطأ وإعادة محاولة عند الفشل). بعد الجاهزية → الرئيسية.
- **التبويبات الثلاثة:** الرئيسية · التنزيلات · الإعدادات.
- **شاشات كاملة:** التحليل/التفاصيل، الخيارات المتقدمة.
- **أوراق سفلية/حوارات:** اختيار التنسيق، سجل المهمة، تأكيد الحذف.
- **استقبال المشاركة:** `ACTION_SEND` نص/رابط → الرئيسية مع تعبئة الحقل تلقائياً.
- زر الرجوع النظامي: يغلق الشاشة الكاملة/الورقة، ثم يعود لتبويب الرئيسية.

### 5.2 الرئيسية
- ترويسة: علامة «نزّل» + شارة حالة المحرك (مثال: `yt-dlp 2025.11.12`).
- عنوان تحريري كبير: «من رابط… إلى ملفك.» ونص مساند قصير.
- بطاقة الإدخال: حقل رابط متعدد الأسطر، زر لصق يقرأ الحافظة عند اللمس فقط، زر مسح.
- زر رئيسي كبير: «تحليل الرابط». تحقق فوري من الرابط مع رسالة خطأ عربية.
- شريط ثقة: يدعم +1000 موقع · ترجمات · SponsorBlock · يعمل محلياً.
- بطاقة مصغرة لتنزيل نشط (عنوان + تقدم + انتقال للتنزيلات) إن وُجد.
- «آخر ما نزّلته»: آخر 3 مهام مكتملة (فتح/مشاركة سريعة) أو حالة فراغ أنيقة.
- ملاحظة خصوصية: «ملفاتك تبقى على جهازك».

### 5.3 شاشة التحليل/التفاصيل
- حالة تحميل: هيكل عظمي (Skeleton) مع رسالة «جارٍ فحص الرابط…».
- خطأ: أيقونة، رسالة عربية ودّية، زر «إعادة المحاولة»، وتفاصيل تقنية قابلة للتوسيع.
- بطاقة وسائط: صورة مصغرة، شارات (المدة، بث مباشر، المصدر)، العنوان، القناة، المشاهدات، تاريخ النشر.
- **قائمة تشغيل:** شارة «قائمة تشغيل • N عنصر» (N = عدد العناصر المتاحة من التحليل حتى 100)، وضع التنزيل: الكل / الحالية فقط (إن وُجد `v=` مع `list=`) / المحددة. المحددة تعرض حتى 100 عنصر مع مربعات اختيار وتحديد الكل/إلغاء. زر التنزيل يتطلب عنصراً واحداً على الأقل.
- **الجودة:** شرائح Presets: الأفضل، 1080p، 720p، 480p، MP3، M4A، مخصص. لكل شريحة وصف مختصر. اختيار «مخصص» يفتح قائمة التنسيقات (أو يعرض الصف المحدد).
- **ورقة التنسيقات:** مرشحات الكل/فيديو/صوت فقط، صف «تلقائي» (يعيد للمخطط المختار)، ثم صفوف منسدلة/مرتبة: الدقة، الصيغة، FPS، الترميز، الحجم التقريبي، وسم «فيديو فقط» أو «مع صوت». اختيار صف = `CUSTOM` + `selectedFormatId`، ومسح أي تعبير مخصص.
- **الملخص:** صف «الخيارات المتقدمة» يلخّص ما هو مفعّل (مثال: «MP4 · ترجمة مدمجة · SponsorBlock») وزر «تخصيص» يفتح شاشة الخيارات.
- **شريط سفلي ثابت:** زر «تنزيل الآن». عند الضغط: طلب أذونات الإشعارات (API 33+) والتخزين (API 26–28 فقط)؛ رفض التخزين يمنع الإضافة ويعرض تنبيهاً، رفض الإشعارات لا يمنع. ثم إنشاء المهمة → بدء الخدمة → الانتقال للتنزيلات.

### 5.4 شاشة الخيارات المتقدمة
تُحفظ الحالة في `MainViewModel` (تبقى عند الرجوع من الشاشة)، «إعادة تعيين» تعيد الافتراضيات، «تم» تعود للتحليل.

1. **الصوت والصورة:** حاوية الدمج (تلقائي/MP4/MKV/WEBM، افتراضي MP4)، إعادة ترميز الفيديو (بلا/MP4/MKV/WEBM)، استخراج الصوت (مفتاح) + صيغة (MP3/M4A/Opus/FLAC/WAV/الأفضل) + جودة 0–10، تعبير تنسيق مخصص.
2. **الترجمة:** كتابة الترجمات، الترجمات التلقائية، اللغات (افتراضي `ar,en`)، دمج الترجمة (يفعّل كتابتها أيضاً)، تحويل الصيغة (بلا/SRT/VTT/ASS/LRC).
3. **الصورة والبيانات:** كتابة الصورة المصغرة، دمجها، دمج البيانات الوصفية، كتابة JSON للمعلومات، دمج الفصول، تقسيم الفصول.
4. **SponsorBlock:** بلا/تعليم/حذف + فئات: sponsor، selfpromo، interaction، intro، outro، music_offtopic، preview، filler (افتراضي: sponsor, selfpromo, interaction).
5. **القائمة والملفات:** مجلد لكل قائمة تشغيل، عكس القائمة، أرشيف التنزيل (`filesDir/archive.txt`)، عدم الاستبدال (افتراضي مفعّل)، أسماء ملفات آمنة، قالب اسم الملف (افتراضي `%(title)s [%(id)s].%(ext)s`؛ يُنظّف من الشرطة المائلة الابتدائية و`..`).
6. **الشبكة والأداء:** مقاطع التنزيل (مثال `*00:00:10-00:00:30`)، الحد الأقصى للحجم بالميغابايت، الأجزاء المتوازية، حد السرعة (KiB/s)، المحاولات (افتراضي 10)، وسيط HTTP، aria2c، استخدام ملف الكوكيز إن وُجد، وسائط إضافية خام (تُقسَّم بقواعد quoting/backslash وتُمرَّر كوسائط مباشرة، بلا shell).

### 5.5 شاشة التنزيلات
- ترويسة «التنزيلات» + شرائح تصفية: الكل / قيد التنزيل / مكتمل / يحتاج انتباه (فشل + موقوف).
- بطاقة المهمة: صورة مصغرة، العنوان، القناة، شريحة الجودة، الحالة، شريط تقدم متحرك، السرعة/الوقت المتبقي، العنصر X من Y للقوائم.
- الإجراءات حسب الحالة:
  - `QUEUED`: إلغاء (إزالة)، إزالة من السجل.
  - `DOWNLOADING` / `PROCESSING`: إيقاف مؤقت.
  - `PAUSED`: استئناف، إزالة.
  - `FAILED`: سجل، إعادة المحاولة، إزالة.
  - `COMPLETED`: فتح (FileProvider + MIME)، مشاركة، «حذف الملف» (للمهام الفردية غير القائمة فقط، مع تأكيد وفحص المسار)، إزالة من السجل، نسخ مسار المجلد.
- حوار السجل: نص أحادي المسافة، قابل للتمرير والنسخ، يعرض الخطأ الخام.
- حالة فراغ محفزة للعودة للرئيسية.

### 5.6 الإعدادات
- **المظهر:** النظام/فاتح/داكن.
- **اللغة:** العربية/English (يعيد إنشاء الواجهة فوراً).
- **مجلد الحفظ:** داخل التنزيلات: `Nazzil` (افتراضي)، `Nazzil/Video`، `Nazzil/Audio`، أو مخصص (اسم مجلد آمن فقط، بلا `/` أو `..`). عرض المسار الكامل.
- **التنزيلات:** أقصى عدد تنزيلات متزامنة (1/2/3، افتراضي 2).
- **القالب الافتراضي لاسم الملف.**
- **المحرك:** الإصدار الحالي، قناة التحديث (stable/nightly/master)، زر «تحديث المحرك» (معطّل أثناء وجود تنزيل نشط)، مؤشر تقدّم، نتيجة واضحة، ملاحظة أن التحديث يشمل `yt-dlp` فقط. التحقق من الإصدار بعد التحديث والاسترجاع عند الفشل.
- **الكوكيز:** اختيار `cookies.txt` عبر SAF (OpenDocument)، نسخه إلى `noBackupFilesDir/cookies.txt` مع حفظ اسمه المعروض، مسحه، وتحذير قانوني («استخدم ملفاتك فقط وبما لا يخالف شروط المواقع»).
- **حول والتراخيص:** الإصدار، GPL-3.0، yt-dlp (Unlicense)، youtubedl-android (GPL-3.0)، FFmpeg، Python، الخطوط (OFL)، إخلاء مسؤولية حقوق النشر وشروط الخدمة، وأن التطبيق غير تابع لأي منصة.

## 6. البنية المعمارية

```
┌──────────────────────────── Compose UI ────────────────────────────┐
│ NazzilRoot · Home · Analyze · Options · Downloads · Settings        │
└───────────────▲───────────────────────────────────┬────────────────┘
                │ UiState (StateFlow)               │ intents
┌───────────────┴───────────────────────────────────▼────────────────┐
│ MainViewModel (Nav, AnalysisState, DraftOptions, EngineUpdateState) │
└───────┬───────────────────────┬────────────────────────┬───────────┘
        │                       │                        │
┌───────▼────────┐     ┌────────▼────────┐      ┌────────▼─────────┐
│ EngineManager  │     │ TaskStore       │      │ SettingsRepository│
│ init/analyze/  │     │ SQLite + cache  │      │ SharedPreferences │
│ update/run/cancel│    │ StateFlow<Tasks>│      │ StateFlow<Settings>│
└───────┬────────┘     └────────▲────────┘      └──────────────────┘
        │ youtube-dl-android     │ updates
┌───────▼────────────────────────┴───────────────────────────────────┐
│ DownloadService (FGS dataSync) · طابور coroutines · إشعار · ماسح وسائط│
└────────────────────────────────────────────────────────────────────┘

منطق نقي (JVM unit tests): UrlInput · ArgTokenizer · FormatCatalog ·
DownloadArgsBuilder · YtDlpOutputParser · ErrorClassifier
```

### 6.1 الحزم والملفات
- `com.saqr.nazzil`: `NazzilApp.kt` (Application + نشره لـ AppContainer + قناة الإشعارات)، `MainActivity.kt` (edge-to-edge، استقبال intent، Compose).
- `di/AppContainer.kt`: تجميع التبعيات (Singleton يدوي).
- `data/`: `SettingsRepository`, `DownloadTask`, `TaskStore`, `AppDatabase` (SQLiteOpenHelper).
- `engine/`: `EngineManager`, `MediaInfo`, `FormatCatalog`, `DownloadArgsBuilder`, `ArgTokenizer`, `UrlInput`, `YtDlpOutputParser`, `ErrorClassifier`, `FormatOutput` (نتائج التحليل).
- `downloads/`: `DownloadService`, `DownloadNotifications`.
- `ui/`: `MainViewModel`, `NazzilRoot`, `theme/`, `components/`, `screens/`, `util/`.
- `res/`: `values/strings.xml` (إنجليزي) و`values-ar/strings.xml` (عربي)، ألوان/ثيم XML لأيقونة الإطلاق وشاشة البداية، `font/`، `drawable/` (أيقونة تكيفية + شعار)، `xml/file_paths.xml`, `xml/locales_config.xml`, `xml/network_security_config.xml`.

### 6.2 الحالة والتدفقات
- `AppContainer` مملوك لـ `NazzilApp`؛ `NazzilRoot` ينشئ `MainViewModel` عبر factory ويطلق `engine.initialize()`.
- `MainViewModel`:
  - `nav: StateFlow/NavState` (tab + screen stack بسيط: Analyze/Options).
  - `homeUrl`, `analysis: AnalysisState` (Idle/Loading/Success/Failed).
  - `draft: DownloadOptions` + `draftUrl/isPlaylistUrl/currentEntry`.
  - `tasks: StateFlow<List<DownloadTask>>` من `TaskStore`.
  - `settings: StateFlow<AppSettings>`.
  - `engineState`, `updateState`.
  - أحداث: `analyze()`, `retryAnalyze()`, `openOptions()`, `applyOptions()`, `selectPreset()`, `selectFormat()`, `setPlaylistMode()`, `toggleEntry()`, `enqueueAndStart()`, `cancel/retry/pause/resume/removeTask()`, `deleteFile()`, `updateEngine()`, `pickCookies(uri)`, `setLanguage()`, `setTheme()`, etc.
- `MainViewModel` لا يلمس Android Views؛ سياق التطبيق فقط عبر `AndroidViewModel`/`AppContainer`.

### 6.3 نموذج الخيارات وقواعد بناء الوسائط
- `DownloadOptions` (قيم افتراضية): `quality=BEST`, `container=MP4`, `recode=NONE`, `extractAudio=false`, `audioFormat=MP3`, `audioQuality=0`, `subLangs="ar,en"`, `sponsorMode=OFF`, `sponsorCategories=[sponsor,selfpromo,interaction]`, `playlistMode=NONE`, `noOverwrites=true`, `outputTemplate="%(title)s [%(id)s].%(ext)s"`, `retries=10`, إلخ.
- **اختيار التنسيق (Selector):**
  1. إن وُجد `customFormatExpr` غير فارغ → هو.
  2. وإلا إن كان `extractAudio` أو مخطط الصوت MP3/M4A → `selectedFormatId ?: "bestaudio/best"`.
  3. وإلا حسب المخطط: `BEST → bestvideo*+bestaudio/best`؛ `P1080/P720/P480 → bestvideo*[height<=N]+bestaudio/best[height<=N]`؛ `CUSTOM → selectedFormatId` (إن كان فيديو فقط → `id+bestaudio/best`) وإلا الافتراضي الأفضل.
- **وسائط البناء (بالترتيب):** `--ignore-config`, `--newline`، ثم القائمة: `--no-playlist` عندما يكون الوضع `NONE` أو `CURRENT` (فيديو واحد من رابط يحتوي `list`)، و`--yes-playlist` للوضعين `ALL` و`SELECTED` — يُثبَّت هذا السلوك باختبارات.
  - `-f <selector>`.
  - `--merge-output-format` إن كانت الحاوية ليست AUTO.
  - `--recode-video` إن حُدد.
  - `-x` / `--audio-format` / `--audio-quality` عند الاستخراج.
  - الترجمة: `--write-subs`, `--write-auto-subs`, `--sub-langs`, `--embed-subs` (يضيف `--write-subs`), `--convert-subs`.
  - الصورة/البيانات: `--write-thumbnail`, `--embed-thumbnail`, `--embed-metadata`, `--write-info-json`, `--embed-chapters`, `--split-chapters`.
  - SponsorBlock: `--sponsorblock-mark`/`--sponsorblock-remove` + الفئات (تُستبدل `--no-sponsorblock` عند التعطيل إن لزم).
  - القائمة: `--yes-playlist` + `--playlist-items` للمحددة، أو `--no-playlist` عند عدم وجود قائمة.
  - `--reverse-playlist`، `--download-archive <path>`، `--no-overwrites`، `--restrict-filenames`.
  - المسارات: `-P home:<outputDir>`, `-P temp:<cacheDir>/ytdlp-tmp`, `-o <template>` (مع بادئة `%(playlist_title)s/` عند تفعيل مجلد القائمة)، `--trim-filenames 170`.
  - الأجزاء: `--download-sections`, `--max-filesize`, `-N`, `--limit-rate`, `-R`, `--proxy`, `--downloader libaria2c.so`, `--cookies <file>`.
  - الوسائط الخام من `ArgTokenizer` عبر `addCommands` (بعد الوسائط المُنشأة، قبل الرابط).
- **تنظيف القالب:** إزالة مسافات طرفية، منع البدء بـ `/`، حذف مقاطع `..`؛ عند فراغه يستخدم الافتراضي. (الوسائط الخام تبقى قوية عمداً — المستخدم يملك جهازه.)
- `outputDir` يُحسب عند الإنشاء من `Settings.outputFolder`: `Environment.getExternalStoragePublicDirectory(DIRECTORY_DOWNLOADS)/<folder>`؛ يُنشأ بـ `mkdirs` بعد التأكد من الأذونات.

### 6.4 المحرك (EngineManager)
- **التهيئة:** `YoutubeDL.init` → `FFmpeg.init` → `Aria2c.init` مع بث المرحلة؛ mutex يمنع التهيئة المزدوجة؛ نجاح ⇒ `Ready(version)` حيث `version` ناتج `--version` (استدعاء حقيقي لأن `YoutubeDL.version()` يبقى null قبل أول تحديث). فشل ⇒ `Failed(تفاصيل)` ويمكن إعادة المحاولة.
- **التحليل:** `analyze(url)`: يضمن الجاهزية، يبني `YoutubeDLRequest(url)` بوسائط `--ignore-config --flat-playlist --playlist-end 100 -J --skip-download`، processId فريد `analyze-<uuid>`، مهلة 90 ثانية (عند انتهائها `destroyProcessById`)، يحلل stdout إلى `MediaInfo` (باستخدام `Json` مع `ignoreUnknownKeys`)، يرفع `Result<MediaInfo>` أو خطأ مصنّف.
- **التشغيل:** `runDownload(request, processId, onLine)` يغلّف `execute` ويلتقط الاستثناءات؛ `cancel(processId)` يستدعي `destroyProcessById`.
- **التحديث:** `update(channel)`:
  1. نسخ احتياطي لملف `.../yt-dlp/yt-dlp` الحالي إلى ملف مؤقت.
  2. `YoutubeDL.updateYoutubeDL(context, channel)`.
  3. التحقق عبر تشغيل `--version` والتأكد من نتيجة غير فارغة.
  4. عند الفشل: استعادة النسخة الاحتياطية، مسح مفتاحي `dlpVersion`/`dlpVersionName` من SharedPreferences `youtubedl-android`، وإعادة تشغيل `--version`؛ إرجاع نتيجة `RolledBack`/`Failed` مع التفاصيل.
  5. عند النجاح: إرجاع `Updated(version)` أو `UpToDate(version)`.
- حالة التحديث في ViewModel: Idle/Running/Result؛ الزر معطّل أثناء التحديث أو أثناء وجود مهام نشطة.

### 6.5 التخزين
- `AppDatabase` (SQLiteOpenHelper، الإصدار 1) جدول `tasks` بالأعمدة المذكورة في النطاق؛ فهارس على `status` و`created_at`.
- `TaskStore`: يقرأ كل المهام إلى `MutableStateFlow`، عمليات `create`, `updateProgress` (مع خنق 750ms لكل مهمة), `updateStatus`, `appendLog` (سقف 200 كيلوبايت، حذف الأقدم), `delete`, `recoverInterrupted` (DOWNLOADING/PROCESSING → PAUSED).
- الترتيب: النشطة (DOWNLOADING, PROCESSING, QUEUED, PAUSED, FAILED) ثم COMPLETED، داخل كل مجموعة بالأحدث `created_at` تنازلياً. (يمكن أن يظهر المكتمل الأحدث أولاً.)
- `SettingsRepository`: SharedPreferences `nazzil_settings` مع `StateFlow<AppSettings>`: theme, language, outputFolder, maxConcurrent, defaultTemplate, updateChannel, cookiesName. الإعدادات الافتراضية: system, ar, Nazzil, 2, القالب الافتراضي, stable.

### 6.6 خدمة التنزيل
- تُبدأ عبر `ContextCompat.startForegroundService`؛ تنشئ الإشعار في `onStartCommand` خلال ثوانٍ ثم `startForeground`.
- `DownloadService` يجمع `TaskStore`/`EngineManager`/`SettingsRepository` من `(application as NazzilApp).container`، ويحتفظ بـ `SupervisorJob` + `Dispatchers.IO`.
- حلقة جدولة: تراقب `TaskStore.tasks`/إشارة داخلية؛ تبدأ مهام `QUEUED` حتى `maxConcurrent`، تُنشئ job لكل مهمة، وتعيد الجدولة عند انتهاء أي مهمة أو تغيّر الإعداد أو إضافة مهمة.
- **بدء المهمة:** `ensureReady` → إنشاء `YoutubeDLRequest(url)` → `addCommands(args)` → `engine.runDownload(request, task.id, callback)`.
- **Callback:** كل سطر → `YtDlpOutputParser.parse(line)` يعيد تحديثات (تقدم/حالة/مسار/عنصر). تُطبَّق على حالة المهمة في الذاكرة فوراً، وتُكتب في قاعدة البيانات مخنوقة (~750ms) عدا الأحداث النهائية.
- **الإيقاف المؤقت:** ضع الحالة PAUSED في المتجر أولاً، ثم `engine.cancel(id)` وألغِ الـ job. عند التقاط `CancellationException`/`CanceledException` لا تُكتب حالة فشل إن كانت الحالة PAUSED. الملفات الجزئية تبقى للاستئناف (yt-dlp يستأنف افتراضياً).
- **إعادة المحاولة/الاستئناف:** QUEUED مرة أخرى؛ عند الفشل يُخزن `errorCode` + `errorDetail` (آخر أخطاء stderr) وسجل كامل.
- **النجاح:** الحالة COMPLETED، التقدم 100، `outputPath` من آخر مسار مُلتقط، `outputDir`، حجم الملف عبر `File.length()` للملف الفردي، `finished_at`، فحص وسائط (MediaScannerConnection) للملف/المجلد.
- **الإشعارات:** قناة «التنزيلات» بأهمية منخفضة؛ إشعار تقدم واحد يعرض عدد النشط، عنوان المهمة الأولى، نسبة/سرعة تقريبية مع شريط تقدم، ويُحدَّث كل ~750ms. عند اكتمال الكل: إشعار «اكتمل التنزيل» (إن كان مسموحاً) مع تلخيص، ويمكن إلغاؤه. عند الفشل: إشعار «تعذّر تنزيل …» مع نص الخطأ الودّي. الخدمة تتوقف عند عدم وجود مهام نشطة/قائمة (تستدعي `stopSelf` بعد إزالة الإشعار الأمامي).
- **onTimeout (API 35):** استدعاء إيقاف مؤقت للمهام النشطة ثم `stopSelf` (وإعادة الجدولة عند عودة التطبيق إن لزم؛ QUEUED تبقى).
- **التعافي عند إعادة تشغيل التطبيق:** `Application.onCreate`/أول ViewModel: `recoverInterrupted`؛ إن وُجدت مهام QUEUED تبدأ الخدمة (المهام الموقوفة لا تُستأنف تلقائياً؛ تتطلب لمسة المستخدم — سلوك متوقع وآمن).

### 6.7 تصنيف الأخطاء
`ErrorCode`: INVALID_URL, UNSUPPORTED_URL, VIDEO_UNAVAILABLE, PRIVATE_VIDEO, LOGIN_REQUIRED, GEO_BLOCKED, FORMAT_UNAVAILABLE, STORAGE_FULL, STORAGE_PERMISSION, NETWORK, TIMEOUT, FFMPEG_ERROR, PROCESS_FAILED, ENGINE_INIT, CANCELLED, UNKNOWN. لكل كود رسالة عربية/إنجليزية ودّية + تلميح إجراء (مثال: «جرّب جودة أخرى» أو «تحقق من الاتصال»). النص الخام يُحفظ كما هو.

### 6.8 الكيانات
- `DownloadTask`: id (UUID), url, title, thumbnail, uploader, durationSeconds, qualityLabel, status, progress (0..100), speedText, etaSeconds, itemIndex, itemCount, errorCode?, errorDetail?, outputPath?, outputDir?, fileSizeBytes?, isPlaylist, createdAt, updatedAt, finishedAt?, optionsJson, log.
- `MediaInfo`/`FormatInfo`/`PlaylistEntry` كما في النطاق، مع قيم افتراضية لكل الحقول عند فك JSON.

## 7. الهوية البصرية

- **الاتجاه:** «تحرير عربي حديث × ورق وحبر» — خلفية ورق كريمي دافئ، حبر داكن، طيني (Terracotta) أساسي، أخضر بترولي ثانوي، زعفراني لمسة. لا تدرجات بنفسجية ولا قوالب جاهزة.
- **الخطوط:** Alexandria (عناوين وأرقام كبيرة، أوزان 600–800) + IBM Plex Sans Arabic (نصوص، 400–700). للأرقام اللاتينية استخدام `Locale.US` في التنسيق.
- **الزخرفة:** نمط أقواس/نقاط متراكزة بشفافية منخفضة في الخلفيات والعناوين؛ شارة/ختم «نزّل»؛ خطوط فاصلة رفيعة بلون الزعفران؛ ظلال ناعمة دافئة.
- **المكوّنات:** بطاقات بحواف 26dp، أزرار رئيسية 18dp، شرائح 34dp، حقول 18dp؛ رأس صفحة تحريري مع مساحة بيضاء سخية؛ أزرار بلمسة ضغط (scale 0.98)؛ انتقالات AnimatedVisibility/AnimatedContent؛ Skeleton مع وميض؛ شريط تقدم متدرج/متحرك.
- **الوضع الداكن:** خلفية حبر مخضر `#101513`، أسطح `#171E1B`، طيني مضيء `#FF7A4D`، نعناعي `#6FCBB5`، زعفراني `#F2BC5C`.
- **أيقونة التطبيق:** تكيفية (Vector) بخلفية طينية وتدرج/نمط ورقي وعلامة «ن + سهم تنزيل» كريمية.
- **إمكانية الوصول:** أوصاف محتوى لكل أيقونة، أحجام لمس ≥48dp، تباين ألوان كافٍ (اختبار بصري)، نصوص قابلة للتمدد، دعم RTL/LTR كامل، عدم الاعتماد على اللون وحده للدلالة على الحالة (نص + أيقونة).

## 8. التوطين
- `values/strings.xml` إنجليزي، `values-ar/strings.xml` عربي (المصدر الافتراضي للعرض). كل النصوص عبر `stringResource`. تنسيق التواريخ/الأرقام/المدد يدوياً لتجنب اختلافات اللغات (أرقام لاتينية، وحدات عربية/إنجليزية).
- `locales_config.xml` يعلن `ar` و`en`؛ `AppCompatDelegate.setApplicationLocales` للتبديل الفوري. الافتراضي عند أول تشغيل: `ar`.

## 9. الأمان والخصوصية
- بلا تتبّع/تحليلات/إعلانات. `allowBackup=false`.
- `usesCleartextTraffic=false` عبر `network_security_config` (المحتوى عبر HTTPS؛ الوسيط قد يكون HTTP إذا اختاره المستخدم — نسمح بـ cleartext فقط إن لزم للوسيط؟ لا: مكتبة Python/curl تتصل بالوسيط؛ Android network security config يخص اتصالات Java فقط وليس Python، لذا يبقى false بأمان).
- لا تنفيذ shell: الوسائط تُمرَّر كقائمة وسائط لعملية yt-dlp؛ الوسائط الخام تُقسَّم فقط.
- FileProvider مقتصر على `Download/`؛ التحقق من المسار القانوني قبل الحذف (يجب أن يبدأ بمسار `Download/` العام + المجلد المتوقع)؛ حذف الملف للمهام الفردية فقط.
- الكوكيز تُنسخ لدليل داخلي `noBackupFilesDir` غير المشمول بالنسخ الاحتياطي ولا تظهر في السجل.
- السجلات محلية وتُحذف مع المهمة؛ لا تُسجَّل الكوكيز في السجل (yt-dlp لا يطبعها).
- تحذير واضح عند استخدام الكوكيز وحول حقوق النشر/شروط الخدمة.

## 10. الاختبار والتحقق
- **اختبارات JVM (TDD):** `UrlInputTest`, `ArgTokenizerTest`, `FormatCatalogTest`, `DownloadArgsBuilderTest`, `YtDlpOutputParserTest`, `ErrorClassifierTest`, `TemplateSanitizerTest` (أو داخل ArgsBuilderTest).
- **التحقق اليدوي/الآلي على المحاكي:** تثبيت APK، التهيئة، تحليل رابط حقيقي، تنزيل فيديو، دمج، استخراج MP3، ترجمة مدمجة إن توفرت، SponsorBlock (لن يظهر أثره على مصادر غير يوتيوب؛ نتحقق من الوسائط في الاختبارات), إيقاف مؤقت/استئناف، إعادة محاولة بعد خطأ، حذف ملف، فتح/مشاركة، تبديل اللغة/الثيم/الوضع الداكن، تحديث المحرك، لصق رابط/مشاركة، قائمة تشغيل عند توفر مصدر مناسب.
- **لقطات شاشة** للشاشات الرئيسية في الوضع الفاتح والداكن و`docs/screenshots/`.
- **البناء:** `./gradlew testDebugUnitTest assembleDebug`؛ التحقق من حجم/إخراج APK و16KB alignment إن أمكن.
- **التوثيق:** README عربي شامل + LICENSE (GPL-3.0) + NOTICE.

## 11. المخاطر والخطة البديلة
| المخاطرة | التخفيف |
|---|---|
| حجب يوتيوب للطلبات (bot check) | استخدام مصادر اختبار بديلة (Vimeo، archive.org، Wikimedia، روابط مباشرة) مع بقاء دعم يوتيوب في المحرك؛ رسالة LOGIN_REQUIRED واضحة |
| فشل توافق kotlinx-serialization مع AGP 9 | التبديل لتحليل `JsonElement` يدوياً (بدون plugin) أو Gson |
| بطء/فشل بناء 4 معماريات وضيق القرص (8.4GB) | تقسيم ABI؛ بناء debug أولاً بـ x86_64 للاختبار ثم arm64-v8a؛ مراقبة المساحة؛ حذف مخرجات وسيطة إن لزم |
| عدم توافق yt-dlp المحدث مع المكتبة | نسخة احتياطية + تحقق + استرجاع تلقائي |
| 16KB page size | فحص ومتابعة؛ المحاكي API 35 لا يفرضها؛ نوثّق أي قيد |
| سلوك `execute` عند الإيقاف المؤقت | اختبار حقيقي على الجهاز؛ ضبط الحالة قبل destroy وتجاهل نتيجة الإلغاء |
| FileProvider/فتح الملفات | اختبار ACTION_VIEW على ملف حقيقي؛ فحص MIME |
| مساحة القرص للنماذج/الوسائط | استخدام وسائط اختبار صغيرة (بضع ثوانٍ) وتنظيفها |

## 12. معايير الإنجاز
1. جميع اختبارات الوحدة خضراء والبناء ناجح.
2. APK x86_64 (وarm64-v8a على الأقل) قابل للتثبيت ويعمل على المحاكي.
3. تهيئة المحرك تعمل وتُعرض النسخة الحقيقية.
4. تحليل وتنزيل ناجحان لملف اختبار حقيقي (فيديو + MP3) مع ظهور الملف في `Download/Nazzil`.
5. إيقاف مؤقت/استئناف/إعادة محاولة/حذف/فتح/مشاركة تعمل.
6. تبديل اللغة والثيم يعملان؛ الواجهة العربية سليمة RTL.
7. تحديث المحرك يعمل أو يُصنَّف الفشل بوضوح دون كسر المحرك الحالي.
8. README + LICENSE + NOTICE + لقطات شاشة + وثيقتا التصميم والخطة.
