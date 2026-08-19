"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { BookmarkCheck, CircleDollarSign, PackageSearch, Sparkles } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard, SectionCard } from "@/components/dashboard/dashboard-ui";
import { agentNav } from "@/components/agent/agent-nav";
import { formatKes } from "@/lib/catalog";
import type { AgentPromotionSummary } from "@/lib/agent-marketplace";

export default function AgentDashboard(){
  const{authFetch}=useAuth(); const[summary,setSummary]=useState<AgentPromotionSummary|null>(null); const[error,setError]=useState<string|null>(null);
  useEffect(()=>{let active=true;void authFetch<AgentPromotionSummary>("/agent/marketplace/summary").then(v=>{if(active)setSummary(v)}).catch(e=>{if(active)setError(e instanceof Error?e.message:"Unable to load Agent marketplace.")});return()=>{active=false}},[authFetch]);
  return <RouteGuard roles={["AGENT"]}><DashboardShell title="Agent dashboard" subtitle="Discover products worth promoting and build your NexaMarket earning catalogue." nav={agentNav}>
    {error&&<div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4"><MetricCard icon={PackageSearch} label="Eligible products" value={summary?summary.eligibleProducts:"—"}/><MetricCard icon={BookmarkCheck} label="Saved promotions" value={summary?summary.savedProducts:"—"} variant="success"/><MetricCard icon={CircleDollarSign} label="Highest commission" value={summary?formatKes(summary.highestCommission):"—"} variant="accent"/></div>
    <SectionCard className="mt-6" title="Find products your audience will actually buy" description="Browse verified sellers, compare commissions and build your promotion catalogue." variant="accent"><div className="grid gap-6 lg:grid-cols-[1.2fr_.8fr] lg:items-center"><div><div className="flex flex-wrap gap-3"><Link href="/agent/marketplace" className="btn btn-primary">Browse products</Link><Link href="/agent/promotions" className="btn btn-outline">My promotions</Link></div></div><div className="rounded-xl bg-amber-50 p-5"><Sparkles className="size-6 text-amber-700"/><p className="mt-3 text-sm font-black text-navy">Promotion toolkit</p><p className="mt-2 text-sm leading-6 text-muted-foreground">Open a saved promotion to access its real Share Kit and referral tools.</p></div></div></SectionCard>
  </DashboardShell></RouteGuard>;
}
