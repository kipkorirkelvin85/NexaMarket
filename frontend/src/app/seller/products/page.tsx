"use client";
/* eslint-disable @next/next/no-img-element */

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { PackagePlus, Plus, Search } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { sellerNav } from "@/components/seller/seller-nav";
import { ProductStatusBadge } from "@/components/seller/status-badge";
import { formatKes, SellerProduct } from "@/lib/catalog";
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";

export default function SellerProductsPage() {
  const { authFetch } = useAuth();
  const [products, setProducts] = useState<SellerProduct[]>([]);
  const [query, setQuery] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    void authFetch<SellerProduct[]>("/seller/products")
      .then((data) => { if (active) setProducts(data); })
      .catch((err) => { if (active) setError(err instanceof Error ? err.message : "Unable to load products."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [authFetch]);

  const filtered = useMemo(() => products.filter((p) => `${p.name} ${p.categoryName}`.toLowerCase().includes(query.toLowerCase())), [products, query]);

  return <RouteGuard roles={["SELLER"]}><DashboardShell title="Products" subtitle="Create, stock and publish products across NexaMarket categories." nav={sellerNav}>
    <div className="mb-5 flex flex-col gap-3 rounded-3xl border bg-white p-4 sm:flex-row sm:items-center sm:justify-between">
      <div className="relative flex-1"><Search className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground"/><input className="field-input pl-10" placeholder="Search your products" value={query} onChange={(e)=>setQuery(e.target.value)}/></div>
      <Link href="/seller/products/new" className="btn btn-primary"><Plus className="size-4"/>Add product</Link>
    </div>
    {error&&<div className="rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    {loading&&<div className="rounded-3xl border bg-white p-8 text-center text-muted-foreground">Loading products...</div>}
    {!loading&&!error&&filtered.length===0&&<div className="rounded-3xl border border-dashed bg-white p-10 text-center"><PackagePlus className="mx-auto size-10 text-primary"/><h2 className="mt-4 text-xl font-black text-navy">No products found</h2><p className="mt-2 text-sm text-muted-foreground">Create your first draft product, then add inventory and publish it.</p><Link href="/seller/products/new" className="btn btn-primary mt-6">Create product</Link></div>}
    {!loading&&!error&&filtered.length>0&&<ResponsiveTableWrapper><OperationalTable className="min-w-[900px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Product</TableHeader><TableHeader>Category</TableHeader><TableHeader>Price</TableHeader><TableHeader>Agent commission</TableHeader><TableHeader>Fulfillment</TableHeader><TableHeader>Status</TableHeader><TableHeader>Updated</TableHeader><TableHeader className="text-right">Action</TableHeader></TableRow></TableHead><TableBody>{filtered.map(product=><TableRow key={product.id}><TableCell><div className="flex items-center gap-3"><div className="size-11 shrink-0 overflow-hidden rounded-lg bg-muted">{product.imageUrls[0]&&<img src={product.imageUrls[0]} alt="" className="h-full w-full object-cover"/>}</div><span className="data-table-key">{product.name}</span></div></TableCell><TableCell>{product.categoryName}</TableCell><TableCell className="whitespace-nowrap">{formatKes(product.price)}</TableCell><TableCell className="whitespace-nowrap">{formatKes(product.agentCommission)}</TableCell><TableCell className="text-xs">{product.fulfillmentType.replaceAll("_"," ")}</TableCell><TableCell><ProductStatusBadge status={product.status}/></TableCell><TableCell className="whitespace-nowrap text-xs text-muted-foreground">{product.updatedAt?new Date(product.updatedAt).toLocaleDateString():"—"}</TableCell><TableCell className="text-right"><Link href={`/seller/products/${product.id}`} className="font-black text-primary" aria-label={`Manage ${product.name}`}>Manage →</Link></TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper>}
  </DashboardShell></RouteGuard>;
}
