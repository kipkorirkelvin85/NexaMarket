"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { BookmarkPlus, Share2, Trash2 } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { agentNav } from "@/components/agent/agent-nav";
import { AgentProductCard } from "@/components/agent/agent-product-card";
import type { AgentMarketProduct } from "@/lib/agent-marketplace";

export default function AgentPromotionsPage(){
  const{authFetch}=useAuth();const[products,setProducts]=useState<AgentMarketProduct[]>([]);const[loading,setLoading]=useState(true);const[error,setError]=useState<string|null>(null);const[busyId,setBusyId]=useState<number|null>(null);
  useEffect(()=>{let active=true;void authFetch<AgentMarketProduct[]>("/agent/promotions").then(v=>{if(active)setProducts(v)}).catch(e=>{if(active)setError(e instanceof Error?e.message:"Unable to load promotions.")}).finally(()=>{if(active)setLoading(false)});return()=>{active=false}},[authFetch]);
  async function remove(product:AgentMarketProduct){setBusyId(product.id);try{await authFetch(`/agent/promotions/${product.id}`,{method:"DELETE"});setProducts(current=>current.filter(item=>item.id!==product.id));}catch(e){setError(e instanceof Error?e.message:"Unable to remove promotion.");}finally{setBusyId(null)}}
  return <RouteGuard roles={["AGENT"]}><DashboardShell title="My promotions" subtitle="Products you have selected to promote. Open a Share Kit to get your tracked referral link and social sharing tools." nav={agentNav}>
    {error&&<div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    {loading?<div className="rounded-3xl border bg-white p-8 text-center text-muted-foreground">Loading promotions…</div>:products.length?<div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">{products.map(product=><div key={product.id} className="space-y-3"><AgentProductCard product={{...product,savedForPromotion:true}}/><div className="grid grid-cols-[1fr_auto] gap-2"><Link href={`/agent/promotions/${product.id}/share-kit`} className="btn btn-primary"><Share2 className="size-4"/>Open Share Kit</Link><button type="button" aria-label={`Remove ${product.name} from promotions`} onClick={()=>void remove(product)} disabled={busyId===product.id} className="icon-button text-red-600"><Trash2 className="size-4"/></button></div></div>)}</div>:<div className="rounded-3xl border border-dashed bg-white p-10 text-center"><BookmarkPlus className="mx-auto size-10 text-primary"/><h2 className="mt-4 text-xl font-black text-navy">No saved promotions yet</h2><p className="mt-2 text-sm text-muted-foreground">Browse the Agent marketplace and save products you want to promote.</p><Link href="/agent/marketplace" className="btn btn-primary mt-6">Browse products</Link></div>}
  </DashboardShell></RouteGuard>;
}
