# Ripple Grove — lisans, marka ve patent ön incelemesi

Tarih: 24 Ekim 2026. İncelenen ürün: `com.ripplegrove.livingrings`, 1.0.0 / 1.

**Sonuç: Kesin bir ihlal tespit edilmedi; ancak mevcut sürüm için “bütün haklar temiz, sorunsuz yayınlanabilir” sonucu verilemez. Öncelikli açıklar font kaynağı ve dağıtılan açık kaynak lisans bildirimleri; isim için de ek marka araştırması gerekli.** Bu, teknik inceleme ve kamuya açık kayıt taramasıdır; ülkelere göre marka uygunluk görüşü veya patent serbest kullanım (FTO) mütalaası değildir.

## Kapsam ve doğrulama

- Kaynak kodu, Gradle yapılandırması, varlık üretim betikleri, mağaza metinleri ve mevcut yayın AAB'si incelendi.
- AAB SHA-256: `4d66001a1860aaf4c2e85828bf08c546eb7dd1f3dc042641c5b4da8ea895f0e0`.
- AAB içindeki 38 varlık dosyasının tamamı yerel kaynak dosyasıyla birebir eşleşti: 22 sprite, 6 font dosyası, 8 WAV, 2 gizlilik metni.
- Sekiz WAV geçici klasörde yeniden üretildi; sekizi de mevcut kaynak dosyasıyla birebir eşleşti. Uygulamanın dosyaları yeniden yazılmadı.
- Mevcut yayın bağımlılık raporunda 55 Maven koordinatı var. Bunlar platform/BOM gibi metaveri girdileri de içerir; 55 ayrı dağıtılmış SDK anlamına gelmez. Yerel önbellekte 10 koordinat için POM bulundu ve bu 10 girdinin tamamında Apache 2.0 beyanı görüldü. Kalan 45 girdinin lisansı bu yöntemle doğrulanamadı. `gdx-platform` yerel kitaplık sınıflandırıcıları ayrıca incelenmelidir.
- Makine tarafından üretilen hash, eşleşme ve POM sonuçları: [local-evidence.json](local-evidence.json).
- Uygulama kodunda, varlıklarda, yayın paketinde veya Play gönderiminde değişiklik yapılmadı. Bu klasöre yalnız inceleme belgeleri eklendi.

## Bulgular

| Konu | Kanıt | Değerlendirme ve yapılması gereken |
| --- | --- | --- |
| Font kaynağı belirsiz | `scripts/GenerateBitmapFont.java:27,37,47` bilgisayardaki Java mantıksal `SansSerif` fontunu rasterleştiriyor. `.fnt` dosyaları gerçek font ailesi yerine `ripple_*` adını yazıyor. | Bu, yeni bir yazı tipi tasarımı oluşturulduğunu kanıtlamaz. Kaynak font, sembol fallback'leri, sürüm ve lisans belgelenmemiş. İhlal kanıtı yok; izin kapsamı doğrulanamıyor. Kaynağı ve lisansı sabitlenmiş bir fontla üretim yapılıp font lisansı dağıtıma eklenmeli. |
| Açık kaynak lisans kopyası eksik | AAB ZIP girdilerinde `LICENSE`, `NOTICE`, `COPYING`, `AL2.0` veya `LGPL` adlarını içeren dosya yok. Uygulama kaynaklarında lisans/atıf ekranı veya varlığı bulunmadı. `android/build.gradle.kts:91`, `AL2.0` ve `LGPL2.1` kaynaklarını dışlıyor. | libGDX ve doğrulanan Kotlin bileşenleri Apache 2.0 kullanıyor. Lisansın 4(a) maddesi alıcılara lisans kopyası verilmesini; 4(d) varsa ilgili NOTICE içeriğinin korunmasını gerektiriyor. Paket içindeki tüm dolaylı ve yerel bileşenlerin gerçek koşulları çıkarılmalı, uygun lisans kopyaları ve atıflar paketlenmeli. Bu eksik, kaynak kodu zorunlu olarak açmanız gerektiği anlamına gelmez. Dışlama satırında `LGPL` sözcüğü bulunması da tek başına LGPL kod dağıtıldığını kanıtlamaz. |
| Envanterin kesinlik iddiası desteklenmiyor | `ASSET_LICENSES.md:3`, fontları da “100% original, clean-room” diye tanımlıyor. | Font üretim yöntemi bu iddiayı desteklemiyor. “Commercial-safe” ifadeleri de üçüncü kişi haklarına ilişkin garanti değildir. Envanter, doğrulanmış üretim yöntemini ve bilinmeyenleri belirtmeli. |
| Sprite ve ikonlar | İki Blender betiği temel geometrilerden nesne, materyal ve render üretiyor; dış model/doku yükleme çağrısı görülmedi. İkon üretimi de betikte mevcut. | Doğrudan üçüncü taraf varlık kopyası bulgusu yok. Render'lar bu incelemede yeniden üretilip hash ile karşılaştırılmadı; “clean-room” geçmişi veya başka bir esere benzememe hukuken doğrulanmış değil. Blender ile render üretmek oyunu kendiliğinden GPL yapmaz. Blender betiklerinin ayrıca yayımlanması, uygulama çıktılarından ayrı bir lisans incelemesi gerektirebilir. |
| Sesler | Sekiz WAV, depodaki matematiksel sentez betiğiyle birebir yeniden üretilebildi. Dış kayıt/örnek dosyası kullanılmıyor. | İncelenen kapsamda üçüncü taraf ses dosyası lisansı sorunu tespit edilmedi. Betiğin ve olası kompozisyonun tüm hak geçmişi yalnız bu teknik testle ispatlanmış olmaz. |

