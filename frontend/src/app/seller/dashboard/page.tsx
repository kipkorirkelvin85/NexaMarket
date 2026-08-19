"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { Boxes, CircleDollarSign, PackageCheck, Plus, Store } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard, SectionCard } from "@/components/dashboard/dashboard-ui";
import { sellerNav } from "@/components/seller/seller-nav";
import { ProductStatusBadge } from "@/components/seller/status-badge";
import { formatKes, SellerProduct } from "@/lib/catalog";

export default function SellerDashboard(){
  const{authFetch}=useAuth(); const[products,setProducts]=useState<SellerProduct[]>([]); const[error,setError]=useState<string|null>(null);
  useEffect(()=>{let active=true;void authFetch<SellerProduct[]>("/seller/products").then(v=>{if(active)setProducts(v)}).catch(e=>{if(active)setError(e instanceof Error?e.message:"Unable to load seller dashboard.")});return()=>{active=false}},[authFetch]);
  const metrics=useMemo(()=>({total:products.length,active:products.filter(p=>p.status==="ACTIVE").length,draft:products.filter(p=>p.status==="DRAFT").length,commission:products.reduce((sum,p)=>sum+p.agentCommission,0)}),[products]);
  return <RouteGuard roles={["SELLER"]}><DashboardShell title="Seller dashboard" subtitle="Manage your live NexaMarket catalogue and prepare products for agent distribution." nav={sellerNav}>
    {error&&<div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4"><MetricCard icon={Store} label="Products" value={metrics.total}/><MetricCard icon={PackageCheck} label="Active" value={metrics.active} variant="success"/><MetricCard icon={Boxes} label="Drafts" value={metrics.draft} variant="accent"/><MetricCard icon={CircleDollarSign} label="Commission configured" value={formatKes(metrics.commission)}/></div>
    <SectionCard className="mt-6" title="Recent products" description="Your latest catalogue listings." action={<Link href="/seller/products/new" className="btn btn-primary"><Plus className="size-4"/>Add product</Link>}><div className="grid gap-3">{products.slice(0,5).map(product=><Link key={product.id} href={`/seller/products/${product.id}`} className="flex flex-col gap-3 rounded-xl border p-4 transition hover:border-primary/30 sm:flex-row sm:items-center sm:justify-between"><div><div className="flex items-center gap-2"><ProductStatusBadge status={product.status}/><span className="text-xs font-bold text-primary">{product.categoryName}</span></div><p className="mt-2 font-black text-navy">{product.name}</p><p className="mt-1 text-sm text-muted-foreground">{formatKes(product.price)} · Agent earns {formatKes(product.agentCommission)}</p></div><span className="text-sm font-black text-primary">Manage →</span></Link>)}{products.length===0&&<div className="rounded-xl bg-surface-soft p-6 text-center text-sm text-muted-foreground">No products yet. Create your first product to begin selling.</div>}</div><Link href="/seller/products" className="mt-5 inline-flex text-sm font-black text-primary">View all products →</Link></SectionCard>
  </DashboardShell></RouteGuard>
}
