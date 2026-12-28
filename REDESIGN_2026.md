# LILI8K — « Petal Noir » (2026-12)

## الهوية البصرية
- **المفهوم:** حديقة ورد في منتصف الليل — أسود كرز `#0B0309`/`#1A0614`، برقوقي `#34102C`، وردة الفاوانيا `#E84A7F`/`#FF7FA8`، يشم `#3FD6B0`، خدّي `#FFD3DE`، كريمي `#FFF4EE`.
- **الشعار الأصلي «8-Petal Peony L»:** وردة الفاوانيا ذات الثماني بتلات تتوّج حرف L مصنوعاً من شريط زجاجي كريمي/وردي بقاعدة يشم، داخل إطار مربع بحواف دائرية وإطار متدرّج وردة→يشم. أصول: `design/lili8k/logo.svg`، `logo-round.svg`، `logo-foreground.svg`، `logo.png`، `logo.webp`.
- **أصول التطبيق الجديدة (WebP/PNG):**
  - `res/drawable-nodpi/lili8k_logo_mark.webp` (512×512) — شعار الواجهة (يستبدل `lili8k_logo_mark.xml` القديم بنفس اسم المورد).
  - `res/drawable-nodpi/lili8k_splash.webp` (1080×1920) — حديقة ليلية: قمر وردي، قوس تعريش مغطى بالورود، بتلات متطايرة، سياجات وردية ضبابية.
  - `res/drawable-nodpi/lili8k_hero.webp` (1600×900) و`lili8k_tv_banner.png` (1280×720، `android:banner`) — «LILI 8K — PETAL NOIR · 8K STREAMING» و«حديقة الورد الليلية • بث فاخر».
  - 4 مشاهد خلفية `lili8k_scene_01…04.webp` (1280×720، WebP) بأسلوب Petal Noir: الحديقة، السينما، الردهة، الليل — تُستخدم كخلفية متبدّلة للواجهة الرئيسية.
- **أيقونات النظام:** `mipmap-mdpi → xxxhdpi` (legacy + round) جديدة، `ic_lili8k_foreground.xml` + `ic_lili8k_background.xml` (تدرّج كرز→برقوق) و`mipmap-anydpi-v26/ic_launcher.xml` + `ic_launcher_round.xml`، وإزالة `mipmap-anydpi/ic_launcher.xml` القديم لتفعيل أيقونات PNG.

## ما تم تغييره
- `MainActivity.kt`: لوحة جديدة للثوابت (`Night`/`RoyalBlue`/`BlueGlow`/`Silver`/`SoftWhite`)، خلفية رئيسية بصور المشاهد الجديدة مع تدرّج ليلي، شريط علوي بشعار Petal Noir وكلمة «LILI 8K» («8K» وردية) وعنوان فرعي «PETAL NOIR» يشمي، بطاقات منصات البث بزوايا برعمية وتدرّج كرز/برقوق وحدود تركيز وردية واضحة (D-pad)، قائمة الأقسام الجانبية بزوايا 26dp وحدود وردية، وألوان `lili8kBackgroundPalettes` الثمانية ضمن عائلة Petal Noir (دون تغيير العدد أو التوقيع).
- `IntroCinemaScreen.kt`: شاشة انطلاق جديدة بالكامل: خلفية `lili8k_splash`، طبقة تعتيم متدرّجة، هالة وردية نابضة بـ Canvas مع نجوم/بريق، الشعار 134dp داخل قرص، «LILI 8K»، «PETAL NOIR • 8K STREAMING»، خط ألوان (يشم→وردي→خدّي) وعبارة ترحيب حسب اللغة (فرنسية/عربية/إنجليزية).
- إعادة تعيين 182 قيمة لونية حرفية في 9 ملفات (`ChannelBrowserScreen.kt`، `IslamicCenterScreen.kt`، `SubscriptionScreen.kt`، `SmartDiagnosticsScreen.kt`، `EntertainmentHubScreen.kt`، `DocumentaryScreen.kt`، `SportCenterScreen.kt`، `WorldDiscoveryScreen.kt`، `LiliSmartAssistantScreen.kt`) إلى عائلة Petal Noir (كرز/برقوق/فاوانيا/يشم/خدّي) مع إبقاء ألوان منصات البث التعريفية.
- `AndroidManifest.xml`: `android:banner="@drawable/lili8k_tv_banner"` و`android:roundIcon="@mipmap/ic_launcher_round"` مع الإبقاء على `LEANBACK_LAUNCHER` و`LAUNCHER`.

## الوظائف المحفوظة
- لا تغيير في منطق IPTV (Xtream/Stalker/M3U)، المشغّل، الاشتراكات والتحديث والنسخ الاحتياطي المشفّر، القسم الإسلامي والمواقيت، الرياضة، المساعد الذكي، التشخيص، الترجمة، `applicationId`، التوقيع، أو التحديث الذاتي عبر GitHub Releases.
- أسماء الموارد المستخدمة في الكود كما هي؛ التعديلات بصرية/أصول فقط.

## التحقق
- فحص محلي لتوازن الأقواس في ملفات Kotlin المعدّلة + مراجعة لوحة الهوية `design/lili8k/preview.png`.
- **بناء Android (24 ملف اختبار وحدة + APK):** عبر GitHub Actions `.github/workflows/android-build.yml` (يعمل تلقائياً على كل الفروع) على `redesign/premium-2026-12` ثم `main`؛ النتيجة النهائية في التقرير الموحّد.
- **جهاز/تلفاز حقيقي:** لم يُختبر بصرياً على جهاز فعلي بعد؛ لقطات الهوية/الأصول في `redesign-2026/screenshots/LILI8K/` (لا توجد لقطة شاشة أصلية قبل التعديل متاحة محلياً بدون محاكي).
