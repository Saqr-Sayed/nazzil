# خطة إصلاحات التدقيق وتقليص الحجم — Nazzil 1.1.0

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (تنفيذ مباشر في هذه الجلسة). Steps use checkbox (`- [ ]`) syntax.

**Goal:** إصلاح كل أخطاء التدقيق المؤكدة، إضافة تحديث تلقائي لمحرك yt-dlp، وتقليص APK عبر الخيارات المختارة (R8 + استبدال أيقونات material-icons-extended + إزالة aria2c) دون فقدان أي ميزة أساسية.

**Architecture:** إبقاء الطبقات الحالية (data / engine / downloads / ui). الإصلاحات محلية: فحوص نتائج SQLite في `AppDatabase`، قفل `Mutex` في `EngineManager`، تحميل السجلات عند الطلب في `TaskStore`، تغيير محددات الجودة إلى فرز `res:N`، حذف تبعية aria2c، استبدال أيقونات Material الموسعة بمتجهات محلية مولّدة من SVGs رسمية، ثم تفعيل R8.

**Tech Stack:** Kotlin 2.2.10، Compose Material3، youtubedl-android 0.18.1 (library + ffmpeg فقط)، SQLiteOpenHelper، SharedPreferences، JUnit4 JVM (+ 158 اختباراً قائماً).

**Spec / مصدر المتطلبات:** تقرير التدقيق في 2026-12-26 + اختيارات المستخدم:
- على بند سباق تحديث المحرك: «استخدم أحدث إصدار مستقر من التطبيق واضف خيار للتحديث التلقائي» → تحديث تلقائي لمحرك yt-dlp (قناة stable) عند فتح التطبيق، بمفتاح تفعيل في الإعدادات (مفعّل افتراضياً)، مرة كل 24 ساعة.
- على خيارات الحجم: «اختار 1، 2، 5» → R8 + shrinkResources، إزالة material-icons-extended، إزالة aria2c.
- على الملفات غير المقروءة: «افحصهم» → فحص بقية ملفات الواجهة/السمات/الاختبارات وإصلاح ما يظهر.

## Global Constraints
- الردود النهائية بالعربية، موجزة، وتنتهي بسطر أو سطرين: ما لم يُفحص/لم يُفعل + الخطر.
- لا فقدان لمزايا أساسية؛ الخيار 5 (إزالة aria2c) مقبول من المستخدم.
- minSdk 26 (يجيز `java.nio.file.Files`)، target/compile 36، JVM 17.
- الحزمة `com.saqr.nazzil` تبقى؛ الإصدار الجديد 1.1.0 (versionCode 2).
- لا تشغّل Gradle أثناء عمل المحاكي.
- أبقِ الأنماط الحالية: تعليقات موجزة، اختبار وحدة لكل منطق غير تافه، كوميت لكل مهمة.

## Review Focus (حالات يجب أن تغطيها الاختبارات)
1. فشل `insert` يُرجع `-1` أو `updateFull` يُرجع 0 صفوف → يجب أن يُرمى استثناء ويُرجع TaskStore الحالة في الذاكرة.
2. مهمة استُعيدت بعد موت العملية وسجلها في القرص غير محمّل → أي تحديث حالة لا يمسح السجل المخزّن.
3. `extractAudio=true` مع `recode=WEBM` → لا `--recode-video` في الأوامر.
4. فيديو عمودي 1080×1920 مع 608×1080 → preset 1080p يفرز `res:1080` لا `height<=1080`.
5. فشل `renameTo`/النسخ المؤقت للكوكيز → الكوكيز القديمة تبقى.
6. فتح سجل مهمة قديمة بعد إعادة تشغيل → يُحمّل من قاعدة البيانات دون كتابة زائدة.

---

### Task 1: إصلاحات طبقة البيانات (Must fix #1، #6، #7، #8)

**Files:**
- Modify: `app/src/main/java/com/saqr/nazzil/data/AppDatabase.kt`
- Modify: `app/src/main/java/com/saqr/nazzil/data/TaskStore.kt`
- Modify: `app/src/main/java/com/saqr/nazzil/data/SettingsRepository.kt`
- Modify: `app/src/main/java/com/saqr/nazzil/downloads/TaskTransitions.kt`
- Modify: `app/src/main/java/com/saqr/nazzil/downloads/DownloadService.kt` (مراجعة فقط إن لزم)
- Test: `app/src/test/java/com/saqr/nazzil/data/DbResultsTest.kt` (جديد)
- Test: `app/src/test/java/com/saqr/nazzil/TaskTransitionsTest.kt`
- Test: `app/src/test/java/com/saqr/nazzil/data/TaskStoreFailureTest.kt`

