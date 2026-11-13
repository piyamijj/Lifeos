"use client";
import { useState } from "react";
import { PageShell, card, btn, input } from "../components/PageShell";

type Vless = {
  uuid: string; host: string; port: number; remark: string;
  type: string; security: string; sni: string; fp: string; flow: string; encryption: string;
  pbk: string; sid: string; spx: string; path: string; mlkem: boolean;
};

// Mirrors the Android VlessParser fields (parse only; no connection is made here).
function parseVless(raw: string): Vless | null {
  try {
    const url = raw.trim();
    if (!url.startsWith("vless://")) return null;
    const body = url.slice(8);
    const at = body.indexOf("@");
    if (at < 0) return null;
    const uuid = body.slice(0, at);
    let rest = body.slice(at + 1);
    let remark = "";
    const hash = rest.indexOf("#");
    if (hash >= 0) { remark = decodeURIComponent(rest.slice(hash + 1)); rest = rest.slice(0, hash); }
    const q = rest.indexOf("?");
    const hostPort = q >= 0 ? rest.slice(0, q) : rest;
    const query = q >= 0 ? rest.slice(q + 1) : "";
    const colon = hostPort.lastIndexOf(":");
    const host = (colon >= 0 ? hostPort.slice(0, colon) : hostPort).replace(/^\[|\]$/g, "");
    const port = colon >= 0 ? parseInt(hostPort.slice(colon + 1), 10) || 443 : 443;
    if (!uuid || !host) return null;
    const p = new URLSearchParams(query);
    const g = (k: string) => p.get(k) ?? "";
    return {
      uuid, host, port, remark,
      type: g("type") || "tcp", security: g("security") || "none", sni: g("sni"), fp: g("fp"),
      flow: g("flow"), encryption: g("encryption") || "none", pbk: g("pbk"), sid: g("sid"),
      spx: g("spx"), path: g("path"), mlkem: g("support-x25519mlkem768") === "true",
    };
  } catch {
    return null;
  }
}

export default function VlessPage() {
  const [text, setText] = useState("");
  const [cfg, setCfg] = useState<Vless | null>(null);
  const [error, setError] = useState("");
  const [copied, setCopied] = useState("");

  const parse = () => {
    const c = parseVless(text);
    if (!c) { setCfg(null); setError("Geçersiz VLESS bağlantısı (vless://UUID@sunucu:port?... biçiminde olmalı)."); return; }
    setError(""); setCfg(c);
  };

  const copy = async (value: string, what: string) => {
    try { await navigator.clipboard.writeText(value); setCopied(what + " kopyalandı"); }
    catch { setCopied("Kopyalanamadı; metni elle seçip kopyalayın."); }
  };

  const rows: [string, string][] = cfg ? [
    ["Ad", cfg.remark], ["Sunucu (host)", cfg.host], ["Port", String(cfg.port)], ["UUID", cfg.uuid],
    ["Ağ (type)", cfg.type], ["Güvenlik (security)", cfg.security], ["SNI", cfg.sni], ["Parmak izi (fp)", cfg.fp],
    ["Flow", cfg.flow], ["Şifreleme", cfg.encryption], ["Public key (pbk)", cfg.pbk], ["Short ID (sid)", cfg.sid],
    ["SpiderX (spx)", cfg.spx], ["Path", cfg.path], ["X25519MLKEM768 ipucu", cfg.mlkem ? "evet" : ""],
  ] : [];

  return (
    <PageShell title="VLESS Proxy" icon="🔐">
      <div style={{ ...card, borderColor: "rgba(255,170,0,0.5)", background: "rgba(255,170,0,0.07)" }}>
        <strong style={{ color: "#FFAA00" }}>Bağlantı yalnızca Android uygulamasında kurulur.</strong>
        <div style={{ color: "#B0C4D8", fontSize: 14, marginTop: 6, lineHeight: 1.5 }}>
          Bir web sayfası tarayıcıdan VPN/proxy tüneli açamaz. Bu sayfa yalnızca bağlantınızı çözümleyip doğru okunup
          okunmadığını gösterir. Veriler tarayıcınızdan çıkmaz ve saklanmaz.
        </div>
      </div>

      <div style={card}>
        <textarea
          style={{ ...input, minHeight: 90, fontFamily: "monospace" }}
          placeholder="vless://UUID@sunucu:443?security=reality&..."
          value={text}
          onChange={(e) => setText(e.target.value)}
          aria-label="VLESS bağlantısı"
        />
        <div style={{ marginTop: 12, display: "flex", gap: 8, flexWrap: "wrap" }}>
          <button style={btn} onClick={parse}>Ayrıştır</button>
          <button style={{ ...btn, background: "#16213A", color: "#E0E6F0" }} onClick={() => { setText(""); setCfg(null); setError(""); setCopied(""); }}>Temizle</button>
        </div>
        {error && <p style={{ color: "#FF6B6B" }}>{error}</p>}
      </div>

      {cfg && (
        <div style={card}>
          <table style={{ width: "100%", borderCollapse: "collapse", fontSize: 14 }}>
            <tbody>
              {rows.filter(([, v]) => v).map(([k, v]) => (
                <tr key={k} style={{ borderBottom: "1px solid rgba(255,255,255,0.08)" }}>
                  <td style={{ padding: "6px 8px", color: "#8899AA", whiteSpace: "nowrap", verticalAlign: "top" }}>{k}</td>
                  <td style={{ padding: "6px 8px", wordBreak: "break-all", fontFamily: "monospace" }}>{v}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <div style={{ marginTop: 16, display: "flex", gap: 8, flexWrap: "wrap" }}>
            <button style={btn} onClick={() => copy(text.trim(), "Bağlantı")}>Android uygulamasına aktar (linki kopyala)</button>
          </div>
          <p style={{ color: "#B0C4D8", fontSize: 13, lineHeight: 1.5 }}>
            Ardından Android uygulamasında <b>VLESS Proxy</b> ekranını açıp <b>Panodan yapıştır</b> düğmesine, sonra <b>Bağlan</b>&#39;a basın.
          </p>
          {copied && <p style={{ color: "#00FF88" }} aria-live="polite">{copied}</p>}
        </div>
      )}
    </PageShell>
  );
}
