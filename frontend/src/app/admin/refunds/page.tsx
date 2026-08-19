"use client";

import Link from "next/link";
import { useCallback, useEffect, useMemo, useState } from "react";
import { LoaderCircle, RotateCcw } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { adminNav } from "@/components/admin/admin-nav";
import { RefundStatus } from "@/components/refunds/refund-ui";
import { money, refundReasonLabel, type RefundRequestStatus, type RefundResponse } from "@/lib/refunds";

const FILTERS: Array<RefundRequestStatus | "ALL"> = ["ALL","REQUESTED","UNDER_REVIEW","APPROVED","PROCESSING","COMPLETED","REJECTED","CANCELLED"];

export default function AdminRefundsPage() {
  const { authFetch, user, loading: authLoading } = useAuth();
  const [rows, setRows] = useState<RefundResponse[]>([]);
  const [filter, setFilter] = useState<RefundRequestStatus | "ALL">("ALL");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try { setRows(await authFetch<RefundResponse[]>("/admin/refunds")); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to load refund queue."); }
    finally { setLoading(false); }
  }, [authFetch]);

  useEffect(() => {
    if (authLoading || !user?.roles.includes("ADMIN")) return;
    void Promise.resolve().then(load);
  }, [authLoading, user, load]);

  const visible = useMemo(() => filter === "ALL" ? rows : rows.filter((row) => row.status === filter), [rows, filter]);
  const open = rows.filter((row) => ["REQUESTED","UNDER_REVIEW","APPROVED","PROCESSING"].includes(row.status)).length;
  const completedValue = rows.filter((row) => row.status === "COMPLETED").reduce((sum, row) => sum + Number(row.approvedAmount ?? 0), 0);

  return (
    <RouteGuard roles={["ADMIN"]}>
      <DashboardShell title="Refunds & disputes" subtitle="Review buyer requests, approve outcomes, process refunds and preserve an auditable lifecycle." nav={adminNav}>
        {error && <div className="error-state">{error}</div>}

        <div className="grid gap-4 sm:grid-cols-3">
          <div className="dashboard-card"><p className="metric-label">Total cases</p><p className="metric-value">{rows.length}</p><p className="metric-note">All refund, dispute and return requests.</p></div>
          <div className="dashboard-card"><p className="metric-label">Open cases</p><p className="metric-value">{open}</p><p className="metric-note">Requests that still require operational action.</p></div>
          <div className="dashboard-card"><p className="metric-label">Completed value</p><p className="metric-value">{money(completedValue)}</p><p className="metric-note">Approved value of completed refunds.</p></div>
        </div>

        <section className="dashboard-section mt-6">
          <div className="flex flex-wrap items-start justify-between gap-4">
            <div><h2 className="dashboard-section-title">Refund queue</h2><p className="dashboard-section-description">Open a request to review evidence, allocations and lifecycle actions.</p></div>
            <select className="field-input mt-0 w-auto min-w-48" value={filter} onChange={(e) => setFilter(e.target.value as RefundRequestStatus | "ALL")}>
              {FILTERS.map((value) => <option key={value} value={value}>{value === "ALL" ? "All statuses" : value.replaceAll("_", " ")}</option>)}
            </select>
          </div>

          <div className="mt-5">
            {loading ? (
              <div className="flex items-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin" />Loading refund queue...</div>
            ) : visible.length === 0 ? (
              <div className="empty-state"><RotateCcw className="mx-auto mb-4 size-9 text-primary" />No refund requests match this filter.</div>
            ) : (
              <div className="data-table-shell">
                <table className="data-table">
                  <thead className="data-table-head"><tr className="data-table-head-row"><th className="data-table-th">Request</th><th className="data-table-th">Order</th><th className="data-table-th">Reason</th><th className="data-table-th">Requested</th><th className="data-table-th">Status</th><th className="data-table-th"></th></tr></thead>
                  <tbody>
                    {visible.map((row) => (
                      <tr key={row.id} className="data-table-row">
                        <td className="data-table-cell data-table-key">{row.requestNumber}</td>
                        <td className="data-table-cell"><p className="font-bold text-navy">{row.orderNumber}</p><p className="mt-1 text-xs text-muted-foreground">Buyer #{row.buyerUserId}</p></td>
                        <td className="data-table-cell data-table-muted">{refundReasonLabel(row.reasonCode)}</td>
                        <td className="data-table-cell data-table-value">{money(row.requestedAmount, row.currency)}</td>
                        <td className="data-table-cell"><RefundStatus status={row.status} /></td>
                        <td className="data-table-cell text-right"><Link className="btn btn-outline" href={`/admin/refunds/${row.id}`}>Open</Link></td>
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
