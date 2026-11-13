"use client";
import { useEffect, useRef, useState } from "react";
import { PageShell, AndroidOnly, card, btn } from "../components/PageShell";

type MotionCtor = typeof DeviceMotionEvent & { requestPermission?: () => Promise<string> };

export default function PedometerPage() {
  const [steps, setSteps] = useState(0);
  const [running, setRunning] = useState(false);
  const [msg, setMsg] = useState("");
  const last = useRef(0);
  const lastStep = useRef(0);

  useEffect(() => {
    if (!running) return;
    const onMotion = (e: DeviceMotionEvent) => {
      const a = e.accelerationIncludingGravity;
      if (!a || a.x == null || a.y == null || a.z == null) return;
      const mag = Math.sqrt(a.x * a.x + a.y * a.y + a.z * a.z);
      const now = Date.now();
      // Rising edge over a threshold with >300 ms debounce (rough heuristic).
      if (last.current < 11.5 && mag >= 11.5 && now - lastStep.current > 300) {
        lastStep.current = now;
        setSteps((s) => s + 1);
      }
      last.current = mag;
    };
    window.addEventListener("devicemotion", onMotion);
    return () => window.removeEventListener("devicemotion", onMotion);
  }, [running]);

  const start = async () => {
    setMsg("");
    const DM = (typeof DeviceMotionEvent !== "undefined" ? DeviceMotionEvent : undefined) as MotionCtor | undefined;
    if (!DM) { setMsg("Bu cihaz/tarayıcı hareket sensörünü sunmuyor (masaüstü tarayıcılarda beklenir)."); return; }
    if (typeof DM.requestPermission === "function") {
      const r = await DM.requestPermission();
      if (r !== "granted") { setMsg("Hareket sensörü izni verilmedi."); return; }
    }
    setRunning(true);
  };

  return (
    <PageShell title="Adım Sayar" icon="👣">
      <div style={card}>
        <div style={{ fontSize: 48, color: "#00FF88", fontWeight: 700 }}>{steps}</div>
        <p style={{ color: "#B0C4D8", fontSize: 13 }}>
          Web sürümü telefonun ivmeölçerini kaba bir yöntemle sayar; ekran açık ve sayfa ön plandayken çalışır.
        </p>
        <button style={btn} onClick={running ? () => setRunning(false) : start}>{running ? "Durdur" : "Başlat"}</button>{" "}
        <button style={{ ...btn, background: "#16213A", color: "#E0E6F0" }} onClick={() => setSteps(0)}>Sıfırla</button>
        {msg && <p style={{ color: "#FF6B6B" }}>{msg}</p>}
      </div>
      <AndroidOnly>Arka planda sürekli sayım ve donanım adım sayacı yalnızca Android uygulamasında vardır.</AndroidOnly>
    </PageShell>
  );
}
