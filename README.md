# Avatar Studio — Android

استودیوی ساخت و شخصی‌سازی شخصیت سه‌بعدی برای اندروید؛ بر پایهٔ Jetpack Compose و SceneView.

## امکانات نسخهٔ اولیه

- ساخت و ویرایش شخصیت سه‌بعدی رویه‌ای با تغییر رنگ پوست، مو، چشم، فرم صورت و ریش
- چهار مدل مو و چهار سبک پوشاک قابل تغییر
- تنظیم پهنای اندام و رنگ لباس
- قالب‌های آمادهٔ معدنچی، شمشیرزن، کماندار، نیزه‌دار، جادوگر و غول با الهام از کلاس‌های Small Warriors
- پیش‌نمایش سه‌بعدی قابل چرخش و بزرگ‌نمایی
- حرکت‌های ایستادن، راه رفتن، دویدن، پرش و رقص روی ریگ رویه‌ای
- بخش جداگانه برای پنج مدل سه‌بعدی کماندار Stickman-Archer با کلیپ‌های Idle، Walk، Run و Jump
- ذخیرهٔ محلی شخصیت‌های ساخته‌شده روی گوشی
- رابط فارسی، راست‌به‌چپ و حالت تاریک

## پروژه‌ها و منابع استفاده‌شده

- [SceneView](https://github.com/sceneview/sceneview) — نمایش GLB سه‌بعدی در Jetpack Compose؛ مجوز Apache-2.0.
- مدل‌های پنج‌رنگ کماندار از مخزن [Stickman-Archer](https://github.com/Abolfazlsoltan/Stickman-Archer) خود پروژه.
- ایدهٔ قالب‌های آمادهٔ معدنچی، شمشیرزن، کماندار، نیزه‌دار، جادوگر و غول از پروژهٔ [Game2 / Small Warriors](https://github.com/Abolfazlsoltan/Game2).
- سیستم ریگ دوبعدی و IK پروژهٔ [stickman_archer](https://github.com/Abolfazlsoltan/stickman_archer) به‌عنوان مرجع طراحی ابزارهای شخصیت.

کد نوشته‌شده برای این برنامه تحت MIT منتشر می‌شود. مجوز SceneView مستقل و Apache-2.0 است. مجوز و حقوق هر مدل یا دارایی خارجی باید جداگانه رعایت شود.

## ساخت APK

پیش‌نیازها:
- JDK 21
- Android SDK Platform 37
- Gradle 9.4.1
- Android Studio سازگار با Android Gradle Plugin 9.4.1

ابتدا مدل‌های کماندار را دریافت کن:

    bash scripts/download-models.sh

سپس پروژه را در Android Studio باز کن یا با Gradle بساز:

    gradle assembleDebug

APK در مسیر زیر ساخته می‌شود:

    app/build/outputs/apk/debug/app-debug.apk

## دریافت APK از GitHub

هر push روی شاخهٔ main، گردش‌کار Build Android APK را اجرا می‌کند. از بخش Actions آخرین اجرای موفق را باز کن و artifact با نام Avatar-Studio-Android-APK را دریافت کن.

## محدودیت‌های نسخهٔ اولیه

- ویرایشگر اصلی از هندسهٔ سه‌بعدی رویه‌ای قابل تغییر استفاده می‌کند؛ قالب‌های شش کلاس Small Warriors ظاهرهای الهام‌بخش هستند، نه مدل‌های کامل و کپی‌شدهٔ بازی.
- پنج فایل GLB کماندار هنگام ساخت APK از مخزن Stickman-Archer دریافت می‌شوند تا فایل‌های باینری سنگین تکراری در این مخزن ذخیره نشوند. پس از ساخت، مدل‌ها داخل APK قرار می‌گیرند و نمایششان آفلاین است.
- مدل کماندار فقط کلیپ‌های Idle، Walk، Run و Jump را دارد. رقص اختصاصی موشن‌کپچر، ویرایش اسکلت کماندار و تغییر جداگانهٔ قطعات لباس/مو در این نسخه پیاده نشده‌اند.
- ذخیرهٔ شخصیت‌ها در حافظهٔ محلی برنامه انجام می‌شود. خروجی ویدئویی به گالری، AR دوربین و واردکردن مدل دلخواه در نسخهٔ اولیه پیاده‌سازی نشده‌اند.

## ساختار

- app/src/main/java/com/abolfazl/avatarstudio — مدل‌های حالت و ورودی برنامه
- app/src/main/java/com/abolfazl/avatarstudio/ui — رابط و رندر سه‌بعدی
- scripts/download-models.sh — دریافت مدل‌های GLB
- .github/workflows/android.yml — ساخت خودکار APK
