# ARCore Performans Optimizasyonu Rehberi

## Model Optimizasyonu
- Polycount’ları mobil GPU hedeflerine göre düşük tutun (<50k tris).
- Tekstil ve metallik yüzeylerde 1K doku çoğu sahne için yeterlidir.
- GLB/GLTF dosyalarını Draco sıkıştırmasıyla paketleyin.

## Frame & Oturum Yönetimi
- `Session.resume()` çağrılarını yalnızca ön plandayken tetikleyin; `pause()` ile kamera kullanımını bırakın.
- `SceneView` güncelleme işlerini `frame.camera.trackingState == TRACKING` durumuyla koşullandırın.
- `onFrame` içinde ağır hesapları `Dispatchers.Default` kullanarak arka plana taşıyın.

## Anchor ve Node Yönetimi
- Gereksiz anchor’ları `detach()` ederek serbest bırakın.
- Aynı düzlemde çok sayıda anchor kullanmak yerine `AnchorNode` altında çocuk düğümler taşıyın.
- Cloud Anchor’da zaman aşımı ve başarısız durumları kullanıcıya bildirip tekrar deneme sağlayın.

## Enerji ve Termal Kontrol
- Uzun oturumlarda ekran parlaklığını sabitleyin ve gerektiğinde AR güncellemelerini duraklatın.
- Sensör verisini gereksiz yere okumayın; sadece gerektiğinde Depth/Light estimation modlarını etkinleştirin.

## Native/NDK Bonus
- Ağır vektör/matris operasyonlarını C++ tarafına taşıyıp JNI ile çağırın.
- Render döngüsüne özel OpenGL ES shader’ları ekleyerek gölge/ışık hesaplarını optimize edin.

