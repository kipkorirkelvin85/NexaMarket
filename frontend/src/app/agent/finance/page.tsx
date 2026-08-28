"use client";

import { useCallback, useEffect, useState } from "react";
import { financeFetch, kes } from "@/lib/finance-api";
import {
  Empty,
  ErrorBox,
  Metric,
  Section,
  Status,
} from "@/components/finance/FinanceUI";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { RouteGuard } from "@/components/auth/route-guard";
import { agentNav } from "@/components/agent/agent-nav";

type Wallet = {
  availableBalance: number;
  pendingEarnings: number;
  lifetimeAvailable: number;
  paidOut: number;
};

type Commission = {
  id: number;
  sellerOrderId: number;
  orderId: number;
  amount: number;
  currency: string;
  status: string;
  displayStatus: string;
  paidAmount: number;
  reservedAmount: number;
  remainingAmount: number;
  confirmedAt?: string;
  availableAt?: string;
  paidAt?: string;
  createdAt?: string;
};

type Entry = {
  id: number;
  type: string;
  amount: number;
  currency: string;
  reference?: string;
  note?: string;
  occurredAt: string;
};

type Payout = {
  id: number;
  amount: number;
  currency: string;
  destinationType: string;
  destinationReference: string;
  status: string;
  provider?: string;
  providerReference?: string;
  requestedAt: string;
  processingAt?: string;
  paidAt?: string;
  failedAt?: string;
};

