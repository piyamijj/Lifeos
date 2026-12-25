# İlerleme Notları

Ortam notu: Çalışma ortamında JDK/Node yok; aşağıdaki hiçbir değişiklik derlenmedi veya test edilmedi. CI sonucu kontrol edilmeli.

## Yapıldı
- Adım 1 (PPG nabız): PpgProcessor.kt (saf Kotlin BPM hesabı), PpgFrame.kt (YUV -> ortalama kırmızı), HeartRateScreen'de CameraX ImageAnalysis + flaş bağlama, PpgProcessorTest.kt. DOĞRULANMADI.
- Önceki: VLESS sahte bağlantı kaldırıldı, VpnService koruması, PLAN düzeltmesi.

- Adım 2 (ProGuard): proguard-rules.pro yeniden düzenlendi. DOĞRULANMADI; release build + cihazda AI sohbet/RSS/Room smoke testi gerekli (ilk olası arıza: Gson DTO alan adları).

- Adım 3 (VLESS): XrayConfigBuilder.kt, ProxyCore.kt (NoopProxyCore), XrayConfigBuilderTest. Gerçek entegrasyon YAPILMADI (aşağıda engel). DOĞRULANMADI.

- Adım 4: launcher PNG ikonları (48-192 px) üretildi; CI workflow incelendi; web build işi önerisi docs/ci-web-job.yml (ci.yml değiştirilemedi: push izni "workflows" yok). GitHub Actions sonuçlarına API erişimim yok (403) — CI sonucu elle kontrol edilmeli: https://github.com/piyamijj/Lifeos/actions

- VLESS Reality: VlessParser spx/encryption/support-x25519mlkem768 alanları, XrayConfigBuilder spiderX, Panodan yapıştır düğmesi, VlessRealityTest (sahte veriyle). Link şifreli SecurePreferences'ta saklanır, repoda yok. CI/cihazda DOĞRULANMADI.

## Sıradaki
- Adım 3: VLESS/libXray; Adım 4: launcher ikonu + CI doğrulaması.

## Bilinen sorunlar / riskler
- PPG: kırmızı kanal YUV'dan yaklaşık hesaplanıyor (Y + 1.402*V); cihazda gerçek test gerekli, eşikler (0.2) ayarlanabilir.
- PPG test sentetik sinüs verisiyle; gerçek parmak verisiyle denenmedi.

## VLESS/libXray engeli (Adım 3)
- Hazır AAR var: https://github.com/XTLS/libXray/releases (libxray-android.zip -> libXray.aar, ~53 MB). Repoya binary commit etmek önerilmez; CI'da indirilip app/libs'e konmalı.
- libXray API kararlılığı garanti etmiyor ve JDK olmadan çağrı imzalarını derleyerek doğrulayamadım; tahminle kod yazmadım.
- Xray'in SOCKS inbound'u TUN fd'sini tek başına işlemez: VpnService TUN'unu SOCKS'a bağlayan bir tun2socks katmanı (veya Xray tun inbound ayarı) gerekir.
- Yapılacak: AAR'ı ekle -> ProxyCore'un libXray uygulamasını yaz (XrayConfigBuilder çıktısını ver) -> LifeOsVpnService'te CORE_AVAILABLE yerine core.isAvailable kullan -> VlessViewModel'i servise bağla -> cihazda dene.