**Interfaces:**
- Produces: `internal object DbResults { fun inserted(rowId: Long); fun updated(rows: Int) }` يرمي `android.database.sqlite.SQLiteException` عند `rowId == -1L` أو `rows == 0`.
- Produces: `TaskTransitions.afterResult(current, success)`: النجاح يتجاوز PAUSED → COMPLETED؛ الفشل مع PAUSED يبقى PAUSED.
- Produces: `TaskStore.updateProgress` تمرّر `speed`/`eta` كما هي (null يمسح القيمة القديمة).

- [ ] Step 1: اختبار فاشل لـ `DbResults`: `inserted(-1L)` و`updated(0)` يرميان `SQLiteException`، و`inserted(1L)`/`updated(1)` يمران.
- [ ] Step 2: تشغيل `./gradlew :app:testDebugUnitTest --tests "*DbResultsTest*"` → يفشل لعدم وجود `DbResults`.
- [ ] Step 3: تنفيذ `DbResults` واستخدامه في `AppDatabase.insert` (`val id = ...; DbResults.inserted(id)`) و`updateFull` (`DbResults.updated(rows)`). إبقاء `delete`/`updateProgressRow`/`updateLog` متسامحة (0 صفوف مقبول).
- [ ] Step 4: تعديل `TaskTransitions.afterResult`: `COMPLETED` أولاً، ثم `success -> COMPLETED`، ثم PAUSED للفشل فقط. تحديث `TaskTransitionsTest`: اختبار PAUSED+success يصبح COMPLETED، وإضافة اختبار أن PAUSED+فشل يبقى PAUSED.
- [ ] Step 5: `TaskStore.updateProgress`: `speedBytesPerSec = speed`, `etaSeconds = eta`؛ اختبار جديد في `TaskStoreFailureTest` (أو ملف اختبار TaskStore) أن تمرير `speed=null` يمسح السرعة القديمة.
- [ ] Step 6: `SettingsRepository.saveCookies`: استبدال الحذف+`renameTo` بـ `Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)` مع رجوع إلى `REPLACE_EXISTING` فقط عند `AtomicMoveNotSupportedException`؛ عند الفشل يبقى الملف القديم.
- [ ] Step 7: تشغيل `./gradlew :app:testDebugUnitTest --console=plain` → كل الاختبارات خضراء ثم commit.

### Task 2: تحميل السجلات عند الطلب وتخفيف كتابة/قراءة SQLite (Should fix #5)

**Files:**
- Modify: `app/src/main/java/com/saqr/nazzil/data/AppDatabase.kt`
- Modify: `app/src/main/java/com/saqr/nazzil/data/TaskDao.kt` (إضافة `readLog(id): String?` إن كان الواجهة فيه)
- Modify: `app/src/main/java/com/saqr/nazzil/data/TaskStore.kt`
- Modify: `app/src/main/java/com/saqr/nazzil/ui/MainViewModel.kt` (+ `loadTaskLog(id)`)
- Modify: `app/src/main/java/com/saqr/nazzil/ui/screens/DownloadsScreen.kt` و`ui/components/LogSheet.kt` (تحميل عند الفتح)

**Interfaces:**
- `AppDatabase.readAll()` يقرأ كل الأعمدة **عدا `log`** (السجل = "").
- `AppDatabase.updateFull(task)` لا يكتب عمود `log`؛ `updateLog(id, log)` هو المسار الوحيد لكتابة السجل.
- `TaskDao.readLog(id: String): String?`.
- `TaskStore.suspend fun loadLog(id: String): String?` يقرأ من القرص على IO ويضع السجل في الذاكرة فقط إن كان الحالي فارغاً، دون كتابة DB.
- `TaskStore.mutateAndPersist`: إذا تغيّر `log` بين القديم والجديد يُنفّذ `db.updateLog` داخل نفس `submit`.
- `MainViewModel.loadTaskLog(id)` يستدعي `taskStore.loadLog` من `viewModelScope`؛ `DownloadsScreen`: `LaunchedEffect(logTaskId) { logTaskId?.let(viewModel::loadTaskLog) }` (يمرر viewModel أو callback).

