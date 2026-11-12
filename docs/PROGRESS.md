# İlerleme Notları

Ortam notu: Çalışma ortamında JDK/Node yok; aşağıdaki hiçbir değişiklik derlenmedi veya test edilmedi. CI sonucu kontrol edilmeli.

## Yapıldı
- Adım 1 (PPG nabız): PpgProcessor.kt (saf Kotlin BPM hesabı), PpgFrame.kt (YUV -> ortalama kırmızı), HeartRateScreen'de CameraX ImageAnalysis + flaş bağlama, PpgProcessorTest.kt. DOĞRULANMADI.
- Önceki: VLESS sahte bağlantı kaldırıldı, VpnService koruması, PLAN düzeltmesi.

- Adım 2 (ProGuard): proguard-rules.pro yeniden düzenlendi. DOĞRULANMADI; release build + cihazda AI sohbet/RSS/Room smoke testi gerekli (ilk olası arıza: Gson DTO alan adları).

## Sıradaki
- Adım 3: VLESS/libXray; Adım 4: launcher ikonu + CI doğrulaması.

## Bilinen sorunlar / riskler
- PPG: kırmızı kanal YUV'dan yaklaşık hesaplanıyor (Y + 1.402*V); cihazda gerçek test gerekli, eşikler (0.2) ayarlanabilir.
- PPG test sentetik sinüs verisiyle; gerçek parmak verisiyle denenmedi.
