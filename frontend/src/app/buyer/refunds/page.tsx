"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { LoaderCircle, RotateCcw } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { buyerNav } from "@/components/buyer/buyer-nav";
import { RefundSummaryCard } from "@/components/refunds/refund-ui";
import type { RefundResponse } from "@/lib/refunds";

export default function BuyerRefundsPage() {
  const { authFetch, user, loading: authLoading } = useAuth();
  const [rows, setRows] = useState<RefundResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      setRows(await authFetch<RefundResponse[]>("/buyer/refunds"));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to load refunds.");
    } finally {
      setLoading(false);
    }
  }, [authFetch]);

  useEffect(() => {
    if (authLoading || !user?.roles.includes("BUYER")) return;
    void Promise.resolve().then(load);
  }, [authLoading, user, load]);

  return (
    <RouteGuard roles={["BUYER"]}>
      <DashboardShell title="Refunds & disputes" subtitle="Track refund requests and disputes raised from your paid NexaMarket orders." nav={buyerNav}>

          {error && <div className="error-state mb-5">{error}</div>}

          {loading ? (
            <div className="dashboard-card flex items-center gap-2 text-sm text-muted-foreground">
              <LoaderCircle className="size-4 animate-spin" />
              Loading refunds...
            </div>
          ) : rows.length === 0 ? (
            <div className="empty-state">
              <RotateCcw className="mx-auto mb-4 size-9 text-primary" />
              No refund requests yet. Open a paid order to request post-purchase support.
              <div className="mt-5">
                <Link href="/buyer/orders" className="btn btn-primary">View my orders</Link>
              </div>
            </div>
          ) : (
            <div className="space-y-3">
              {rows.map((refund) => (
                <RefundSummaryCard key={refund.id} refund={refund} href={`/buyer/orders/${refund.orderId}`} />
              ))}
            </div>
          )}
      </DashboardShell>
    </RouteGuard>
  );
}
