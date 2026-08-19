"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { LoaderCircle } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { adminNav } from "@/components/admin/admin-nav";
import { auditLabel, prettyJson, type AdminAuditLog } from "@/lib/audit";

function JsonPanel({ title, value }: { title: string; value: string | null }) {
  const formatted = prettyJson(value);
  return (
    <section className="dashboard-section">
      <h2 className="dashboard-section-title">{title}</h2>
      {formatted ? (
        <pre className="mt-4 overflow-x-auto rounded-2xl bg-slate-950 p-4 text-xs leading-6 text-slate-100">{formatted}</pre>
      ) : (
        <div className="empty-state mt-4">No {title.toLowerCase()} recorded.</div>
      )}
    </section>
  );
}

export default function AdminAuditLogDetailPage() {
  const params = useParams<{ id: string }>();
  const id = Number(params.id);
  const { authFetch, user, loading: authLoading } = useAuth();
  const [row, setRow] = useState<AdminAuditLog | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    if (!Number.isFinite(id)) return;
    setLoading(true);
    setError("");
    try { setRow(await authFetch<AdminAuditLog>(`/admin/audit-logs/${id}`)); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to load audit log."); }
    finally { setLoading(false); }
  }, [authFetch, id]);

  useEffect(() => {
    if (authLoading || !user?.roles.includes("ADMIN")) return;
    void Promise.resolve().then(load);
  }, [authLoading, user, load]);

  return (
    <RouteGuard roles={["ADMIN"]}>
      <DashboardShell
        title={row ? auditLabel(row.action) : "Audit log"}
        subtitle="Read-only detail for a sensitive administrative action."
        nav={adminNav}
      >
        <Link href="/admin/audit-logs" className="text-sm font-bold text-primary hover:underline">← Back to audit logs</Link>

        {error && <div className="error-state mt-5">{error}</div>}

        {loading ? (
          <div className="dashboard-card mt-5 flex items-center gap-2 text-sm text-muted-foreground">
            <LoaderCircle className="size-4 animate-spin" />
            Loading audit log...
          </div>
        ) : row ? (
          <div className="mt-5 space-y-6">
            <section className="dashboard-card">
              <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
                <div><p className="metric-label">Actor</p><p className="mt-1 font-black text-navy">{row.actorEmail || `User #${row.actorUserId ?? "?"}`}</p></div>
                <div><p className="metric-label">Entity</p><p className="mt-1 font-black text-navy">{auditLabel(row.entityType)} #{row.entityId}</p></div>
                <div><p className="metric-label">IP address</p><p className="mt-1 font-black text-navy">{row.ipAddress || "—"}</p></div>
                <div><p className="metric-label">Occurred</p><p className="mt-1 font-black text-navy">{new Date(row.occurredAt).toLocaleString()}</p></div>
              </div>
            </section>

            <div className="grid gap-6 xl:grid-cols-2">
              <JsonPanel title="Before" value={row.oldValue} />
              <JsonPanel title="After" value={row.newValue} />
            </div>
            <JsonPanel title="Metadata" value={row.metadata} />

            <section className="dashboard-card">
              <p className="metric-label">User agent</p>
              <p className="mt-2 break-all text-sm leading-6 text-muted-foreground">{row.userAgent || "Not recorded"}</p>
            </section>
          </div>
        ) : null}
      </DashboardShell>
    </RouteGuard>
  );
}
