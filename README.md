# ColorMosaic

ColorMosaic, karışık taşları özgün bir uçurtma motifinin hedef renklerine yerleştirdiğin çevrimdışı bir Android piksel bulmacasıdır.

## Android Studio

Depo kökünü Android Studio'da aç. Gradle JDK için 17 veya üzerini seç, Android SDK 35'i kur ve `app` yapılandırmasını çalıştır. Komut satırında `./gradlew :app:assembleDebug :app:testDebugUnitTest` ile derleme ve birim testlerini çalıştırabilirsin. Windows'ta `gradlew.bat` kullan.

## Oynanış

- Yanlış yerdeki taşa dokununca bitişik aynı renk taşlar tepsiye, boş yer kadar taşınır. Açılan yuvalar hedef rengi gösterir. Tepsiden renk seçip eşleşen boşluğa dokun. Yerleşen taşlar kilitlenir.
- Vida her iki galibiyette kazanılır. Bir bölümde en fazla bir kez kullanılır ve 12 deliği 13'e çıkarır.
- Mıknatıs her üç galibiyette kazanılır. Seçili pikselin hedef rengini tahtadan, tepsiden veya kutudan getirir. Yanlış taş varsa onunla yer değiştirir.
- İlk süpürme hakkı başlangıçta gelir. Tam dolu tepsiye uygulanır. Yeni haklar 5. bölümden itibaren her galibiyette gelir.
- Çekiç 5. bölümde açılır ve bölüm başına bir kez kullanılabilir. Seçilen taştan başlayarak komşu yanlış taşları çıkarır. Sınır 5, 10, 20 ve 40. bölümlerde sırasıyla 3, 5, 8 ve 10 taştır.
- Süpürülen ve çekiçle çıkarılan taşlar sağ üstteki kutudan geri alınabilir. İlerleme Room ile cihazda tutulur.

`index.html` dosyası bağımsız tarayıcı prototipidir.
