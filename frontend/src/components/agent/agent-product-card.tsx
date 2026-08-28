"use client";
/* eslint-disable @next/next/no-img-element */

import Link from "next/link";
import { BookmarkCheck, CircleDollarSign, PackageCheck, Store } from "lucide-react";
import { formatKes, firstImage } from "@/lib/catalog";
import type { AgentMarketProduct } from "@/lib/agent-marketplace";

export function AgentProductCard({ product, onToggle, busy = false }: { product: AgentMarketProduct; onToggle?: (product: AgentMarketProduct) => void; busy?: boolean }) {
  return <article className="agent-product-card overflow-hidden rounded-3xl border border-border bg-white shadow-sm transition hover:-translate-y-0.5 hover:shadow-lg">
    <Link href={`/agent/marketplace/${product.slug}`} className="block aspect-[4/3] overflow-hidden bg-muted">
      <img src={firstImage(product.imageUrls)} alt={product.name} className="h-full w-full object-cover transition duration-300 hover:scale-[1.03]"/>
    </Link>
    <div className="p-5">
      <div className="flex items-center justify-between gap-3">
        <span className="rounded-full bg-primary/8 px-2.5 py-1 text-[10px] font-black uppercase tracking-wider text-primary">{product.categoryName}</span>
        {product.savedForPromotion&&<span className="inline-flex items-center gap-1 text-[10px] font-black uppercase tracking-wider text-primary"><BookmarkCheck className="size-3.5"/>Saved</span>}
      </div>
      <Link href={`/agent/marketplace/${product.slug}`} className="mt-3 block text-lg font-black leading-tight text-navy hover:text-primary">{product.name}</Link>
      <p className="mt-1 text-sm font-medium text-slate-600">by {product.sellerName}</p>
      <div className="mt-4 grid grid-cols-2 gap-3 rounded-2xl bg-surface-soft p-3">
        <div><p className="text-xs font-semibold uppercase tracking-wider text-slate-600">Customer price</p><p className="mt-1 text-lg font-bold text-navy">{formatKes(product.customerPrice)}</p></div>
        <div><p className="text-[10px] font-bold uppercase tracking-wider text-primary">You earn</p><p className="mt-1 text-lg font-black text-primary">{formatKes(product.agentCommission)}</p></div>
      </div>
      <div className="mt-4 flex flex-wrap gap-3 text-sm font-medium text-slate-600">
        <span className="inline-flex items-center gap-1"><PackageCheck className="size-3.5"/>{product.availableStock} available</span>
        <span className="inline-flex items-center gap-1"><Store className="size-3.5"/>{product.sellerName}</span>
        <span className="inline-flex items-center gap-1"><CircleDollarSign className="size-3.5"/>Commission ready</span>
      </div>
      <div className="mt-5 grid grid-cols-[1fr_auto] gap-2">
        <Link href={`/agent/marketplace/${product.slug}`} className="btn btn-outline">View details</Link>
        {onToggle&&<button type="button" onClick={()=>onToggle(product)} disabled={busy} className={`btn ${product.savedForPromotion?"btn-outline":"btn-primary"}`}>{busy?"Saving…":product.savedForPromotion?"Remove":"Promote"}</button>}
      </div>
    </div>
  </article>;
}
