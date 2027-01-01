# Aiream: Android Radyo Uygulaması

Bu dosyadaki uygulamayı eksiksiz üret. Yer tutucu, TODO veya yarım özellik bırakma. Proje GitHub'a yüklendiğinde GitHub Actions ile **imzalı release APK** üretip GitHub Releases'e koymalı.

## 1. Temel bilgiler

- Ad: **Aiream**
- Paket adı / applicationId: `com.sedatunx.aiream`
- Dil: Kotlin, Jetpack Compose, tek modül, tek Activity
- Arayüz dili: Türkçe
- minSdk 26; compileSdk ve targetSdk kullanılan kütüphanelerle uyumlu en güncel kararlı sürüm
- Arayüz: `androidx.compose.material3:material3:1.5.0`, Material 3 Expressive (`MaterialExpressiveTheme`, expressive hareketler, şekil değişimi, yeni liste ve düğme bileşenleri)
- Ses: AndroidX Media3 (ExoPlayer, HLS, Session)
- Kişisel kullanım: hafif ve akıcı olmalı, eski telefonda kasmamalı. Gereksiz kütüphane, analitik, reklam, hesap yok.
- **Yedekleme, dışa/içe aktarma, bulut senkronu YOK.**

## 2. Ekli dosyalar

- `radyolar_tr.json`: `app/src/main/assets/radyolar_tr.json` konumuna koy. Biçimi `[{"name": "...", "stream_url": "..."}]`, 590 istasyon. İçeriği kısaltma, değiştirme, örnek veriyle doldurma. Dosyayı aynen yazamıyorsan boş bırakma veya uydurma; bana elle yüklememi söyle.
- Logo görseli: uygulama ikonu için referans (bkz. bölüm 7).

## 3. Ekranlar

**Radyolar (ana ekran)**
- Tüm istasyonlar `LazyColumn` ile; her satırda kapak, isim, favori düğmesi.
- Üstte arama. Türkçe harflere duyarsız olsun (ı/i, ş/s, ç/c, ğ/g, ö/o, ü/u).
- Alfabetik sıralama Türkçe kurallarına göre (`Collator`, `tr-TR`).
- Çalan istasyon listede belirgin olsun.

**Favoriler**
- Favori istasyonlar; boşsa kısa açıklama.
- DataStore ile kalıcı, anahtar `stream_url`.

**Mini oynatıcı**
- Altta sabit: kapak, isim, durum (bağlanıyor / çalıyor / hata), oynat-duraklat.
- Dokununca tam ekran oynatıcı açılır.

**Tam ekran oynatıcı**
- Büyük kapak, istasyon adı, varsa yayının ICY şarkı bilgisi.
- Önceki, oynat/duraklat, sonraki, favori, uyku zamanlayıcı (15/30/60/90 dk, iptal).
- Önceki/sonraki, istasyonun seçildiği listeye (tümü, arama, favoriler) göre çalışır.

**Ayarlar**
- Görünüm: Sistem, Açık, Koyu, **OLED siyah** (arka plan ve ana yüzeyler tam `#000000`).
- Renk teması: Mor (varsayılan, logoya uygun), Mavi, Yeşil, Turuncu, Kırmızı; Android 12+ için Dinamik renk.
- Her renk teması açık, koyu ve OLED modunda okunaklı olmalı.
- Seçimler kalıcı olsun.

## 4. Kapaklar (kodla üretilecek)

Hazır resim dosyası kullanma. Kapakları Compose `Canvas` ile üret:

- Tohum (seed) istasyonun `stream_url` değerinden gelsin: aynı istasyon her açılışta aynı kapağı alsın.
- En az 8 desen ailesi: dalgalar, iç içe halkalar, blob şekiller, ekolayzır çubukları, Material şekilleri (kurabiye, yonca), nokta ızgarası, güneş ışınları, katmanlı yaylar.
- Renk paleti, açı, ölçek ve konum da tohumdan türesin; böylece yüzlerce farklı görünüm oluşsun.
- İsmin ilk harfi isteğe bağlı olarak desenin üzerinde okunaklı biçimde dursun.
- Kaydırırken kasmamalı: nesneleri `drawWithCache` ile hazırla; listede animasyon ve bulanıklık yok.
- Bildirim ve kilit ekranı için aynı kapağı 512x512 bitmap olarak üretip MediaMetadata'ya ver.

