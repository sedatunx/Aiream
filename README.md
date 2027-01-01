<div align="center">

<img src="docs/banner.jpg" alt="Aiream Banner" width="100%" />

<br />

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="Aiream Uygulama İkonu" width="96" />

# Aiream

**Hafif, hızlı ve reklamsız Türkçe radyo uygulaması.**  
Material 3 Expressive tasarım diliyle Android için özenle geliştirildi.

<p>
  <img src="https://img.shields.io/badge/Sürüm-1.0-FF5232?style=for-the-badge&labelColor=1D152C" alt="Sürüm 1.0" />
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&labelColor=1D152C&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?style=for-the-badge&labelColor=1D152C&logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
  <img src="https://img.shields.io/badge/Reklam-Yok-00B87C?style=for-the-badge&labelColor=1D152C" alt="Reklam Yok" />
</p>

</div>

---

## İndirme ve Kurulum

1. Bu deponun sağ tarafındaki **Releases** bölümüne girin.
2. En güncel sürüm (**`v1.0`**) altındaki **Assets** kısmından **`Aiream-v1.0.apk`** dosyasını indirin.
3. İndirilen APK dosyasını Android 8.0 veya üzeri cihazınızda açıp kurun.
   *(İlk kurulumda sistem "Bilinmeyen uygulamaları yükle" izni isteyebilir.)*

> **Gizlilik:** Aiream'da hesap oluşturma, reklam, analitik veya bulut senkronizasyonu yoktur. Favorileriniz, özel listeleriniz ve tema tercihleriniz yalnızca cihazınızda saklanır.

---

## Ekran Görüntüleri

<div align="center">

| İstasyonlar | Oynatıcı | Favoriler & Listeler | Ayarlar |
| :---: | :---: | :---: | :---: |
| <img src="docs/screen-stations.png" alt="İstasyonlar Ekranı" width="210" /> | <img src="docs/screen-player.png" alt="Tam Ekran Oynatıcı" width="210" /> | <img src="docs/screen-favorites.png" alt="Favoriler ve Özel Listeler" width="210" /> | <img src="docs/screen-settings.png" alt="Ayarlar ve Temalar" width="210" /> |

</div>

---

## Öne Çıkan Özellikler

| Özellik | Açıklama |
| :--- | :--- |
| **590 Türkçe İstasyon** | Dahili radyo listesiyle anında açılan geniş Türkçe radyo arşivi |
| **Türkçe Duyarlı Arama** | `ı/i`, `ş/s`, `ç/c`, `ğ/g`, `ö/o`, `ü/u` eşleşmesi ve `tr-TR` alfabetik sıralama; açılışta klavyeyi otomatik açmayan sakin başlangıç |
| **Favoriler ve Özel Listeler** | Favorilere eklemenin yanında kendi çalma listelerinizi oluşturma, yeniden adlandırma, silme ve toplu istasyon seçimi |
| **Kesintisiz Arka Plan Yayını** | AndroidX Media3 ile HLS (`.m3u8`), MP3/AAC, `.m3u` ve `.pls` desteği; bağlantı koptuğunda otomatik yeniden deneme |
| **Canlı Yayın Kalitesi** | Oynatıcı ekranında aktif yayının gerçek kodek, bit hızı ve örnekleme hızını gösterme |
| **Bildirim ve Kilit Ekranı** | İstasyon değiştirirken kapanıp açılmayan medya bildirimi; kilit ekranını tamamen kaplamayan dengeli kapak görünümü |
| **Uyku Zamanlayıcısı** | 15 / 30 / 60 / 90 dakika ve iptal seçenekleriyle canlı geri sayım; ekran kapalıyken güvenilir kapanış |

---

## Görsel Kimlik ve Dinamik Kapaklar

<div align="center">
  <img src="docs/covers.jpg" alt="Aiream Prosedürel Kapak Galerisi" width="100%" />
</div>

- Her istasyon için yayın adresine (`stream_url`) bağlı **benzersiz geometrik kapak** otomatik üretilir; ekstra kapak indirmesi yapılmaz.
- Listelerde, mini oynatıcıda ve liste pencerelerinde uygulama ikonuyla aynı **8 yapraklı yumuşak dalgalı rozet çerçeve** kullanılır.
- Tam ekran oynatıcı, çalan istasyonun kapağından türetilen **yumuşak ve çizgisiz ortam ışığı geçişleriyle** renklenir.

---

## Görünüm ve Renk Temaları

<div align="center">
  <img src="docs/themes.jpg" alt="Aiream Tema Paletleri" width="100%" />
</div>

- **Görünüm Modları:** Sistem · Açık · Koyu · **OLED Siyah** (`#000000` gerçek siyah)
- **Renk Paletleri:** **Aiream** *(Varsayılan)* · Mor · Mavi · Yeşil · Turuncu · Kırmızı · **Dinamik** *(Android 12+)*
- Durum ve gezinme çubuğu renkleri seçilen temaya otomatik uyum sağlar.

---

## Teknoloji Altyapısı

| Katman | Teknoloji |
| :--- | :--- |
| **Dil & Arayüz** | Kotlin, Jetpack Compose, Material 3 Expressive |
| **Medya Motoru** | AndroidX Media3 (ExoPlayer, HLS, MediaSession, OkHttp DataSource) |
| **Yerel Saklama** | Jetpack DataStore Preferences (`allowBackup="false"`) |
| **Minimum / Hedef SDK** | Android 8.0 (API 26) / API 37 |
| **Derleme & Küçültme** | Gradle (Kotlin DSL), R8 + kaynak küçültme |

---

## Geliştiriciler İçin

<details>
<summary><b>GitHub Actions ile otomatik Release APK derleme ve imzalama</b></summary>

<br />

`main` dalına her gönderimde `.github/workflows/release.yml` otomatik olarak **R8 ile küçültülmüş imzalı release APK** üretir, hem çalıştırmanın **Artifacts** bölümüne (1 gün saklanır) hem de **Releases** altındaki **`v1.0`** sürümüne **`Aiream-v1.0.apk`** olarak ekler.

#### 1. Kalıcı keystore oluşturun

```bash
keytool -genkeypair -v \
  -keystore aiream-release.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias upload
```

> **`aiream-release.jks` dosyasını asla depoya yüklemeyin!** Güvenli bir yerde yedekleyin.

#### 2. Keystore dosyasını Base64'e çevirin

**Linux / macOS:**
```bash
base64 -i aiream-release.jks | tr -d '\n'
```

**Windows (PowerShell):**
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("aiream-release.jks"))
```

#### 3. GitHub Secrets değerlerini ekleyin

Depoda **Settings → Secrets and variables → Actions → New repository secret** yolunu izleyerek şu 4 gizli değişkeni tanımlayın:

| Secret adı | Değer |
| :--- | :--- |
| `KEYSTORE_BASE64` | 2. adımda elde ettiğiniz Base64 metni |
| `KEYSTORE_PASSWORD` | Keystore şifresi |
| `KEY_ALIAS` | Anahtar takma adı (örnekte `upload`) |
| `KEY_PASSWORD` | Anahtar şifresi |

Secrets tanımlanmamışsa workflow geçici bir anahtar ile imzalar (bu durumda güncellemeden önce cihazdaki eski uygulamayı kaldırmak gerekir).

</details>

---

<div align="center">
  <sub>Aiream v1.0 · Hafif, reklamsız ve tamamen cihazda çalışan Türkçe radyo deneyimi.</sub>
</div>
