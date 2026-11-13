"use client";
import { PageShell, AndroidOnly, card } from "../components/PageShell";

export default function HeartRatePage() {
  return (
    <PageShell title="Nabız Ölçümü" icon="❤️">
      <AndroidOnly>
        Nabız ölçümü, arka kameranın flaşıyla parmak ucundaki kırmızı kanal değişimini (PPG) analiz eder.
        Bu, kameraya, flaşa ve gerçek zamanlı kare işlemeye ihtiyaç duyduğu için web sürümünde sunulmuyor.
      </AndroidOnly>
      <div style={card}>
        <b>Nasıl çalışır?</b>
        <ol style={{ color: "#B0C4D8", fontSize: 14, lineHeight: 1.6 }}>
          <li>Parmağınızı arka kamera ve flaşın üzerine hafifçe koyun.</li>
          <li>Uygulama yaklaşık 20–30 sn kırmızı kanal ortalamasını kaydeder.</li>
          <li>Sinyalden tepe noktaları bulunur ve dakikadaki atım (BPM) hesaplanır.</li>
        </ol>
        <small style={{ color: "#8899AA" }}>Tıbbi bir cihaz değildir; yalnızca bilgilendirme amaçlıdır.</small>
      </div>
    </PageShell>
  );
}
