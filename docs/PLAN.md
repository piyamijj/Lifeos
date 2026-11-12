# LifeOS — Super App · Mimari & Kilometre Taşları

## Genel Bakış
Tek bir Android uygulaması; özellik kutucuklarından oluşan ana ekran, yerleşik AI asistan, Türkçe/Farsça tam destek ve isteğe bağlı VLESS proxy.

---

## Teknoloji Yığını

| Katman | Teknoloji |
|--------|-----------|
| Dil | Kotlin 1.9 |
| UI | Jetpack Compose (Material 3) |
| DI | Hilt |
| Veritabanı | Room + SQLite |
| Ağ | Retrofit + OkHttp + Coil |
| Async | Coroutines + Flow |
| Navigasyon | Navigation Compose |
| Güvenli depolama | EncryptedSharedPreferences / Android Keystore |
| AI | OpenAI-uyumlu REST (base URL yapılandırılabilir) |
| VLESS | Xray-core / sing-box AAR (libXray) |
| CI/CD | GitHub Actions → imzalı APK + GitHub Release |
| Web Preview | Vercel (Next.js/static) |

---

## Modül Yapısı

```
lifeos/
├── app/                        # Ana Android modülü
│   └── src/main/java/com/lifeos/app/
│       ├── core/               # DI, tema, navigasyon, utils
│       ├── feature/
│       │   ├── dashboard/      # Ana ekran
│       │   ├── calculator/     # Bilimsel hesap makinesi
│       │   ├── pedometer/      # Adım sayar
│       │   ├── location/       # Konum bilgisi
│       │   ├── heartrate/      # Kamera PPG nabız
│       │   ├── news/           # Haber bandı
│       │   ├── ai/             # AI asistan (sohbet, öğretmen, çözücü)
│       │   └── vless/          # VLESS proxy modülü
│       └── MainApplication.kt
├── docs/
│   └── PLAN.md
├── web/                        # Vercel web preview (Next.js)
├── .github/workflows/          # CI/CD
└── README.md
```

---

## Kilometre Taşları

### M0 — Keşif & Plan ✅
- [x] Repo klonla / oluştur
- [x] Teknoloji yığını belirle
- [x] PLAN.md yaz

### M1 — İskelet & i18n
- [ ] Gradle yapısı (libs.versions.toml)
- [ ] Temel Compose tema (Koyu/Açık, Material3)
- [ ] Türkçe (tr) ve Farsça (fa) string resource
- [ ] RTL layout desteği
- [ ] Dil tercihi EncryptedSharedPreferences'ta saklanır
- [ ] Üst çubuktaki tek dokunuşla dil geçişi (yeniden başlatma olmadan)

### M2 — Ana Ekran & Navigasyon
- [ ] Dashboard ekranı (LazyVerticalGrid kutucuklar)
- [ ] Her özellik için NavigationDestination
- [ ] Hata / Yükleniyor / Boş durumları

### M3 — Bilimsel Hesap Makinesi
- [ ] Mevcut mantığı koru
- [ ] Compose UI ile entegre

### M4 — Sensörler
- [ ] Adım sayar (SensorManager + ACTIVITY_RECOGNITION izni)
- [ ] Günlük toplam + geçmiş grafik (Room)
- [ ] Konum widget (FusedLocationProvider + reverse geocoding)
- [ ] Çevrimdışı yedek davranış

### M5 — Kamera PPG Nabız
- [ ] CameraX + flaş açık
- [ ] Kırmızı kanal analizi → BPM
- [ ] Sinyal kalitesi göstergesi
- [ ] "Tıbbi cihaz değildir" uyarısı

### M6 — Haber Bandı
- [ ] RSS okuyucu (OkHttp + Rome/XmlParser)
- [ ] Marque/marquee + LazyRow bant
- [ ] Çevrimdışı önbellek (Room)
- [ ] Ayarlardan RSS URL yapılandırması

### M7 — AI Asistan
- [ ] Ayarlar: base URL, model adı, API anahtarı (Keystore'da şifreli)
- [ ] Hafızalı sohbet modu (Room + vektör benzerliği)
- [ ] Yabancı dil öğretmeni modu
- [ ] Soru çözücü (yazı + OCR/görsel)
- [ ] Streaming yanıt
- [ ] Hız sınırı → geri çekilmeli yeniden deneme

### M8 — VLESS Modülü
- [ ] Ayarlardan vless:// URL ayrıştırma
- [ ] libXray / sing-box AAR entegrasyonu
- [ ] Uygulama içi HTTP proxy (isteğe bağlı VpnService)
- [ ] Bağlantı testi & durum göstergesi
- [ ] Şifreli saklama

### M9 — CI/CD & Web
- [ ] GitHub Actions: lint + unit test + debug APK (her push)
- [ ] İmzalı release APK + AAB (v* tag)
- [ ] ABI ayrı APK + universal APK
- [ ] Vercel web preview (Next.js)
- [ ] Web'de VLESS tarayıcı sayfası

### M10 — Kalite & Dokümantasyon
- [ ] Birim testleri: hesap makinesi, RAG, VLESS parser, PPG
- [ ] UI testleri: dil geçişi, sohbet silme
- [ ] README + ekran görüntüsü yer tutucuları
- [ ] ProGuard/R8 keep kuralları
- [ ] Lisans kontrolü

---

## Riskler

| Risk | Olasılık | Çözüm |
|------|----------|-------|
| libXray AAR boyutu >20 MB | Orta | ABI split + on-demand download |
| PPG kamera erişimi API düzey farkı | Düşük | CameraX + min SDK 24 |
| Farsça yazı tipi yükleme süresi | Düşük | Bundled Vazirmatn font |
| AI API rate limit | Orta | Exponential backoff + kullanıcı uyarısı |
| Room migration sürümler arası | Düşük | Migration scripti ile her şema değişikliği |

---

## Gizlilik Kararları
- AI API anahtarı: yalnızca kullanıcı girer, EncryptedSharedPreferences'ta saklanır, **repoya commit edilmez**
- VLESS bağlantısı: yalnızca kullanıcı yapılandırır, şifreli saklanır, **repoya commit edilmez**
- Haber RSS API anahtarı (varsa): local.properties / GitHub Secrets, **repoya commit edilmez**
- Varsayılan analitik yok
- Yalnızca yerel depolama (AI API hariç hiçbir şey sunucuya gönderilmez)