Apache metni: [Apache License 2.0, özellikle madde 4](https://www.apache.org/licenses/LICENSE-2.0). libGDX sürüm kaynağı: [1.14.2 LICENSE](https://raw.githubusercontent.com/libgdx/libgdx/1.14.2/LICENSE). Blender çıktıları: [Blender lisansı / Your Artwork](https://www.blender.org/about/license/).

## İsim / marka araştırması

“İsim lisansı” konusu esasen marka, karıştırılma ihtimali ve bazı ülkelerde tescilsiz ticari kullanım haklarıyla ilgilidir. Aynı adın bulunması tek başına ihlal demek değildir; aynı Nice sınıfına sahip olmak veya farklı sınıfta bulunmak da tek başına sonucu belirlemez. Mal/hizmetlerin ilişkisi ve ticari izlenim değerlendirilir. [USPTO açıklaması](https://www.uspto.gov/trademarks/search/likelihood-confusion).

1. **ABD'de önceki RIPPLE GROVE başvurusu var:** seri `85858297`, tescil `4414252`, Raquel Nguyen; eğitim/çocuk kitapları ve basılı bulmacalar, sınıf 16. Önceki başvuru ve kapsam [23 Temmuz 2013 resmî USPTO bülteninde](https://www.uspto.gov/web/trademarks/tmog/20130723_OG.pdf) yer alıyor. [İkincil kayıt](https://furm.com/trademarks/ripple-grove-85858297), 5 Haziran 2020 tarihinde Section 8 nedeniyle iptal edildiğini bildiriyor. **Güncel resmî durum doğrulanamadı:** TSDR tarayıcıda `429 Too Many Requests` döndürdü. İkincil sitenin iptal bilgisi kesin resmî güncel durum olarak kullanılmamalı. İptal ayrıca bütün tescilsiz hakların sona erdiği anlamına gelmez.
2. **Mevcut ticari kullanımlar var:** [Chicago Review Press](https://www.chicagoreviewpress.com/ripple-grove-products-9781641608190.php), Kasım 2022 tarihli *Ripple Grove* adlı çocuk kitabını ve Ripple Grove Press yayın markasını listeliyor. [Ripple Grove Education](https://ripplegrove.education/) eğitim hizmetleri ve bir sanal öğrenme dünyası tanımlıyor. Bunlar otomatik ihlal sonucu değildir; fakat çocuklara da sunulan bir oyun açısından araştırılması gereken yakın alanlardır. Kitaptaki hikâye, karakter ve çizimlerin oyunda kullanıldığına dair bir bulgu görülmedi.
3. **Türkiye'de canlı dar tarama:** TÜRKPATENT marka araştırmasında tüm sınıflar ve “içinde geçen” seçeneğiyle `ripple grove`, `living rings` ve `canlı halkalar` ayrı ayrı sorgulandı; her üçünde de **“Sonuç bulunamadı”** görüldü. Bu yalnız söz konusu metin sorgularının sonucudur; benzer yazım, ses, şekil ve kök markaların temizlendiği anlamına gelmez. `ripple` kök sorgusu 33, “ile eşit” sorgusu 12 kayıt döndürdü. RIPPLE LABS INC. adına `2017/95364` kaydının üst bilgisi 09/36/38/42 gösterse de açılan **Mal ve Hizmet Bilgileri** tablosunda yalnız 36/38/42 kapsamında finans, ödeme, sanal para ve bunlarla ilgili yazılım hizmetleri görüldü; oyun mal/hizmeti görülmedi. Kayıt “KISMİ YAYIN” kararı içeriyor; bu nedenle yalnız üstteki sınıf listesi üzerinden oyunla çakışma çıkarılmamalı. Bu kayıt mevcut oyuna karşı doğrudan bir marka engeli olarak saptanmadı. [Resmî araştırma ekranı](https://www.turkpatent.gov.tr/arastirma-yap?form=trademark).
4. **Sınır:** EUIPO/TMview ve WIPO sicillerinde tamamlanmış bir sorgu seti yok; tüm 177 dağıtım ülkesinde marka uygunluğu doğrulanmadı. `RippleGrove`, yakın yazımlar/sesler, logo ve ilgili sınıflar (özellikle 09/41; gerektiğinde 28 ve ilişkili mal/hizmetler) için profesyonel araştırma gerekli. `Living Rings` ve `Canlı Halkalar` için sınırlı taramada doğrudan oyun markası çatışması saptanmadı; bu “dünya çapında kayıt yok” anlamına gelmez.

Tescilsiz hakların sınırı: [USPTO common law açıklaması](https://www.uspto.gov/trademarks/basics/why-register-your-trademark).

## Oyun mekaniği / patent araştırması

İncelenen mekanik: eş merkezli halkaların bağımsız döndürülmesi, segmentlerin iç/dış ve çevresel kapılarının hizalanması, BFS ile su bağlantısının hesaplanması, bitkilerin sulanmasıyla kazanma; tek halkayı hizalayan ipucu. Kanıt: `PuzzleSession.kt`, `WaterSimulationEngine.kt`, `PuzzleModels.kt`, `PuzzleSolver.kt` ve mağaza oyun görüntüsü.

ABD Telif Ofisi oyun fikri ve oynama yöntemini, metin/görsel gibi ifade unsurlarından ayırır. Bu, marka veya patent temizliği yerine geçmez. [Games](https://www.copyright.gov/register/tx-games.html).

| Belge | Veritabanındaki durum | Mevcut uygulamayla ilişki |
| --- | --- | --- |
| [US20090088235A1 — Concentric puzzle video game](https://patents.google.com/patent/US20090088235A1/en) | Abandoned. Sayfadaki aile tablosunda tek ABD başvurusu ve tek yayın görünüyor. | Halkalı dijital bulmaca ve ipucu nedeniyle incelenmeye değer yakın teknik belge. Görünen terk edilmiş başvuru, tek başına yürürlükte verilmiş bir patent değildir. Resmî dosya durumu/aile kontrolü tamamlanmadan genel bir serbest kullanım sonucu çıkarılmaz. |
| [US5286026A — Puzzle composed of concentric rings](https://patents.google.com/patent/US5286026A/en) | Expired — Fee Related | Oluk/pimlerle birbirine bağlanan fiziksel halkalara ilişkin istemler. Android su bulmacasıyla doğrudan aynı yapı görülmedi. |
| [US8771048B2 — Computer-implemented video puzzles](https://patents.google.com/patent/US8771048B2/en) | Expired — Fee Related | İstemler video parçalarının doğru sıraya yerleştirilmesine odaklanıyor. Oyunda bu video parçası sıralama yapısı görülmedi. |
| [US10463963B2 — Controlling a user interface of a computer device](https://patents.google.com/patent/US10463963B2/en) | Active | İstemler diğer oyuncuların seviye bilgilerinden yararlanılarak oyun parametresinin değiştirilmesini içeriyor. İncelenen oyun yerel ve tek oyunculu; bu unsur görülmedi. Bu karşılaştırma kapsamlı istem eşleştirme görüşü değildir. |

Patent durumları Google Patents'in gösterdiği bilgi olarak aktarılmıştır; site kendi durum bilgilerinin hukuki kesinlik taşımadığını belirtir. `US11213751B2` gibi ilişkili aile belgeleri ve diğer ülkelerdeki başvurular bütünüyle incelenmedi. Yeni yayımlanmamış başvurular, tasarım hakları ve ülkeler arası eşdeğer istemler bu taramayla dışlanamaz. **Sınırlı taramada mevcut oyuna açıkça uygulanabilen yürürlükte bir patent engeli tespit edilmedi; “patent yoktur” sonucu verilmedi.**

## Öncelik sırası

1. Kullanılan font kaynağını ve lisansını doğrula; doğrulanamıyorsa belgelenmiş açık lisanslı fontla atlasları üret. Tüm sembol/fallback gliflerini kapsa.
2. Gerçek yayın bağımlılıkları ve yerel kitaplıklar için tam lisans/NOTICE envanteri çıkar; gereken metinleri uygulama paketine ekle ve yeni AAB'de kontrol et.
3. `ASSET_LICENSES.md` içindeki kanıtlanamayan “100% original / clean-room” kesinliğini düzelt ve hash/kaynak kayıtları ekle.
4. İsme yatırım yapmadan önce Türkiye/ABD/AB ve hedef pazarlarda 09/41 başta olmak üzere ilgili mal/hizmetler için marka vekili araştırması yaptır. ABD kaydının güncel resmî durumunu doğrula. Doğrudan isim değiştirme kararı bu raporla verilmemeli; yeni isim de önce taranmalı.
5. Patent açısından yüksek güvence isteniyorsa hedef ülkelerde uzman tarafından istem bazlı FTO incelemesi yaptır.

Google Play incelemesi fikrî mülkiyet uygunluk belgesi yerine geçmez. Bu incelemede bulunan lisans veya isim belirsizliklerinin mevcut Play bekleme süresine yol açtığını gösteren bir kanıt yoktur.
