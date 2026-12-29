<div align="center">

<img src="Assets/PhoneLab_icon_512x512.png" width="96" alt="Senstrument icon">

# Senstrument

*PhoneLab → Senstrument (2.0)*

[![Android CI](https://github.com/DrummingBird1/PhoneLab/actions/workflows/android-ci.yml/badge.svg)](https://github.com/DrummingBird1/PhoneLab/actions/workflows/android-ci.yml)
[![Latest release](https://img.shields.io/github/v/release/DrummingBird1/PhoneLab)](https://github.com/DrummingBird1/PhoneLab/releases/latest)

**اقرأ بلغة أخرى:** [English](README.md) · [עברית](README.he.md) · [Español](README.es.md) · العربية

[**⬇ تنزيل أحدث ملف APK**](https://github.com/DrummingBird1/PhoneLab/releases/latest) · [الموقع الإلكتروني](https://senstrument.pages.dev/) · [سياسة الخصوصية](https://senstrument.pages.dev/privacy)

</div>

<div dir="rtl" align="right">

---

## ما هو Senstrument؟

**Senstrument** هو تطبيق أندرويد لأي شخص يريد أن يعرف بالضبط ما تفعله عتاد جهازه الآن — المطورون الذين يختبرون سلوك المستشعرات، وعشّاق التقنية، ولاعبو الألعاب الذين يراقبون درجة حرارة المعالج، أو أي شخص فضولي حول ما بداخل هاتفه.

بلا إعلانات. بلا حساب مستخدم. بلا خدمات تعمل في الخلفية عندما لا تستخدم التطبيق. التطبيق لا يقرأ سوى المستشعرات وملفات النظام التي يمكن لأي تطبيق أندرويد الوصول إليها أصلًا و**لا يملك إذن الإنترنت إطلاقًا**، سواء في Google Play أو في GitHub / F-Droid. التفاصيل الكاملة في [سياسة الخصوصية](https://senstrument.pages.dev/privacy).

تم تطوير Senstrument بمساعدة الذكاء الاصطناعي، وراجعه المطوّر.

## لقطات الشاشة

<div align="center">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_measure.png" width="180" alt="القياس">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_monitor.png" width="180" alt="المراقبة">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_device_check.png" width="180" alt="فحص الجهاز">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_tools.png" width="180" alt="الأدوات">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5_device.png" width="180" alt="الجهاز">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6_record.png" width="180" alt="التسجيلات">
</div>

## الميزات

**القياس**

- قراءات حية ورسم بياني للسجل لما يصل إلى 24 مستشعرًا، وسرعة وارتفاع GPS ومستوى الصوت، كنص أو كمؤشرات دائرية
- رسم بملء الشاشة لكل مستشعر مع التكبير بإصبعين
- بحث وترتيب وإخفاء للبطاقات

**الأدوات**

- ميزان ماء ومقياس ميل ومسطرة على الشاشة
- بوصلة بالشمال الحقيقي مع المعايرة، وكاشف المعادن
- مقياس الضوء وطيف الاهتزاز والصوت

**فحص الجهاز**

- 18 اختبارًا موجّهًا في مسار سريع أو كامل أو لشراء هاتف مستعمل
- يحفظ النتائج السابقة ويشارك تقريرًا نصًا أو صورة أو PDF

**التسجيل**

- اختر المستشعرات والمعدل وأضف علامات، أو ابدأ عند تحرك الهاتف
- رسم مسار GPS للتسجيل
- اعرض التسجيلات وقارنها وحلّلها داخل التطبيق، أو شاركها بصيغة CSV

**المراقبة والجهاز**

- مختبر البطارية: قدرة الشحن والتفريغ، وتقدير الوقت، وتنبيه الشحن، وسجل أسبوع
- اختبار ضغط يُظهر التباطؤ بسبب الحرارة ويتوقف عند حد للحرارة
- الحرارة وترددات المعالج واختبار الأداء مع سرعة التخزين
- الكاميرات والمرمّزات وأوضاع الشاشة ومستوى DRM وكل المستشعرات، كنص قابل للمشاركة
- تنبيهات وأدوات للشاشة الرئيسية للبطارية أو حرارة المعالج أو أي مستشعر ومربع في الإعدادات السريعة

تختلف المستشعرات بين الأجهزة ويبيّن التطبيق الناقص منها. الإنجليزية والعبرية والإسبانية والعربية. مجاني ومفتوح المصدر (GPL-3.0). بُني بمساعدة الذكاء الاصطناعي وراجعه المطوّر.

## Senstrument Web

توجد لوحة تحكم مستشعرات مصاحبة تعمل في المتصفح ضمن هذا المستودع تحت [`Web/`](Web/) وتعمل مباشرة على **[phonelab-4de.pages.dev](https://phonelab-4de.pages.dev)** — بلا حاجة للتثبيت. تعكس ما تكشفه منصة الويب في متصفحك/جهازك الحالي: مستشعرات الحركة والاتجاه، GPS، الإضاءة المحيطة، اختبار سرعة الإنترنت، وتصدير كل ما تقرأه إلى CSV/PNG. كل شيء يعمل من جانب العميل؛ لا يُرسل شيء إلى أي مكان.

## التنزيل

- **APK:** نزّل `PhoneLab-v<version>.apk` من **[صفحة الإصدارات](https://github.com/DrummingBird1/PhoneLab/releases)** — كل إصدار يوضح ما تغيّر بلغة بسيطة.
- **Obtainium:** أضف `https://github.com/DrummingBird1/PhoneLab` لتلقي التحديثات مباشرة من الإصدارات.
- **F-Droid:** مخطط له (الوصفة جاهزة). **IzzyOnDroid:** معلّق.
- **Google Play:** قريبًا.

لا تحتوي أي نسخة (GitHub / F-Droid أو Google Play) على مكتبات مملوكة، ولا تملك أي منها إذن الإنترنت. نسخة Google Play موقّعة من Google، لذا يتطلب التبديل بين Play وتثبيت APK إلغاء التثبيت أولًا.

## البناء من المصدر

المتطلبات: **JDK 21**، Android SDK 36، وGradle wrapper (مرفق ضمن المستودع — لا حاجة لتثبيت Gradle بشكل منفصل).

للتطبيق نكهتان: `foss` (GitHub وF-Droid والمتاجر الأخرى — بلا مكتبات مملوكة) و`play` (Google Play، تضيف زر التقييم). لا تحتوي أي منهما على مكتبات مملوكة أو مشتريات داخل التطبيق.

```bash
cd App
./gradlew assembleFossDebug    # APK تجريبي → app/build/outputs/apk/foss/debug/
./gradlew assembleFossRelease  # APK إصدار → app/build/outputs/apk/foss/release/
./gradlew test                 # اختبارات الوحدة JUnit
```

بناء إصدار موقّع يحتاج مفتاح توقيع: انسخ `App/key.properties.template` إلى `App/key.properties` واملأ بيانات مخزن المفاتيح (keystore) الخاص بك. بدون `key.properties`، لا تزال بنية release تُصنّع — لكن دون توقيع.

راجع [AGENTS.md](AGENTS.md) لجولة كاملة في البنية المعمارية (Fragments، الفئات المساعدة، نموذج الأذونات، التفاصيل غير الواضحة) — وهو نفس مستند التوجيه المستخدم للتطوير بمساعدة الذكاء الاصطناعي في هذا المستودع، ويعمل أيضًا كتوثيق تقني حي.

## حزمة التقنيات

Java، عروض أندرويد الكلاسيكية + Material Components (بدون Compose)، شريط تنقل سفلي (جانبي في الشاشات العريضة) يبدّل بين Fragments، `WorkManager` للفحوصات الحرارية في الخلفية، `Service` أمامي لتسجيل CSV، `TileService` لبلاطة الإعدادات السريعة، و`AppWidgetProvider` لودجة الشاشة الرئيسية. لوحة تحكم الويب مبنية بـ Vite + TypeScript، بدون إطار عمل.

## هيكل المشروع

```
PhoneLab/
├── App/            مشروع Gradle — افتحه في Android Studio
├── Web/            لوحة تحكم المتصفح (Vite + TypeScript)
├── Assets/         نصوص صفحة المتجر، الأيقونات، لقطات الشاشة، سجلات التغييرات
├── fastlane/       نصوص وأيقونة ولقطات شاشة للمتاجر (F-Droid / IzzyOnDroid)
├── Distribution/   وصفة F-Droid ودليل المتاجر (البناء والمفاتيح مُستثناة من git)
└── archive/        لقطات مجمّدة من إصدارات أقدم
```

## الترخيص

Senstrument برنامج حر مرخّص بموجب **[رخصة جنو العمومية الإصدار 3.0](LICENSE)** (GPL-3.0-only). يمكنك استخدامه ودراسته ومشاركته وتعديله؛ ويجب أن تبقى النسخ المعدّلة الموزّعة تحت الرخصة نفسها مع إتاحة مصدرها.

</div>

<!-- solvaris-links:start -->

---

<p align="center" dir="rtl">
  <b>من تطوير Solvaris</b><br>
  <a href="https://solvaris-website.pages.dev/ar/projects/phonelab/">صفحة المشروع</a> · <a href="https://solvaris-website.pages.dev/ar/">المزيد من التطبيقات والألعاب والإضافات</a>
</p>

<p align="center">
  <a href="https://www.youtube.com/@solvaris-studio"><img src="https://img.shields.io/badge/YouTube-FF0000?logo=youtube&amp;logoColor=white" alt="YouTube"></a>
  <a href="https://www.instagram.com/sol.varis/"><img src="https://img.shields.io/badge/Instagram-E4405F?logo=instagram&amp;logoColor=white" alt="Instagram"></a>
  <a href="https://www.tiktok.com/@solvaris1"><img src="https://img.shields.io/badge/TikTok-000000?logo=tiktok&amp;logoColor=white" alt="TikTok"></a>
</p>

<p align="center" dir="rtl">
  هذا المشروع مجاني. إذا أفادك، يمكنك دعم تطويره:
</p>

<p align="center">
  <a href="https://ko-fi.com/solvaris1"><img src="https://img.shields.io/badge/Ko--fi-FF5E5B?logo=kofi&amp;logoColor=white" alt="Ko-fi"></a>
  <a href="https://buymeacoffee.com/solvaris"><img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-FFDD00?logo=buymeacoffee&amp;logoColor=black" alt="Buy Me a Coffee"></a>
  <a href="https://www.patreon.com/c/Solvaris"><img src="https://img.shields.io/badge/Patreon-FF424D?logo=patreon&amp;logoColor=white" alt="Patreon"></a>
</p>

<!-- solvaris-links:end -->
