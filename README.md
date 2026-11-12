# LifeOS 🚀

> Tek uygulamada yaşam asistanı — Türkçe & Farsça (RTL) tam destek, yerleşik AI, VLESS proxy ve daha fazlası.

[![CI](https://github.com/piyamijj/Lifeos/actions/workflows/ci.yml/badge.svg)](https://github.com/piyamijj/Lifeos/actions/workflows/ci.yml)

## Özellikler

| Özellik | Açıklama |
|---------|----------|
| 🌍 **Çift Dil** | Türkçe & Farsça, tek dokunuşla değişim, tam RTL, Farsça rakam seçeneği |
| 🧮 **Bilimsel Hesap Makinesi** | sin/cos/tan/√/log/ln/π/e, parantez, üst alma |
| 👣 **Adım Sayar** | Donanım sensörü, günlük hedef, 30 günlük grafik |
| 📍 **Konum** | Şehir/ülke/koordinat, ters geocoding, çevrimdışı yedek |
| ❤️ **Nabız Ölçümü** | Kamera + flaş PPG, canlı dalga formu, sinyal kalitesi |
| 📰 **Haber Bandı** | RSS, çevrimdışı önbellek, dil bazlı besleme |
| 🤖 **AI Asistan** | Hafızalı sohbet (RAG), dil öğretmeni, soru çözücü |
| 🔐 **VLESS Proxy** | Tam URL ayrıştırma, VpnService, şifreli saklama |
| 🌐 **Dahili Tarayıcı** | WebView, URL çubuğu, VLESS tüneli |

---

## Mimarisi

```
MVVM + Katmanlı Yap + Hilt DI + Coroutines/Flow
├── feature/dashboard     → Ana ekran kutucukları + haber bandı
├── feature/calculator    → Bilimsel hesap makinesi motoru
├── feature/pedometer     → Sensör + Room + Foreground Service
├── feature/location      → FusedLocation + Geocoder
├── feature/heartrate     → CameraX PPG + dalga formu
├── feature/news          → RSS/Jsoup + Room önbellek + WorkManager
├── feature/ai/
│   ├── chat              → RAG hafızalı sohbet, silme
│   ├── teacher           → Dil öğretmeni, seri takibi
│   └── solver            → Soru çözücü, OCR (galeri/kamera)
├── feature/vless         → URL ayrıştırma + VpnService + şifreli saklama
├── feature/browser       → WebView tarayıcısı
└── feature/settings      → EncryptedSharedPreferences
```

---

## Derleme

### Gereksinimler
- Android Studio Hedgehog veya üstü
- JDK 17
- Android SDK 34

### Adımlar

```bash
git clone https://github.com/piyamijj/Lifeos.git
cd Lifeos
./gradlew assembleDebug
```

---

## GitHub Secrets (Release APK için)

Repo Settings → Secrets → Actions → New repository secret:

| Secret Adı | Değer |
|------------|-------|
| `KEYSTORE_BASE64` | `keytool` ile oluşturulan keystore'un base64 kodlaması |
| `KEYSTORE_PASSWORD` | Keystore parolası |
| `KEY_ALIAS` | Anahtar takma adı |
| `KEY_PASSWORD` | Anahtar parolası |

### Keystore Oluşturma

```bash
# 1. Keystore oluştur
keytool -genkey -v \
  -keystore lifeos.keystore \
  -alias lifeos \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000

# 2. Base64 kodla
base64 -w 0 lifeos.keystore > lifeos_keystore_b64.txt
# Bu dosyanın içeriğini KEYSTORE_BASE64 secret olarak ekle

# 3. Keystore dosyasını güvenli yerde sakla (repoya ekleme!)
```

### Release APK Yayınlama

```bash
git tag v1.0.0
git push origin v1.0.0
# GitHub Actions otomatik olarak imzalı APK üretir ve Release olarak yayınlar
```

---

## AI API Yapılandırması

Uygulama içinden **Ayarlar** ekranına gidin:
- **API Adresi**: Örn. `https://top-tools-ai.com/api/v1`
- **Model**: Örn. `Top-Tools-Ai-Basic`
- **API Anahtarı**: `sk-...` (EncryptedSharedPreferences'ta şifreli saklanır)

> ⚠️ API anahtarı **asla** repoya commit edilmez.

---

## VLESS Proxy

Ayarlar veya VLESS ekranından `vless://` formatında bağlantı yapıştırın.

```
vless://UUID@sunucu:443?security=tls&sni=domain.com&type=ws&path=/vless#Proxy
```

Desteklenen parametreler: `security`, `sni`, `flow`, `type`, `path`, `fp`, `pbk`, `sid`

> ⚠️ **Kendi sunucunuzu kullanın.** Uygulama hiçbir sunucu bilgisi içermez. Bağlantı şifreli olarak cihazınızda saklanır.

> **Not:** Xray-core/sing-box AAR entegrasyonu manuel adım gerektirir. Bkz. [`LifeOsVpnService.kt`](app/src/main/java/com/lifeos/app/feature/vless/LifeOsVpnService.kt)

---

## Gerçek Cihazda Test Edilmesi Gerekenler

| Özellik | Neden elle test gerekir |
|---------|------------------------|
| Adım Sayar | Donanım sensörü gerekli |
| Nabız Ölçümü | Gerçek kamera + flaş gerekli |
| Konum | GPS/ağ konum servisi gerekli |
| VLESS VPN | VpnService izni + gerçek sunucu gerekli |
| Kamera PPG | CameraX gerçek cihazda test edilmeli |

---

## Web Preview (Vercel)

```bash
cd web
npm install
npm run dev
# http://localhost:3000
```

VLESS yapılandırıcı: `http://localhost:3000/vless`

---

## Gizlilik

- Varsayılan olarak analitik yok
- Yalnızca yerel depolama
- AI API'sine yalnızca siz istediğinizde mesaj gönderilir
- VLESS bağlantısı şifreli saklanır, loglara yazılmaz
- Gizlilik bildirimi: Ayarlar → Gizlilik Bildirimi

---

## Lisans

MIT — Bkz. [LICENSE](LICENSE)
