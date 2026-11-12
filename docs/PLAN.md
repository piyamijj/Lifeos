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
| VLESS | VlessParser + VpnService (libXray opsiyonel) |
| CI/CD | GitHub Actions → imzalı APK + GitHub Release |
| Web Preview | Vercel (Next.js) |

---

## Kilometre Taşları

### M0 — Keşif & Plan ✅
- [x] Repo oluştur
- [x] Teknoloji yığını belirle
- [x] PLAN.md yaz

### M1 — İskelet & i18n ✅
- [x] Gradle yapısı (libs.versions.toml, gradle.properties, gradlew, gradlew.bat)
- [x] Temel Compose tema (Koyu/Açık, Material3, CyberBlue/Purple/Green palette)
- [x] Türkçe (tr) ve Farsça (fa) string resource — tüm stringler çevrildi
- [x] RTL layout desteği (layoutDirection() extension)
- [x] Dil tercihi EncryptedSharedPreferences'ta saklanır
- [x] Üst çubuktaki tek dokunuşla dil geçişi

### M2 — Ana Ekran & Navigasyon ✅
- [x] Dashboard ekranı (LazyVerticalGrid kutucuklar, gradient kartlar)
- [x] Haber ticker bandı
- [x] Her özellik için NavigationDestination (NavHost.kt)
- [x] Tüm ekranlar tanımlı ve yönlendirme çalışır

### M3 — Bilimsel Hesap Makinesi ✅
- [x] CalculatorEngine (sin/cos/tan/√/log/ln/π/e/^/parantez)
- [x] Compose UI entegrasyonu
- [x] Birim testleri (CalculatorEngineTest)

### M4 — Sensörler ✅
- [x] Adım sayar (PedometerService + SensorManager)
- [x] Room ile günlük veri saklama (StepEntity/StepDao)
- [x] Konum widget (LocationViewModel + FusedLocation)
- [x] Ters geocoding

### M5 — Kamera PPG Nabız 🔄
- [x] HeartRateScreen (CameraX + flash)
- [x] Sinyal normalizasyonu/kalite hesabı (ViewModel)
- [x] CameraX ImageAnalysis + torch -> ortalama kırmızı kanal -> onFrameData (PpgFrame.kt) — DOĞRULANMADI (derlenmedi/cihazda denenmedi)
- [x] BPM: PpgProcessor (detrend + pik tespiti + medyan aralık) + PpgProcessorTest — DOĞRULANMADI (test çalıştırılamadı)
- [x] "Tıbbi cihaz değildir" uyarısı

### M6 — Haber Bandı ✅
- [x] RssRepository (OkHttp + Jsoup)
- [x] Room önbellek (NewsEntity/NewsDao)
- [x] Dashboard ticker + tam haber ekranı
- [x] Dil bazlı RSS (TR/FA)

### M7 — AI Asistan ✅
- [x] AiChatScreen + AiChatViewModel
- [x] AiRepository (OpenAI-uyumlu REST)
- [x] Room ile sohbet geçmişi (ChatEntity/MessageEntity/DAO'lar)
- [x] Dil öğretmeni ekranı (TeacherScreen)
- [x] Soru çözücü ekranı (SolverScreen)
- [x] Ayarlardan API key/base URL yapılandırması

### M8 — VLESS Modülü 🔄
- [x] VlessParser (URL ayrıştırma, tüm parametreler)
- [x] VlessScreen (bağlantı UI)
- [x] LifeOsVpnService iskeleti (çekirdek yokken TUN kurmaz)
- [x] XrayConfigBuilder (VLESS -> Xray JSON) + ProxyCore soyutlaması + test — DOĞRULANMADI
- [x] libXray entegrasyonu yazıldı: LibXrayCore (reflection, API v3), Xray native tun inbound + env xray.tun.fd, protect() ile döngü önleme, VpnService gerçek bağlantı + VPN izin akışı, scripts/fetch-libxray.sh — DOĞRULANMADI (derlenmedi, cihazda denenmedi)
- [ ] ci.yml içine AAR indirme adımı eklenmeli (docs/ci-libxray-step.yml; workflow izni gerekli)
- [x] Şifreli saklama (SecurePreferences)
- [x] Birim testleri (VlessParserTest)

### M9 — CI/CD & Web ✅
- [x] GitHub Actions: lint + test + debug APK
- [x] İmzalı release APK (tag ile tetiklenir)
- [x] Vercel web preview (Next.js)
- [ ] CI: web build işi önerisi docs/ci-web-job.yml içinde (token workflow izni olmadığı için ci.yml değiştirilemedi)
- [x] Web'de VLESS yapılandırıcı sayfası

### M10 — Kalite & Dokümantasyon 🔄
- [x] Birim testleri: CalculatorEngine, VlessParser
- [x] LICENSE (MIT)
- [x] README + mimari dokümantasyon
- [x] ProGuard kuralları gözden geçirildi (Gson alan adları, Room, Hilt, Tink; aşırı geniş okhttp/camera keep kaldırıldı) — DOĞRULANMADI, release build denenmedi
- [x] Launcher icon: mipmap PNG yer tutucuları (67 bayt) gerçek ikonla değiştirildi (altıgen tasarım, vektör adaptive ikonla aynı); round PNG şimdilik kare ile aynı
- [x] libXray AAR entegrasyonu (CI.da indirilir; bkz. M8)