- [ ] Step 1: اختبار فاشل في `TaskStoreFailureTest`: FakeDao `updateFull` لا يغيّر `log` (يحاكي schema الجديد)، `readAll` يعيد log=""، `readLog` يعيد السجل المخزّن؛ السيناريو: `create` + `markDownloading` + `setLog("A")` + إعادة إنشاء Store + `markPaused` → السجل في dao ما زال "A"؛ ثم `loadLog` يعيد "A" في الذاكرة.
- [ ] Step 2: تشغيل الاختبار → يفشل.
- [ ] Step 3: تنفيذ تغييرات `TaskDao`/`AppDatabase`/`TaskStore`/VM/UI.
- [ ] Step 4: تشغيل كل اختبارات الوحدة → خضراء ثم commit.

### Task 3: قفل المحرك + التحديث التلقائي (Must fix #2 + تعليق المستخدم)

**Files:**
- Modify: `app/src/main/java/com/saqr/nazzil/engine/EngineManager.kt` (Mutex؛ إزالة `unusedPrefs` و`version()`؛ إزالة تهيئة ARIA2 هنا ضمن Task 6 أو الآن)
- Modify: `app/src/main/java/com/saqr/nazzil/data/SettingsRepository.kt` (`autoUpdateEngine: Boolean = true`، `lastAutoUpdateAt`، `setAutoUpdateEngine`)
- Modify: `app/src/main/java/com/saqr/nazzil/ui/MainViewModel.kt` (`maybeAutoUpdateEngine()` في `init`، دالة مشتركة `runUpdate(channel)`؛ `setAutoUpdateEngine`)
- Modify: `app/src/main/java/com/saqr/nazzil/ui/NazzilRoot.kt` و`ui/screens/SettingsScreen.kt` (مفتاح التحديث التلقائي في قسم المحرك + تمرير الحالة/الحدث)
- Modify: `app/src/main/res/values/strings.xml` و`values-ar/strings.xml` (نصوص جديدة)
- Test: `app/src/test/java/com/saqr/nazzil/data/SettingsAutoUpdateTest.kt` (اختبار منطق المهلة إن فُصل في دالة نقية `AutoUpdatePolicy.shouldRun(enabled, hasActiveOrQueued, now, lastMs)`)

**Interfaces:**
- `object AutoUpdatePolicy { const val INTERVAL_MS = 24*60*60*1000L; fun shouldRun(enabled: Boolean, busy: Boolean, now: Long, lastAttemptMs: Long): Boolean }`
- `EngineManager`: `private val engineMutex = Mutex()`؛ `analyze` يحيط محاولات `analyzeOnce` بالقفل بعد `ensureReady`؛ `runDownload` يحيط `withContext(IO){ execute }`؛ `update` يحيط جسم `withContext(IO){...}` بالقفل بعد `ensureReady`. `cancel` بلا قفل.
- `SettingsRepository`: `fun setAutoUpdateEngine(enabled: Boolean)`, `fun lastAutoUpdateAt(): Long`, `fun markAutoUpdateAttempt(now: Long)`.
- `MainViewModel`: `fun setAutoUpdateEngine(enabled: Boolean)`؛ عند `init`: إن `AutoUpdatePolicy.shouldRun(...)` → `markAutoUpdateAttempt(now)` ثم `runUpdate("stable")`؛ إذا كانت هناك مهمة نشطة/منتظرة لا يُسجّل المحاولة (يحاول في الفتح التالي).
- ملاحظة: التحديث التلقائي يستخدم قناة `stable` دائماً؛ القناة اليدوية تبقى للمستخدم.

- [ ] Step 1: اختبار `AutoUpdatePolicy` (فاشل ثم ينفّذ): مفعّل + غير مشغول + أول مرة → true؛ خلال 24 ساعة → false؛ معطل → false؛ مشغول → false.
- [ ] Step 2: تعديل `EngineManager` بالقفل وإزالة `unusedPrefs`/`version()` (وتعديل أي استدعاء اختبار إن وجد).
- [ ] Step 3: إضافة الحقول والدوال في SettingsRepository + VM + UI + النصوص (عربي/إنجليزي).
- [ ] Step 4: تشغيل اختبارات الوحدة → خضراء ثم commit.

### Task 4: إصلاح إعادة الترميز الصوتي ومحددات الدقة الرأسية (Must fix #3، #4)

