# Ripple Grove — Gizlilik ve Google Play yayın beyanları

**Sürüm:** 1.0.0 (`com.ripplegrove.livingrings`, versionCode 1)
**Hazırlık tarihi:** 17 Ekim 2026
**Geliştirici:** Fehmi Çitiloğlu
**Destek:** fehmi@kaizokuoni.com

Bu dosya reklamsız sürümün teknik davranışına göre hazırlanmış yayın rehberidir. Son AAB ve Play Console ekranları ayrıca doğrulanmalıdır; Google'ın onayını veya hesap güvenliğini garanti etmez.

## Kamuya açık politika

- Tam metin: [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md)
- Statik HTML kaynağı: [`docs/privacy/index.html`](docs/privacy/index.html)
- Yayın adresi: https://fehmicitiloglu.github.io/ripple-grove-privacy/
- Politika hem Play Console'un gizlilik alanında hem uygulamanın ayarlarında erişilebilir olmalıdır. Yerel politika metni uygulamada çevrimdışı okunabilir.
- Sitenin yalnız politika dosyaları yayımlanır. Oyun kaynak kodu, imza dosyaları veya kurtarma bilgileri gizlilik sitesine eklenmez.

Google, veri toplamayan uygulamalar için de açık ve herkese erişilebilir bir gizlilik politikası ister. Kaynak: [Google Play User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311).

## Bu sürümün veri davranışı

Oyun kişisel veri toplamaz veya paylaşmaz. Reklam/UMP SDK'sı, reklam kimliği, analitik SDK'sı, hesap, uygulama içi satın alma, sosyal özellik veya uzaktan hata raporlama bulunmaz. Uygulamanın `INTERNET`, `ACCESS_NETWORK_STATE` ve `AD_ID` izinleri yoktur; yalnız isteğe bağlı dokunsal geri bildirim için `VIBRATE` izni kullanılır.

İlerleme ve tercihler uygulamanın özel depolamasındaki `ripple_grove_save.json` ile yerel yedek dosyasında tutulur. Bunlar bölüm sonuçları, yıldızlar, yapraklar, ipucu hakları, günlük bulmaca tarihleri, Sığınak/keşif/tema/başarım ilerlemesi ve ayarları içerir. Android otomatik yedeklemesi kapalıdır (`allowBackup=false`); bulut senkronizasyonu sunulmaz. Android ayarlarından uygulama depolamasını temizlemek veya oyunu kaldırmak yerel verileri siler.

Oyuncu destek e-postası gönderirse yazışma ve gönüllü paylaştığı bilgiler destek amacıyla işlenir. Gizlilik sitesini dış tarayıcıda açmak sitenin barındırıcısına standart web isteği gönderir; bu işlem oyun içi veri toplama değildir ve politika metninde ayrı açıklanmıştır.

## Play Console beyanları

| Alan | Bu sürüm için yanıt / kapsam |
| --- | --- |
| Reklam içerir | Hayır |
| Veri güvenliği: gerekli veri türlerinden herhangi birini topluyor veya paylaşıyor mu? | Hayır; uygulamadan cihaz dışına veri aktarımı yok |
| Hesap oluşturma | Yok |
| Hesap silme URL'si | Hesap olmadığı için uygulanmaz; yerel veriler cihaz ayarlarından silinir |
| Uygulama erişimi | Tüm işlevlere özel hesap veya giriş bilgisi olmadan erişilir |
| Uygulama içi satın alma | Yok |
| Reklam kimliği kullanımı | Yok |
| Uygulama izinleri | Yalnız `VIBRATE`; çalışma zamanında hassas izin istenmez |
| Şifreleme / silme takip soruları | Konsolun veri toplamama seçimine göre gösterdiği ilgili alanlar doldurulur; olmayan veri aktarımı için ek toplama beyanı üretilmez |
| Hedef kitle | Geliştirici Play Console'da çocuklar dahil tüm yaş gruplarını seçti; içerik ve tüm paketlenmiş SDK'lar Families gereklilikleriyle birlikte değerlendirilmelidir |
| İçerik derecelendirmesi | Gerçek IARC soruları tamamlanır; bu belge bir yaş derecesi veya Google onayı iddia etmez |
| Sağlık, finans, haber, devlet veya kullanıcı içeriği | Oyun bu işlevleri sunmaz |

Data Safety beyanı kaynak koduyla birlikte bağımlılıkları ve paketlenen SDK'ları da kapsamalıdır. Kaynak: [Google Play Data safety form](https://support.google.com/googleplay/android-developer/answer/10787469).

## AdMob

Kullanıcının talimatıyla AdMob kapalıdır. Önceki hesabın kalıcı olarak devre dışı bırakıldığı bilgisi üzerine yeni reklam hesabı veya canlı reklam kimliği kullanılmaz. Bu sürüm için AdMob başvurusu, UMP formu, reklam testi veya `app-ads.txt` oluşturma adımı yoktur. İleride reklam eklenmesi ayrı bir teknik/politika incelemesi ve güncel veri beyanları gerektirir.

## Yayın öncesi kanıtlar

- Son AAB'nin imzası, paket adı, versionCode ve targetSdk doğrulanır.
- Birleştirilmiş manifest ve release bağımlılık ağacında ağ/reklam izinleri ve Google reklam SDK'ları olmadığı kontrol edilir.
- Oyun açılışı, bulmaca çözümü, yerel kayıt/yeniden açılış, ayarlar ve gizlilik ekranı gerçek Android çalışma zamanında kontrol edilir.
- EN/TR mağaza metinleri uzunluk sınırları için, son ekran görüntüleri gerçek davranış ve dosya kuralları için doğrulanır.
- Gizlilik URL'si oturum açma gerektirmeden HTTPS 200 döndürür ve doğru metni gösterir.
- Play hesabı `fehmi@kaizokuoni.com` olarak doğrulanır. Reklam hesabıyla karıştırılmaz.
- Yükleme, incelemeye gönderme, inceleme onayı ve kamuya açık yayın ayrı durumlar olarak raporlanır.
