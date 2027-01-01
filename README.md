# Aiream

Hafif, hızlı, reklamsız ve Material 3 Expressive tasarımlı Türkçe Android radyo uygulaması.

## Özellikler

- **590 Türkçe radyo istasyonu** (`app/src/main/assets/radyolar_tr.json`)
- **Türkçe duyarlı arama** (`ı/i`, `ş/s`, `ç/c`, `ğ/g`, `ö/o`, `ü/u`) ve Türkçe alfabetik sıralama (`tr-TR` `Collator`)
- **Kodla üretilen benzersiz kapaklar** — 8 farklı desen ailesi, `stream_url` tabanlı deterministik palet ve `drawWithCache` önbellekleme; bildirim/kilit ekranı için 512×512 bitmap
- **Arka planda kesintisiz yayın** — AndroidX Media3 (`MediaSessionService`), HLS (`.m3u8`), MP3/AAC, `.m3u` ve `.pls` desteği, HTTP/HTTPS yönlendirme, 2× otomatik yeniden deneme, ağ dönüşünde otomatik yeniden bağlanma, ses odağı yönetimi, kulaklık çıkınca duraklatma
- **Canlı yayın ucu** — duraklatıp devam edince canlı yayının güncel noktasından başlar
- **Uyku zamanlayıcısı** — 15 / 30 / 60 / 90 dakika ve iptal; ekran kapalıyken serviste çalışır
- **Görünüm ve renk temaları** — Sistem, Açık, Koyu ve tam `#000000` **OLED Siyah**; Mor, Mavi, Yeşil, Turuncu, Kırmızı ve Android 12+ Dinamik renk
- **Yedekleme, hesap, reklam veya bulut senkronu yoktur.** Favoriler ve ayarlar DataStore ile yalnızca cihazda saklanır.

## GitHub Actions ile Kalıcı İmzalı Release APK Üretimi

`main` dalına her gönderimde `.github/workflows/release.yml` otomatik olarak **R8 ile küçültülmüş imzalı release APK** üretir ve **Actions** sekmesindeki ilgili çalıştırmanın **Artifacts** bölümüne yükler.

Secrets tanımlanmamışsa workflow geçici bir anahtar üretip imzalar (güncellemeden önce eski uygulamayı kaldırmanız gerekir). APK artifact'i 1 gün saklanır. Güncellemelerin üzerine kurulabilmesi için kalıcı bir imzalama anahtarı oluşturun:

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
|---|---|
| `KEYSTORE_BASE64` | 2. adımda elde ettiğiniz Base64 metni |
| `KEYSTORE_PASSWORD` | Keystore oluştururken belirlediğiniz şifre |
| `KEY_ALIAS` | Anahtar takma adı (yukarıdaki örnekte `upload`) |
| `KEY_PASSWORD` | Anahtar şifresi (genellikle keystore şifresiyle aynıdır) |

Bu değerler eklendikten sonra `main` dalına gönderim yaptığınızda veya **Actions → Release APK → Run workflow** ile çalıştırdığınızda `Aiream-v1.0.<numara>.apk` kalıcı anahtarınızla imzalanmış olarak ilgili çalıştırmanın **Artifacts** bölümünde indirilebilir hale gelir.
