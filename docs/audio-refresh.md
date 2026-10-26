# Ses yenilemesi — 26 Ekim 2026

Sekiz eski sentez sesin yerini altı kısa efekt, iki doğa kaydı ve bir sakin ambient müzik katmanı aldı. Halka döndürmede hafif bir tel tınısı, arayüzde kısa bir tıklama, su bağlantısında kabarcık; çiçeklenme, ödül ve bölüm sonunda birbirinden farklı pizzicato motifleri kullanılıyor. Gerçek kuş ve nehir kayıtlarına düşük seviyede Heavenly Loop eşlik ediyor.

Kaynaklar Kenney, rubberduck, isaiah658 ve Thimras tarafından CC0 ile yayımlandı. Tam dosya eşlemesi, sanatçı bağlantıları ve lisanslar [varlık envanterinde](../ASSET_LICENSES.md); indirme adresleri, kaynak ve çıktı SHA-256 değerleri ile ses ölçümleri [kilit dosyasında](audio-assets.lock.json) bulunur.

## Oyun içindeki davranış

- Mevcut müzik ve ses efekti açma/kapama ayarları ile ses seviyeleri korunur. Müzik ayarı kuş ambiyansını ve sakin müziği, ses efekti ayarı kısa efektleri ve oyun sırasındaki su akışını kontrol eder.
- Ambiyans katmanları bir saniyelik geçişle devreye girer. Su akışı aktif oyun ekranından çıkarken yumuşakça kapanır. Açıkça sessize alma ve uygulamayı arka plana atma sesi hemen durdurur.
- Kanal ve çiçeklenme sesleri arasında en az 180 ms bırakılır; yeni geri bildirim önceki bu iki efektin kuyruğunu keser. Böylece sürükleme sırasında uzun seslerin üst üste birikmesi azaltılır.
- Kısa efektler belleğe yüklenen WAV, üç uzun katman akış halinde çalınan Ogg Vorbis dosyalarıdır. Sesler uygulama paketine dahildir; çalışırken indirme gerekmez.

Kuş döngüsünde iki saniyelik çapraz geçişle 28,688 saniyelik çıktı hazırlanır. Nehir kaydının 45–109. saniyeleri alınır, dört saniyelik çapraz geçişle 60 saniyelik döngü elde edilir. Müzik kaynağının yaklaşık 33,652 saniyelik döngüsü korunur.

## Kaynaklardan yeniden hazırlama

Python ortamında `numpy`, `scipy` ve `soundfile` gereklidir. Proje kökünden:

```sh
python3 scripts/prepare_audio.py --sources /tmp/ripple-grove-audio-sources --download
python3 scripts/prepare_audio.py --verify
```

İlk komut kaynakları belirtilen klasöre indirip oyun seslerini yeniden hazırlar. İkinci komut depodaki çıktıları kilit dosyasına göre kontrol eder. İndirilmiş kaynaklarla yeniden hazırlamak için `--download` seçeneği kaldırılabilir. Kaynak/çıktı değişiklikleri kilit dosyasıyla birlikte incelenmelidir.

`scripts/generate_audio_and_store_assets.py` artık yalnızca mağaza ikonlarını üretir; eski sentez sesleri yeniden yazmaz.

## Doğrulama

- `:core:test`: **35 test geçti**; bunların 7'si yeni ses testidir. Hata, başarısızlık veya atlanan test yok.
- `:android:assembleDebug`: başarılı. `android/build/outputs/apk/debug/android-debug.apk` içindeki dokuz ses, kilit dosyasındaki SHA-256 değerleriyle birebir eşleşir; eski WAV ambiyansları paketten çıkarılmıştır.
- `:android:lintDebug`: **0 hata, 21 uyarı**. İlk çevrimdışı deneme önbellekte bulunmayan iki coroutine bağımlılığında durdu; çevrimiçi tekrar başarılı oldu. Android birim testi kaynağı yok (`:android:testDebugUnitTest NO-SOURCE`); 35 test core modülündedir.
- Dosya denetimi: dokuz sesin kod çözümü, dosya listesi, hash'i ve örnek hızı doğrulandı. 44,1 kHz; kısa efektler mono PCM16, uzun katmanlar stereo Vorbis. En yüksek örnek seviyesi yaklaşık −8 dBFS; dijital taşma yok. Toplam oyun sesi **2.153.666 bayt**.
- **Pixel_10a / Android emülatörü:** menüde iki, oyunda üç MediaPlayer katmanı çalışıyor. Müzik kapalıyken iki arka plan katmanı duruyor. Efekt kapalıyken oyunda su katmanı başlamıyor; müzik/kuşlar devam ediyor. Uygulama arka plana geçince üç katman duraklıyor, dönüşte yeniden oynuyor. Her iki ayar başlangıçtaki açık durumuna geri getirildi. `RippleAudio`, `MediaPlayer`, `SoundPool` veya `AndroidRuntime` hata kaydı görülmedi. [Oynatıcı durum kaydı](evidence/audio-refresh/android-runtime.json).
- [24 saniyelik ses önizlemesi](evidence/audio-refresh/preview.wav), teslim edilen dosyalar ve oyunun varsayılan mix seviyeleriyle çevrimdışı hazırlanmıştır; cihaz kaydı değildir. Sırasıyla arayüz (3 sn), halka (5 sn), bağlantı (7 sn), çiçek (10 sn), ödül (13 sn), zafer (16 sn). Karma tepe seviyesi −13,5 dBFS.
- Fiziksel telefonda hoparlör/kulaklık dinleme değerlendirmesi yapılmadı. Bu çalışma yerel proje ve test APK'sı içindir; mağaza yayını yapılmadı.
