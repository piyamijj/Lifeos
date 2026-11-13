"use client";
import { useState } from "react";
import { PageShell, card, btn } from "../components/PageShell";

export default function LocationPage() {
  const [pos, setPos] = useState<GeolocationPosition | null>(null);
  const [error, setError] = useState("");

  const locate = () => {
    setError("");
    if (!("geolocation" in navigator)) { setError("Tarayıcınız konumu desteklemiyor."); return; }
    navigator.geolocation.getCurrentPosition(
      (p) => setPos(p),
      (e) => setError(e.code === 1 ? "Konum izni reddedildi." : "Konum alınamadı: " + e.message),
      { enableHighAccuracy: true, timeout: 15000 }
    );
  };

  return (
    <PageShell title="Konum" icon="📍">
      <div style={card}>
        <p style={{ marginTop: 0, color: "#B0C4D8", fontSize: 14 }}>
          Konumunuz yalnızca tarayıcınızda okunur; sunucuya gönderilmez.
        </p>
        <button style={btn} onClick={locate}>Konumumu bul</button>
        {error && <p style={{ color: "#FF6B6B" }}>{error}</p>}
        {pos && (
          <div style={{ marginTop: 16, lineHeight: 1.8 }}>
            <div>Enlem: <b>{pos.coords.latitude.toFixed(6)}</b></div>
            <div>Boylam: <b>{pos.coords.longitude.toFixed(6)}</b></div>
            <div>Doğruluk: <b>±{Math.round(pos.coords.accuracy)} m</b></div>
            <a
              style={{ color: "#00D4FF" }}
              target="_blank"
              rel="noopener noreferrer"
              href={`https://www.openstreetmap.org/?mlat=${pos.coords.latitude}&mlon=${pos.coords.longitude}#map=16/${pos.coords.latitude}/${pos.coords.longitude}`}
            >
              Haritada aç (OpenStreetMap)
            </a>
          </div>
        )}
      </div>
    </PageShell>
  );
}