## Adım 3b — libXray entegrasyonu (DOĞRULANMADI)
Kaynaklar: libXray README (API v3) ve v26.11.9 libXray-sources.jar (imzalar bundan alındı), Xray TUN dokümanı.
- tun2socks GEREKMİYOR: Xray'in native `tun` inbound'u var; Android'de fd, config kökündeki `env["xray.tun.fd"]` ile veriliyor (libXray README). Fd'nin string mi sayı mı olacağı belgede net değil; string verildi — çalışmazsa sayıya çevir.
- Kod: LibXrayCore.kt (reflection: invoke/registerDialerController/setDNS/resetDNS), XrayConfigBuilder(tunFd), LifeOsVpnService (VpnService.Builder + protect + durum StateFlow), VlessScreen/ViewModel (VpnService.prepare izin akışı, gerçek durum, gerçek TCP erişim testi).
- AAR: scripts/fetch-libxray.sh (v26.11.9, SHA256 sabit) -> app/libs/libXray.aar (gitignore'da). build.gradle AAR varsa ekler; ABI: arm64-v8a, armeabi-v7a, x86_64.
- Tünel kapsamı: varsayılan "sadece bu uygulama" (addAllowedApplication) — uygulama içi tarayıcı (WebView), AI sohbet ve RSS trafiği tünelden geçer, başka uygulamalara dokunulmaz. Anahtar kapalıysa tüm cihaz trafiği tünele girer. Xray'in kendi soketleri protect() ile VPN dışında tutulur.
- Riskler: reflection ile Go'dan Java proxy (DialerController) geçirme ilk kez cihazda denenmeli; stopXray payload'sız gönderiliyor; sniffing/DNS ayarları basit; IPv6 rota ekleme başarısız olursa yok sayılıyor; Xray tun inbound'u Android'de fd'yi kapatabilir (dup kullanıldı).
- Ayrıca düzeltildi: ana dalda çift tanımlı CalculatorEngine/VlessConfig/VlessParser ve `intArray` yazım hatası derlemeyi kırıyordu (gerçek derleme hatası).
- Bekleyen: ci.yml'e AAR indirme adımı (docs/ci-libxray-step.yml) ve web job (docs/ci-web-job.yml) — workflow izinli token gerekir.

## CI doğrulaması (2026-11-13, audit/fixes @ CI run 43333244713)
- YEŞİL: Lint + Unit Test + Debug APK derlemesi, Web build (Next.js). Release işi yalnızca v* tag'inde çalışır (denenmedi; keystore secret'ları gerekir).
- Bu turda CI'ın yakaladığı ve düzeltilen gerçek hatalar: settings.gradle.kts'te repository yoktu; Compose compiler 1.5.13 -> 1.5.12 (Kotlin 1.9.23); hilt-work/hilt-compiler/lifecycle-service bağımlılıkları eksikti; AiResult.msg -> message; olmayan Icons.MemoryAlt; Material3 opt-in; java.time için desugaring; manifest lint hataları (POST_NOTIFICATIONS, BIND_VPN_SERVICE, WorkManagerInitializer).
- Hâlâ cihazda denenmedi: PPG nabız, libXray VPN bağlantısı, ProGuard'lı release. Çalışma zamanı POST_NOTIFICATIONS izni istenmiyor (sadece bildirim görünürlüğü etkilenir).

## VLESS bağlanma akışı — ekrana/ayarlara dönme şikayeti (DOĞRULANMADI, cihaz logu yok)
- Kodda VLESS ekranından başka ekrana navigasyon yok (popBackStack sadece geri okunda). Bu yüzden "döndü" büyük olasılıkla uygulama sürecinin ölmesi (Xray/libXray native çökme) ve MainActivity'nin başlangıç ekranında yeniden açılması. Bu bir çıkarım; logcat ile doğrulanmadı.
- Önlem: servis başlangıcı artık ana iş parçacığında değil; Throwable yakalanıp ekranda hata olarak gösteriliyor; Xray başlatılmadan önce "xray_start" işareti yazılıyor, süreç çökerse bir sonraki açılışta ekranda "Xray başlatılırken kapandı" mesajı çıkıyor.
- Gerçek neden için: cihazı USB'ye bağlayıp `adb logcat -b crash` veya `adb logcat | grep -i -E "libXray|xray|FATAL|SIGSEGV"` çıktısı gerekli.

## AI profilleri ve varsayılan anahtar (DOĞRULANMADI: CI/cihaz)
- Varsayılan: base URL https://top-tools-ai.com/api/v1, model Top-Tools-Ai (kodda). API anahtarı REPOYA YAZILMAZ: derleme zamanında AI_DEFAULT_API_KEY (GitHub Actions secret veya local.properties) -> BuildConfig; secret yoksa boş.
- Ayarlar > Yapay Zeka: profil çipleri (Varsayılan + kayıtlı), ad/endpoint/model/anahtar düzenleme, "Yeni profil olarak kaydet", "Varsayılana dön", "Profili sil". Kayıtlı profiller EncryptedSharedPreferences içinde (JSON). Eski tek-anahtar ayarı otomatik "Eski ayar" profiline taşınır.
- Güvenlik notu: BuildConfig'e gömülen anahtar APK'dan çıkarılabilir; yalnızca özel repo/test amaçlı. Üretimde kullanıcı kendi anahtarını girmeli.
- Secret ekleme: Settings > Secrets and variables > Actions > New repository secret: AI_DEFAULT_API_KEY.

