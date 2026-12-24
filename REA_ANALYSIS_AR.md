# التحليل الهندسي الشامل لتطبيق `قرآن-3.6.5.apks` عبر أداة REA

> [!IMPORTANT]
> تم إجراء هذا التحليل بالكامل عبر أدوات **REA (`rea@7.2.0`)** (`inspect-artifact`, `inspect-apk-signature`, `audit-release-exposure`, `inspect-android-package` مع محرك `jadx-headless-mcp 0.8.0`) مع التحقق الجنائي من بصمة Git المضمنة داخل ملف `META-INF/version-control-info.textproto`.

---

## 1. الهوية والروابط المرجعية المحفوظة

| الحقل | القيمة المستخرجة من التحليل |
| :--- | :--- |
| **الرابط الأصلي (Google Drive)** | https://drive.google.com/file/d/1w_FkH_wFbBB4UHlqN8kK9GiOYk_ywG-3/view?usp=drivesdk |
| **اسم الملف الأصلي** | `قرآن-3.6.5.apks` (`7,712,591` بايت — `7.4 MB`) |
| **SHA-256 للأرشيف `.apks`** | `9d5a9f73b478841efa85482f9618315eb3693c6f14f994aa23f3371252be355d` |
| **معرّف الحزمة (Package Name)** | `com.quran.labs.androidquran` |
| **الإصدار** | `3.6.5` (`versionCode: 3650`) |
| **نكهة البناء (Product Flavor)** | `madani` (`release`, مفعّل بها Firebase + R8/ProGuard) |
| **مستويات Android SDK** | `minSdk: 32` (Android 12L) — `targetSdk: 36` (Android 16) |
| **إصدار Android Gradle Plugin** | `9.4.1` (من `META-INF/com/android/build/gradle/app-metadata.properties`) |
| **بصمة Git المضمنة (Commit SHA)** | [`447e3d2355334a59f2f8a15b5bef36261d847ec1`](https://github.com/quran/quran_android/commit/447e3d2355334a59f2f8a15b5bef36261d847ec1) *(تاريخ: 2026-10-25 — "Bump version to 3.6.5")* |
| **المستودع المفتوح المصدر الرسمي** | https://github.com/quran/quran_android |
| **الترخيص** | **GNU General Public License v3.0 (GPLv3)** |

### التوقيع الرقمي (من `rea inspect-apk-signature`)
- **أنظمة التوقيع:** `V2` و`V3` (متطابقة تماماً `self_consistent: true`، بدون `V1`) مع **Google Play Source Stamp** (`CN=Android, O=Google Inc.`).
- **شهادة المطور:** `CN=Quran Android` — RSA — `SHA-256`: `80773743b5ee06dadd54d64d660ab6f97812f81846e75525069e689cd9c3e99d` (صالحة من `2010-08-10` إلى `2037-12-26`).

---

## 2. بنية حزمة `.apks` والملفات الداخلية

تتكون الحزمة من 3 ملفات:

| الملف داخل الأرشيف | الحجم | SHA-256 | المحتوى |
| :--- | :---: | :--- | :--- |
| `base.apk` | `13.2 MB` | `c81609ded3e535eac90bec03e6da67650bda996d2b84480ca61e183b502af4cc` | `1,084` ملفاً، `8,385` كلاس داخل `classes.dex` واحد (`8.3 MB`)، الموارد والخطوط وقاعدة بيانات محاذاة الكلمات. |
| `split_config.arm64_v8a.apk` | `49.5 KB` | `783c4f0d463b885bc4b2e812c30208bcad7b051f88d6b103b553f7665a4f6e5e` | مكتبتان أصليتان (`.so`): `libandroidx.graphics.path.so` (`10 KB`) و`libdatastore_shared_counter.so` (`7.1 KB`). |
| `icon.png` | `21.1 KB` | `981b8cc3eec3e43e1d484187ed66ae4fbe372c6a78868fbed5896642d7c35466` | أيقونة التطبيق المستخرجة داخل الأرشيف. |

> [!NOTE]
> أظهر فحص `rea audit-release-exposure` عدم وجود خرائط مصدر مكشوفة (`source maps`) أو رموز تصحيح جانبية (`.debug`/`.pdb`)؛ التطبيق مبني بـ Kotlin/Java مع ضغط وتعتيم R8/ProGuard في وضع Release.

---

## 3. المعمارية البرمجية والوحدات (Multi-Module Architecture)

يعتمد التطبيق على معمارية **Multi-Module النظيفة** باستخدام **Kotlin 2.4.21**، وحقن الاعتماديات عبر **Metro DI (`1.4.5`)**، وواجهة هجينة من **Jetpack Compose (`1.12.1` / Material 3 `1.4.0`)** مع **Android Views / ViewPager**، وتخزين محلي عبر **SQLDelight (`2.4.1`)** و**Room (`2.7.0`)** و**DataStore (`1.1.7`)**، وتشغيل صوتي عبر **Media3 ExoPlayer & MediaSession (`1.11.1`)** مع دعم **Android Auto** و**Android TV (Leanback)**.

```mermaid
flowchart TD
    App[":app (com.quran.labs.androidquran)"]
    App --> Common["الوحدات المشتركة (:common:*)"]
    App --> Features["وحدات الميزات (:feature:*)"]
    App --> Pages["وحدات صفحات المصحف (:pages:*)"]
    App --> Auto[":feature:autoquran (Android Auto)"]

    Common --> C1["data / bookmark / translation / search"]
    Common --> C2["audio / download / networking / preference"]
    Common --> C3["pages / reading / drawing / mapper / toolbar"]
    Common --> C4["di (Metro) / analytics / ui:core / linebyline"]

    Features --> F1["audio & audiobar & qarilist"]
    Features --> F2["downloadmanager & recitation & linebyline"]
    Features --> F3["firebase-analytics (Release) / analytics-noop"]

    Pages --> P1["madani / data:madani / common:madani"]
    Pages --> P2["data:warsh / common:warsh"]
```

### قائمة جميع الوحدات الـ 36 (من `settings.gradle.kts` للـ Commit الدقيق)
- **التطبيق الرئيسي:** `:app`, `:autoquran`
- **الوحدات المشتركة (`:common:*`):** `analytics`, `audio`, `bookmark`, `data`, `drawing`, `di`, `download`, `mapper`, `mapper:imlaei`, `networking`, `pages`, `reading`, `linebyline:data`, `linebyline:ui`, `recitation`, `preference`, `search`, `toolbar`, `translation`, `upgrade`, `test-utils`, `ui:core`
- **وحدات الميزات (`:feature:*`):** `analytics-noop`, `firebase-analytics`, `audio`, `autoquran`, `audiobar`, `downloadmanager`, `linebyline`, `qarilist`, `recitation`
- **وحدات المصاحف والصفحات (`:pages:*`):** `pages:madani`, `pages:data:madani`, `pages:data:warsh`, `pages:common:madani`, `pages:common:warsh`

---

## 4. جدول المكتبات والاعتماديات الكامل (محفوظة بالإصدارات الدقيقة)

تم استخراج ومطابقة هذه الإصدارات من ملفات `META-INF/*.version` و`*.properties` داخل `base.apk` ومطابقتها 100% مع ملف [libs.versions.toml](file:///home/antigravity/rea-analysis/libs.versions.toml) الخاص بنفس الـ Commit:

### أ. أدوات البناء واللغة وحقن الاعتماديات
| المكتبة / الأداة | المعرّف (Artifact / Plugin) | الإصدار |
| :--- | :--- | :---: |
| Android Gradle Plugin | `com.android.application` / `com.android.library` | `9.4.1` |
| Kotlin & Compose Compiler | `org.jetbrains.kotlin:*` | `2.4.21` |
| KSP | `com.google.devtools.ksp` | `2.3.12` |
| Metro DI (Zac Sweers) | `dev.zacsweers.metro` | `1.4.5` |
| ErrorProne | `net.ltgt.errorprone` / `com.google.errorprone:error_prone_core` | `5.1.1` / `2.51.0` |
| Kover | `org.jetbrains.kotlinx.kover` | `0.9.11` |

### ب. مكتبات Kotlin والتزامن والبرمجة التفاعلية
| المكتبة | المعرّف | الإصدار |
| :--- | :--- | :---: |
| Kotlinx Coroutines (Core / Android / Play Services) | `org.jetbrains.kotlinx:kotlinx-coroutines-*` | `1.11.0` |
| Kotlinx Immutable Collections | `org.jetbrains.kotlinx:kotlinx-collections-immutable` | `0.5.2` |
| RxJava 3 | `io.reactivex.rxjava3:rxjava` | `3.1.12` |
| RxAndroid 3 | `io.reactivex.rxjava3:rxandroid` | `3.0.2` |
| Molecule (Cash App) | `app.cash.molecule:molecule-runtime` | `2.2.0` |

### ج. واجهة المستخدم (Jetpack Compose & AndroidX & Material)
| المكتبة | المعرّف | الإصدار |
| :--- | :--- | :---: |
| Compose BOM | `androidx.compose:compose-bom` | `2026.09.00` |
| Compose UI / Foundation / Animation / Runtime / Material | `androidx.compose.*` | `1.12.1` |
| Compose Material 3 | `androidx.compose.material3:material3` | `1.4.0` |
| Material Components | `com.google.android.material:material` | `1.14.0` |
| Activity & Activity Compose | `androidx.activity:activity-*` | `1.13.0` |
| Core & Core KTX | `androidx.core:core-ktx` | `1.19.1` |
| AppCompat | `androidx.appcompat:appcompat` | `1.8.0` |
| Fragment & Fragment KTX | `androidx.fragment:fragment-ktx` | `1.9.1` |
| Lifecycle (ViewModel / LiveData / Runtime / Compose / Process / Service) | `androidx.lifecycle:lifecycle-*` | `2.10.0` |
| Navigation Compose | `androidx.navigation:navigation-compose` | `2.10.2` |
| ConstraintLayout | `androidx.constraintlayout:constraintlayout` | `2.2.1` |
| RecyclerView | `androidx.recyclerview:recyclerview` | `1.4.0` |
| ViewPager2 / ViewPager | `androidx.viewpager2` / `androidx.viewpager` | `1.1.0-beta02` / `1.0.0` |
| Preference KTX | `androidx.preference:preference-ktx` | `1.2.1` |
| Window Manager | `androidx.window:window` | `1.5.1` |
| SwipeRefreshLayout / SlidingPaneLayout / DrawerLayout | `androidx.*` | `1.2.0` / `1.2.0` / `1.1.1` |
| Paging 3 & Paging Compose | `androidx.paging:paging-*` | `3.5.3` |
| Insetter | `dev.chrisbanes.insetter:insetter` | `0.6.1` |
| NumberPicker | `io.github.ShawnLin013:number-picker` | `2.4.13` |
| Balloon | `com.github.skydoves:balloon` | `1.7.6` |
| Accompanist FlowLayout | `com.google.accompanist:accompanist-flowlayout` | `0.36.0` |
| Compose Tooltip | `com.github.skgmn:composetooltip` | `0.2.0` |
| Reorderable Compose | `org.burnoutcrew.composereorderable:reorderable` | `0.9.6` |

### د. الشبكة، الصوتيات، التخزين، والتحليلات
| المكتبة | المعرّف | الإصدار |
| :--- | :--- | :---: |
| Media3 (ExoPlayer / Session / UI) | `androidx.media3:media3-*` | `1.11.1` |
| AndroidX Media (Compat) | `androidx.media:media` | `1.8.0` |
| OkHttp BOM (OkHttp / DNS-over-HTTPS / TLS) | `com.squareup.okhttp3:okhttp-bom` | `5.5.1` |
| Okio | `com.squareup.okio:okio` | `3.18.2` |
| Retrofit & Moshi Converter | `com.squareup.retrofit2:retrofit` & `converter-moshi` | `3.0.0` |
| Moshi & Moshi Codegen | `com.squareup.moshi:moshi*` | `1.15.2` |
| SQLDelight (Android Driver / Coroutines / Paging3) | `app.cash.sqldelight:*` | `2.4.1` |
| AndroidX Room & SQLite Framework | `androidx.room:room-runtime` / `androidx.sqlite:sqlite-framework` | `2.7.0` / `2.7.1` |
| AndroidX DataStore (Core & Preferences) | `androidx.datastore:datastore-*` | `1.1.7` |
| WorkManager | `androidx.work:work-runtime-ktx` | `2.12.0` |
| DNSJava | `dnsjava:dnsjava` | `2.1.9` |
| Timber (Logging) | `com.jakewharton.timber:timber` | `5.0.1` |
| Firebase BOM (Analytics `24.0.0`, Crashlytics `3.0.8`) | `com.google.firebase:firebase-bom` | `35.1.0` |
| Google Play Services (Base `18.5.0`, Basement `18.9.0`, Tasks `18.4.0`, Measurement `24.0.0`) | `com.google.android.gms:play-services-*` | متطابقة مع Firebase BOM |
| Recitation (اختياري/معرّف في الكتالوج) | `io.grpc:grpc-okhttp` (`1.85.1`), `google-cloud-speech` (`4.94.0`), `google-auth` (`1.54.0`) | — |

---

## 5. المكونات الـ 47 والصلاحيات (من `rea inspect-android-package`)

### الصلاحيات المعلنة في `AndroidManifest.xml` (14 صلاحية)
- **الشبكة والتخزين:** `INTERNET`, `ACCESS_NETWORK_STATE`, `WRITE_EXTERNAL_STORAGE`
- **التشغيل الصوتي والتحميل في الخلفية:** `WAKE_LOCK`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`
- **القياس والتحليلات (Firebase/Play):** `BIND_GET_INSTALL_REFERRER_SERVICE`, `AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_AD_ID`
- **صلاحية داخلية:** `com.quran.labs.androidquran.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`

### الأنشطة (19 Activity)
- **نقطة الدخول الرئيسية (الهاتف + Android TV):** `QuranDataActivity` (`LAUNCHER` + `LEANBACK_LAUNCHER`)
- **واجهات القراءة والتصفح:** `ui.QuranActivity`, `ui.PagerActivity`, `pageselect.PageSelectActivity`, `widget.ShowJumpFragmentActivity`
- **التراجم والتحميلات والقراء:** `ui.TranslationManagerActivity`, `downloadmanager.AudioManagerActivity`, `downloadmanager.SheikhAudioDownloadsActivity`
- **البحث والروابط العميقة والاستيراد:**
  - `SearchActivity` (`ACTION_SEARCH`)
  - `QuranForwarderActivity` (Deep Link عبر البروتوكول **`quran://`**)
  - `QuranImportActivity` (استيراد النسخ الاحتياطية/الملفات عبر `SEND` و`VIEW` لـ `file://`)
- **الإعدادات والمساعدة:** `QuranPreferenceActivity`, `QuranAdvancedPreferenceActivity`, `AboutUsActivity`, `HelpActivity`, `ShortcutsActivity`, `ui.whatsnew.AnnouncementActivity`
- **مكونات مكتبات:** `androidx.media3.session.BluetoothValidationActivity`, `com.google.android.gms.common.api.GoogleApiActivity`

### الخدمات (14 Service)
- **التطبيق:** `service.AudioService` (`MEDIA_BUTTON`), `service.QuranDownloadService`, `widget.BookmarksWidgetService`, و**`feature.autoquran.service.QuranBrowsableAudioPlaybackService`** (`MediaLibraryService` + `MediaBrowserService` لـ **Android Auto**).
- **النظام والمكتبات:** WorkManager (`SystemJobService`, `SystemForegroundService`), Room (`MultiInstanceInvalidationService`), AppCompat Locales, Firebase/GMS/DataTransport.

### المستقبلات ومزودو المحتوى (9 Receivers + 5 Providers)
- **الودجات والتحكم بالصوت:** `BookmarksWidget`, `SearchWidget`, `MediaButtonReceiver`, بالإضافة إلى WorkManager وProfileInstaller وFirebase.
- **مزودو المحتوى:** `QuranDataProvider` (بحث واقتراحات القرآن)، `FileProvider`، `QariArtworkContentProvider` (صور القراء لـ Android Auto)، `InitializationProvider`، `FirebaseInitProvider`.

---

## 6. الأصول والخطوط وقواعد البيانات المضمنة

### أ. قاعدة بيانات محاذاة الكلمات (`assets/word_alignment.db` — `3.4 MB`)
تحتوي على **77,797 صفاً** لربط توقيت الكلمة في التلاوة الصوتية برقم رمز الكلمة (Glyph) في المصحف:
```sql
CREATE TABLE word_alignment (
  sura INTEGER NOT NULL,
  ayah INTEGER NOT NULL,
  audio_word_number INTEGER NOT NULL,
  glyph_word_numbers TEXT NOT NULL,
  PRIMARY KEY (sura, ayah, audio_word_number)
);
CREATE INDEX word_alignment_sura_ayah ON word_alignment(sura, ayah);
```

### ب. الخطوط والملفات الصوتية المضمنة
- **الخطوط (`assets/`):**
  - `uthmanic_hafs_ver12.otf` (`232 KB`) — خط حفص العثماني (مجمع الملك فهد)
  - `UthmanTN1Ver10.otf` (`169 KB`) — خط عثمان طه النسخ
  - `quran_titles.ttf` (`311 KB`) — خط أسماء وعناوين السور
  - `kitab.ttf` (`68 KB`) — خط كتاب
  - `OpenDyslexic.otf` (`211 KB`) — خط دعم عسر القراءة
- **ملفات صوتية مدمجة (`res/raw/`):** `bismillah.mp3` (`63.5 KB`)، `isti3atha.mp3` (`74.8 KB`).
- **ملفات مساعدة:** `assets/PublicSuffixDatabase.list` (لـ OkHttp)، `assets/dexopt/baseline.profm` (Baseline Profile).
- **اللغات المدعومة في الموارد (44 لغة):** `ar`, `az`, `bg`, `bn`, `bs`, `cs`, `da`, `de`, `el`, `es`, `et`, `fa`, `fi`, `fr`, `hi`, `hr`, `hu`, `in`, `it`, `ja`, `kk`, `ko`, `ku`, `lt`, `lv`, `ms`, `nl`, `pl`, `ps`, `pt`, `ro`, `ru`, `sk`, `sl`, `sq`, `sr`, `sv`, `th`, `tr`, `ug`, `uk`, `ur`, `uz`, `vi`, `zh`.

---

## 7. جميع الروابط ونقاط النهاية (URLs & Endpoints) المستخرجة من الـ APK

تم حفظ القائمة الكاملة في [dex_urls.txt](file:///home/antigravity/rea-analysis/dex_urls.txt) و[quran_all_urls.txt](file:///home/antigravity/rea-analysis/quran_all_urls.txt).

### أ. خوادم صفحات المصحف وقواعد البيانات والتراجم
- **الموقع الرئيسي وواجهات البيانات:**
  - `https://quran.app/`
  - `https://quran.com/`
  - `https://quran.app/data/translations.php?v=5` *(فهرس التراجم والتفاسير)*
  - `https://quran.app/data/pagetypes/snips/` *(عينات أنواع المصاحف)*
- **خادم ملفات المصاحف (`files.quran.app`):**
  - قواعد البيانات والملفات الصوتية الوصفية:
    - `https://files.quran.app/hafs/databases/`
    - `https://files.quran.app/hafs/databases/audio/`
  - **مصحف المدينة (Madani):**
    - `https://files.quran.app/hafs/madani/` (`madani_1421`, `madani_1439`, `madani_1440`, `madani_1441`)
    - `https://files.quran.app/hafs/madani/databases/ayahinfo/`
    - `https://files.quran.app/hafs/madani/zips/`
    - `https://files.quran.app/hafs/madani/patches/v`
  - **مصحف الشمرلي (Shemerly):**
    - `https://files.quran.app/hafs/shemerly/` (`/databases/ayahinfo/`, `/zips/`, `/patches/v`)
  - **مصحف التجويد (Tajweed):**
    - `https://files.quran.app/hafs/tajweed/` (`/databases/ayahinfo/`, `/zips/`, `/patches/v`)

### ب. خوادم التلاوات الصوتية (MP3 و Opus)
يضم التطبيق **122 رابط تلاوة** عبر نطاقين رئيسيين:
1. **`https://download.quranicaudio.com/quran/`** (81 رابطاً بصيغتي MP3 وOpus لمشاهير القراء: عبد الباسط مرتل/مجود، الحصري، المنشاوي، العفاسي، السديس، الشريم، الغامدي، المعيقلي، الدوسري، القطامي، البنا، الطبلاوي، أيوب، جبريل، بصفر، الشاطري، القحطاني، الجهني، القاسم، بليلة، بدر التركي، رعد الكردي، وديع اليمني، إدريس أبكر، نورين صديق، وغيرهم).
2. **`https://mirrors.quranicaudio.com/`** (41 رابطاً موزعة على 7 مرايا):
   - `/everyayah/` (19 قارئاً مقسمة آية بآية)
   - `/ayahapp/` (أحمد النفيس، المختصر الأسمري، ياسر سلامة حدر)
   - `/mp3quran/` (عبد الهادي كناكري، عبد الرحمن العوسي، خليفة الطنيجي، محمد رشاد الشريف)
   - `/qurancomplex/` (علي الحذيفي، إبراهيم الأخضر، خالد المهنا، ماهر المعيقلي)
   - `/tvquran/` (أيمن سويد، هادي توري، خالد الجليل، ماهر المعيقلي)
   - `/qurancentral/` (محمد اللحيدان MP3/Opus)
   - `/ourquraan/` (الزين محمد أحمد)

### ج. خدمات الشبكة والمصادر المرجعية
- **DNS-over-HTTPS:** `https://1.1.1.1/dns-query` (عبر `okhttp-dnsoverhttps` لتجاوز حجب DNS المحتمل).
- **مصادر التفسير والترجمة المذكورة في `resources.arsc`:** `https://quranenc.com`, `https://tafsir.app`, `https://quran.ksu.edu.sa`, `http://tanzil.net`, `https://quranicaudio.com`, `https://github.com/quran/quran.com-images`.
- **Firebase (في نسخة Release المفعّلة):** `https://quran-ad466.firebaseio.com`, `https://firebaseinstallations.googleapis.com/v1/`, `https://firebase-settings.crashlytics.com/spi/v2/platforms/android/gmp/`, `https://app-measurement.com/a`.

---

## 8. دليل بناء نسخة طبق الأصل (Exact Replica Blueprint)

لأن التطبيق مفتوح المصدر بالكامل وتتوفر لدينا بصمة الـ Commit الدقيقة المستخرجة من الـ APK، يمكنك بناء نسخة مطابقة تماماً من المصدر الرسمي مباشرة دون الحاجة لإعادة كتابة الكود من الصفر:

```bash
# 1. استنساخ المستودع الرسمي والانتقال إلى نفس الـ Commit الدقيق للإصدار 3.6.5
git clone https://github.com/quran/quran_android.git
cd quran_android
git checkout 447e3d2355334a59f2f8a15b5bef36261d847ec1

# 2. بناء نسخة مطابقة لنكهة madani (بدون الحاجة لمفاتيح Firebase الخاصة بالمطور الأصلي)
./gradlew assembleMadaniRelease -PdisableFirebase \
  -PSTORE_FILE=/path/to/your.keystore \
  -PSTORE_PASSWORD=*** \
  -PKEY_ALIAS=*** \
  -PKEY_PASSWORD=***

# أو بناء نسخة Debug للتجربة المباشرة:
./gradlew assembleMadaniDebug
```

> [!WARNING]
> **الالتزام بالترخيص (GNU GPLv3):**
> مستودع `quran/quran_android` مرخّص بموجب **GNU GPLv3**. عند بناء أو تعديل أو إعادة توزيع نسخة منه:
> 1. يجب إتاحة الكود المصدري لأي تعديلات تحت نفس رخصة GPLv3 مع الإبقاء على إشعارات حقوق النشر الأصلية.
> 2. استخدم `applicationId` ومفتاح توقيع (Keystore) خاصين بك (ومشروع Firebase خاص بك أو الخيار `-PdisableFirebase`).

---

## 9. الملفات والأدلة المحفوظة في مساحة العمل
- [quran-3.6.5.apks](file:///home/antigravity/rea-analysis/quran-3.6.5.apks) — الملف الأصلي المنزّل من Google Drive
- [libs.versions.toml](file:///home/antigravity/rea-analysis/libs.versions.toml) — كتالوج المكتبات والإصدارات الكامل
- [components_grouped.json](file:///home/antigravity/rea-analysis/components_grouped.json) — قائمة المكونات الـ 47 المستخرجة من `rea inspect-android-package`
- [dex_urls.txt](file:///home/antigravity/rea-analysis/dex_urls.txt) و[quran_all_urls.txt](file:///home/antigravity/rea-analysis/quran_all_urls.txt) — جميع الروابط المستخرجة
- [base_sig.json](file:///home/antigravity/rea-analysis/base_sig.json) و[base_audit.json](file:///home/antigravity/rea-analysis/base_audit.json) و[base_package.json](file:///home/antigravity/rea-analysis/base_package.json) — سجلات الأدلة المولدة من **REA**
