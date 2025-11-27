# Project23 ARCore

![Proje Afişi](docs/images/furniture.png)

Project23, Google ARCore ve Sceneform üzerine kurulu, mobilya yerleşimi, hassas ölçüm, iç mekân navigasyonu ve bulut çapaları gibi dört farklı AR işlevini tek uygulamada toplayan bir referans projesidir.

## İçindekiler
- [Özellikler](#özellikler)
- [Teknoloji Yığını](#teknoloji-yığını)
- [Kurulum](#kurulum)
- [Kullanım İpuçları](#kullanım-ipuçları)
- [Katkı](#katkı)
- [Lisans](#lisans)

## Özellikler

### 🪑 Mobilya Yerleşimi
![Mobilya Yerleşimi](docs/images/furniture.png)
- PBR tabanlı 3B modelleri gerçek ölçekte yerleştirir.
- Birden fazla modeli aynı sahnede yönetir; hizalama ızgarasıyla çarpışmaları engeller.
- Sceneform’un HDR ışık probu sayesinde ortam ışığına uyum sağlar.

### 📏 AR Ölçüm
![AR Ölçüm](docs/images/measurement.png)
- Kullanıcı dokunuşlarını `Frame.hitTest` ile toplayıp segment bazlı mesafe hesabı yapar.
- Ölçüm geçmişini `MeasurementStore` aracılığıyla kalıcı olarak saklar ve CSV/PDF dışa aktarır.
- Hata payını düşürmek için orta nokta düzeltmesi ve filtrelenmiş ray sonuçları kullanır.

### 🧭 İç Mekân Navigasyonu
![İç Mekân Navigasyonu](docs/images/navigation.png)
- Waypoint grafı ile hedefe kadar yön okları ve yer işaretleri üretir.
- Sapmalarda güzergâhı tekrar hesaplayarak TTS ve görsel uyarılar sunar.
- Kat planlarını içe aktararak özelleştirilebilir düğüm/kenar yapıları oluşturur.

### ☁️ Bulut Çapaları
![Bulut Çapaları](docs/images/cloud_anchors.png)
- Google Cloud Anchors ile çapaları host/resolve eder, QR kodu üzerinden paylaşır.
- Ağ kesintilerinde yerel tampon tutar, bağlantı gelince toplu senkron yapar.
- Erişim rolü, yaşam süresi ve otomatik temizleme gibi yönetim özellikleri içerir.

## Teknoloji Yığını
- **Dil:** Kotlin (Coroutines + ViewBinding)
- **AR:** Google ARCore 1.45.0
- **Rendering:** Sceneform (Thomas Gorisse fork 1.23.0)
- **Mimari:** MVVM + Clean Architecture
- **Depolama:** SharedPreferences & Room benzeri hafif veri katmanı

## Kurulum
1. **Depoyu klonla**
   ```bash
   git clone https://github.com/harunidev/ARCore.git
   cd ARCore
   ```
2. **Android Studio** (Iguana+) ile projeyi aç, Gradle senkronunu tamamla.
3. **Cihaz bağla**: ARCore destekli Android 8.0+ cihazı USB ile bağla.
4. **Çalıştır**: `Run > Run 'app'` adımıyla debug/çıktı al.

## Kullanım İpuçları
- Uygulama ilk açıldığında kamera ve internet izinlerini ver.
- Düz yüzeyleri algılamak için cihazı yavaşça hareket ettir; oluşan noktaları tıkla.
- Üst menüden mod değiştir; her mod kendi özelleşmiş arayüz bileşenlerini getirir.
- Bulut çapası modunda QR kodu paylaşımı ile başka cihazlara sahne aktar.

## Katkı
Çatallayıp pull request göndererek kod, dokümantasyon veya 3B model katkısında bulunabilirsin. Büyük değişiklikler için issue açarak tartışma başlatman tavsiye edilir.

## Lisans
[MIT](LICENSE)
 
