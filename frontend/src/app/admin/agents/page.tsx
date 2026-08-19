"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { LoaderCircle, Search, UsersRound } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard, SectionCard } from "@/components/dashboard/dashboard-ui";
import { adminNav } from "@/components/admin/admin-nav";
import { VerificationActions, VerificationBadge, type VerificationStatus, useAdminVerification } from "@/components/admin/admin-verification";
import type { AgentProfile } from "@/lib/api";

const statuses: Array<"ALL" | VerificationStatus> = ["ALL", "PENDING", "VERIFIED", "REJECTED"];

export default function AdminAgentsPage() {
  const { authFetch } = useAuth();
  const [rows, setRows] = useState<AgentProfile[]>([]);
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState<"ALL" | VerificationStatus>("ALL");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true); setError(null);
    try { setRows(await authFetch<AgentProfile[]>("/admin/agents")); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to load agents."); }
    finally { setLoading(false); }
  }, [authFetch]);

  useEffect(() => { void Promise.resolve().then(load); }, [load]);
  const { busyKey, verificationError, decide } = useAdminVerification(load);
  const visible = useMemo(() => rows.filter((row) => {
    const text = `${row.id} ${row.userId} ${row.displayName} ${row.agentCode} ${row.phoneNumber} ${row.city}`.toLowerCase();
    return (status === "ALL" || row.verificationStatus === status) && text.includes(query.trim().toLowerCase());
  }), [query, rows, status]);

  return <RouteGuard roles={["ADMIN"]}><DashboardShell title="Agent administration" subtitle="Search, review and verify NexaMarket agent profiles." nav={adminNav}>
    {(error || verificationError) && <div className="error-state mb-5">{error || verificationError}</div>}
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      <MetricCard icon={UsersRound} label="Agent profiles" value={rows.length} />
      <MetricCard label="Pending" value={rows.filter((row) => row.verificationStatus === "PENDING").length} variant="warning" />
      <MetricCard label="Verified" value={rows.filter((row) => row.verificationStatus === "VERIFIED").length} variant="success" />
      <MetricCard label="Rejected" value={rows.filter((row) => row.verificationStatus === "REJECTED").length} variant="danger" />
    </div>
    <SectionCard className="mt-6" title="Agent directory" description="Verification actions use the existing audited Admin workflow." action={<button type="button" className="btn btn-outline" onClick={() => void load()} disabled={loading}>Refresh</button>}>
      <div className="mb-5 grid gap-3 md:grid-cols-[minmax(0,1fr)_220px]">
        <label className="relative"><span className="sr-only">Search agents</span><Search className="pointer-events-none absolute left-3 top-3.5 size-4 text-slate-400"/><input className="field-input mt-0 pl-10" value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search name, code, ID, phone or city" /></label>
        <label><span className="sr-only">Verification status</span><select className="field-input mt-0" value={status} onChange={(event) => setStatus(event.target.value as "ALL" | VerificationStatus)}>{statuses.map((value) => <option key={value} value={value}>{value === "ALL" ? "All verification statuses" : value}</option>)}</select></label>
      </div>
      {loading ? <div className="flex items-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading agents...</div> : visible.length === 0 ? <div className="empty-state">No agents match this filter.</div> : <div className="data-table-shell"><table className="data-table"><thead className="data-table-head"><tr className="data-table-head-row"><th className="data-table-th">Agent</th><th className="data-table-th">Agent code</th><th className="data-table-th">Location/contact</th><th className="data-table-th">Profile status</th><th className="data-table-th">Verification</th><th className="data-table-th">Actions</th></tr></thead><tbody>{visible.map((agent) => <tr key={agent.id} className="data-table-row"><td className="data-table-cell"><p className="data-table-key">{agent.displayName}</p><p className="mt-1 text-xs text-muted-foreground">Profile #{agent.id} · User #{agent.userId}</p></td><td className="data-table-cell font-bold text-primary">{agent.agentCode}</td><td className="data-table-cell"><p className="data-table-muted">{agent.city}</p><p className="mt-1 text-xs text-muted-foreground">{agent.phoneNumber}</p></td><td className="data-table-cell"><span className={`status-pill ${agent.status === "ACTIVE" ? "status-success" : "status-neutral"}`}>{agent.status}</span></td><td className="data-table-cell"><VerificationBadge status={agent.verificationStatus}/></td><td className="data-table-cell"><VerificationActions kind="agents" id={agent.id} status={agent.verificationStatus} busyKey={busyKey} onDecision={decide}/></td></tr>)}</tbody></table></div>}
    </SectionCard>
  </DashboardShell></RouteGuard>;
}
