# نشر «نَزِّل» على Google Play

## الملفات الجاهزة
- **AAB للنشر (موصى به وأساسي):** `Nazzil-<version>-release.aab` — حزمة Android App Bundle موقّعة بمفتاح الإصدار (upload key)، تُرفع إلى Play Console، والمتجر يتولّى توليد نسخ APK حسب المعمارية والكثافة.
- **APKs موقّعة بمفتاح الإصدار (للتوزيع المباشر خارج Play):** `Nazzil-<version>-<abi>.apk`.

## المفتاح
- Keystore: `/home/saqr/keystores/nazzil/nazzil-release.jks` (خارج المستودع — احتفظ بنسخة احتياطية آمنة منه ومن كلمة مروره؛ فقدانه يعني عدم القدرة على تحديث التطبيق على Play).
- Alias: `nazzil`، النوع RSA 4096، صلاحية 10000 يوم.
- بيانات المفتاح تُقرأ من `keystore.properties` في جذر المستودع (مُستثنى من Git).
- شهادة المفتاح (SHA-256): `E9:11:78:AA:2B:8D:BE:AD:49:6F:08:1C:62:B6:19:FE:55:58:FE:7F:C8:3F:35:F1:04:E1:BE:6E:C4:6B:A4:7C`

## خطوات النشر على Play Console
1. أنشئ التطبيق (الاسم: «نَزِّل»، الحزمة `com.saqr.nazzil`، الافتراضي عربي، مجاني).
2. فعّل **Play App Signing** (سيُطلب منك استبدال/رفع المفتاح؛ ارفع AAB كـ Upload key — مفتاح Play للتوقيع يُدار من Google). احفظ `upload_certificate.pem` إن نزّلته.
3. ارفع `Nazzil-<version>-release.aab` في Production (أو Internal testing أولاً).
4. أكمل نموذج **Data safety**: لا تُجمع بيانات ولا تُشارك؛ التطبيق لا يحتاج تسجيل دخول.
5. **سياسة الخصوصية (رابط عام):** `https://github.com/Saqr-Sayed/nazzil/blob/main/PRIVACY.md`
6. تصنيف المحتوى: أداة مرجعية/تنزيل وسائط؛ أقرّ بأن المحتوى الذي ينزّله المستخدم مسؤوليته.
7. الوصف واللقطات: استخدم بنر ولقطات الشاشة المضافة في `docs/` (قيد التجهيز).
8. أضف Developer contact (GitHub/email) وتحقّق من اختبار Internal testing على جهاز قبل الإنتاج.

## إصدار جديد لاحقًا
1. ارفع `versionCode` و`versionName` في `app/build.gradle.kts`.
2. `./gradlew :app:bundleRelease -PbundleBuild` ثم ارفع `app/build/outputs/bundle/release/app-release.aab`.
