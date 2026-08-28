import Link from "next/link";
import { ShieldCheck } from "lucide-react";
import { NexaLogo } from "@/components/marketplace/logo";

export function AuthShell({ eyebrow, title, description, children }: { eyebrow: string; title: string; description: string; children: React.ReactNode }) {
  return (
    <main className="min-h-screen bg-surface-soft lg:grid lg:grid-cols-[.9fr_1.1fr]">
      <section className="hidden bg-navy p-12 text-white lg:flex lg:flex-col lg:justify-between">
        <NexaLogo />
        <div className="max-w-lg">
          <p className="text-xs font-black uppercase tracking-[.2em] text-green-soft">Buy. Sell. Earn. Together.</p>
          <h1 className="mt-4 text-5xl font-black leading-[1.04] tracking-[-.045em]">One identity. The right NexaMarket experience for every role.</h1>
          <div className="mt-8 grid gap-3 sm:grid-cols-3">
            {["Secure sign-in", "Role-aware routing", "Protected sessions"].map((item) => <div key={item} className="rounded-2xl border border-white/10 bg-white/5 p-4 text-sm font-bold"><ShieldCheck className="mb-3 size-5 text-green-soft"/>{item}</div>)}
          </div>
        </div>
        <p className="text-sm text-white/70">NexaMarket identity & access</p>
      </section>
      <section className="flex min-h-screen items-center justify-center p-5 sm:p-8 lg:p-12">
        <div className="w-full max-w-xl">
          <div className="mb-8 flex items-center justify-between lg:hidden"><NexaLogo/><Link href="/" className="text-[15px] font-bold text-primary">Back home</Link></div>
          <p className="eyebrow">{eyebrow}</p>
          <h2 className="mt-2 text-3xl font-black tracking-tight text-navy sm:text-4xl">{title}</h2>
          <p className="mt-3 max-w-lg leading-7 text-muted-foreground">{description}</p>
          <div className="mt-8 rounded-3xl border border-border bg-white p-5 shadow-sm sm:p-7">{children}</div>
        </div>
      </section>
    </main>
  );
}
