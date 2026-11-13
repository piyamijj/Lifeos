"use client";
import { useState } from "react";
import { PageShell, card, btn, input } from "../components/PageShell";

export default function BrowserPage() {
  const [url, setUrl] = useState("");
  const [error, setError] = useState("");

  const open = () => {
    let u = url.trim();
    if (!u) return;
    if (!/^https?:\/\//i.test(u)) u = "https://" + u;
    try {
      const parsed = new URL(u);
      window.open(parsed.toString(), "_blank", "noopener,noreferrer");
      setError("");
    } catch {
      setError("Geçersiz adres.");
    }
  };

  return (
    <PageShell title="Tarayıcı" icon="🌐">
      <div style={card}>
        <p style={{ marginTop: 0, color: "#B0C4D8", fontSize: 14 }}>
          Web sürümünde adres yeni sekmede açılır. Uygulama içi tarayıcı ve VLESS tüneli üzerinden gezinme yalnızca Android uygulamasındadır.
        </p>
        <input style={input} value={url} placeholder="example.com" onChange={(e) => setUrl(e.target.value)} onKeyDown={(e) => { if (e.key === "Enter") open(); }} aria-label="Adres" />
        <div style={{ marginTop: 12 }}><button style={btn} onClick={open}>Aç</button></div>
        {error && <p style={{ color: "#FF6B6B" }}>{error}</p>}
      </div>
    </PageShell>
  );
}
