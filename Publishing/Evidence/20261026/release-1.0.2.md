# Ripple Grove 1.0.2 (3) — yayın kaydı

26 Ekim 2026 tarihinde `com.ripplegrove.livingrings` için üretim gönderimi başlatıldı. Kaynak commit `e41366106c7e8e2648a6a7571f587b2c4c6bcc74`, GitHub `main` dalına pushlandı. Bitki hedeflerinin görünürlüğü/seçimi, yenilenen sesler, lisans kayıtları ve mevcut inceleme belgeleri bu commit'e dahildir.

## Build ve doğrulama

- `:core:test`: 42 test, 0 başarısızlık/hata/atlama.
- `:android:lintRelease`: 0 hata, mevcut 21 uyarı.
- `:android:bundleRelease` ve `:android:assembleRelease`: başarılı; sürüm 1.0.2, kod 3, hedef API 36, minimum API 26.
- AAB imzası `jarsigner` ile, release APK imzası `apksigner` ile doğrulandı. Upload sertifikası SHA-256: `cc128dbc5e3b93015ea331a4295f27533f9945b6cf5580aecf7ed056f173903e`.
- AAB SHA-256: `bc87d2186cccd852674b2e1f867c5d9b0021dba709e47c2f7ca4425c722a4f7f`.
- Release APK SHA-256: `ec34353d930020364a543a52de6f71fba9341182030d33e018306742d707d906`.
- Paket içindeki dokuz ses dosyası çalışma alanıyla birebir eşleşiyor.
- Dokuz tarayıcılı offline preflight: 0 hata, 1 uyarı. Uyarı `BUNDLE-METADATA/com.android.tools.build.gradle/app-metadata.properties` içindir; içeriği yalnız Gradle/AGP sürüm metadata'sıdır, gizli bilgi içermez ve assets kaynak dizininden gelmez. Tarayıcının kaynak dizininden çıkarma önerisi bu otomatik AAB metadata girdisine uygulanmadı.
- Offline readiness: 0 engelleyici bulgu. API kimlik doğrulaması olmadığı için uzak kontroller Play Console arayüzünde yapıldı. Yerel mağaza metinleri ve görüntüleri de doğrulamayı geçti.
- Son release manifesti yalnız titreşim ve uygulamanın imza korumalı receiver iznini içeriyor. Ağ/reklam kimliği veya hassas veri izinleri eklenmedi; paket bağımlılıklarında reklam/izleme SDK'sı yok. Sesler paket içinden, oyun ilerlemesi yerel dosyadan okunuyor. Bu değişiklikler mevcut veri güvenliği beyanında değişiklik gerektiren yeni bir toplama/paylaşma davranışı göstermiyor.

## Play Console sonucu

Paket Google Play tarafından `3 (1.0.2)` olarak kabul edildi; iki dilde sürüm notları eklendi. Console doğrulamasında hata yok; yalnız deobfuscation dosyası ve native debug sembolü eksikliği uyarıları var. R8 kapalıdır, native kitaplıklar libGDX dağıtımıdır. Desteklenen cihaz sayısında düşüş yok.

Üretim yayını %100 ve mevcut tüm hedef ülkeler için kaydedildi. `Submit 1 change for review` ve `Restart review` tamamlandı; 1.0.1 incelemesi yeni gönderim için yeniden başlatıldı. Son ekran **Changes in review** altında **1.0.2 (3) — Clearer plant targets** gösteriyor. Google'ın hızlı kontrolleri sürüyor; başarıyla tamamlandığında incelemeye otomatik iletilecek. Managed publishing kapalıdır. Bu kayıt Google onayı veya 1.0.2'nin herkese açıldığını doğrulamaz.

- [Gönderim ekranı](play-1.0.2-review-status.jpg)
- [Yapılandırılmış durum](publishing-status-1.0.2.json)
- [Build hash ve test kaydı](build-1.0.2.json)
- [Preflight](preflight-1.0.2.json)
- [Offline readiness](readiness-1.0.2.json)

Fiziksel cihaz ve Play'den indirilen sürüm üzerinde test yapılmadı. Önceki font kaynağı ve dependency NOTICE incelemesi açıkları [24 Ekim tarihli lisans raporunda](../../LicenseReview/20261024/review-tr.md) kayıtlıdır; bu yayın çalışması bunları kapattığını iddia etmez.
