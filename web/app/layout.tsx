import type { Metadata } from "next";

export const metadata: Metadata = {
  title: "LifeOS",
  description: "LifeOS Super App — Web Preview",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="tr">
      <body style={{ margin: 0, padding: 0, fontFamily: "system-ui, sans-serif", background: "#0A0E1A", color: "#E0E6F0" }}>
        {children}
      </body>
    </html>
  );
}
