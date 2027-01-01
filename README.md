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

## Öne Çıkan Özellikler

| Özellik | Açıklama |
| :--- | :--- |
| **590 Türkçe İstasyon** | Dahili `radyolar_tr.json` listesiyle anında açılan geniş radyo arşivi |
| **Türkçe Duyarlı Arama** | `ı/i`, `ş/s`, `ç/c`, `ğ/g`, `ö/o`, `ü/u` eşleşmesi ve `tr-TR` alfabetik sıralama; açılışta klavyeyi otomatik açmayan sakin başlangıç |
| **Favoriler ve Özel Listeler** | Favori istasyonların yanında kendi çalma listelerini oluşturma, yeniden adlandırma, silme ve toplu istasyon ekleme |
| **Kesintisiz Arka Plan Yayını** | AndroidX Media3 (`MediaSessionService`) ile HLS (`.m3u8`), MP3/AAC, `.m3u` ve `.pls` desteği; ağ dönüşünde otomatik yeniden bağlanma |
| **Canlı Yayın Kalitesi** | Oynatma ekranında aktif yayının gerçek kodek, bit hızı ve örnekleme hızını gösterme |
| **Akıllı Bildirim ve Kilit Ekranı** | İstasyon değiştirirken kapanıp açılmayan bildirim paneli; kilit ekranını kaplamayan dengeli kapak görünümü |
| **Uyku Zamanlayıcısı** | 15 / 30 / 60 / 90 dakika ve iptal seçenekleriyle canlı geri sayım; ekran kapalıyken serviste güvenilir kapanış |
| **Tam Gizlilik** | Hesap, reklam, analitik, bulut senkronu veya otomatik yedekleme yok; tüm tercihler ve listeler yalnızca cihazda (DataStore) saklanır |

---

## Görsel Kimlik ve Dinamik Kapaklar

<div align="center">
  <img src="docs/covers.jpg" alt="Aiream Prosedürel Kapak Galerisi" width="100%" />
</div>

- Her radyo istasyonu için `stream_url` tabanlı, **deterministik ve benzersiz geometrik kapak** üretilir — internetten kapak indirmeye gerek kalmaz.
- Listelerde, mini oynatıcıda ve liste pencerelerinde uygulama ikonuyla birebir aynı **8 yapraklı yumuşak dalgalı rozet çerçeve** kullanılır.
- Tam ekran oynatıcı, çalan istasyonun kapağından üretilen **çizgisiz ve yumuşak ortam ışığı geçişleriyle** (dithering destekli) renklenir.

---

## Görünüm ve Renk Temaları

<div align="center">
  <img src="docs/themes.jpg" alt="Aiream Tema Paletleri" width="100%" />
</div>

**Görünüm Modları**
- **Sistem** · **Açık** · **Koyu** · **OLED Siyah** (`#000000` gerçek siyah)

**Renk Paletleri**
- **Aiream** *(Varsayılan)* — Gece mürdümü, canlı mercan ve gün batımı tonları
- **Mor** · **Mavi** · **Yeşil** · **Turuncu** · **Kırmızı**
- **Dinamik** — Android 12+ duvar kağıdı renkleriyle otomatik uyum

Alt sistem gezinme ve durum çubuğu renkleri seçili temaya göre anlık olarak uyum sağlar.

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

## GitHub Actions ile İmzalı Release APK Üretimi

`main` dalına her gönderimde `.github/workflows/release.yml` otomatik olarak **R8 ile küçültülmüş imzalı release APK** üretir ve **Actions** sekmesindeki ilgili çalıştırmanın **Artifacts** bölümüne yükler.

> **Not:** Secrets tanımlanmamışsa workflow geçici bir anahtar üretip imzalar (güncellemeden önce eski uygulamayı kaldırmanız gerekir). APK artifact'i **1 gün** saklanır.

### 1. Kalıcı keystore oluşturun

Bilgisayarınızda JDK kuruluysa terminalde şu komutu çalıştırın:

```bash
keytool -genkeypair -v \
  -keystore aiream-release.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias upload
```

> **`aiream-release.jks` dosyasını asla GitHub deposuna yüklemeyin!** Güvenli bir yerde yedekleyin.

### 2. Keystore dosyasını Base64'e çevirin

**Linux / macOS:**
```bash
base64 -i aiream-release.jks | tr -d '\n'
```

**Windows (PowerShell):**
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("aiream-release.jks"))
```

### 3. GitHub Secrets değerlerini ekleyin

Depoda **Settings → Secrets and variables → Actions → New repository secret** yolunu izleyerek aşağıdaki 4 gizli değişkeni ekleyin:

| Secret adı | Değer |
| :--- | :--- |
| `KEYSTORE_BASE64` | 2. adımda elde ettiğiniz Base64 metni |
| `KEYSTORE_PASSWORD` | Keystore oluştururken belirlediğiniz şifre |
| `KEY_ALIAS` | Anahtar takma adı (yukarıdaki örnekte `upload`) |
| `KEY_PASSWORD` | Anahtar şifresi (genellikle keystore şifresiyle aynıdır) |

Bu değerler eklendikten sonra `main` dalına gönderim yaptığınızda veya **Actions → Release APK → Run workflow** ile çalıştırdığınızda **`Aiream-v1.0.apk`** kalıcı anahtarınızla imzalanmış olarak ilgili çalıştırmanın **Artifacts** bölümünde indirilebilir hale gelir.

---

<div align="center">
  <sub>Aiream v1.0 · Hafif, reklamsız, tamamen cihazda çalışan Türkçe radyo deneyimi.</sub>
</div>
