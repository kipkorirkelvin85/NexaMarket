import Link from "next/link";
import { ShoppingBag, TrendingUp, UsersRound } from "lucide-react";

export function NexaLogo({ compact = false, inverse = false }: { compact?: boolean; inverse?: boolean }) {
  return (
    <Link href="/" className="group inline-flex items-center gap-2.5" aria-label="NexaMarket home">
      <span className="relative grid size-10 place-items-center rounded-xl bg-primary text-primary-foreground shadow-sm transition-transform group-hover:-rotate-2">
        <ShoppingBag className="size-5" strokeWidth={2.2} />
        <TrendingUp className="absolute -bottom-1 -right-1 size-4 rounded-full bg-white p-0.5 text-primary" strokeWidth={2.8} />
        <UsersRound className="absolute size-3.5 translate-y-1" strokeWidth={2.5} />
      </span>
      {!compact && (
        <span className="leading-none">
          <span className={`block text-[1.15rem] font-extrabold tracking-[-0.04em] ${inverse ? "text-white" : "text-navy"}`}>
            NEXA<span className="text-primary">MARKET</span>
          </span>
          <span className={`mt-1 block text-[0.54rem] font-bold tracking-[0.28em] ${inverse ? "text-slate-400" : "text-muted-foreground"}`}>
            BUY. SELL. EARN. TOGETHER.
          </span>
        </span>
      )}
    </Link>
  );
}
