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
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableEmptyState, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";

export default function SellerDashboard(){
  const{authFetch}=useAuth(); const[products,setProducts]=useState<SellerProduct[]>([]); const[error,setError]=useState<string|null>(null);
  useEffect(()=>{let active=true;void authFetch<SellerProduct[]>("/seller/products").then(v=>{if(active)setProducts(v)}).catch(e=>{if(active)setError(e instanceof Error?e.message:"Unable to load seller dashboard.")});return()=>{active=false}},[authFetch]);
  const metrics=useMemo(()=>({total:products.length,active:products.filter(p=>p.status==="ACTIVE").length,draft:products.filter(p=>p.status==="DRAFT").length,commission:products.reduce((sum,p)=>sum+p.agentCommission,0)}),[products]);
  return <RouteGuard roles={["SELLER"]}><DashboardShell title="Seller dashboard" subtitle="Manage your live NexaMarket catalogue and prepare products for agent distribution." nav={sellerNav}>
    {error&&<div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4"><MetricCard icon={Store} label="Products" value={metrics.total}/><MetricCard icon={PackageCheck} label="Active" value={metrics.active} variant="success"/><MetricCard icon={Boxes} label="Drafts" value={metrics.draft} variant="accent"/><MetricCard icon={CircleDollarSign} label="Commission configured" value={formatKes(metrics.commission)}/></div>
    <SectionCard className="mt-6" title="Recent products" description="Your latest catalogue listings." action={<Link href="/seller/products/new" className="btn btn-primary"><Plus className="size-4"/>Add product</Link>}><ResponsiveTableWrapper><OperationalTable><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Product</TableHeader><TableHeader>Category</TableHeader><TableHeader>Price</TableHeader><TableHeader>Agent commission</TableHeader><TableHeader>Status</TableHeader><TableHeader className="text-right">Action</TableHeader></TableRow></TableHead><TableBody>{products.length===0?<TableEmptyState colSpan={6}>No products yet. Create your first product to begin selling.</TableEmptyState>:products.slice(0,5).map(product=><TableRow key={product.id}><TableCell className="data-table-key">{product.name}</TableCell><TableCell>{product.categoryName}</TableCell><TableCell className="whitespace-nowrap">{formatKes(product.price)}</TableCell><TableCell className="whitespace-nowrap">{formatKes(product.agentCommission)}</TableCell><TableCell><ProductStatusBadge status={product.status}/></TableCell><TableCell className="text-right"><Link href={`/seller/products/${product.id}`} className="font-black text-primary" aria-label={`Manage ${product.name}`}>Manage →</Link></TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper><Link href="/seller/products" className="mt-5 inline-flex text-sm font-black text-primary">View all products →</Link></SectionCard>
  </DashboardShell></RouteGuard>
}
