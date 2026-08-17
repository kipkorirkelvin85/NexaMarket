import Link from "next/link";
import { Boxes, ShieldCheck, Store } from "lucide-react";
import { firstImage, formatKes, PublicProduct } from "@/lib/catalog";

export function LiveProductCard({ product }: { product: PublicProduct }) {
  return (
    <article className="group overflow-hidden rounded-3xl border border-border bg-white shadow-xs transition hover:-translate-y-1 hover:shadow-lg">
      <Link href={`/products/${product.slug}`} className="block">
        <div className="relative aspect-[4/3] overflow-hidden bg-muted">
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img src={firstImage(product.imageUrls)} alt={product.name} className="h-full w-full object-cover transition duration-500 group-hover:scale-[1.04]" />
          <span className="absolute left-3 top-3 rounded-full bg-primary px-2.5 py-1 text-[10px] font-bold text-white">{product.availableQuantity} available</span>
        </div>
        <div className="p-4.5">
          <p className="text-[11px] font-bold uppercase tracking-[0.16em] text-primary">{product.categoryName}</p>
          <h3 className="mt-1.5 line-clamp-1 text-base font-extrabold text-navy">{product.name}</h3>
          <p className="mt-2 text-lg font-black tracking-tight text-navy">{formatKes(product.price)}</p>
          <div className="mt-3 flex items-center justify-between gap-2 text-xs text-muted-foreground">
            <span className="flex min-w-0 items-center gap-1 truncate"><Store className="size-3.5 shrink-0" />{product.sellerName}</span>
            <span className="flex items-center gap-1"><Boxes className="size-3.5" />{product.variants.length || 1} SKU</span>
          </div>
          <div className="mt-4 flex items-center gap-2 border-t border-border/70 pt-3 text-[11px] font-semibold text-emerald-700">
            <ShieldCheck className="size-3.5" /> Buyer protection
          </div>
        </div>
      </Link>
    </article>
  );
}
