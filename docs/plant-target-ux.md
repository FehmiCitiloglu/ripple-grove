# Sulanacak bitkilerin görünürlüğü

Sulanması gereken bitkilerin küçük dekorlarla karışmasını azaltmak için susuz bitki çizimi 68'den 112 sanal birime (yaklaşık %65), çiçeklenmiş bitki çizimi 92'den 128'e büyütüldü. Dekorlar 36–42 birime indirildi. Bitkilerdeki sabit damla işareti su ihtiyacını, onay işareti sulanmış durumu gösterir; durum yalnız renkle anlatılmaz.

Bitkiye veya durum rozetine dokunmak bitkiyi vurgular ve adını, su durumunu ve varsa bonus niteliğini gösterir. Bu seçim hamle harcamaz. Bilgi kartındaki sulama sayacı yalnız zorunlu hedefleri sayar. Yönlendirmeler Türkçe ve İngilizce sunulur; azaltılmış hareket ayarında büyüme sıçraması kapatılır.

Çizim ve dokunma denetimi ortak `PlantTargetLayout` geometrisini kullanır: bitkiler merkezden 280, rozetler 326 birim uzaktadır. Geniş dokunma alanları bitki gövdesini, üst kısmını ve rozeti kapsar; yakın hedefler arasında en yakını seçilir. Merkezden 244 birime kadar olan halka alanı her zaman halka kontrolüne ayrılır.

## Doğrulama

- `:core:test`: iki çalıştırmada da **42 test**, sıfır başarısızlık ve atlama. Geometri testleri dar ekrana sığmayı, halka hareketlerinin önceliğini, rozetleri, geniş dokunma alanlarını ve yakın hedef seçimini kapsar.
- `:android:assembleDebug`: başarılı.
- `:android:lintDebug`: **0 hata, mevcut 21 uyarı**.
- `git diff --check`: temiz.
- Android emülatöründe 1080×2424 ve 720×1280 ekranlar görsel olarak incelendi. [İngilizce hedefler](evidence/plant-visibility/goals-en.png), [sürükleme modunda doğu bitkisi seçimi](evidence/plant-visibility/focused-east-drag-en.png) ve [dokunma modunda batı bitkisi seçimi](evidence/plant-visibility/focused-west-tap-en.png) kaydedildi; iki seçimde de hamle sayısı 0 kaldı.
- Son APK ile 720×1280 boyutunda [Türkçe hedefler](evidence/plant-visibility/compact-goals-tr.png) ve [kompakt dikey ekran](evidence/plant-visibility/compact-portrait-tr.png) kontrol edildi.
- [Kısmen sulanan ada](evidence/plant-visibility/partial-watered-tr.png): sayaç 2/3 iken sulanan iki bitki onay, susuz bitki damla işareti gösteriyor.

Fiziksel telefonda dokunma ve okunabilirlik testi yapılmadı.
