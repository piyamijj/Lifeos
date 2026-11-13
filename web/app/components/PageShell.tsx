import type { CSSProperties, ReactNode } from "react";

export const card: CSSProperties = {
  background: "rgba(0,212,255,0.06)",
  border: "1px solid rgba(0,212,255,0.2)",
  borderRadius: 12,
  padding: 16,
  marginBottom: 16,
};

export const btn: CSSProperties = {
  background: "#00D4FF",
  color: "#001018",
  border: "none",
  padding: "10px 18px",
  borderRadius: 8,
  fontWeight: 700,
  cursor: "pointer",
  fontSize: 14,
};

export const input: CSSProperties = {
  width: "100%",
  boxSizing: "border-box",
  background: "#0F1526",
  color: "#E0E6F0",
  border: "1px solid rgba(0,212,255,0.3)",
  borderRadius: 8,
  padding: 10,
  fontSize: 14,
};

export function PageShell({ title, icon, children }: { title: string; icon: string; children: ReactNode }) {
  return (
    <main style={{ maxWidth: 720, margin: "0 auto", padding: "24px 16px" }}>
      <a href="/" style={{ color: "#00D4FF", textDecoration: "none", fontSize: 14 }}>← LifeOS</a>
      <h1 style={{ color: "#00D4FF", fontSize: 26, margin: "12px 0 20px" }}>{icon} {title}</h1>
      {children}
    </main>
  );
}

export function AndroidOnly({ children }: { children: ReactNode }) {
  return (
    <div style={{ ...card, borderColor: "rgba(255,170,0,0.5)", background: "rgba(255,170,0,0.07)" }}>
      <strong style={{ color: "#FFAA00" }}>Bu özellik tam olarak yalnızca Android uygulamasında çalışır.</strong>
      <div style={{ marginTop: 8, color: "#B0C4D8", fontSize: 14, lineHeight: 1.5 }}>{children}</div>
      <a
        href="https://github.com/piyamijj/Lifeos/releases"
        target="_blank"
        rel="noopener noreferrer"
        style={{ ...btn, display: "inline-block", marginTop: 12, textDecoration: "none", background: "#00FF88", color: "#001F0F" }}
      >
        ⬇️ APK İndir
      </a>
    </div>
  );
}
