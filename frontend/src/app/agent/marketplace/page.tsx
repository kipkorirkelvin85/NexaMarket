"use client";

import { useEffect, useMemo, useState } from "react";
import { BookmarkPlus, Search } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { agentNav } from "@/components/agent/agent-nav";
import { AgentProductCard } from "@/components/agent/agent-product-card";
import { getCategories, type CatalogCategory } from "@/lib/catalog";
import type { AgentMarketProduct } from "@/lib/agent-marketplace";

export default function AgentMarketplacePage(){
  const{authFetch}=useAuth();const[categories,setCategories]=useState<CatalogCategory[]>([]);const[products,setProducts]=useState<AgentMarketProduct[]>([]);const[category,setCategory]=useState("");const[query,setQuery]=useState("");const[loading,setLoading]=useState(true);const[error,setError]=useState<string|null>(null);const[busyId,setBusyId]=useState<number|null>(null);
  async function loadProducts(slug?:string){setLoading(true);setError(null);try{const data=await authFetch<AgentMarketProduct[]>(`/agent/marketplace/products${slug?`?category=${encodeURIComponent(slug)}`:""}`);setProducts(data);}catch(e){setError(e instanceof Error?e.message:"Unable to load Agent marketplace.");}finally{setLoading(false)}}
  useEffect(()=>{let active=true;void Promise.all([getCategories(),authFetch<AgentMarketProduct[]>("/agent/marketplace/products")]).then(([c,p])=>{if(active){setCategories(c.filter(v=>v.active));setProducts(p)}}).catch(e=>{if(active)setError(e instanceof Error?e.message:"Unable to load Agent marketplace.")}).finally(()=>{if(active)setLoading(false)});return()=>{active=false}},[authFetch]);
  const filtered=useMemo(()=>products.filter(p=>`${p.name} ${p.sellerName} ${p.categoryName}`.toLowerCase().includes(query.toLowerCase())),[products,query]);
  async function chooseCategory(slug:string){setCategory(slug);await loadProducts(slug||undefined)}
  async function toggle(product:AgentMarketProduct){setBusyId(product.id);setError(null);try{if(product.savedForPromotion){await authFetch(`/agent/promotions/${product.id}`,{method:"DELETE"});}else{await authFetch<AgentMarketProduct>(`/agent/promotions/${product.id}`,{method:"POST"});}setProducts(current=>current.map(item=>item.id===product.id?{...item,savedForPromotion:!item.savedForPromotion}:item));}catch(e){setError(e instanceof Error?e.message:"Unable to update promotion catalogue.");}finally{setBusyId(null)}}
  return <RouteGuard roles={["AGENT"]}><DashboardShell title="Products to promote" subtitle="Browse products from verified sellers and compare exactly what you can earn from each successful sale." nav={agentNav}>
    <div className="rounded-3xl border bg-white p-5"><div className="relative"><Search className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground"/><input className="field-input pl-10" value={query} onChange={e=>setQuery(e.target.value)} placeholder="Search products, sellers or categories"/></div><div className="mt-4 flex flex-wrap gap-2"><button onClick={()=>void chooseCategory("")} className={`rounded-full px-3 py-2 text-xs font-black ${!category?"bg-primary text-white":"bg-surface-soft text-navy"}`}>All</button>{categories.map(c=><button key={c.id} onClick={()=>void chooseCategory(c.slug)} className={`rounded-full px-3 py-2 text-xs font-black ${category===c.slug?"bg-primary text-white":"bg-surface-soft text-navy"}`}>{c.name}</button>)}</div></div>
    {error&&<div className="mt-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    {loading?<div className="mt-5 rounded-3xl border bg-white p-8 text-center text-muted-foreground">Loading earning opportunities…</div>:filtered.length?<div className="mt-5 grid gap-5 md:grid-cols-2 xl:grid-cols-3">{filtered.map(product=><AgentProductCard key={product.id} product={product} onToggle={toggle} busy={busyId===product.id}/>)}</div>:<div className="mt-5 rounded-3xl border border-dashed bg-white p-10 text-center"><BookmarkPlus className="mx-auto size-10 text-primary"/><h2 className="mt-4 text-xl font-black text-navy">No eligible products found</h2><p className="mt-2 text-sm text-muted-foreground">Try another category or search term.</p></div>}
  </DashboardShell></RouteGuard>;
}
