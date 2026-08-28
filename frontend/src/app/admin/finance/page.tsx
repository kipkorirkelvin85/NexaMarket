"use client";

import Link from "next/link";
import { useCallback, useEffect, useMemo, useState } from "react";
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
import { adminNav } from "@/components/admin/admin-nav";

type Overview = {
  commissionPending: number;
  commissionAvailable: number;
  commissionPaid: number;
  commissionReversed: number;
  payoutRequested: number;
  payoutProcessing: number;
  payoutPaid: number;
  payoutFailed: number;
  settlementRequested: number;
  settlementProcessing: number;
  settlementPaid: number;
  settlementFailed: number;
  failedPayoutCount: number;
  failedSettlementCount: number;
  reversedCommissionCount: number;
  processingExceptionCount: number;
};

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
  requestedAt?: string;
  processingAt?: string;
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
  requestedAt?: string;
  processingAt?: string;
};

type Commission = {
  id: number;
  sellerOrderId: number;
  orderId: number;
  agentId: number;
  agentCode: string;
  referralCode?: string;
  amount: number;
  status: string;
  availableAt?: string;
  paidAt?: string;
  createdAt?: string;
};

type Wallet = {
  agentId: number;
  agentCode: string;
  displayName: string;
  availableBalance: number;
  pendingEarnings: number;
  lifetimeAvailable: number;
  paidOut: number;
  ledgerEntries: number;
  lastActivityAt?: string;
};

type FinancialSnapshot = {
  id: number;
  sellerOrderId: number;
  orderId: number;
  orderNumber: string;
  sellerName: string;
  productSubtotal: number;
  shippingFee: number;
  buyerTotal: number;
  agentCommission: number;
  platformFee: number;
  sellerProductAmount: number;
  processingFee: number;
  refundAmount: number;
  netCollected: number;
  collectionStatus: string;
  settlementStatus: string;
  paidAt?: string;
  deliveredAt?: string;
  eligibleAt?: string;
  settledAt?: string;
};

const tabs = [
  "exceptions",
  "eligible",
  "payouts",
  "settlements",
  "commissions",
  "wallets",
] as const;

type Tab = (typeof tabs)[number];
const financeExceptionReferenceTime = Date.now();

