"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { financeFetch, kes } from "@/lib/finance-api";
import { ErrorBox, Status } from "@/components/finance/FinanceUI";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { RouteGuard } from "@/components/auth/route-guard";
import { adminNav } from "@/components/admin/admin-nav";
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableEmptyState, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";

type EventRow = {
  id: number;
  eventType: string;
  note?: string;
  occurredAt: string;
};

type SettlementDetail = {
  id: number;
  sellerOrderId: number;
  orderId: number;
  sellerId: number;
  sellerName: string;
  amount: number;
  currency: string;
  destinationType: string;
  destinationReference: string;
  status: string;
  provider?: string;
  providerReference?: string;
  failureCode?: string;
  failureMessage?: string;
  requestedAt?: string;
  processingAt?: string;
  paidAt?: string;
  failedAt?: string;
  events: EventRow[];
};

type Snapshot = {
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
  deliveredAt?: string;
  paidAt?: string;
  eligibleAt?: string;
  settledAt?: string;
};

function date(value?: string) {
  return value ? new Date(value).toLocaleString() : "—";
}

export default function SettlementDetailPage() {
  const params = useParams();
  const id = String(params.id);

  const [settlement, setSettlement] =
    useState<SettlementDetail | null>(null);

  const [snapshot, setSnapshot] =
    useState<Snapshot | null>(null);

  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      setError("");

      const s = await financeFetch<SettlementDetail>(
        `/admin/finance/settlements/${id}`
      );

      setSettlement(s);

      try {
        const f = await financeFetch<Snapshot>(
          `/admin/finance/snapshots/${s.sellerOrderId}`
        );
        setSnapshot(f);
      } catch {
        setSnapshot(null);
      }
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : "Failed to load settlement.");
    }
  }, [id]);

  useEffect(() => {
    void Promise.resolve().then(load);
  }, [load]);

  async function processSettlement() {
    if (!settlement) return;

    if (!window.confirm("Start processing this seller settlement?")) return;

    try {
      setBusy(true);
      setError("");

      await financeFetch(
        `/admin/finance/settlements/${settlement.id}/process`,
        { method: "POST" }
      );

      await load();
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : "Failed to process settlement.");
    } finally {
      setBusy(false);
    }
  }

  async function markPaid() {
    if (!settlement) return;

    const provider = window.prompt(
      "Payment provider",
      settlement.provider || "MPESA"
    );

    if (!provider) return;

    const providerReference = window.prompt(
      "Provider transaction/reference"
    );

    if (!providerReference) return;

    if (
      !window.confirm(
        "Confirm that the seller has actually been paid?"
      )
    )
      return;

    try {
      setBusy(true);
      setError("");

      await financeFetch(
        `/admin/finance/settlements/${settlement.id}/paid`,
        {
          method: "POST",
          body: JSON.stringify({
            provider,
            providerReference,
          }),
        }
      );

      await load();
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : "Failed to mark settlement paid.");
    } finally {
      setBusy(false);
    }
  }

  async function markFailed() {
    if (!settlement) return;

    const failureCode = window.prompt(
      "Failure code",
      "PROVIDER_FAILED"
    );

    if (!failureCode) return;

    const failureMessage = window.prompt(
      "Describe why this settlement failed"
    );

    if (!failureMessage) return;

    if (!window.confirm("Mark this settlement as FAILED?")) return;

    try {
      setBusy(true);
      setError("");

      await financeFetch(
        `/admin/finance/settlements/${settlement.id}/fail`,
        {
          method: "POST",
          body: JSON.stringify({
            failureCode,
            failureMessage,
          }),
        }
      );

      await load();
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : "Failed to mark settlement failed.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <RouteGuard roles={["ADMIN"]}>
      <DashboardShell
        title={
          settlement
            ? `Settlement #${settlement.id}`
            : "Settlement details"
        }
        subtitle="Review and control the seller settlement lifecycle."
        nav={adminNav}
      >
        <div>
          <Link
            href="/admin/finance"
            className="font-bold text-primary hover:underline"
          >
            ← Back to Finance
          </Link>
        </div>

        {error ? <ErrorBox message={error} /> : null}

        {!settlement ? (
          <div className="rounded-3xl border border-border bg-white p-8">
            Loading settlement…
          </div>
        ) : (
          <>
            <div className="rounded-3xl border border-border bg-white p-6">
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <p className="text-sm text-muted-foreground">
                    Seller settlement
                  </p>

                  <h2 className="mt-1 text-2xl font-black text-navy">
                    {kes(settlement.amount)}
                  </h2>

                  <p className="mt-2 text-sm text-muted-foreground">
                    Seller {settlement.sellerName} · Seller order #
                    {settlement.sellerOrderId}
                  </p>
                </div>

                <Status value={settlement.status} />
              </div>

              <div className="mt-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                <Info
                  label="Destination"
                  value={`${settlement.destinationType} · ${settlement.destinationReference}`}
                />

                <Info
                  label="Provider"
                  value={settlement.provider || "—"}
                />

                <Info
                  label="Provider reference"
                  value={settlement.providerReference || "—"}
                />

                <Info
                  label="Requested"
                  value={date(settlement.requestedAt)}
                />
              </div>

              {settlement.failureMessage ? (
                <div className="mt-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm text-red-900">
                  <strong>
                    {settlement.failureCode || "Settlement failed"}
                  </strong>
                  <div className="mt-1">
                    {settlement.failureMessage}
                  </div>
                </div>
              ) : null}

              <div className="mt-6 flex flex-wrap gap-3">
                {(settlement.status === "REQUESTED" ||
                  settlement.status === "FAILED") && (
                  <button
                    className="btn btn-primary"
                    disabled={busy}
                    onClick={processSettlement}
                  >
                    {busy ? "Working…" : "Start processing"}
                  </button>
                )}

                {(settlement.status === "REQUESTED" ||
                  settlement.status === "PROCESSING") && (
                  <>
                    <button
                      className="btn btn-primary"
                      disabled={busy}
                      onClick={markPaid}
                    >
                      Mark paid
                    </button>

                    <button
                      className="btn btn-outline"
                      disabled={busy}
                      onClick={markFailed}
                    >
                      Mark failed
                    </button>
                  </>
                )}

                {settlement.status === "PAID" && (
                  <div className="rounded-2xl border border-green-200 bg-green-50 px-4 py-3 text-sm font-bold text-green-800">
                    Settlement completed
                  </div>
                )}
              </div>
            </div>

            {snapshot ? (
              <div className="rounded-3xl border border-border bg-white p-6">
                <h2 className="text-lg font-black text-navy">
                  Financial snapshot
                </h2>

                <p className="mt-1 text-sm text-muted-foreground">
                  Financial breakdown for seller order #
                  {snapshot.sellerOrderId}.
                </p>

                <div className="mt-5 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                  <Info
                    label="Buyer total"
                    value={kes(snapshot.buyerTotal)}
                  />

                  <Info
                    label="Agent commission"
                    value={kes(snapshot.agentCommission)}
                  />

                  <Info
                    label="Platform fee"
                    value={kes(snapshot.platformFee)}
                  />

                  <Info
                    label="Seller proceeds"
                    value={kes(snapshot.sellerProductAmount)}
                  />

                  <Info
                    label="Net collected"
                    value={kes(snapshot.netCollected)}
                  />

                  <Info
                    label="Collection"
                    value={snapshot.collectionStatus}
                  />

                  <Info
                    label="Settlement"
                    value={snapshot.settlementStatus}
                  />

                  <Info
                    label="Eligible at"
                    value={date(snapshot.eligibleAt)}
                  />
                </div>
              </div>
            ) : null}

            <div className="rounded-3xl border border-border bg-white p-6">
              <h2 className="text-lg font-black text-navy">
                Settlement timeline
              </h2>

              <ResponsiveTableWrapper className="mt-5"><OperationalTable className="min-w-[860px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Event</TableHeader><TableHeader>Status</TableHeader><TableHeader>Provider</TableHeader><TableHeader>Reference</TableHeader><TableHeader>Note</TableHeader><TableHeader>Time</TableHeader></TableRow></TableHead><TableBody>{settlement.events?.length?settlement.events.map(event=><TableRow key={event.id}><TableCell className="font-bold">{event.eventType.replaceAll("_"," ")}</TableCell><TableCell><Status value={settlement.status}/></TableCell><TableCell>{settlement.provider||"—"}</TableCell><TableCell className="max-w-48 break-all text-xs">{settlement.providerReference||"—"}</TableCell><TableCell className="max-w-sm text-muted-foreground">{event.note||"—"}</TableCell><TableCell className="whitespace-nowrap text-xs text-muted-foreground">{date(event.occurredAt)}</TableCell></TableRow>):<TableEmptyState colSpan={6}>No settlement events recorded.</TableEmptyState>}</TableBody></OperationalTable></ResponsiveTableWrapper>
            </div>

            <div className="rounded-3xl border border-amber-200 bg-amber-50 p-5 text-sm text-amber-950">
              <strong>Financial control:</strong> only mark a settlement
              PAID after the external payment has actually been confirmed.
              NexaMarket will then update the financial snapshot to SETTLED.
            </div>
          </>
        )}
      </DashboardShell>
    </RouteGuard>
  );
}

function Info({
  label,
  value,
}: {
  label: string;
  value: string;
}) {
  return (
    <div className="rounded-2xl bg-slate-50 p-4">
      <div className="text-xs font-bold uppercase tracking-wide text-muted-foreground">
        {label}
      </div>

      <div className="mt-2 break-words font-bold text-navy">
        {value}
      </div>
    </div>
  );
}