**Files:**
- Modify: `app/src/main/java/com/saqr/nazzil/engine/DownloadArgsBuilder.kt`
- Modify: `app/src/main/java/com/saqr/nazzil/engine/FormatCatalog.kt` (presetSelector + `sortPreference`/`resolutionPreference`)
- Modify: `app/src/main/java/com/saqr/nazzil/ui/screens/OptionsScreen.kt` (إخفاء الحاوية/إعادة الترميز في وضع الصوت)
- Modify: `app/src/main/java/com/saqr/nazzil/ui/util/QualityText.kt` (`optionsSummary` و`audioExtractLabel` بلا حاوية/ترميز عند الصوت)
- Test: `app/src/test/java/com/saqr/nazzil/DownloadArgsBuilderTest.kt`, `FormatCatalogTest.kt`

**Interfaces:**
- `FormatCatalog.presetSelector(BEST)` = `"bestvideo*+bestaudio/best"`؛ `P1080/P720/P480` = `"bestvideo*+bestaudio/best"`؛ `AUDIO_*` = `"bestaudio/best"`؛ `CUSTOM` = null.
- `FormatCatalog.resolutionPreference(preset): Int?` = 1080/720/480 أو null.
- `DownloadArgsBuilder`: في الوضع غير الصوتي وبدون تعبير/اختيار مخصص: `-S res,fps,vcodec:h264`؛ وإن وُجد `resolutionPreference` → `-S res:${N},fps,vcodec:h264`. لا `--recode-video` إن `audioMode`. `displayQuality` لا يضيف حاوية/ترميز في وضع الصوت.
- OptionsScreen: `if (!audioMode)` حول صفَّي الحاوية وإعادة الترميز (استخدام `DownloadOptions.audioMode` الموحّد).

- [ ] Step 1: تحديث/إضافة اختبارات فاشلة: (أ) `extractAudio=true, recode=WEBM` → لا `--recode-video`؛ (ب) presetTest يتوقع `-S res:1080,fps,vcodec:h264` مع `-f bestvideo*+bestaudio/best`؛ (ج) `displayQuality` لوضع الصوت = `"MP3 · Best"` بلا MP4/WEBM.
- [ ] Step 2: تشغيل الاختبارات → تفشل.
- [ ] Step 3: تنفيذ التعديلات.
- [ ] Step 4: تشغيل كل اختبارات الوحدة + تحقق خارجي بـ yt-dlp المضمّن (`/tmp/opencode/apkx/res/Nc --load-info-json /tmp/opencode/portrait-info.json -f "bestvideo*+bestaudio/best" -S "res:1080,fps,vcodec:h264" --simulate --print "%(format_id)s %(width)sx%(height)s"`) → يجب أن يطبع `137+140 1080x1920`.
- [ ] Step 5: commit.

### Task 5: إصلاحات واجهة صغيرة (Nice #10–#13)

**Files:**
- Modify: `app/src/main/java/com/saqr/nazzil/ui/MainViewModel.kt` (حذف tempDir عند فشل create؛ MediaScannerConnection.scanFile بعد حذف الملف)
- Modify: `app/src/main/java/com/saqr/nazzil/ui/components/TemplateBlockEditor.kt` (منع حذف آخر بلوك غير EXT)
- Modify: `app/src/main/java/com/saqr/nazzil/ui/screens/SettingsScreen.kt` (تمرير القيمة المقتطعة)
- Test: أي اختبار موجود لـ OutputTemplate/TemplateBlock يلزم

- [ ] Step 1: تعديل `enqueueAndStart`: عند فشل `create` → `withContext(Dispatchers.IO) { runCatching { File(container.tempDir, taskId).deleteRecursively() } }` قبل الرسالة.
- [ ] Step 2: تعديل `deleteFile`: بعد نجاح الحذف `MediaScannerConnection.scanFile(getApplication(), arrayOf(file.absolutePath), null, null)`.
- [ ] Step 3: TemplateBlockEditor: `canRemove = !isExt && nonExtCount > 1` (أو إخفاء زر الحذف) وتمريره لـ BlockCard.
- [ ] Step 4: SettingsScreen: `onSetOutputFolder(value.take(64))` و`onSetDefaultTemplate(value.take(256))`.
- [ ] Step 5: تشغيل الاختبارات ثم commit.

### Task 6: إزالة aria2c بالكامل (الحجم — الخيار 5)