## Varsayılan VLESS bağlantısı (DOĞRULANMADI: CI/cihaz)
- Bağlantı repoda YOK: derleme zamanında VLESS_DEFAULT_URL (GitHub Actions secret / local.properties) -> BuildConfig; secret yoksa boş (uygulama kullanıcıdan link ister).
- Ayarlar benzeri akış VLESS ekranında: kullanıcı kendi linkini yapıştırınca varsayılanı geçersiz kılar (şifreli saklanır), "Varsayılana dön" kendi linkini siler.
- Tünel kapsamı varsayılan "sadece bu uygulama" (AI/haber/uygulama içi tarayıcı); diğer uygulamalar etkilenmez.
- Secret'lar: AI_DEFAULT_API_KEY ve VLESS_DEFAULT_URL (Settings > Secrets and variables > Actions).

## Çocuk güvenliği modu (DOĞRULANMADI: CI/cihaz)
- Ayarlar'da aç/kapa (varsayılan AÇIK). AiRepository.sendMessage tüm AI modlarına (sohbet, öğretmen, çözücü) seçili dilde (tr/fa) yaşa uygun sistem komutu ekler (string resource: child_safety_prompt).
- Tarayıcı: basit host tabanlı engelleme (ChildSafety.kt; yetişkin/kumar). TAM BİR FİLTRE DEĞİL: listede olmayan siteler, sayfa içi içerik ve arama sonuçları denetlenmez. Sistem komutu da modeli %100 yönlendirmez; ebeveyn gözetimi yerine geçmez.
- Gizlilik penceresi güncellendi (verinin yalnızca cihazda kaldığı, AI'ye yalnızca kullanıcının gönderdiği + aynı sohbetin önceki mesajları, konum adresi çözümlemenin sistem Geocoder'ını kullandığı, reklam/izleme bağımlılığı yok).

