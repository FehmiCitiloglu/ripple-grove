# Ripple Grove — Yayın raporu

**Tarih:** 17 Ekim 2026  
**Durum:** 12 değişiklik için gönderim onaylandı; konsol “Changes in review” gösteriyor. Google otomatik ön kontrolleri devam ediyor.

Ripple Grove: Living Rings, `com.ripplegrove.livingrings`, sürüm `1.0.0` / versionCode `1` için imzalı Android paketi hazırlandı ve Play Console'a yüklendi. Doğru Play hesabı **fehmi@kaizokuoni.com** olarak doğrulandı; uygulama kimliği `4974984155318984080`. Production için **177 ülke/bölge + dünyanın geri kalanı** seçildi (178 dağıtım kaydı). 12 yayın değişikliği gönderildi; Google otomatik kontroller başarıyla bitince incelemeye iletilecek. Yönetilen yayın kapalı olduğundan Google onayından sonra otomatik yayınlanacak. Henüz kamuya açık erişim doğrulanmadı. PC dağıtımına varsayılan katılım kapatıldı. Android XR, Play’in mobil sürümü paylaşan varsayılan uyumluluk ayarında; XR cihaz testi yapılmadı.

## Reklam ve gizlilik

Kullanıcının tercihiyle AdMob kapalıdır. Son pakette AdMob/UMP SDK'sı, reklam kimliği, `INTERNET` ve `AD_ID` izni bulunmuyor; yerel tanılama kapalı. Oyun reklam, uygulama içi satın alma veya hesap gerektirmiyor. İlerleme cihazda tutuluyor; bulut yedekleme ve cihaz aktarımı kapalı.

EN/TR gizlilik metni uygulamada çevrimdışı okunabiliyor. [Herkese açık gizlilik politikası](https://fehmicitiloglu.github.io/ripple-grove-privacy/) HTTPS 200 ve kaynakla birebir içerik eşleşmesiyle doğrulandı. Ayrı public depoda yalnız politika HTML'i ve `.nojekyll` var; oyun kaynağı veya imza dosyaları yayımlanmadı.

## Paket ve doğrulama

- AAB: `android/build/outputs/bundle/release/android-release.aab`
- SHA-256: `4d66001a1860aaf4c2e85828bf08c546eb7dd1f3dc042641c5b4da8ea895f0e0`
- Minimum API 26, hedef API 36. Mevcut yükleme anahtarının yerel/iCloud kopyaları ve yayın imzası doğrulandı.
- **28 core test geçti**, 0 hata/başarısızlık; Android unit test görevi `NO-SOURCE`. Son sunum düzeltmelerinden sonra paket yeniden derlendi ve değişen ekranlar EN/TR yeniden kontrol edildi.
- Lint: 0 hata, 20 uyarı. Bundletool, APK imzası ve 16 KB yerel kitaplık hizalama kontrolleri geçti.
- Son preflight: 0 hata, 1 standart AGP metadata uyarısı; ilgili dosyanın kimlik bilgisi veya anahtar içermediği doğrulandı.
- EN/TR mağaza metinleri doğrulandı; 1080×1920 boyutunda 5 İngilizce ve 4 Türkçe gerçek oyun görüntüsü hazırlandı; Play Console’a her dil için 4 görüntü yüklendi.

Play Console yayın önizlemesinde iki uyarı görüldü: küçültme/eşleme dosyası ve native debug sembolleri yüklenmemiş. Bu ek tanılama dosyaları mevcut değildir; uyarılar hata olarak gösterilmedi.

## Çalışma zamanı kapsamı ve sınırlar

İmzalı release, **Android 15 / API 35 emülatörde** açıldı. Bulmaca tamamlama, sonraki adaya geçiş, normal ipucu ve sıfır ipucu akışı, yerel ilerleme, ayarlar ve EN/TR gizlilik ekranları kontrol edildi. Keşif Günlüğü metin taşması düzeltildi; son pakette Günlük ve Sığınak ekranları iki dilde yeniden doğrulandı. Uygulamaya ait çökme veya ANR bulunmadı. QA sonunda emülatörün önceki debug kaydı byte düzeyinde geri yüklendi ve ekran boyutu geçersiz kılma ayarı kaldırıldı.

**Fiziksel cihaz, API 26 ve API 36 çalışma zamanı test edilmedi.** Hedef SDK 36 olması, API 36 cihazda test edildiği anlamına gelmez. Tek emülatör kontrolü geniş cihaz uyumluluğu veya sabit FPS garantisi sağlamaz.

## Kanıtlar

- [Paket/test/imza doğrulaması](Evidence/20261017/release-validation.json)
- [Çalışan uygulama kontrolleri](Evidence/20261017/release-ui-qa.json)
- [Son preflight](Evidence/20261017/preflight.json)
- [Gizlilik yayını](Evidence/20261017/store-privacy-deployment-verification.json)
- [178 ülke/bölge kaydı](Evidence/20261017/play-countries-saved.png)
- [Play yayın uyarıları](Evidence/20261017/play-release-validation.png)

**Son gönderim durumu:** “Changes in review”; otomatik ön kontroller devam ediyor. [Konsol kanıtı](Evidence/20261017/play-changes-in-review.png), [makine tarafından okunabilir durum](Evidence/20261017/publishing-status.json).