export default function AdminFinancePage() {
  const [overview, setOverview] = useState<Overview | null>(null);
  const [settlements, setSettlements] = useState<Settlement[]>([]);
  const [payouts, setPayouts] = useState<Payout[]>([]);
  const [commissions, setCommissions] = useState<Commission[]>([]);
  const [wallets, setWallets] = useState<Wallet[]>([]);
  const [snapshots, setSnapshots] = useState<FinancialSnapshot[]>([]);

  const [error, setError] = useState("");
  const [actionMessage, setActionMessage] = useState("");
  const [loading, setLoading] = useState(true);
  const [settlingId, setSettlingId] = useState<number | null>(null);

  const [tab, setTab] = useState<Tab>("exceptions");
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("ALL");

  const load = useCallback(async () => {
    try {
      setLoading(true);
      setError("");

      const [o, s, p, c, w, snapshotsData] = await Promise.all([
        financeFetch<Overview>("/admin/finance/overview"),
        financeFetch<Settlement[]>("/admin/finance/settlements"),
        financeFetch<Payout[]>("/admin/finance/payouts"),
        financeFetch<Commission[]>("/admin/finance/commissions"),
        financeFetch<Wallet[]>("/admin/finance/wallets"),
        financeFetch<FinancialSnapshot[]>("/admin/finance/snapshots"),
      ]);

      setOverview(o);
      setSettlements(s);
      setPayouts(p);
      setCommissions(c);
      setWallets(w);
      setSnapshots(snapshotsData);
    } catch (e: unknown) {
      setError(
        e instanceof Error ? e.message : "Failed to load finance oversight."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void Promise.resolve().then(load);
  }, [load]);

  const match = useCallback((...values: (string | number | undefined)[]) =>
    !query ||
    values.some((value) =>
      String(value ?? "")
        .toLowerCase()
        .includes(query.toLowerCase())
    ), [query]);

  const filteredPayouts = useMemo(
    () =>
      payouts.filter(
        (item) =>
          (status === "ALL" || item.status === status) &&
          match(
            item.id,
            item.status,
            item.destinationReference,
            item.providerReference
          )
      ),
    [payouts, status, match]
  );

  const filteredSettlements = useMemo(
    () =>
      settlements.filter(
        (item) =>
          (status === "ALL" || item.status === status) &&
          match(
            item.id,
            item.sellerOrderId,
            item.sellerId,
            item.status,
            item.destinationReference,
            item.providerReference
          )
      ),
    [settlements, status, match]
  );

  const filteredCommissions = useMemo(
    () =>
      commissions.filter(
        (item) =>
          (status === "ALL" || item.status === status) &&
          match(
            item.id,
            item.orderId,
            item.sellerOrderId,
            item.agentId,
            item.agentCode,
            item.referralCode,
            item.status
          )
      ),
    [commissions, status, match]
  );

  const filteredWallets = useMemo(
    () =>
      wallets.filter((item) =>
        match(item.agentId, item.agentCode, item.displayName)
      ),
    [wallets, match]
  );

  const eligibleSnapshots = useMemo(
    () =>
      snapshots.filter(
        (snapshot) =>
          snapshot.collectionStatus === "PAID" &&
          snapshot.settlementStatus === "ELIGIBLE" &&
          match(
            snapshot.orderNumber,
            snapshot.sellerName,
            snapshot.orderId,
            snapshot.sellerOrderId
          )
      ),
    [snapshots, match]
  );

  const exceptionPayouts = payouts.filter(
    (item) =>
      item.status === "FAILED" ||
      (item.status === "PROCESSING" &&
        item.processingAt &&
        financeExceptionReferenceTime - new Date(item.processingAt).getTime() > 86_400_000)
  );

  const exceptionSettlements = settlements.filter(
    (item) =>
      item.status === "FAILED" ||
      (item.status === "PROCESSING" &&
        item.processingAt &&
        financeExceptionReferenceTime - new Date(item.processingAt).getTime() > 86_400_000)
  );

  const exceptionCommissions = commissions.filter(
    (item) => item.status === "REVERSED"
  );

  async function createSettlement(snapshot: FinancialSnapshot) {
    const destinationType =
      window.prompt("Settlement destination type", "MPESA") || "";

    if (!destinationType.trim()) {
      return;
    }

    const destinationReference =
      window.prompt(
        `Enter destination reference for ${snapshot.sellerName}`,
        ""
      ) || "";

    if (!destinationReference.trim()) {
      return;
    }

    const confirmed = window.confirm(
      `Create settlement?\n\n` +
        `Seller: ${snapshot.sellerName}\n` +
        `Order: ${snapshot.orderNumber}\n` +
        `Buyer paid: ${kes(snapshot.buyerTotal)}\n` +
        `Agent commission: ${kes(snapshot.agentCommission)}\n` +
        `Platform fee: ${kes(snapshot.platformFee)}\n` +
        `Seller proceeds: ${kes(snapshot.sellerProductAmount)}\n` +
        `Destination: ${destinationType} · ${destinationReference}`
    );

    if (!confirmed) {
      return;
    }

    try {
      setSettlingId(snapshot.sellerOrderId);
      setActionMessage("");
      setError("");

      await financeFetch(
        `/admin/finance/seller-orders/${snapshot.sellerOrderId}/settlement`,
        {
          method: "POST",
          body: JSON.stringify({
            destinationType: destinationType.trim(),
            destinationReference: destinationReference.trim(),
          }),
        }
      );

      setActionMessage(
        `Settlement created successfully for ${snapshot.orderNumber}.`
      );

      await load();

      setTab("settlements");
      setStatus("ALL");
    } catch (e: unknown) {
      setError(
        e instanceof Error
          ? e.message
          : "Failed to create seller settlement."
      );
    } finally {
      setSettlingId(null);
    }
  }

  return (
    <RouteGuard roles={["ADMIN"]}>
      <DashboardShell
        title="Finance oversight"
        subtitle="Reconcile commissions, agent wallets, payouts and seller settlements without bypassing provider workflows."
        nav={adminNav}
      >
        {error ? <ErrorBox message={error} /> : null}

        {actionMessage ? (
          <div className="rounded-3xl border border-green-200 bg-green-50 p-4 text-sm font-semibold text-green-900">
            {actionMessage}
          </div>
        ) : null}

        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <Metric
            label="Available commissions"
            value={overview?.commissionAvailable || 0}
            note={`Pending ${kes(overview?.commissionPending || 0)}`}
          />

          <Metric
            label="Paid agent payouts"
            value={overview?.payoutPaid || 0}
            note={`In progress ${kes(
              (overview?.payoutRequested || 0) +
                (overview?.payoutProcessing || 0)
            )}`}
          />

          <Metric
            label="Paid seller settlements"
            value={overview?.settlementPaid || 0}
            note={`In progress ${kes(
              (overview?.settlementRequested || 0) +
                (overview?.settlementProcessing || 0)
            )}`}
          />

          <Metric
            label="Finance exceptions"
            value={
              (overview?.failedPayoutCount || 0) +
              (overview?.failedSettlementCount || 0) +
              (overview?.reversedCommissionCount || 0) +
              (overview?.processingExceptionCount || 0)
            }
            note="Failures, reversals and processing >24h"
          />
        </div>

        <div className="rounded-3xl border border-border bg-white p-4">
          <div className="flex flex-wrap gap-2">
            {tabs.map((item) => (
              <button
                key={item}
                type="button"
                onClick={() => {
                  setTab(item);
                  setStatus("ALL");
                  setActionMessage("");
                }}
                className={tab === item ? "btn btn-primary" : "btn btn-outline"}
              >
                {item.replaceAll("_", " ")}
              </button>
            ))}
          </div>

          <div className="mt-4 grid gap-3 sm:grid-cols-[1fr_220px]">
            <input
              className="field-input"
              placeholder="Search IDs, seller, agent code, destination or reference"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />

            {tab !== "wallets" &&
            tab !== "exceptions" &&
            tab !== "eligible" ? (
              <select
                className="field-input"
                value={status}
                onChange={(e) => setStatus(e.target.value)}
              >
                <option>ALL</option>
                <option>REQUESTED</option>
                <option>PROCESSING</option>
                <option>PAID</option>
                <option>FAILED</option>
                <option>PENDING</option>
                <option>AVAILABLE</option>
                <option>REVERSED</option>
              </select>
            ) : (
              <div />
            )}
          </div>
        </div>

        {loading ? (
          <div className="rounded-3xl border border-border bg-white p-8 text-sm text-muted-foreground">
            Loading finance oversight…
          </div>
        ) : null}

        {!loading && tab === "exceptions" ? (
          <Section title="Operational exceptions">
            <div className="grid gap-3">
              {exceptionPayouts.map((item) => (
                <Row
                  key={`p${item.id}`}
                  title={`Agent payout #${item.id}`}
                  sub={`${kes(item.amount)} · ${
                    item.failureMessage || item.status
                  }`}
                  status={item.status}
                />
              ))}

              {exceptionSettlements.map((item) => (
                <Row
                  key={`s${item.id}`}
                  title={`Seller settlement #${item.id}`}
                  sub={`Seller order #${item.sellerOrderId} · ${kes(
                    item.amount
                  )} · ${item.failureMessage || item.status}`}
                  status={item.status}
                  href={`/admin/finance/settlements/${item.id}`}
                />
              ))}

              {exceptionCommissions.map((item) => (
                <Row
                  key={`c${item.id}`}
                  title={`Reversed commission #${item.id}`}
                  sub={`Order #${item.orderId} · Agent ${
                    item.agentCode
                  } · ${kes(item.amount)}`}
                  status={item.status}
                  href={`/admin/orders/${item.orderId}`}
                />
              ))}

              {exceptionPayouts.length +
                exceptionSettlements.length +
                exceptionCommissions.length ===
              0 ? (
                <Empty>No finance exceptions require attention.</Empty>
              ) : null}
            </div>
          </Section>
        ) : null}

        {!loading && tab === "eligible" ? (
          <Section title="Eligible seller orders">
            {eligibleSnapshots.length ? (
              <div className="grid gap-4">
                {eligibleSnapshots.map((snapshot) => (
                  <article
                    key={snapshot.sellerOrderId}
                    className="rounded-3xl border border-border bg-white p-6"
                  >
                    <div className="flex flex-wrap items-start justify-between gap-4">
                      <div>
                        <p className="text-lg font-black text-navy">
                          {snapshot.orderNumber}
                        </p>

                        <p className="mt-1 text-sm font-semibold text-muted-foreground">
                          {snapshot.sellerName}
                        </p>

                        <p className="mt-1 text-xs text-muted-foreground">
                          Marketplace order #{snapshot.orderId} · Seller order #
                          {snapshot.sellerOrderId}
                        </p>
                      </div>

                      <div className="flex flex-wrap gap-2">
                        <Status value={snapshot.collectionStatus} />
                        <Status value={snapshot.settlementStatus} />
                      </div>
                    </div>

                    <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                      <FinanceValue
                        label="Buyer paid"
                        value={kes(snapshot.buyerTotal)}
                      />

                      <FinanceValue
                        label="Agent commission"
                        value={kes(snapshot.agentCommission)}
                      />

                      <FinanceValue
                        label="Platform fee"
                        value={kes(snapshot.platformFee)}
                      />

                      <FinanceValue
                        label="Seller proceeds"
                        value={kes(snapshot.sellerProductAmount)}
                        emphasis
                      />
                    </div>

                    <div className="mt-5 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                      <FinanceValue
                        label="Product subtotal"
                        value={kes(snapshot.productSubtotal)}
                      />

                      <FinanceValue
                        label="Shipping"
                        value={kes(snapshot.shippingFee)}
                      />

                      <FinanceValue
                        label="Net collected"
                        value={kes(snapshot.netCollected)}
                      />

                      <FinanceValue
                        label="Eligible at"
                        value={
                          snapshot.eligibleAt
                            ? new Date(snapshot.eligibleAt).toLocaleString()
                            : "—"
                        }
                      />
                    </div>

                    <div className="mt-6 flex flex-wrap items-center justify-between gap-4 border-t border-border pt-5">
                      <p className="max-w-2xl text-xs leading-5 text-muted-foreground">
                        Payment has been confirmed and delivery is complete.
                        NexaMarket has marked this seller order eligible for
                        settlement.
                      </p>

                      <button
                        type="button"
                        className="btn btn-primary"
                        disabled={settlingId === snapshot.sellerOrderId}
                        onClick={() => void createSettlement(snapshot)}
                      >
                        {settlingId === snapshot.sellerOrderId
                          ? "Creating..."
                          : "Create Settlement"}
                      </button>
                    </div>
                  </article>
                ))}
              </div>
            ) : (
              <Empty>
                No seller orders are currently eligible for settlement.
              </Empty>
            )}
          </Section>
        ) : null}

        {!loading && tab === "payouts" ? (
          <Section title="Agent payouts">
            {filteredPayouts.length ? (
              <div className="grid gap-3">
                {filteredPayouts.map((item) => (
                  <Row
                    key={item.id}
                    title={`Payout #${item.id} · ${kes(item.amount)}`}
                    sub={`${item.destinationType} · ${
                      item.destinationReference
                    }${
                      item.providerReference
                        ? ` · Ref ${item.providerReference}`
                        : ""
                    }`}
                    status={item.status}
                    href={`/admin/finance/payouts/${item.id}`}
                  />
                ))}
              </div>
            ) : (
              <Empty>No payouts match the current filters.</Empty>
            )}
          </Section>
        ) : null}

        {!loading && tab === "settlements" ? (
          <Section title="Seller settlements">
            {filteredSettlements.length ? (
              <div className="grid gap-3">
                {filteredSettlements.map((item) => (
                  <Row
                    key={item.id}
                    title={`Settlement #${item.id} · ${kes(item.amount)}`}
                    sub={`Seller #${item.sellerId} · Seller order #${
                      item.sellerOrderId
                    } · ${item.destinationType} ${
                      item.destinationReference
                    }`}
                    status={item.status}
                    href={`/admin/finance/settlements/${item.id}`}
                  />
                ))}
              </div>
            ) : (
              <Empty>No settlements match the current filters.</Empty>
            )}
          </Section>
        ) : null}

        {!loading && tab === "commissions" ? (
          <Section title="Agent commissions">
            {filteredCommissions.length ? (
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
                    {filteredCommissions.map((commission) => (
                      <tr key={commission.id} className="data-table-row">
                        <td className="data-table-cell data-table-key">
                          {commission.agentCode}
                        </td>

                        <td className="data-table-cell">
                          <Link
                            className="font-bold text-primary hover:underline"
                            href={`/admin/orders/${commission.orderId}`}
                          >
                            #{commission.orderId}
                          </Link>
                        </td>

                        <td className="data-table-cell data-table-muted">
                          {commission.referralCode || "—"}
                        </td>

                        <td className="data-table-cell data-table-value">
                          {kes(commission.amount)}
                        </td>

                        <td className="data-table-cell">
                          <Status value={commission.status} />
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <Empty>No commissions match the current filters.</Empty>
            )}
          </Section>
        ) : null}

        {!loading && tab === "wallets" ? (
          <Section title="Agent wallet reconciliation">
            {filteredWallets.length ? (
              <div className="data-table-shell">
                <table className="data-table">
                  <thead className="data-table-head">
                    <tr className="data-table-head-row">
                      <th className="data-table-th">Agent</th>
                      <th className="data-table-th">Available</th>
                      <th className="data-table-th">Pending</th>
                      <th className="data-table-th">Lifetime available</th>
                      <th className="data-table-th">Paid out</th>
                      <th className="data-table-th">Ledger</th>
                    </tr>
                  </thead>

                  <tbody>
                    {filteredWallets.map((wallet) => (
                      <tr key={wallet.agentId} className="data-table-row">
                        <td className="data-table-cell data-table-key">
                          {wallet.displayName}

                          <div className="text-xs font-normal text-muted-foreground">
                            {wallet.agentCode} · #{wallet.agentId}
                          </div>
                        </td>

                        <td className="data-table-cell data-table-value">
                          {kes(wallet.availableBalance)}
                        </td>

                        <td className="data-table-cell">
                          {kes(wallet.pendingEarnings)}
                        </td>

                        <td className="data-table-cell">
                          {kes(wallet.lifetimeAvailable)}
                        </td>

                        <td className="data-table-cell">
                          {kes(wallet.paidOut)}
                        </td>

                        <td className="data-table-cell data-table-muted">
                          {wallet.ledgerEntries} entries
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <Empty>No wallet activity yet.</Empty>
            )}
          </Section>
        ) : null}

        <div className="rounded-3xl border border-amber-200 bg-amber-50 p-5 text-sm text-amber-950">
          <strong>Financial control:</strong> this oversight screen creates
          settlements only for seller orders the backend has already marked
          ELIGIBLE. It never edits wallet balances or invents provider
          confirmations.
        </div>
      </DashboardShell>
    </RouteGuard>
  );
}

function Row({
  title,
  sub,
  status,
  href,
}: {
  title: string;
  sub: string;
  status: string;
  href?: string;
}) {
  return (
    <article className="rounded-3xl border border-border bg-white p-5">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          {href ? (
            <Link
              href={href}
              className="font-black text-primary hover:underline"
            >
              {title}
            </Link>
          ) : (
            <p className="font-black text-navy">{title}</p>
          )}

          <p className="mt-1 text-xs text-muted-foreground">{sub}</p>
        </div>

        <Status value={status} />
      </div>
    </article>
  );
}

function FinanceValue({
  label,
  value,
  emphasis = false,
}: {
  label: string;
  value: string;
  emphasis?: boolean;
}) {
  return (
    <div className="rounded-2xl bg-slate-50 p-4">
      <p className="text-xs font-bold uppercase tracking-wide text-muted-foreground">
        {label}
      </p>

      <p
        className={
          emphasis
            ? "mt-2 text-lg font-black text-green-700"
            : "mt-2 font-black text-navy"
        }
      >
        {value}
      </p>
    </div>
  );
}
