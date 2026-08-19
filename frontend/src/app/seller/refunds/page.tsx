"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { LoaderCircle, RotateCcw } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { sellerNav } from "@/components/seller/seller-nav";
import { RefundStatus } from "@/components/refunds/refund-ui";
import { money, refundReasonLabel, type SellerRefundResponse } from "@/lib/refunds";

export default function SellerRefundsPage() {
  const { authFetch, user, loading: authLoading } = useAuth();
  const [rows, setRows] = useState<SellerRefundResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      setRows(await authFetch<SellerRefundResponse[]>("/seller/refunds"));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to load seller refunds.");
    } finally {
      setLoading(false);
    }
  }, [authFetch]);

  useEffect(() => {
    if (authLoading || !user?.roles.includes("SELLER")) return;
    void Promise.resolve().then(load);
  }, [authLoading, user, load]);

  const completed = useMemo(
    () => rows.filter((row) => row.status === "COMPLETED").reduce((sum, row) => sum + Number(row.allocatedAmount), 0),
    [rows],
  );
  const active = rows.filter((row) => ["REQUESTED", "UNDER_REVIEW", "APPROVED", "PROCESSING"].includes(row.status)).length;

  return (
    <RouteGuard roles={["SELLER"]}>
      <DashboardShell title="Refunds" subtitle="Track refunds and disputes affecting your seller orders." nav={sellerNav}>
        {error && <div className="error-state">{error}</div>}

        <div className="grid gap-4 sm:grid-cols-3">
          <div className="dashboard-card"><p className="metric-label">Total cases</p><p className="metric-value">{rows.length}</p><p className="metric-note">Refunds and disputes allocated to your orders.</p></div>
          <div className="dashboard-card"><p className="metric-label">Active cases</p><p className="metric-value">{active}</p><p className="metric-note">Requests currently moving through review or processing.</p></div>
          <div className="dashboard-card"><p className="metric-label">Completed refunds</p><p className="metric-value">{money(completed)}</p><p className="metric-note">Total completed refund value allocated to your seller orders.</p></div>
        </div>

        <section className="dashboard-section mt-6">
          <div className="mb-5">
            <h2 className="dashboard-section-title">Refund activity</h2>
            <p className="dashboard-section-description">Seller visibility is read-only. NexaMarket Admin controls refund review and completion.</p>
          </div>

          {loading ? (
            <div className="flex items-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin" />Loading refunds...</div>
          ) : rows.length === 0 ? (
            <div className="empty-state"><RotateCcw className="mx-auto mb-4 size-9 text-primary" />No refunds currently affect your seller orders.</div>
          ) : (
            <div className="data-table-shell">
              <table className="data-table">
                <thead className="data-table-head"><tr className="data-table-head-row"><th className="data-table-th">Request</th><th className="data-table-th">Order</th><th className="data-table-th">Reason</th><th className="data-table-th">Amount</th><th className="data-table-th">Status</th><th className="data-table-th">Requested</th></tr></thead>
                <tbody>
                  {rows.map((row) => (
                    <tr key={`${row.refundId}-${row.sellerOrderId}`} className="data-table-row">
                      <td className="data-table-cell data-table-key">{row.requestNumber}</td>
                      <td className="data-table-cell"><p className="font-bold text-navy">{row.orderNumber}</p><p className="mt-1 text-xs text-muted-foreground">Seller order #{row.sellerOrderId}</p></td>
                      <td className="data-table-cell data-table-muted">{refundReasonLabel(row.reasonCode)}</td>
                      <td className="data-table-cell data-table-value">{money(row.allocatedAmount, row.currency)}</td>
                      <td className="data-table-cell"><RefundStatus status={row.status} /></td>
                      <td className="data-table-cell data-table-muted">{new Date(row.requestedAt).toLocaleString()}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </DashboardShell>
    </RouteGuard>
  );
}
