"use client";
import { PageShell, AndroidOnly } from "../components/PageShell";

export default function NewsPage() {
  return (
    <PageShell title="Haberler" icon="📰">
      <AndroidOnly>
        Haber akışı (RSS) uygulama içinde çekilir. Tarayıcılar, haber sitelerinin RSS adreslerine doğrudan
        erişimi güvenlik kuralları (CORS) nedeniyle engellediği için web sürümünde canlı haber akışı yoktur.
      </AndroidOnly>
    </PageShell>
  );
}
