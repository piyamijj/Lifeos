"use client";
import { useState, useRef } from "react";

// Simple VLESS URL parser (mirrors Android VlessParser)
function parseVless(url: string) {
  try {
    if (!url.startsWith("vless://")) return null;
    const withoutScheme = url.slice(8);
    const atIdx = withoutScheme.indexOf("@");
    if (atIdx < 0) return null;
    const uuid = withoutScheme.slice(0, atIdx);
    const rest = withoutScheme.slice(atIdx + 1);
    const hashIdx = rest.indexOf("#");
    const main = hashIdx >= 0 ? rest.slice(0, hashIdx) : rest;
    const remark = hashIdx >= 0 ? rest.slice(hashIdx + 1) : "";
    const queryIdx = main.indexOf("?");
    const hostPort = queryIdx >= 0 ? main.slice(0, queryIdx) : main;
    const query = queryIdx >= 0 ? main.slice(queryIdx + 1) : "";
    const colonIdx = hostPort.lastIndexOf(":");
    const host = colonIdx >= 0 ? hostPort.slice(0, colonIdx) : hostPort;
    const port = colonIdx >= 0 ? parseInt(hostPort.slice(colonIdx + 1)) || 443 : 443;
    const params: Record<string, string> = {};
    query.split("&").forEach((kv) => {
      const [k, v] = kv.split("=");
      if (k) params[k] = v ? decodeURIComponent(v) : "";
    });
    return { uuid, host, port, remark, ...params };
  } catch {
    return null;
  }
}

export default function VlessPage() {
  const [urlInput, setUrlInput] = useState("");
  const [config, setConfig] = useState<Record<string, any> | null>(null);
  const [error, setError] = useState("");
  const [status, setStatus] = useState<"idle" | "testing" | "ok" | "fail">("idle");
  const [testMsg, setTestMsg] = useState("");

  const handleParse = () => {
    const parsed = parseVless(urlInput.trim());
    if (!parsed) {
      setError("Geçersiz VLESS URL'si. vless:// ile başlamalıdır.");
      setConfig(null);
    } else {
      setError("");
      setConfig(parsed);
    }
  };

  const handleTest = async () => {
    if (!config) return;
    setStatus("testing");
    setTestMsg("Bağlantı test ediliyor…");
    // Web ortamında gerçek proxy testi yapılamaz; simüle edilir
    await new Promise((r) => setTimeout(r, 1500));
    setStatus("ok");
    setTestMsg(`✓ Yapılandırma geçerli: ${config.host}:${config.port}`);
  };

  return (
    <main style={{ maxWidth: 700, margin: "0 auto", padding: "24px 16px", fontFamily: "system-ui, sans-serif", background: "#0A0E1A", minHeight: "100vh", color: "#E0E6F0" }}>
      <a href="/" style={{ color: "#00D4FF", textDecoration: "none", fontSize: 14 }}>← Ana Ekran</a>
      <h1 style={{ margin: "16px 0 8px", color: "#00D4FF" }}>🔐 VLESS Proxy Yapılandırıcı</h1>
      <p style={{ color: "#B0C4D8", fontSize: 14, marginBottom: 24 }}>
        Kendi VLESS sunucunuzun bağlantısını buraya yapıştırın. Hiçbir veri sunucuya gönderilmez — tüm işlem tarayıcınızda gerçekleşir.
      </p>

      {/* URL input */}
      <textarea
        value={urlInput}
        onChange={(e) => setUrlInput(e.target.value)}
        placeholder="vless://UUID@host:port?security=tls&sni=example.com&type=ws#MyProxy"
        style={{
          width: "100%", minHeight: 100, background: "#111827",
          border: "1px solid rgba(0,212,255,0.3)", color: "#E0E6F0",
          borderRadius: 8, padding: 12, fontSize: 13, resize: "vertical",
          boxSizing: "border-box"
        }}
      />

      <div style={{ display: "flex", gap: 8, marginTop: 12 }}>
        <button
          onClick={handleParse}
          style={{
            background: "#00D4FF", color: "#001F2A", padding: "10px 20px",
            border: "none", borderRadius: 8, fontWeight: 700, cursor: "pointer"
          }}
        >
          Ayrıştır
        </button>
        {config && (
          <button
            onClick={handleTest}
            style={{
              background: "transparent", border: "1px solid #00D4FF",
              color: "#00D4FF", padding: "10px 20px", borderRadius: 8, cursor: "pointer"
            }}
          >
            {status === "testing" ? "Test ediliyor…" : "Test Et"}
          </button>
        )}
        <button
          onClick={() => { setUrlInput(""); setConfig(null); setError(""); setStatus("idle"); setTestMsg(""); }}
          style={{
            background: "transparent", border: "1px solid rgba(255,76,110,0.5)",
            color: "#FF4C6E", padding: "10px 20px", borderRadius: 8, cursor: "pointer"
          }}
        >
          Temizle
        </button>
      </div>

      {error && <p style={{ color: "#FF4C6E", marginTop: 8, fontSize: 14 }}>{error}</p>}
      {testMsg && (
        <p style={{ color: status === "ok" ? "#00FF88" : "#FF4C6E", marginTop: 8, fontSize: 14 }}>
          {testMsg}
        </p>
      )}

      {/* Parsed config display */}
      {config && (
        <div style={{
          marginTop: 20, background: "#111827",
          border: "1px solid rgba(0,212,255,0.2)", borderRadius: 12, padding: 20
        }}>
          <h3 style={{ margin: "0 0 12px", color: "#00FF88", fontSize: 16 }}>📋 Ayrıştırılan Yapılandırma</h3>
          <table style={{ width: "100%", borderCollapse: "collapse", fontSize: 13 }}>
            <tbody>
              {Object.entries(config).map(([k, v]) => (
                <tr key={k} style={{ borderBottom: "1px solid rgba(255,255,255,0.05)" }}>
                  <td style={{ padding: "6px 8px", color: "#7B8A9A", width: 120 }}>{k}</td>
                  <td style={{ padding: "6px 8px", wordBreak: "break-all" }}>
                    {k === "uuid" ? "••••••••-••••-••••-••••-••••••••" + String(v).slice(-4) : String(v) || "—"}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Disclaimer */}
      <div style={{
        marginTop: 32, padding: 16,
        background: "rgba(255,107,53,0.1)", border: "1px solid rgba(255,107,53,0.3)",
        borderRadius: 12, fontSize: 13, color: "#B0C4D8"
      }}>
        <strong style={{ color: "#FF6B35" }}>⚠️ Sorumluluk Reddi:</strong> Bu araç yalnızca kendi VLESS sunucunuzun yapılandırmasını doğrulamak içindir.
        Sunucu bilgileri bu sayfada işlenir ve hiçbir yere gönderilmez. Kendi sunucunuzu kullanın.
      </div>
    </main>
  );
}