export default function AgentFinancePage() {
  const [wallet, setWallet] = useState<Wallet | null>(null);
  const [commissions, setCommissions] = useState<Commission[]>([]);
  const [entries, setEntries] = useState<Entry[]>([]);
  const [payouts, setPayouts] = useState<Payout[]>([]);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const [amount, setAmount] = useState("1");
  const [destination, setDestination] = useState("");

  const load = useCallback(async () => {
    try {
      setError("");

      const [w, c, e, p] = await Promise.all([
        financeFetch<Wallet>("/agent/wallet"),
        financeFetch<Commission[]>("/agent/commissions"),
        financeFetch<Entry[]>("/agent/wallet/entries"),
        financeFetch<Payout[]>("/agent/payouts"),
      ]);

      setWallet(w);
      setCommissions(c);
      setEntries(e);
      setPayouts(p);
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : "Failed to load finance data.");
    }
  }, []);

  useEffect(() => {
    void Promise.resolve().then(load);
  }, [load]);

  async function requestPayout(ev: React.FormEvent) {
    ev.preventDefault();

    try {
      setBusy(true);
      setError("");
      setMessage("");

      const requestedAmount = Number(amount);

      await financeFetch("/agent/payouts", {
        method: "POST",
        body: JSON.stringify({
          amount: requestedAmount,
          destinationType: "MPESA",
          destinationReference: destination.trim(),
        }),
      });

      setMessage(
        `Payout request for ${kes(requestedAmount)} submitted successfully.`
      );

      setDestination("");
      await load();
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : "Failed to request payout.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <RouteGuard roles={["AGENT"]}>
      <DashboardShell
        title="Wallet & commissions"
        subtitle="Track commission earnings and request payouts from available funds."
        nav={agentNav}
      >
        {error ? <ErrorBox message={error} /> : null}

        {message ? (
          <div className="rounded-3xl border border-green-200 bg-green-50 p-4 text-sm font-semibold text-green-900">
            {message}
          </div>
        ) : null}

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <Metric label="Available" value={wallet?.availableBalance || 0} />
          <Metric label="Pending earnings" value={wallet?.pendingEarnings || 0} />
          <Metric label="Lifetime available" value={wallet?.lifetimeAvailable || 0} />
          <Metric label="Paid out" value={wallet?.paidOut || 0} />
        </div>

        <Section title="Request payout">
          <form
            onSubmit={requestPayout}
            className="grid gap-4 rounded-[2rem] border border-border bg-white p-5 sm:p-6 md:grid-cols-[180px_1fr_auto] md:items-end"
          >
            <label className="field-label">
              Amount (KES)
              <input
                className="field-input"
                step="0.01"
                type="number"
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                required
              />
            </label>

            <label className="field-label">
              M-Pesa destination
              <input
                className="field-input"
                placeholder="2547XXXXXXXX"
                value={destination}
                onChange={(e) => setDestination(e.target.value)}
                required
              />
            </label>

            <button
              disabled={busy}
              className="btn btn-primary disabled:opacity-50"
            >
              {busy ? "Submitting…" : "Request payout"}
            </button>
          </form>
        </Section>

        <Section title="Commissions">
          {commissions.length === 0 ? (
            <Empty>No commissions yet.</Empty>
          ) : (
            <div className="data-table-shell">
              <table className="data-table">
                <thead className="data-table-head">
                  <tr className="data-table-head-row">
                    <th className="data-table-th">Order</th>
                    <th className="data-table-th">Commission</th>
                    <th className="data-table-th">Paid out</th>
                    <th className="data-table-th">Reserved</th>
                    <th className="data-table-th">Withdrawable</th>
                    <th className="data-table-th">Status</th>
                    <th className="data-table-th">Available since</th>
                    <th className="data-table-th">Fully paid</th>
                  </tr>
                </thead>

                <tbody>
                  {commissions.map((c) => (
                    <tr
                      key={c.id}
                      className="data-table-row"
                    >
                      <td className="data-table-cell data-table-key">
                        #{c.orderId}
                      </td>

                      <td className="data-table-cell data-table-value">
                        {kes(c.amount)}
                      </td>

                      <td className="data-table-cell">
                        {kes(c.paidAmount)}
                      </td>

                      <td className="data-table-cell">
                        {kes(c.reservedAmount)}
                      </td>

                      <td className="data-table-cell data-table-value">
                        {kes(c.remainingAmount)}
                      </td>

                      <td className="data-table-cell">
                        <Status value={c.displayStatus} />
                      </td>

                      <td className="data-table-cell data-table-muted">
                        {c.availableAt
                          ? new Date(c.availableAt).toLocaleString()
                          : "—"}
                      </td>

                      <td className="data-table-cell data-table-muted">
                        {c.paidAt
                          ? new Date(c.paidAt).toLocaleString()
                          : "—"}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Section>

        <Section title="Payout history">
          {payouts.length === 0 ? (
            <Empty>No payouts yet.</Empty>
          ) : (
            <div className="grid gap-3">
              {payouts.map((p) => (
                <article
                  key={p.id}
                  className="rounded-3xl border border-border bg-white p-5"
                >
                  <div className="flex flex-wrap items-start justify-between gap-4">
                    <div>
                      <p className="text-lg font-black text-navy">
                        {kes(p.amount)}
                      </p>
                      <p className="mt-1 text-xs text-muted-foreground">
                        {p.destinationType} · {p.destinationReference}
                      </p>
                    </div>

                    <Status value={p.status} />
                  </div>

                  <p className="mt-3 text-xs text-muted-foreground">
                    Requested {new Date(p.requestedAt).toLocaleString()}
                    {p.providerReference
                      ? ` · Ref ${p.providerReference}`
                      : ""}
                  </p>
                </article>
              ))}
            </div>
          )}
        </Section>

        <Section title="Wallet ledger">
          {entries.length === 0 ? (
            <Empty>No wallet entries yet.</Empty>
          ) : (
            <div className="grid gap-3">
              {entries.map((e) => (
                <article
                  key={e.id}
                  className="flex flex-wrap items-center justify-between gap-4 rounded-3xl border border-border bg-white p-5"
                >
                  <div>
                    <p className="font-black text-navy">
                      {e.type.replaceAll("_", " ")}
                    </p>
                    <p className="mt-1 text-xs text-muted-foreground">
                      {e.note || e.reference || ""}
                    </p>
                  </div>

                  <div className="text-right">
                    <p
                      className={`font-black ${
                        e.amount >= 0 ? "text-emerald-700" : "text-navy"
                      }`}
                    >
                      {e.amount >= 0 ? "+" : ""}
                      {kes(e.amount)}
                    </p>

                    <p className="mt-1 text-xs text-muted-foreground">
                      {new Date(e.occurredAt).toLocaleString()}
                    </p>
                  </div>
                </article>
              ))}
            </div>
          )}
        </Section>
      </DashboardShell>
    </RouteGuard>
  );
}