## Çok dillilik / RTL (DOĞRULANMADI: CI/cihaz)
- KÖK NEDEN: LifeOsTheme yalnızca LocalAppLocale sağlıyordu; stringResource() sistem diline göre çalışıyordu (varsayılan values/ = Türkçe), RTL de hiç uygulanmıyordu. Farsça seçilince metinlerin Türkçe kalmasının sebebi buydu.
- Düzeltme: LifeOsTheme artık LocalContext (ContextWrapper, locale'li Resources), LocalConfiguration ve LocalLayoutDirection (fa -> RTL) sağlıyor. Servis/ViewModel metinleri LocaleUtil ile uygulama diline göre çözülüyor.
- Sabit metinler (VLESS, tarayıcı notu, profil adları, AI istemleri, adım sayar bildirimi) resource'a taşındı; values (tr), values-fa, values-en anahtarları birebir aynı (192).
- Geri okları/Send ikonu AutoMirrored (RTL'de aynalanır).
- ÇÖZÜLMEDİ: dış kaynaklı haber başlık/özetleri çevrilmiyor (tr -> Hürriyet, fa -> Radio Farda kaynağı seçiliyor; AI çeviri yok). Haber görsellerindeki gömülü yazılar dış kaynaktan geliyor, değiştirilemez. Uygulamanın kendi drawable'larında gömülü yazı yok (yalnızca ikon). Dil seçici hâlâ tr/fa (values-en yalnızca anahtar eşliği için; İngilizce seçici eklenmedi). SecurePreferences'taki "Varsayılan"/"Eski ayar" profil adları kayıtlı sabit metin (varsayılan UI'da çevriliyor).

## Profesyonel hesap makinesi + fotoğraftan çözme (DOĞRULANMADI: CI/cihaz)
- Referans: piyamijj/fx-smart-calculator (fx-991 tarzı: COMP/HIST/MEM/GRAPH/SOLVE). Uyarlanan: DEG/RAD, SHIFT (ters trig, 10ˣ, eˣ, ∛, x³, |x|, mod), STO + A/B/C/M/Ans hafızası, canlı önizleme, geçmiş (100 kayıt, dokununca geri çağırma), 2D grafik (3 fonksiyon, zoom), fotoğraf+AI çözücü. Web'deki mathjs/Plotly/Gemini kullanılmadı; yerel Kotlin ayrıştırıcı (ScientificEvaluator, birim testli).
- Fotoğraftan çözme: SolverScreen artık kamera (FileProvider) veya galeri görselini 1280px JPEG'e küçültüp OpenAI vision biçiminde (content: [text, image_url(data URL)]) gönderiyor. Öncesinde görsel hiç gönderilmiyordu (sadece gösterilip saklanıyordu).
- Varsayılan model Top-Tools-Ai-Basic: sunucu eski "Top-Tools-Ai" adını reddediyor (400 model_not_found); geçerli modeller Basic/Pro/Max. Gerçek istekle (CI dışı) test: metin 200 "pong", görsel isteği 200 (boş 1x1 görseli "tamamen boş" diye tanımladı => görsel kabul ediliyor).
- Doğrulanmadı: gerçek bir matematik fotoğrafında çözüm kalitesi, kamera akışı, grafik çizimi, UI.

## AI sağlayıcı türü: OpenAI uyumlu + Google Gemini (DOĞRULANMADI: CI/cihaz/Gemini gerçek isteği)
- Profil artık "provider" alanı taşır (openai | gemini); eski kayıtlar (alansız) openai sayılır. Gemini native: POST {base}/models/{model}:generateContent, x-goog-api-key başlığı, systemInstruction + contents (görsel inlineData). Gemini OpenAI-uyumlu: base https://generativelanguage.googleapis.com/v1beta/openai/ (openai türüyle, görsel image_url data URL).
- Ayarlar'da tür seçimi + iki şablon (Gemini, Gemini OpenAI-uyumlu; model gemini-flash-latest — referans repodaki kullanım, geçerliliği doğrulanmadı).
- Her öğrenci kendi anahtarını girer; gömülü varsayılan anahtar isteğe bağlı.
- Birim testli: mapper (GeminiMapper). Gerçek Gemini çağrısı hiç denenmedi (anahtar yok).

## Claude sağlayıcısı, hata nedenleri, değiştirilebilir varsayılanlar (2026-12-25; cihazda DENENMEDİ)
- Üçüncü sağlayıcı türü `anthropic`: POST {base}/messages, `x-api-key`, `anthropic-version: 2026-10-21`, üst düzey `system`, `max_tokens` 8000 (düşünme payı dahil), görsel base64 `image` bloğu. Model adları resmi modeller sayfasından: claude-haiku-5-5 (şablon), claude-sonnet-5-6, claude-opus-5-6. Gerçek anahtarla cevap alma denenmedi.
- Tüm AI yolları (sohbet, öğretmen, soru çözücü, hesap makinesi > fotoğraf) AiRepository.sendMessage üzerinden gider. Hata türleri: AiErrors.kt.
- Kayıtlı anahtar yalnızca aynı sunucuda (host) korunur; adres başka şirkete çevrilirse yeni anahtar istenir.

### Varsayılanları değiştirme (kod değişmez)
Ortam değişkeni ya da local.properties ile verilir. CI şu an yalnızca AI_DEFAULT_API_KEY ve VLESS_DEFAULT_URL secret'larını derlemeye aktarıyor; diğerlerini CI'dan vermek için ci.yml'deki env bloklarına aynı biçimde satır eklenmeli.

| Ad | Boşsa |
|---|---|
| AI_DEFAULT_PROVIDER (openai / gemini / anthropic) | openai |
| AI_DEFAULT_BASE_URL | https://api.groq.com/openai/v1 |
| AI_DEFAULT_MODEL | qwen/qwen3.8-27b |
| AI_DEFAULT_API_KEY | anahtar yok, uygulama anahtar ister |
| AI_DEFAULT_MAX_TOKENS | 900 |
| VLESS_DEFAULT_URL | varsayılan bağlantı yok |
| VLESS_RETIRED_SHA256 | isteğe bağlı: eski varsayılan linklerin SHA-256 özeti, virgülle |

Örnek: OpenRouter için https://openrouter.ai/api/v1 ve google/gemma-4-31b-it:free. AI_DEFAULT_API_KEY her zaman AI_DEFAULT_BASE_URL'deki şirkete ait olmalı.

### Groq ücretsiz sınırları (2026-12-25 ölçümü)
100 istek/gün (yaklaşık 14,4 dakikada bir istek geri dolar), dakikada 8000 token, girişte dakikada 7000, çıkışta dakikada 1000 token (max_tokens=2000 ile fotoğraflı istek 413 ile reddediliyor). Bu yüzden varsayılan profilde geçmiş 4000 karakterle sınırlı (ChatHistory.kt), görsel en çok 1024 px, 429'da retry-after süresi gösterilir. Yanıtlar PlainText.kt ile düz metne çevrilir (LaTeX/Markdown).

### Varsayılan VLESS linki değişince
Varsayılan link cihaza kaydedilmez, BuildConfig'ten okunur; güncelleme yeni linki kendiliğinden getirir. Kullanıcının kayıtlı linki yalnızca önceki, emekli ya da güncel varsayılanla aynıysa silinir (VlessDefaults.kt), kendi linki korunur.