**Files:**
- Modify: `app/build.gradle.kts` (حذف `implementation(libs.youtubedl.aria2c)`)
- Modify: `gradle/libs.versions.toml` (حذف تعريف aria2c إن لم يعد مستخدماً)
- Modify: `EngineManager.kt` (إزالة تهيئة `Aria2c`، أي import)
- Modify: `MediaInfo.kt` (حذف `useAria2`)، `DownloadArgsBuilder.kt` (حذف `--downloader libaria2c.so`)، `OptionsScreen.kt` (حذف مفتاح aria2c)، `QualityText.kt` (حذف summary_aria2)
- Modify: `YtDlpOutputParser.kt` + `YtDlpOutputParserTest.kt` (حذف regex aria2 غير المستخدم واختباره)
- Modify: `strings.xml` / `values-ar/strings.xml` (حذف نصوص aria2)
- Delete: `app/src/main/assets/licenses/ARIA2-NOTICE.txt` (وتحديث `NOTICE` و`README.md` لاحقاً في Task 8/9)
- Test: `DownloadArgsBuilderTest.kt` (حذف اختبار `--downloader libaria2c.so`؛ إضافة اختبار أن args لا تحتوي `--downloader`)

- [ ] Step 1: حذف التبعية والخيارات والكود والنصوص والاختبارات المرتبطة.
- [ ] Step 2: تشغيل كل اختبارات الوحدة → خضراء (مع تعديل الاختبارات المتوقعة).
- [ ] Step 3: commit.

### Task 7: استبدال material-icons-extended بأيقونات محلية + تنظيف التبعيات (الحجم — الخيار 2)

**Files:**
- Create: `app/src/main/java/com/saqr/nazzil/ui/icons/NzIcons.kt` (كائن `Icons` محلي داخل الحزمة: `Rounded`, `Outlined`, `AutoMirrored.Rounded`) مولّد من 63 أيقونة (61 Rounded + 3 Outlined + ArrowBack تلقائي الانعكاس).
- Modify: كل ملفات `app/src/main/java` التي تستورد `androidx.compose.material.icons.*` (استبدال الاستيراد بـ `com.saqr.nazzil.ui.icons.Icons` وحذف استيرادات material-icons).
- Modify: `app/build.gradle.kts` (حذف `material-icons-extended`، `ui-tooling.preview`، `debugImplementation(ui-tooling)`، تبعيات/androidTest الخمس و`debugImplementation(ui-test-manifest)`)، `gradle/libs.versions.toml` (حذف غير المستخدم)، `MainActivity.kt` → `ComponentActivity`، `themes.xml` → parent `android:Theme.Material.Light.NoActionBar`، حذف `androidx.appcompat`؛ إزالة `testInstrumentationRunner` إن لم يعد ذا معنى (يبقى إن أردت).
- Test: لا اختبارات JVM جديدة لازمة؛ التحقق بناء + تشغيل.

**التنفيذ:** سكربت Python في `/tmp/opencode` يجلب `https://fonts.gstatic.com/s/i/materialiconsround/<snake>/v6/24px.svg` (وoutlined للثلاثة) ويولّد `ImageVector` عبر `ImageVector.Builder(name=..., defaultWidth=24.dp, defaultHeight=24.dp, viewportWidth=24f, viewportHeight=24f, autoMirror=...)` + `addPath(PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color.Black))`.

- [ ] Step 1: توليد `NzIcons.kt` والتأكد من نجاح تحميل كل الأيقونات (63/63).
- [ ] Step 2: استبدال الاستيرادات/الإشارات آلياً (إبقاء الاسم المحلي `Icons` لتقليل التعديل).
- [ ] Step 3: حذف التبعيات غير المستخدمة وتعديل MainActivity/themes.
- [ ] Step 4: `./gradlew :app:testDebugUnitTest :app:assembleDebug --console=plain` → نجاح، ثم commit.

### Task 8: تنظيف الكود الميت والتوثيق (Lean #14–#16)

