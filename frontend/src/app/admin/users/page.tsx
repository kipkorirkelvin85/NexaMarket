"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { LoaderCircle, Search, ShieldCheck, Users } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard, SectionCard } from "@/components/dashboard/dashboard-ui";
import { adminNav } from "@/components/admin/admin-nav";
import type { AdminUserResponse, Role } from "@/lib/api";

const roles: Array<"ALL" | Role> = ["ALL", "BUYER", "SELLER", "AGENT", "ADMIN"];

export default function AdminUsersPage() {
  const { authFetch } = useAuth();
  const [rows, setRows] = useState<AdminUserResponse[]>([]);
  const [query, setQuery] = useState("");
  const [role, setRole] = useState<"ALL" | Role>("ALL");
  const [status, setStatus] = useState("ALL");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true); setError(null);
    try { setRows(await authFetch<AdminUserResponse[]>("/admin/users")); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to load users."); }
    finally { setLoading(false); }
  }, [authFetch]);

  useEffect(() => { void Promise.resolve().then(load); }, [load]);
  const statuses = useMemo(() => ["ALL", ...Array.from(new Set(rows.map((row) => row.status))).sort()], [rows]);
  const visible = useMemo(() => rows.filter((row) => {
    const text = `${row.id} ${row.firstName} ${row.lastName} ${row.email} ${row.phoneNumber ?? ""}`.toLowerCase();
    return (role === "ALL" || row.roles.includes(role)) && (status === "ALL" || row.status === status) && text.includes(query.trim().toLowerCase());
  }), [query, role, rows, status]);

  return <RouteGuard roles={["ADMIN"]}><DashboardShell title="User administration" subtitle="Read-only visibility into NexaMarket identities, roles and account state." nav={adminNav}>
    {error && <div className="error-state mb-5">{error}</div>}
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      <MetricCard icon={Users} label="User accounts" value={rows.length}/>
      <MetricCard icon={ShieldCheck} label="Active accounts" value={rows.filter((row) => row.status === "ACTIVE").length} variant="success"/>
      <MetricCard label="Email verified" value={rows.filter((row) => row.emailVerified).length}/>
      <MetricCard label="Restricted accounts" value={rows.filter((row) => ["SUSPENDED", "DISABLED"].includes(row.status)).length} variant="danger"/>
    </div>
    <SectionCard className="mt-6" title="User directory" description="Passwords, tokens and other sensitive authentication data are never exposed." action={<button type="button" className="btn btn-outline" onClick={() => void load()} disabled={loading}>Refresh</button>}>
      <div className="mb-5 grid gap-3 lg:grid-cols-[minmax(0,1fr)_180px_200px]">
        <label className="relative"><span className="sr-only">Search users</span><Search className="pointer-events-none absolute left-3 top-3.5 size-4 text-slate-400"/><input className="field-input mt-0 pl-10" value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search name, email, phone or user ID" /></label>
        <label><span className="sr-only">Role</span><select className="field-input mt-0" value={role} onChange={(event) => setRole(event.target.value as "ALL" | Role)}>{roles.map((value) => <option key={value} value={value}>{value === "ALL" ? "All roles" : value}</option>)}</select></label>
        <label><span className="sr-only">Account status</span><select className="field-input mt-0" value={status} onChange={(event) => setStatus(event.target.value)}>{statuses.map((value) => <option key={value} value={value}>{value === "ALL" ? "All account statuses" : value}</option>)}</select></label>
      </div>
      {loading ? <div className="flex items-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading users...</div> : visible.length === 0 ? <div className="empty-state">No users match this filter.</div> : <div className="data-table-shell"><table className="data-table"><thead className="data-table-head"><tr className="data-table-head-row"><th className="data-table-th">User</th><th className="data-table-th">Contact</th><th className="data-table-th">Roles</th><th className="data-table-th">Account status</th><th className="data-table-th">Verification</th><th className="data-table-th">Created</th></tr></thead><tbody>{visible.map((account) => <tr key={account.id} className="data-table-row"><td className="data-table-cell"><p className="data-table-key">{account.firstName} {account.lastName}</p><p className="mt-1 text-xs text-muted-foreground">User #{account.id}</p></td><td className="data-table-cell"><p className="font-medium text-navy">{account.email}</p><p className="mt-1 text-xs text-muted-foreground">{account.phoneNumber || "No phone number"}</p></td><td className="data-table-cell"><div className="flex flex-wrap gap-1.5">{account.roles.map((value) => <span key={value} className="status-pill status-primary">{value}</span>)}</div></td><td className="data-table-cell"><span className={`status-pill ${account.status === "ACTIVE" ? "status-success" : account.status === "PENDING_VERIFICATION" ? "status-warning" : "status-danger"}`}>{account.status.replaceAll("_", " ")}</span></td><td className="data-table-cell"><div className="flex flex-col gap-1.5"><span className={`text-xs font-bold ${account.emailVerified ? "text-emerald-700" : "text-slate-500"}`}>Email {account.emailVerified ? "verified" : "unverified"}</span><span className={`text-xs font-bold ${account.phoneVerified ? "text-emerald-700" : "text-slate-500"}`}>Phone {account.phoneVerified ? "verified" : "unverified"}</span></div></td><td className="data-table-cell data-table-muted">{new Date(account.createdAt).toLocaleDateString()}</td></tr>)}</tbody></table></div>}
    </SectionCard>
  </DashboardShell></RouteGuard>;
}
