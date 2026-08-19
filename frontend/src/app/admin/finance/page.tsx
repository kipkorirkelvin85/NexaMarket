"use client";

import { useCallback, useEffect, useState } from "react";
import { financeFetch, kes } from "@/lib/finance-api";
import {
  Empty,
  ErrorBox,
  Section,
  Status,
} from "@/components/finance/FinanceUI";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { RouteGuard } from "@/components/auth/route-guard";
import { adminNav } from "@/components/admin/admin-nav";

type Settlement = {
  id: number;
  sellerOrderId: number;
  sellerId: number;
  amount: number;
  status: string;
  destinationType: string;
  destinationReference: string;
  provider?: string;
  providerReference?: string;
  failureMessage?: string;
};

type Payout = {
  id: number;
  amount: number;
  status: string;
  destinationType: string;
  destinationReference: string;
  provider?: string;
  providerReference?: string;
  failureMessage?: string;
};

type Commission = {
  id: number;
  sellerOrderId: number;
  orderId: number;
  agentId: number;
  agentCodeSnapshot: string;
  referralCodeSnapshot?: string;
  amount: number;
  status: string;
  availableAt?: string;
  paidAt?: string;
};

export default function AdminFinancePage() {
  const [settlements, setSettlements] = useState<Settlement[]>([]);
  const [payouts, setPayouts] = useState<Payout[]>([]);
  const [commissions, setCommissions] = useState<Commission[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState("");

  const load = useCallback(async () => {
    try {
      setError("");

      const [s, p, c] = await Promise.all([
        financeFetch<Settlement[]>("/admin/finance/settlements"),
        financeFetch<Payout[]>("/admin/finance/payouts"),
        financeFetch<Commission[]>("/admin/finance/commissions"),
      ]);

      setSettlements(s);
      setPayouts(p);
      setCommissions(c);
    } catch (e: any) {
      setError(e.message);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function act(path: string, body?: any) {
    try {
      setBusy(path);

      await financeFetch(path, {
        method: "POST",
        body: body ? JSON.stringify(body) : undefined,
      });

      await load();
    } catch (e: any) {
      setError(e.message);
    } finally {
      setBusy("");
    }
  }

  return (
    <RouteGuard roles={["ADMIN"]}>
      <DashboardShell
        title="Finance operations"
        subtitle="Process seller settlements, agent payouts, and review commission state."
        nav={adminNav}
      >
        {error ? <ErrorBox message={error} /> : null}

        <Section title="Seller settlements">
          {settlements.length === 0 ? (
            <Empty>No settlement records.</Empty>
          ) : (
            <div className="grid gap-3">
              {settlements.map((s) => (
                <article
                  key={s.id}
                  className="rounded-3xl border border-border bg-white p-5"
                >
                  <div className="flex flex-wrap items-start justify-between gap-4">
                    <div>
                      <p className="font-black text-navy">
                        Seller order #{s.sellerOrderId} · {kes(s.amount)}
                      </p>
                      <p className="mt-1 text-xs text-muted-foreground">
                        Seller #{s.sellerId} · {s.destinationType} ·{" "}
                        {s.destinationReference}
                      </p>
                    </div>

                    <Status value={s.status} />
                  </div>

                  <div className="mt-5 flex flex-wrap gap-2">
                    {(s.status === "REQUESTED" ||
                      s.status === "FAILED") && (
                      <button
                        disabled={!!busy}
                        onClick={() =>
                          act(`/admin/finance/settlements/${s.id}/process`)
                        }
                        className="btn btn-outline"
                      >
                        Process
                      </button>
                    )}

                    {(s.status === "REQUESTED" ||
                      s.status === "PROCESSING") && (
                      <button
                        disabled={!!busy}
                        onClick={() =>
                          act(`/admin/finance/settlements/${s.id}/paid`, {
                            provider: "MANUAL",
                            providerReference: `SET-${s.id}-${Date.now()}`,
                          })
                        }
                        className="btn btn-primary"
                      >
                        Mark paid
                      </button>
                    )}

                    {s.status !== "PAID" && (
                      <button
                        disabled={!!busy}
                        onClick={() =>
                          act(`/admin/finance/settlements/${s.id}/fail`, {
                            failureCode: "MANUAL_FAILURE",
                            failureMessage: "Marked failed by admin.",
                          })
                        }
                        className="btn border border-red-200 bg-red-50 text-red-700 hover:bg-red-100"
                      >
                        Fail
                      </button>
                    )}
                  </div>
                </article>
              ))}
            </div>
          )}
        </Section>

        <Section title="Agent payouts">
          {payouts.length === 0 ? (
            <Empty>No payout requests.</Empty>
          ) : (
            <div className="grid gap-3">
              {payouts.map((p) => (
                <article
                  key={p.id}
                  className="rounded-3xl border border-border bg-white p-5"
                >
                  <div className="flex flex-wrap items-start justify-between gap-4">
                    <div>
                      <p className="font-black text-navy">
                        Payout #{p.id} · {kes(p.amount)}
                      </p>
                      <p className="mt-1 text-xs text-muted-foreground">
                        {p.destinationType} · {p.destinationReference}
                      </p>
                    </div>

                    <Status value={p.status} />
                  </div>

                  <div className="mt-5 flex flex-wrap gap-2">
                    {(p.status === "REQUESTED" ||
                      p.status === "FAILED") && (
                      <button
                        disabled={!!busy}
                        onClick={() =>
                          act(`/admin/finance/payouts/${p.id}/process`)
                        }
                        className="btn btn-outline"
                      >
                        Process
                      </button>
                    )}

                    {(p.status === "REQUESTED" ||
                      p.status === "PROCESSING") && (
                      <button
                        disabled={!!busy}
                        onClick={() =>
                          act(`/admin/finance/payouts/${p.id}/paid`, {
                            provider: "MANUAL",
                            providerReference: `PAY-${p.id}-${Date.now()}`,
                          })
                        }
                        className="btn btn-primary"
                      >
                        Mark paid
                      </button>
                    )}

                    {p.status !== "PAID" && (
                      <button
                        disabled={!!busy}
                        onClick={() =>
                          act(`/admin/finance/payouts/${p.id}/fail`, {
                            failureCode: "MANUAL_FAILURE",
                            failureMessage: "Marked failed by admin.",
                          })
                        }
                        className="btn border border-red-200 bg-red-50 text-red-700 hover:bg-red-100"
                      >
                        Fail
                      </button>
                    )}
                  </div>
                </article>
              ))}
            </div>
          )}
        </Section>

        <Section title="Agent commissions">
          {commissions.length === 0 ? (
            <Empty>No commission records.</Empty>
          ) : (
            <div className="data-table-shell">
              <table className="data-table">
                <thead className="data-table-head">
                  <tr className="data-table-head-row">
                    <th className="data-table-th">Agent</th>
                    <th className="data-table-th">Order</th>
                    <th className="data-table-th">Referral</th>
                    <th className="data-table-th">Amount</th>
                    <th className="data-table-th">Status</th>
                  </tr>
                </thead>

                <tbody>
                  {commissions.map((c) => (
                    <tr
                      key={c.id}
                      className="data-table-row"
                    >
                      <td className="data-table-cell data-table-key">
                        {c.agentCodeSnapshot}
                      </td>
                      <td className="p-4 text-navy">#{c.orderId}</td>
                      <td className="data-table-cell data-table-muted">
                        {c.referralCodeSnapshot || "—"}
                      </td>
                      <td className="data-table-cell data-table-value">
                        {kes(c.amount)}
                      </td>
                      <td className="data-table-cell">
                        <Status value={c.status} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Section>
      </DashboardShell>
    </RouteGuard>
  );
}
