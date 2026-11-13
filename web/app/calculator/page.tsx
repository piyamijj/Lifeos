"use client";
import { useState } from "react";
import { PageShell, card, btn, input } from "../components/PageShell";

// Safe recursive-descent evaluator (no eval). Supports + - * / ^ % ( ), constants pi/e/π,
// functions sqrt sin cos tan asin acos atan log ln abs (trig in degrees when deg=true).
function evaluate(src: string, deg: boolean): number {
  const s = src.replace(/×/g, "*").replace(/÷/g, "/").replace(/√/g, "sqrt").replace(/,/g, ".");
  let i = 0;
  const peek = () => { while (s[i] === " ") i++; return s[i]; };
  const fail = (m: string): never => { throw new Error(m); };

  function expr(): number {
    let v = term();
    for (;;) {
      const c = peek();
      if (c === "+") { i++; v += term(); }
      else if (c === "-") { i++; v -= term(); }
      else return v;
    }
  }
  function term(): number {
    let v = power();
    for (;;) {
      const c = peek();
      if (c === "*") { i++; v *= power(); }
      else if (c === "/") { i++; const d = power(); if (d === 0) fail("Sıfıra bölme"); v /= d; }
      else return v;
    }
  }
  function power(): number {
    const base = unary();
    if (peek() === "^") { i++; return Math.pow(base, power()); }
    return base;
  }
  function unary(): number {
    const c = peek();
    if (c === "-") { i++; return -unary(); }
    if (c === "+") { i++; return unary(); }
    return postfix();
  }
  function postfix(): number {
    let v = primary();
    while (peek() === "%") { i++; v /= 100; }
    return v;
  }
  function primary(): number {
    const c = peek();
    if (c === "(") {
      i++; const v = expr();
      if (peek() !== ")") fail("Eksik )");
      i++; return v;
    }
    if (c !== undefined && /[0-9.]/.test(c)) {
      const m = /^[0-9]*\.?[0-9]+(e[+-]?[0-9]+)?|^[0-9]+\.?/i.exec(s.slice(i));
      if (!m) return fail("Geçersiz sayı");
      i += m[0].length; return parseFloat(m[0]);
    }
    if (c !== undefined && /[a-zA-Zπ]/.test(c)) {
      const m = /^(π|[a-zA-Z]+)/.exec(s.slice(i));
      if (!m) return fail("Geçersiz ifade");
      const name = m[0].toLowerCase(); i += m[0].length;
      if (name === "pi" || name === "π") return Math.PI;
      if (name === "e") return Math.E;
      const arg = unary();
      const rad = (x: number) => (deg ? (x * Math.PI) / 180 : x);
      const back = (x: number) => (deg ? (x * 180) / Math.PI : x);
      switch (name) {
        case "sqrt": if (arg < 0) fail("Negatif sayının karekökü"); return Math.sqrt(arg);
        case "sin": return Math.sin(rad(arg));
        case "cos": return Math.cos(rad(arg));
        case "tan": return Math.tan(rad(arg));
        case "asin": return back(Math.asin(arg));
        case "acos": return back(Math.acos(arg));
        case "atan": return back(Math.atan(arg));
        case "log": return Math.log10(arg);
        case "ln": return Math.log(arg);
        case "abs": return Math.abs(arg);
        default: return fail("Bilinmeyen fonksiyon: " + name);
      }
    }
    return fail("Beklenmeyen karakter");
  }

  const result = expr();
  if (peek() !== undefined) fail("Beklenmeyen karakter: " + peek());
  if (!isFinite(result)) fail("Sonuç tanımsız");
  return result;
}

const KEYS = ["7", "8", "9", "÷", "4", "5", "6", "×", "1", "2", "3", "-", "0", ".", "(", "+", ")", "^", "%", "√("];

export default function CalculatorPage() {
  const [text, setText] = useState("");
  const [result, setResult] = useState("");
  const [error, setError] = useState("");
  const [deg, setDeg] = useState(true);

  const calc = () => {
    try {
      const v = evaluate(text, deg);
      setResult(String(parseFloat(v.toPrecision(12))));
      setError("");
    } catch (e) {
      setResult("");
      setError(e instanceof Error ? e.message : "Hata");
    }
  };

  return (
    <PageShell title="Hesap Makinesi" icon="🧮">
      <div style={card}>
        <input
          style={{ ...input, fontSize: 22 }}
          value={text}
          placeholder="örn. 2+3*4, sqrt(16), sin(30)"
          onChange={(e) => setText(e.target.value)}
          onKeyDown={(e) => { if (e.key === "Enter") calc(); }}
          aria-label="İfade"
        />
        <div style={{ minHeight: 36, marginTop: 12, fontSize: 26, color: "#00FF88" }} aria-live="polite">
          {result && <>= {result}</>}
          {error && <span style={{ color: "#FF6B6B", fontSize: 16 }}>{error}</span>}
        </div>
        <label style={{ fontSize: 13, color: "#B0C4D8" }}>
          <input type="checkbox" checked={deg} onChange={(e) => setDeg(e.target.checked)} /> Derece (kapalıysa radyan)
        </label>
      </div>
      <div style={{ display: "grid", gridTemplateColumns: "repeat(4, 1fr)", gap: 8 }}>
        {KEYS.map((k) => (
          <button key={k} style={{ ...btn, background: "#16213A", color: "#E0E6F0" }} onClick={() => setText((t) => t + k)}>{k}</button>
        ))}
        {["sin(", "cos(", "tan(", "log(", "ln(", "π", "C", "⌫"].map((k) => (
          <button
            key={k}
            style={{ ...btn, background: "#16213A", color: "#E0E6F0" }}
            onClick={() => (k === "C" ? (setText(""), setResult(""), setError("")) : k === "⌫" ? setText((t) => t.slice(0, -1)) : setText((t) => t + k))}
          >{k}</button>
        ))}
        <button style={{ ...btn, gridColumn: "span 4" }} onClick={calc}>= Hesapla</button>
      </div>
    </PageShell>
  );
}