**Files:**
- Delete: `app/src/main/java/com/saqr/nazzil/SerializationProbe.kt` و`app/src/test/java/com/saqr/nazzil/SerializationProbeTest.kt`
- Modify: `MediaInfo.kt` (حذف `isPlaylistUrl` + إضافة `val DownloadOptions.audioMode: Boolean`)، `DownloadArgsBuilder.kt`/`QualityText.kt`/`OptionsScreen.kt` (استخدام `audioMode` الموحد)، `MainViewModel.kt` (حذف إسنادات isPlaylistUrl/إضافة loadTaskLog من Task 2)، `TaskStore.kt` (حذف `markProcessing`)، `DownloadArgsBuilderTest.kt` (حذف isPlaylistUrl)، `strings.xml`/`values-ar/strings.xml` (حذف 7 نصوص غير مستخدمة)، README (تصحيح 158 اختباراً، الفرع master، وصف الشعار الجديد، إزالة aria2c، توثيق التحديث التلقائي/R8/الحجم الجديد، الإصدار 1.1.0)، NOTICE (إزالة ذكر ترخيص aria2c إن وُجد)، `build.gradle.kts` (versionCode 2/versionName 1.1.0).
- Test: تشغيل كل الاختبارات.

- [ ] Step 1: تنفيذ الحذف/التوحيد وتحديث الاختبارات والنصوص.
- [ ] Step 2: تشغيل الاختبارات → خضراء ثم commit.

### Task 9: تفعيل R8 + shrinkResources وقياس الحجم (الحجم — الخيار 1)

**Files:**
- Modify: `app/build.gradle.kts` (`release { isMinifyEnabled = true; isShrinkResources = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro") }`)
- Modify: `app/proguard-rules.pro` (تحديث التعليق؛ قواعد: `-keep class com.yausername.** { *; }`، `-keep class com.fasterxml.jackson.** { *; }`، `-keepattributes *Annotation*`/`Signature` إن لزم، قواعد kotlinx.serialization من المكتبة؛ إضافة `-dontwarn` لما يلزم بعد قراءة تحذيرات R8)
- Test: بناء فعلي + اختبار جهاز.

- [ ] Step 1: تشغيل `./gradlew :app:assembleRelease --console=plain` (بدون توقيع → unsigned APKs)؛ إصلاح قواعد keep عند أي خطأ R8/تشغيل.
- [ ] Step 2: مقارنة أحجام APK مع 74.13MB (arm64) وتوثيق الأرقام.
- [ ] Step 3: توقيع النسخ الأربع بمفتاح debug عبر `apksigner` وتسميتها `app-<abi>-release-debug-signed.apk` والتحقق بـ `apksigner verify --verbose`.
- [ ] Step 4: تثبيت arm64 على الهاتف (TECNO KM6 عبر adb اللاسلكي إن متاح) وتشغيل فحص دخان: فتح التطبيق، ظهور شارة المحرك Ready، فتح الإعدادات (مفتاح التحديث التلقائي)، محاولة تحليل رابط يوتيوب/تنزيل قصير للتحقق من عمل serialization وyt-dlp بعد R8. نسخ APK-ات (arm64 + v7a) إلى `/sdcard/Download/` بأسماء `Nazzil-1.1.0-...`.
- [ ] Step 5: commit.

### Task 10: التحقق النهائي والتسليم

- [ ] `./gradlew :app:testDebugUnitTest :app:assembleDebug --console=plain` أخضر.
- [ ] مراجعة `git status` نظيف وتحديث README بأحجام APK النهائية وأسماء الملفات وتفاصيل 1.1.0.
- [ ] تقرير نهائي بالعربية: ما أُصلح، نتائج القياس قبل/بعد، ما ثُبّت على الهاتف، وما لم يُفحص/المخاطر (سطرا ponytail).

## Self-Review
- تغطية التقرير: Must #1 Task1، #2 Task3، #3/#4 Task4؛ Should #5 Task2، #6/#7/#8 Task1، #9 اختبارات ضمن المهام 1/3/4؛ Nice #10–#13 Task5، #14 Task6، #15 Task8+7، #16 Task8؛ اختيارات الحجم 1→Task9، 2→Task7، 5→Task6؛ تعليق التحديث التلقائي→Task3؛ «افحصهم»→تم فحص HomeScreen 301–570، Thumbnail، Background، QualityBadge، Theme، Brand، BottomBar، Common، OptionsComponents، themes.xml، الاختبارات المرتبطة (لا أخطاء جديدة تذكر؛ أُدرجت ملاحظات صغيرة ضمن المهام).
- اتساق الأنواع: `DbResults`، `AutoUpdatePolicy`، `FormatCatalog.resolutionPreference`، `DownloadOptions.audioMode` معرّفة في Interfaces قبل استخدامها.
