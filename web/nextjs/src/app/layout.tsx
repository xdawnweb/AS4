import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Xdawn ActionScript 4 — Web IDE",
  description: "Browser-based Xdawn ActionScript 4 development environment"
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="en"><body>{children}</body></html>;
}