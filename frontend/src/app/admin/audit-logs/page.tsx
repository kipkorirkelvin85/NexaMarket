"use client";

import Link from "next/link";
import { useCallback, useEffect, useMemo, useState } from "react";
import { FileClock, LoaderCircle } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { adminNav } from "@/components/admin/admin-nav";
import { auditLabel, type AdminAuditLog } from "@/lib/audit";

export default function AdminAuditLogsPage() {
  const { authFetch, user, loading: authLoading } = useAuth();
  const [rows, setRows] = useState<AdminAuditLog[]>([]);
  const [entityType, setEntityType] = useState("ALL");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try { setRows(await authFetch<AdminAuditLog[]>("/admin/audit-logs")); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to load audit logs."); }
    finally { setLoading(false); }
  }, [authFetch]);

  useEffect(() => {
    if (authLoading || !user?.roles.includes("ADMIN")) return;
    void Promise.resolve().then(load);
  }, [authLoading, user, load]);

  const entityTypes = useMemo(
    () => ["ALL", ...Array.from(new Set(rows.map((row) => row.entityType))).sort()],
    [rows],
  );
  const visible = entityType === "ALL" ? rows : rows.filter((row) => row.entityType === entityType);

  return (
    <RouteGuard roles={["ADMIN"]}>
      <DashboardShell
        title="Audit logs"
        subtitle="Immutable administrative activity across sensitive NexaMarket operations."
        nav={adminNav}
      >
        {error && <div className="error-state">{error}</div>}

        <div className="grid gap-4 sm:grid-cols-3">
          <div className="dashboard-card">
            <p className="metric-label">Recorded actions</p>
            <p className="metric-value">{rows.length}</p>
            <p className="metric-note">Most recent administrative activity.</p>
          </div>
          <div className="dashboard-card">
            <p className="metric-label">Entity types</p>
            <p className="metric-value">{Math.max(0, entityTypes.length - 1)}</p>
            <p className="metric-note">Sensitive resource categories represented.</p>
          </div>
          <div className="dashboard-card">
            <p className="metric-label">Access</p>
            <p className="metric-value">Read only</p>
            <p className="metric-note">Audit records cannot be changed through Admin APIs.</p>
          </div>
        </div>

        <section className="dashboard-section mt-6">
          <div className="flex flex-wrap items-start justify-between gap-4">
            <div>
              <h2 className="dashboard-section-title">Administrative activity</h2>
              <p className="dashboard-section-description">Inspect actor, action, entity and request context.</p>
            </div>
            <select className="field-input mt-0 w-auto min-w-52" value={entityType} onChange={(e) => setEntityType(e.target.value)}>
              {entityTypes.map((value) => (
                <option key={value} value={value}>{value === "ALL" ? "All entity types" : auditLabel(value)}</option>
              ))}
            </select>
          </div>

          <div className="mt-5">
            {loading ? (
              <div className="flex items-center gap-2 text-sm text-muted-foreground">
                <LoaderCircle className="size-4 animate-spin" />
                Loading audit logs...
              </div>
            ) : visible.length === 0 ? (
              <div className="empty-state">
                <FileClock className="mx-auto mb-4 size-9 text-primary" />
                No audit events have been recorded yet.
              </div>
            ) : (
              <div className="data-table-shell">
                <table className="data-table">
                  <thead className="data-table-head">
                    <tr className="data-table-head-row">
                      <th className="data-table-th">When</th>
                      <th className="data-table-th">Actor</th>
                      <th className="data-table-th">Action</th>
                      <th className="data-table-th">Entity</th>
                      <th className="data-table-th"></th>
                    </tr>
                  </thead>
                  <tbody>
                    {visible.map((row) => (
                      <tr key={row.id} className="data-table-row">
                        <td className="data-table-cell data-table-muted">{new Date(row.occurredAt).toLocaleString()}</td>
                        <td className="data-table-cell">
                          <p className="font-bold text-navy">{row.actorEmail || `User #${row.actorUserId ?? "?"}`}</p>
                          <p className="mt-1 text-xs text-muted-foreground">{row.actorRole || "ADMIN"}</p>
                        </td>
                        <td className="data-table-cell"><span className="status-pill status-primary">{auditLabel(row.action)}</span></td>
                        <td className="data-table-cell">
                          <p className="font-bold text-navy">{auditLabel(row.entityType)}</p>
                          <p className="mt-1 text-xs text-muted-foreground">#{row.entityId}</p>
                        </td>
                        <td className="data-table-cell text-right">
                          <Link href={`/admin/audit-logs/${row.id}`} className="btn btn-outline">Inspect</Link>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </section>
      </DashboardShell>
    </RouteGuard>
  );
}
