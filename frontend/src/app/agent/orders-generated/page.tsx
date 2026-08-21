"use client";

import { useEffect, useMemo, useState } from "react";
import { CircleDollarSign, Clock3, PackageCheck, ShoppingCart } from "lucide-react";

import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard, SectionCard } from "@/components/dashboard/dashboard-ui";
import { agentNav } from "@/components/agent/agent-nav";
import type { AgentGeneratedOrder } from "@/lib/agent-generated-orders";
import { formatMoney, formatNumber } from "@/lib/analytics";

export default function AgentOrdersGeneratedPage() {
  const { authFetch } = useAuth();

  const [orders, setOrders] = useState<AgentGeneratedOrder[]>([]);
  const [status, setStatus] = useState("ALL");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;

    authFetch<AgentGeneratedOrder[]>("/agent/orders-generated")
      .then((value) => {
        if (active) setOrders(value);
      })
      .catch((cause) => {
        if (active) {
          setError(cause instanceof Error ? cause.message : "Unable to load generated orders.");
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [authFetch]);

  const filtered = useMemo(() => {
    if (status === "ALL") return orders;
    return orders.filter((order) => order.orderStatus === status);
  }, [orders, status]);

  const successful = orders.filter((order) =>
    ["PAID", "PROCESSING", "COMPLETED"].includes(order.orderStatus)
  ).length;

  const pending = orders.filter((order) =>
    ["PENDING_PAYMENT"].includes(order.orderStatus)
  ).length;

  const commissionGenerated = orders.reduce(
    (sum, order) => sum + Number(order.commissionAmount || 0),
    0
  );

  return (
    <RouteGuard roles={["AGENT"]}>
      <DashboardShell
        title="Orders generated"
        subtitle="Track marketplace orders attributed to your referral activity and see the commission outcome."
        nav={agentNav}
      >
        {error && (
          <div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">
            {error}
          </div>
        )}

        {loading ? (
          <div className="rounded-3xl border bg-white p-8 text-center text-muted-foreground">
            Loading generated orders…
          </div>
        ) : (
          <div className="space-y-6">
            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
              <MetricCard
                icon={ShoppingCart}
                label="Generated orders"
                value={formatNumber(orders.length)}
              />

              <MetricCard
                icon={Clock3}
                label="Pending"
                value={formatNumber(pending)}
                variant="accent"
              />

              <MetricCard
                icon={PackageCheck}
                label="Successful"
                value={formatNumber(successful)}
                variant="success"
              />

              <MetricCard
                icon={CircleDollarSign}
                label="Commission generated"
                value={formatMoney(commissionGenerated, true)}
                variant="success"
              />
            </div>

            <SectionCard
              title="Attributed orders"
              description="Only orders linked to your verified referral attribution are shown."
            >
              <div className="mb-4 flex flex-wrap gap-2">
                {["ALL", "PENDING_PAYMENT", "PAID", "PROCESSING", "COMPLETED", "CANCELLED", "REFUNDED"].map(
                  (value) => (
                    <button
                      key={value}
                      type="button"
                      onClick={() => setStatus(value)}
                      className={`rounded-full px-3 py-2 text-xs font-black ${
                        status === value
                          ? "bg-primary text-white"
                          : "bg-surface-soft text-navy"
                      }`}
                    >
                      {value.replaceAll("_", " ")}
                    </button>
                  )
                )}
              </div>

              {filtered.length ? (
                <div className="data-table-shell">
                  <table className="data-table">
                    <thead className="data-table-head">
                      <tr>
                        <th className="data-table-th">Order</th>
                        <th className="data-table-th">Seller</th>
                        <th className="data-table-th">Referral</th>
                        <th className="data-table-th">Order status</th>
                        <th className="data-table-th">Fulfilment</th>
                        <th className="data-table-th">Order total</th>
                        <th className="data-table-th">Commission</th>
                        <th className="data-table-th">Commission status</th>
                      </tr>
                    </thead>

                    <tbody>
                      {filtered.map((order) => (
                        <tr key={order.commissionId} className="data-table-row">
                          <td className="data-table-cell">
                            <div>
                              <p className="font-black text-navy">
                                {order.orderNumber}
                              </p>
                              <p className="mt-1 text-xs text-muted-foreground">
                                {new Date(order.createdAt).toLocaleString()}
                              </p>
                            </div>
                          </td>

                          <td className="data-table-cell">
                            {order.sellerName}
                          </td>

                          <td className="data-table-cell">
                            {order.referralCode ? (
                              <code className="rounded-lg bg-surface-soft px-2 py-1 text-xs font-bold text-navy">
                                {order.referralCode}
                              </code>
                            ) : (
                              "—"
                            )}
                          </td>

                          <td className="data-table-cell">
                            <StatusBadge value={order.orderStatus} />
                          </td>

                          <td className="data-table-cell">
                            <StatusBadge value={order.sellerOrderStatus} />
                          </td>

                          <td className="data-table-cell">
                            {formatMoney(order.orderTotal)}
                          </td>

                          <td className="data-table-cell">
                            <div>
                              <p className="font-black text-emerald-700">
                                {formatMoney(order.commissionAmount)}
                              </p>

                              {order.availableAt && (
                                <p className="mt-1 text-xs text-muted-foreground">
                                  Available {new Date(order.availableAt).toLocaleDateString()}
                                </p>
                              )}
                            </div>
                          </td>

                          <td className="data-table-cell">
                            <StatusBadge value={order.commissionStatus} />
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <div className="rounded-2xl border border-dashed p-8 text-center">
                  <ShoppingCart className="mx-auto size-10 text-primary" />
                  <h2 className="mt-4 text-xl font-black text-navy">
                    No generated orders
                  </h2>
                  <p className="mt-2 text-sm text-muted-foreground">
                    Orders will appear here when buyers purchase through your valid referral attribution.
                  </p>
                </div>
              )}
            </SectionCard>
          </div>
        )}
      </DashboardShell>
    </RouteGuard>
  );
}

function StatusBadge({ value }: { value: string }) {
  const normalized = value.toUpperCase();

  const className =
    normalized === "COMPLETED" ||
    normalized === "DELIVERED" ||
    normalized === "AVAILABLE" ||
    normalized === "PAID"
      ? "bg-emerald-50 text-emerald-700"
      : normalized === "CANCELLED" ||
          normalized === "REFUNDED" ||
          normalized === "REVERSED"
        ? "bg-red-50 text-red-700"
        : "bg-amber-50 text-amber-700";

  return (
    <span className={`rounded-full px-3 py-1 text-xs font-black ${className}`}>
      {value.replaceAll("_", " ")}
    </span>
  );
}
