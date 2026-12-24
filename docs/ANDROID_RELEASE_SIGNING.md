# امضای دائمی و به‌روزرسانی Avatar Studio

## مهم
فایل JKS کلید خصوصی انتشار است. آن را در مخزن GitHub، پیام عمومی، Issues یا Pull Request قرار ندهید. یک نسخهٔ پشتیبان آفلاین و امن نگه دارید. بدون همین کلید، به‌روزرسانی نصب موجود از طریق نصب روی نسخهٔ قبلی ممکن نیست.

## GitHub Actions secrets
در مخزن Abolfazlsoltan/Game2 به مسیر Settings → Secrets and variables → Actions → New repository secret بروید و این چهار Secret را ایجاد کنید:

- ANDROID_KEYSTORE_BASE64: متن کامل فایل ANDROID_KEYSTORE_BASE64.txt در بستهٔ خصوصی امضا.
- ANDROID_KEYSTORE_PASSWORD: متن داخل فایل ANDROID_KEYSTORE_PASSWORD.txt.
- ANDROID_KEY_ALIAS: مقدار avatarstudio.
- ANDROID_KEY_PASSWORD: همان رمز ANDROID_KEYSTORE_PASSWORD (در این کیت هر دو یکی هستند).

## ساخت اولین نسخهٔ امضاشده
پس از افزودن هر چهار Secret:
1. به Actions → Build and publish signed Avatar Studio APK بروید.
2. Run workflow را روی شاخهٔ main اجرا کنید.
3. اجرای موفق، APK و version.json را در Release با برچسب android-latest منتشر می‌کند.
4. فقط همان APK امضاشده را نصب کنید.

## به‌روزرسانی‌های بعدی
برای هر نسخه، versionCode را افزایش دهید و versionName را تغییر دهید. اجرای موفق workflow با کلید دائمی، APK و version.json را به Release به‌روزرسانی می‌کند. برنامه در زمان اجرا Release را بررسی می‌کند، نسخهٔ جدید را نمایش می‌دهد و پس از تأیید کاربر آن را دانلود می‌کند. Android برای نصب نهایی تأیید سیستم‌عامل را می‌خواهد.

## اثرانگشت گواهی
SHA-256:
C6:BA:7F:A5:52:61:49:A7:B1:28:D6:6E:F6:0C:41:57:40:DB:D6:2C:78:93:3B:E3:25:C0:D9:E5:6F:02:52:5B

اعتبار گواهی تا 11 May 2054 است.
