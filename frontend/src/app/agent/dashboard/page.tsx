"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { BookmarkCheck, CircleDollarSign, PackageSearch, Sparkles } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { agentNav } from "@/components/agent/agent-nav";
import { formatKes } from "@/lib/catalog";
import type { AgentPromotionSummary } from "@/lib/agent-marketplace";

export default function AgentDashboard(){
  const{authFetch}=useAuth(); const[summary,setSummary]=useState<AgentPromotionSummary|null>(null); const[error,setError]=useState<string|null>(null);
  useEffect(()=>{let active=true;void authFetch<AgentPromotionSummary>("/agent/marketplace/summary").then(v=>{if(active)setSummary(v)}).catch(e=>{if(active)setError(e instanceof Error?e.message:"Unable to load Agent marketplace.")});return()=>{active=false}},[authFetch]);
  return <RouteGuard roles={["AGENT"]}><DashboardShell title="Agent dashboard" subtitle="Discover products worth promoting and build your NexaMarket earning catalogue." nav={agentNav}>
    {error&&<div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    <div className="grid gap-4 sm:grid-cols-3"><Metric icon={PackageSearch} label="Eligible products" value={summary?String(summary.eligibleProducts):"—"}/><Metric icon={BookmarkCheck} label="Saved promotions" value={summary?String(summary.savedProducts):"—"}/><Metric icon={CircleDollarSign} label="Highest commission" value={summary?formatKes(summary.highestCommission):"—"}/></div>
    <section className="mt-6 overflow-hidden rounded-3xl border bg-white"><div className="grid gap-6 p-6 lg:grid-cols-[1.2fr_.8fr] lg:items-center lg:p-8"><div><p className="eyebrow">Agent marketplace</p><h2 className="mt-2 text-2xl font-black text-navy">Find products your audience will actually buy.</h2><p className="mt-3 max-w-2xl leading-7 text-muted-foreground">Browse active products from verified sellers, compare commission opportunities, and save the products you want to promote.</p><div className="mt-6 flex flex-wrap gap-3"><Link href="/agent/marketplace" className="btn btn-primary">Browse products</Link><Link href="/agent/promotions" className="btn btn-outline">My promotions</Link></div></div><div className="rounded-3xl bg-primary/7 p-6"><Sparkles className="size-7 text-primary"/><p className="mt-4 text-sm font-black text-navy">Coming next: Share Kit + referral tracking</p><p className="mt-2 text-sm leading-6 text-muted-foreground">Milestone 6B focuses only on discovery and saving products. Referral links, downloadable media and social sharing arrive in the next roadmap milestone.</p></div></div></section>
  </DashboardShell></RouteGuard>;
}
function Metric({icon:Icon,label,value}:{icon:typeof PackageSearch;label:string;value:string}){return <div className="rounded-3xl border bg-white p-5"><Icon className="size-5 text-primary"/><p className="mt-4 text-xs font-bold uppercase tracking-wider text-muted-foreground">{label}</p><p className="mt-1 text-2xl font-black text-navy">{value}</p></div>}
