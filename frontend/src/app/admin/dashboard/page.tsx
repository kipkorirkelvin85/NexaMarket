"use client";

import { useCallback, useEffect, useState } from "react";
import { BadgeCheck, RefreshCw, ShieldX, Store, UsersRound, type LucideIcon } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { AgentProfile, SellerProfile } from "@/lib/api";

const adminNav = [
  { label: "Overview", href: "/admin/dashboard" },
  { label: "Sellers", href: "#sellers" },
  { label: "Agents", href: "#agents" },
  { label: "Users", href: "#users" },
  { label: "Shipping", href: "/admin/shipping" },
  { label: "Payments", href: "/admin/payments" },
  { label: "Finance", href: "/admin/finance" },
  { label: "Settings", href: "#settings" },
];

export default function AdminDashboard() {
  const { authFetch } = useAuth();
  const [sellers, setSellers] = useState<SellerProfile[]>([]);
  const [agents, setAgents] = useState<AgentProfile[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [sellerRows, agentRows] = await Promise.all([
        authFetch<SellerProfile[]>("/admin/sellers?verificationStatus=PENDING"),
        authFetch<AgentProfile[]>("/admin/agents?verificationStatus=PENDING"),
      ]);
      setSellers(sellerRows);
      setAgents(agentRows);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to load pending profiles.");
    }
  }, [authFetch]);

  useEffect(() => {
    void Promise.resolve().then(load);
  }, [load]);

  async function decide(type:"sellers"|"agents", id:number, status:"VERIFIED"|"REJECTED") {
    setBusyId(`${type}-${id}`);
    try {
      await authFetch(`/admin/${type}/${id}/verification`, {
        method: "PATCH",
        body: JSON.stringify({ verificationStatus: status }),
      });
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to update verification.");
    } finally {
      setBusyId(null);
    }
  }

  return <RouteGuard roles={["ADMIN"]}>
    <DashboardShell
      title="Admin dashboard"
      subtitle="Review marketplace identities and control access to Seller and Agent workspaces."
      nav={adminNav}
    >
      <div className="mb-5 flex items-center justify-between rounded-2xl border bg-white p-4">
        <div>
          <p className="font-black text-navy">Verification queue</p>
          <p className="text-sm text-muted-foreground">Approve or reject pending marketplace profiles.</p>
        </div>
        <button onClick={load} className="icon-button">
          <RefreshCw className="size-4"/>
        </button>
      </div>

      {error&&<div className="mb-5 rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-semibold text-red-700">{error}</div>}

      <div className="grid gap-6 xl:grid-cols-2">
        <Queue
          title="Pending sellers"
          icon={Store}
          items={sellers.map((seller)=>({
            id: seller.id,
            title: seller.businessName,
            meta: `${seller.city}, ${seller.country}`,
            detail: seller.businessPhone,
          }))}
          busyId={busyId}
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
          busyId={busyId}
          kind="agents"
          onDecision={decide}
        />
      </div>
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
  return <section className="rounded-3xl border bg-white p-5">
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
              <button
                disabled={busyId===`${kind}-${item.id}`}
                onClick={()=>onDecision(kind,item.id,"VERIFIED")}
                className="btn btn-primary min-h-9 px-3 py-1.5 text-xs"
              >
                <BadgeCheck className="size-4"/> Verify
              </button>
              <button
                disabled={busyId===`${kind}-${item.id}`}
                onClick={()=>onDecision(kind,item.id,"REJECTED")}
                className="btn min-h-9 border border-red-200 bg-red-50 px-3 py-1.5 text-xs text-red-700 hover:bg-red-100"
              >
                <ShieldX className="size-4"/> Reject
              </button>
            </div>
          </article>)
      }
    </div>
  </section>;
}