## 5. Arka planda çalma

- `MediaSessionService` kullan; arayüz `MediaController` ile bağlansın.
- `foregroundServiceType="mediaPlayback"`; izinler: `INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK`, `POST_NOTIFICATIONS`.
- Bildirim ve kilit ekranı kontrolleri, kulaklık/Bluetooth tuşları çalışsın.
- Ses odağı yönetilsin (arama gelince dur), kulaklık çıkınca duraklasın.
- `setWakeMode(C.WAKE_MODE_NETWORK)` kullan.
- Uyku zamanlayıcı serviste çalışsın; ekran kapalıyken de işlesin.
- Duraklatıp devam edince canlı yayının güncel noktasından başlasın.

## 6. Yayın dayanıklılığı

- `android:usesCleartextTraffic="true"` (listede `http://` linkler var).
- HTTP ve HTTPS arası yönlendirmelere izin ver.
- `.m3u8` (HLS), düz MP3/AAC, `.m3u` ve `.pls` bağlantılarını destekle.
- Yayın açılmazsa 2 kez yeniden dene, sonra "Yayın açılamadı" mesajı göster. Uygulama çökmesin, sonsuz döngüye girmesin.
- İnternet gidip gelince son istasyona yeniden bağlanmayı dene (kullanıcı duraklatmadıysa).
- Son çalınan istasyon hatırlansın; uygulama açılınca kendiliğinden çalmasın.

## 7. Uygulama ikonu

Ekli logoyu referans alıp **vektör** olarak yeniden çiz, Android adaptive icon yap:

- Ön plan: mor-pembe blob, beyaz oynat üçgeni, sağ üstte iki yayın dalgası. Hepsi 108dp tuvalin ortadaki 66dp güvenli alanında kalsın.
- Arka plan: siyah, köşelerde hafif mor dalgalar.
- Görseldeki yuvarlatılmış kare çerçeveyi ve dış siyah boşluğu çizme; maskeyi Android uygular.
- Android 13 temalı ikon için tek renkli (monochrome) katman ekle.
- Bildirim için sade, tek renkli küçük ikon üret.

## 8. GitHub derlemesi

`.github/workflows/release.yml` oluştur:

- Tetikleme: `main` dalına push ve `workflow_dispatch`.
- `permissions: contents: write`
- JDK ve Gradle kurulumunu action'larla yap; Gradle sürümünü workflow içinde sabitle (`gradle-wrapper.jar` dosyasına bağımlı olma). Gradle, AGP, Kotlin ve Compose sürümleri birbiriyle uyumlu olsun.
- `assembleRelease` çalıştır; **debug APK yayınlama**.
- `isMinifyEnabled = true`, `isShrinkResources = true` (R8).
- `versionCode` = workflow çalışma numarası, `versionName` = `1.0.<numara>`.
- `Aiream-v1.0.<numara>.apk` dosyasını `v1.0.<numara>` etiketiyle GitHub Release olarak yayınla.

**İmzalama**
- Secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
- Secrets yoksa workflow geçici bir anahtar üretip imzalasın ve Release notuna "geçici imza: güncellemeden önce eski uygulamayı kaldırın" yazsın.
- README'de kalıcı anahtarın nasıl üretilip Secrets'a ekleneceğini adım adım anlat.
- Anahtar dosyasını depoya koyma.

## 9. Teslim öncesi kontrol

- Proje hatasız derleniyor, tüm import ve bağımlılıklar tam.
- R8 sonrası release APK açılıyor ve çalıyor.
- JSON'daki 590 istasyon listeleniyor.
- Ekran kapalıyken yayın devam ediyor.
- OLED modunda arka plan tam siyah.
- Favoriler ve tema uygulama yeniden açılınca korunuyor.
