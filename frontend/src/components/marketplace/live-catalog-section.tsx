"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { LoaderCircle, PackageOpen } from "lucide-react";
import { getPublicProducts, PublicProduct } from "@/lib/catalog";
import { LiveProductCard } from "@/components/marketplace/live-product-card";

export function LiveCatalogSection({ limit = 4 }: { limit?: number }) {
  const [products, setProducts] = useState<PublicProduct[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    void getPublicProducts()
      .then((data) => { if (active) setProducts(data); })
      .catch((err) => { if (active) setError(err instanceof Error ? err.message : "Unable to load products."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  return (
    <section id="products" className="section-space bg-surface-soft">
      <div className="page-shell">
        <div className="section-heading-row">
          <div><p className="eyebrow">Live on NexaMarket</p><h2 className="section-title">Products sellers have published.</h2></div>
          <Link href="/marketplace" className="text-sm font-bold text-primary">Browse marketplace →</Link>
        </div>
        {loading && <div className="mt-8 flex items-center gap-2 rounded-2xl border bg-white p-5 text-sm font-semibold text-muted-foreground"><LoaderCircle className="size-4 animate-spin" />Loading the live catalogue...</div>}
        {error && <div className="mt-8 rounded-2xl border border-red-200 bg-red-50 p-5 text-sm font-semibold text-red-700">{error}</div>}
        {!loading && !error && products.length === 0 && <div className="mt-8 rounded-3xl border border-dashed bg-white p-8 text-center"><PackageOpen className="mx-auto size-8 text-primary"/><p className="mt-3 font-black text-navy">No active products yet</p><p className="mt-1 text-sm text-muted-foreground">Published Seller products will appear here automatically.</p></div>}
        {!loading && !error && products.length > 0 && <div className="mt-8 grid gap-5 sm:grid-cols-2 lg:grid-cols-4">{products.slice(0, limit).map((product) => <LiveProductCard key={product.id} product={product} />)}</div>}
      </div>
    </section>
  );
}
