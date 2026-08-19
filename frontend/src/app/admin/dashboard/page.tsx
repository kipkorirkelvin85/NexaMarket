"use client";

import { useCallback, useEffect, useState } from "react";
import { BadgeCheck, LoaderCircle, RefreshCw, Store, UsersRound, type LucideIcon } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard } from "@/components/dashboard/dashboard-ui";
import { adminNav } from "@/components/admin/admin-nav";
import { AgentProfile, SellerProfile } from "@/lib/api";
import { VerificationActions, useAdminVerification } from "@/components/admin/admin-verification";

export default function AdminDashboard() {
  const { authFetch } = useAuth();
  const [sellers, setSellers] = useState<SellerProfile[]>([]);
  const [agents, setAgents] = useState<AgentProfile[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [sellerRows, agentRows] = await Promise.all([
        authFetch<SellerProfile[]>("/admin/sellers?verificationStatus=PENDING"),
        authFetch<AgentProfile[]>("/admin/agents?verificationStatus=PENDING"),
      ]);
      setSellers(sellerRows);
      setAgents(agentRows);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to load pending profiles.");
    } finally {
      setLoading(false);
    }
  }, [authFetch]);

  const { busyKey, verificationError, decide } = useAdminVerification(load);

  useEffect(() => {
    void Promise.resolve().then(load);
  }, [load]);

  return <RouteGuard roles={["ADMIN"]}>
    <DashboardShell
      title="Admin dashboard"
      subtitle="Review marketplace identities and control access to Seller and Agent workspaces."
      nav={adminNav}
    >
      <div className="mb-5 flex items-center justify-between rounded-2xl border border-[#fde68a] bg-white p-4 shadow-xs">
        <div>
          <p className="font-black text-navy">Verification queue</p>
          <p className="text-sm text-muted-foreground">Approve or reject pending marketplace profiles.</p>
        </div>
        <button onClick={load} className="icon-button" aria-label="Refresh verification queue">
          <RefreshCw className="size-4"/>
        </button>
      </div>

      {(error || verificationError)&&<div className="error-state mb-5">{error || verificationError}</div>}

      <div className="mb-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <MetricCard icon={Store} label="Pending sellers" value={sellers.length} supportingText="Seller profiles awaiting review." variant="warning" />
        <MetricCard icon={UsersRound} label="Pending agents" value={agents.length} supportingText="Agent profiles awaiting review." variant="warning" />
        <MetricCard icon={BadgeCheck} label="Total pending" value={sellers.length + agents.length} supportingText="All marketplace identity decisions." />
      </div>

      {loading ? <div className="dashboard-card flex items-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin" />Loading verification queue...</div> : <div className="grid gap-6 xl:grid-cols-2">
        <Queue
          title="Pending sellers"
          icon={Store}
          items={sellers.map((seller)=>({
            id: seller.id,
            title: seller.businessName,
            meta: `${seller.city}, ${seller.country}`,
            detail: seller.businessPhone,
          }))}
          busyId={busyKey}
          kind="sellers"
          onDecision={decide}
        />
        <Queue
          title="Pending agents"
          icon={UsersRound}
          items={agents.map((agent)=>({
            id: agent.id,
            title: agent.displayName,
            meta: agent.agentCode,
            detail: `${agent.city} · ${agent.phoneNumber}`,
          }))}
          busyId={busyKey}
          kind="agents"
          onDecision={decide}
        />
      </div>}
    </DashboardShell>
  </RouteGuard>;
}

function Queue({
  title,
  icon: Icon,
  items,
  busyId,
  kind,
  onDecision,
}:{
  title:string;
  icon:LucideIcon;
  items:{id:number;title:string;meta:string;detail:string}[];
  busyId:string|null;
  kind:"sellers"|"agents";
  onDecision:(kind:"sellers"|"agents",id:number,status:"VERIFIED"|"REJECTED")=>Promise<void>;
}) {
  return <section className="dashboard-section dashboard-card-neutral">
    <div className="flex items-center gap-3">
      <span className="grid size-10 place-items-center rounded-xl bg-primary/10 text-primary">
        <Icon className="size-5"/>
      </span>
      <div>
        <h2 className="font-black text-navy">{title}</h2>
        <p className="text-xs text-muted-foreground">{items.length} awaiting review</p>
      </div>
    </div>

    <div className="mt-5 space-y-3">
      {items.length===0
        ? <div className="rounded-2xl bg-surface-soft p-5 text-sm text-muted-foreground">Nothing is waiting for review.</div>
        : items.map((item)=><article key={item.id} className="rounded-2xl border p-4">
            <p className="font-black text-navy">{item.title}</p>
            <p className="mt-1 text-xs font-bold text-primary">{item.meta}</p>
            <p className="mt-1 text-sm text-muted-foreground">{item.detail}</p>
            <div className="mt-4 flex gap-2">
              <VerificationActions kind={kind} id={item.id} status="PENDING" busyKey={busyId} onDecision={onDecision}/>
            </div>
          </article>)
      }
    </div>
  </section>;
}
