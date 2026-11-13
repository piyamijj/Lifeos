"use client";
import { PageShell, AndroidOnly } from "../components/PageShell";

export default function AiPage() {
  return (
    <PageShell title="AI Asistan" icon="🤖">
      <AndroidOnly>
        AI sohbet, çözücü ve öğretmen modülleri API anahtarınızla çalışır. Anahtar uygulamada şifreli olarak
        saklanır. Anahtarınızı herkese açık bir web sayfasına yazmanızı önermediğimiz için web sürümünde
        AI özelliği sunulmuyor.
      </AndroidOnly>
    </PageShell>
  );
}
