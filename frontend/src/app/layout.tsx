import type { Metadata } from "next";
import type { ReactNode } from "react";
import "./globals.css";
import { Providers } from "./providers";

export const metadata: Metadata = {
  title: "NexaMarket | Buy. Sell. Earn. Together.",
  description: "A multi-seller social commerce marketplace where buyers discover products, sellers grow their reach, and agents earn commissions.",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return <html lang="en" className="h-full scroll-smooth antialiased"><body className="min-h-full"><Providers>{children}</Providers></body></html>;
}
