# Ripple Grove — Living Rings

Ripple Grove, Kotlin ve libGDX ile geliştirilmiş çevrimdışı bir Android doğa bulmacasıdır. Oyuncu eş merkezli halkaları çevirerek pınardan bitkilere uzanan su yollarını birleştirir.

17 Ekim 2026 tarihli yayın hazırlığı **reklamsızdır**. Google Mobile Ads ve UMP SDK'ları, reklam kimlikleri ve ağ izinleri uygulamadan kaldırılmıştır. Canlı AdMob kurulumu veya reklam etkinleştirme bu sürümün bir parçası değildir.

## Oyun

- Altı bölgede 60 macera bulmacası
- Cihaz tarihinden oluşturulan çevrimdışı günlük bulmaca ve ek prosedürel bulmacalar
- Yerel kayıtlı Sığınak Bahçesi, keşif günlüğü, başarımlar ve oyunla kazanılan görsel temalar
- Sürükleyerek veya dokunarak halka çevirme
- Türkçe/İngilizce; ses, titreşim, azaltılmış hareket, yüksek kontrast ve grafik ayarları
- Reklam, uygulama içi satın alma, hesap veya bulut kaydı yok

## Geliştirme

Gereksinimler: JDK 17, Android SDK Platform 36 ve Build Tools 36.0.0. SDK konumu yerel, Git'e eklenmeyen `local.properties` dosyasında tanımlanır.

```sh
./gradlew :core:test :android:testDebugUnitTest
./gradlew :android:assembleDebug
```

Debug APK: `android/build/outputs/apk/debug/android-debug.apk`.

```sh
adb install -r android/build/outputs/apk/debug/android-debug.apk
adb shell am start -n com.ripplegrove.livingrings/com.ripplegrove.android.MainActivity
```

Android paket adı `com.ripplegrove.livingrings`, minimum API 26, hedef API 36'dır. ARMv7, ARM64, x86 ve x86_64 yerel kitaplıkları yapılandırılmıştır.

## İmzalı yayın paketi

```sh
./gradlew :android:bundleRelease
```

AAB: `android/build/outputs/bundle/release/android-release.aab`.

Yayın yapılandırması mevcut `RippleGrove-upload.keystore` ile `recovery.json` dosyalarını proje içindeki Git dışı `keystore/` klasöründe veya iCloud'daki `Ripple Grove/Android Signing` klasöründe arar. Gerekli dosyalar olmadan yayın derlemesi durur. İmza dosyaları, parolalar ve kurtarma bilgileri depoya ya da herkese açık gizlilik sitesine eklenmemelidir. Derlemenin başarıyla bitmesi Play'e yükleme, inceleme onayı veya kamuya açık yayın anlamına gelmez.

## Gizlilik ve yayın dosyaları

Oyun ilerlemesi ve ayarlar uygulamanın özel yerel dosyalarında tutulur. Android yedeklemesi kapalıdır (`allowBackup=false`). Uygulama reklam, analitik, izleme veya uzaktan hata raporlama SDK'sı kullanmaz ve ağ isteği yapmaz. Oyunu kaldırmak veya Android ayarlarından uygulama depolamasını temizlemek ilerlemeyi siler.

- [Gizlilik Politikası](PRIVACY_POLICY.md) — Türkçe ve İngilizce tam metin
- [Yayın ve Veri Güvenliği](PRIVACY_POLICY_AND_COMPLIANCE.md) — Play Console beyanları ve doğrulama kapsamı
- [Mağaza metinleri](STORE_LISTING_EN_TR.md) — gerçek oyun özelliklerine dayanan EN/TR metinler
- [Yayın paketi](Publishing/GooglePlay/README.md) — mağaza dosyaları ve yerel doğrulama komutları
- [Herkese açık gizlilik sayfası kaynağı](docs/privacy/index.html) — yalnız statik HTML/CSS
- [Mimari](ARCHITECTURE.md), [varlık envanteri](ASSET_LICENSES.md), [yayın hazırlığı raporu](RELEASE_READINESS_REPORT.md)

Genel gizlilik adresi: https://fehmicitiloglu.github.io/ripple-grove-privacy/

Destek: **Fehmi Çitiloğlu — fehmi@kaizokuoni.com**.

Önceki denetim raporları geçmiş sürümlere aittir ve AdMob veya eski test sonuçları içerebilir. Yayın için son AAB, birleştirilmiş manifest, çalışma zamanı ve Play Console durumu ayrıca doğrulanmalıdır.
