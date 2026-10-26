# Google Play yayın dosyaları — Ripple Grove

Bu paket, reklamsız Android `1.0.2` sürümü için hazırlanmıştır. Paket adı `com.ripplegrove.livingrings`; mağaza hesabı `fehmi@kaizokuoni.com` olmalıdır.

## Dosyalar

- `metadata/en-US/` ve `metadata/tr-TR/`: başlık, kısa açıklama, tam açıklama ve sürüme göre `changelogs/*.txt`
- Her dilin `images/icon.png`: mevcut uygulama simgesi, 512×512 PNG
- Her dilin `images/featureGraphic.jpg`: mevcut özellik görselinin alfa kanalsız JPEG kopyası, 1024×500
- `release-notes.json`: iki dilde güncel sürüm notları
- `listing-character-counts.json`: karakter sayıları
- `../Evidence/20261017/`: yerel doğrulama kanıtları

`phoneScreenshots/` dizinlerine yalnız son reklamsız derlemeden alınan gerçek telefon görüntüleri konulmalıdır. Eski `store_assets/` görüntüleri otomatik kopyalanmamıştır. Her dil için en az iki görüntü gerekir. Play'in ekran görüntüsü kuralına uygun olarak JPEG veya alfa kanalsız PNG kullanılmalı; telefon görüntüsünün her kenarı 320–3840 piksel aralığında olmalı ve uzun kenar kısa kenarın iki katını aşmamalıdır. Uygun boyutta yeni bir cihaz/emülatör yakalaması tercih edilir.

## Metin uzunlukları

| Dil | Başlık / 30 | Kısa / 80 | Tam / 4000 | Sürüm notu / 500 |
| --- | ---: | ---: | ---: | ---: |
| en-US | 26 | 74 | 1555 | 277 |
| tr-TR | 28 | 70 | 1593 | 269 |

## Yerel doğrulama

```sh
gplay validate listing --dir Publishing/GooglePlay/metadata --output table
gplay validate screenshots --dir Publishing/GooglePlay/metadata --output table
```

Görseller için ayrıca boyut, alfa kanalı ve gerçek ekran içeriği kontrol edilmelidir; CLI'nin temel dosya kontrolü tek başına bunu kanıtlamaz.

## Play Console ortak alanları

- Tür: Oyun; kategori: Bulmaca
- İletişim: Fehmi Çitiloğlu — `fehmi@kaizokuoni.com`
- Gizlilik: https://fehmicitiloglu.github.io/ripple-grove-privacy/
- Reklam: Hayır; uygulama içi satın alma: Yok
- Hesap/erişim: Giriş veya özel erişim gerekmez
- Veri güvenliği: Oyun cihaz dışına kullanıcı verisi toplamaz/paylaşmaz; reklam, analitik veya izleme SDK'sı içermez

Uygulamanın yaşı/hedef kitlesi, IARC anketi, ülke/fiyat ve hesap beyanları Play Console'da gerçek bilgilerle tamamlanır. Bu paket yayın veya Google onayı kanıtı değildir.

Görsel kuralları kaynağı: [Google Play preview assets](https://support.google.com/googleplay/android-developer/answer/9866151).
