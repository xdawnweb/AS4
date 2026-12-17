import type { Metadata } from "next";
import "./globals.css";
export const metadata: Metadata = { title: "Xdawn AS4 Offline IDE", description: "Offline AS4 mobile IDE" };
export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="en"><body>{children}</body></html>;
}
