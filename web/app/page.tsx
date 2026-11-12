"use client";
import { useState } from "react";

const TILES = [
  { icon: "🧮", label: "Hesap Makinesi", href: "/calculator" },
  { icon: "👣", label: "Adım Sayar", href: "/pedometer" },
  { icon: "📍", label: "Konum", href: "/location" },
  { icon: "❤️", label: "Nabız Ölçümü", href: "/heartrate" },
  { icon: "📰", label: "Haberler", href: "/news" },
  { icon: "🤖", label: "AI Asistan", href: "/ai" },
  { icon: "🔐", label: "VLESS Proxy", href: "/vless" },
  { icon: "🌐", label: "Tarayıcı", href: "/browser" },
];

export default function Home() {
  const [lang, setLang] = useState<"tr" | "fa">("tr");

  return (
    <main style={{ maxWidth: 900, margin: "0 auto", padding: "24px 16px" }}>
      {/* Header */}
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 24 }}>
        <h1 style={{ margin: 0, fontSize: 32, color: "#00D4FF", letterSpacing: 2 }}>LifeOS</h1>
        <button
          onClick={() => setLang(lang === "tr" ? "fa" : "tr")}
          style={{
            background: "rgba(0,212,255,0.1)", border: "1px solid #00D4FF",
            color: "#00D4FF", padding: "8px 16px", borderRadius: 20,
            cursor: "pointer", fontSize: 14
          }}
        >
          {lang === "tr" ? "🇹🇷 TR → FA 🇮🇷" : "🇮🇷 FA → TR 🇹🇷"}
        </button>
      </div>

      {/* News ticker */}
      <div style={{
        background: "rgba(0,212,255,0.1)", borderLeft: "3px solid #00D4FF",
        padding: "8px 16px", marginBottom: 24, borderRadius: 4,
        fontSize: 13, color: "#B0C4D8"
      }}>
        📰 {lang === "tr"
          ? "LifeOS — Türkçe & Farsça destekli Android süper uygulaması"
          : "LifeOS — اپلیکیشن فوق‌العاده اندروید با پشتیبانی از ترکی و فارسی"
        }
      </div>

      {/* Tiles grid */}
      <div style={{
        display: "grid",
        gridTemplateColumns: "repeat(auto-fill, minmax(180px, 1fr))",
        gap: 16
      }}>
        {TILES.map((tile) => (
          <a
            key={tile.href}
            href={tile.href}
            style={{
              display: "flex", flexDirection: "column", alignItems: "center",
              justifyContent: "center", padding: 24,
              background: "linear-gradient(135deg, rgba(0,212,255,0.15), rgba(123,47,190,0.15))",
              border: "1px solid rgba(0,212,255,0.2)", borderRadius: 16,
              textDecoration: "none", color: "#E0E6F0", gap: 12,
              transition: "transform 0.2s, border-color 0.2s",
              cursor: "pointer", minHeight: 120
            }}
            onMouseEnter={e => {
              (e.currentTarget as HTMLElement).style.transform = "scale(1.04)";
              (e.currentTarget as HTMLElement).style.borderColor = "#00D4FF";
            }}
            onMouseLeave={e => {
              (e.currentTarget as HTMLElement).style.transform = "scale(1)";
              (e.currentTarget as HTMLElement).style.borderColor = "rgba(0,212,255,0.2)";
            }}
          >
            <span style={{ fontSize: 36 }}>{tile.icon}</span>
            <span style={{ fontSize: 14, fontWeight: 600, textAlign: "center" }}>{tile.label}</span>
          </a>
        ))}
      </div>

      {/* APK download section */}
      <div style={{
        marginTop: 40, padding: 24,
        background: "rgba(0,255,136,0.08)", border: "1px solid rgba(0,255,136,0.3)",
        borderRadius: 16
      }}>
        <h2 style={{ margin: "0 0 12px", color: "#00FF88", fontSize: 18 }}>📱 Android APK</h2>
        <p style={{ margin: "0 0 16px", color: "#B0C4D8", fontSize: 14 }}>
          En son sürümü GitHub Releases sayfasından indirin.
        </p>
        <a
          href="https://github.com/piyamijj/Lifeos/releases"
          target="_blank"
          rel="noopener noreferrer"
          style={{
            display: "inline-block", background: "#00FF88", color: "#001F0F",
            padding: "10px 24px", borderRadius: 8, fontWeight: 700, textDecoration: "none"
          }}
        >
          ⬇️ APK İndir
        </a>
      </div>
    </main>
  );
}
