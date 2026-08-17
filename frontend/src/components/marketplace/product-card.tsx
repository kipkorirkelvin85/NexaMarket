import { Heart, MapPin, ShieldCheck, Star } from "lucide-react";
import type { ProductCardData } from "@/data/marketplace";

const formatPrice = (value: number) => new Intl.NumberFormat("en-KE", { style: "currency", currency: "KES", maximumFractionDigits: 0 }).format(value).replace("KES", "KSh");

export function ProductCard({ product }: { product: ProductCardData }) {
  return (
    <article className="group overflow-hidden rounded-3xl border border-border bg-white shadow-xs transition hover:-translate-y-1 hover:shadow-lg">
      <div className="relative aspect-[4/3] overflow-hidden bg-muted">
        {/* Intentional plain img for remote mock assets; Spring Boot/cloud storage will replace these URLs. */}
        {/* eslint-disable-next-line @next/next/no-img-element */}
        <img src={product.image} alt={product.name} className="h-full w-full object-cover transition duration-500 group-hover:scale-[1.04]" />
        <button className="absolute right-3 top-3 grid size-9 place-items-center rounded-full bg-white/90 text-navy shadow-sm backdrop-blur" aria-label={`Save ${product.name}`}>
          <Heart className="size-4" />
        </button>
        {product.badge && <span className="absolute left-3 top-3 rounded-full bg-primary px-2.5 py-1 text-[10px] font-bold text-white">{product.badge}</span>}
      </div>
      <div className="p-4.5">
        <p className="text-[11px] font-bold uppercase tracking-[0.16em] text-primary">{product.category}</p>
        <h3 className="mt-1.5 line-clamp-1 text-base font-extrabold text-navy">{product.name}</h3>
        <div className="mt-2 flex items-end gap-2">
          <span className="text-lg font-black tracking-tight text-navy">{formatPrice(product.price)}</span>
          {product.previousPrice && <span className="pb-0.5 text-xs text-muted-foreground line-through">{formatPrice(product.previousPrice)}</span>}
        </div>
        <div className="mt-3 flex items-center justify-between gap-2 text-xs text-muted-foreground">
          <span className="flex items-center gap-1"><Star className="size-3.5 fill-amber text-amber" /> {product.rating} <span>({product.reviews})</span></span>
          {product.location && <span className="flex min-w-0 items-center gap-1 truncate"><MapPin className="size-3.5 shrink-0" />{product.location}</span>}
        </div>
        <div className="mt-4 flex items-center gap-2 border-t border-border/70 pt-3 text-[11px] font-semibold text-emerald-700">
          <ShieldCheck className="size-3.5" /> Buyer protection
        </div>
      </div>
    </article>
  );
}
