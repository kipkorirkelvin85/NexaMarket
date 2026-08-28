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

type PayoutEvent = {
  id: number;
  eventType: string;
  note?: string;
  occurredAt: string;
};

type PayoutDetail = {
  id: number;
  agentId: number;
  agentCode?: string;
  agentName?: string;
  amount: number;
  currency: string;
  destinationType: string;
  destinationReference: string;
  status: string;
  provider?: string | null;
  providerReference?: string | null;
  failureCode?: string | null;
  failureMessage?: string | null;
  requestedAt?: string | null;
  processingAt?: string | null;
  paidAt?: string | null;
  failedAt?: string | null;
  cancelledAt?: string | null;
  commissionIds?: number[];
  events?: PayoutEvent[];
};

function displayDate(value?: string | null) {
  return value ? new Date(value).toLocaleString() : "—";
}

export default function AdminPayoutDetailPage() {
  const params = useParams();
  const id = String(params.id);

  const [payout, setPayout] = useState<PayoutDetail | null>(null);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      setError("");

      const result = await financeFetch<PayoutDetail>(
        `/admin/finance/payouts/${id}`
      );

      setPayout(result);
    } catch (e: unknown) {
      setError(
        e instanceof Error ? e.message : "Failed to load payout."
      );
    }
  }, [id]);

  useEffect(() => {
    void Promise.resolve().then(load);
  }, [load]);

  async function processPayout() {
    if (!payout) return;

    const confirmed = window.confirm(
      `Start processing payout #${payout.id} for ${kes(payout.amount)}?`
    );

    if (!confirmed) return;

    try {
      setBusy(true);
      setError("");
      setMessage("");

      await financeFetch(
        `/admin/finance/payouts/${payout.id}/process`,
        {
          method: "POST",
        }
      );

      setMessage("Payout moved to PROCESSING.");
      await load();
    } catch (e: unknown) {
      setError(
        e instanceof Error ? e.message : "Failed to process payout."
      );
    } finally {
      setBusy(false);
    }
  }

  async function markPaid() {
    if (!payout) return;

    const provider = window.prompt(
      "Payment provider",
      payout.provider || "MPESA"
    );

    if (!provider?.trim()) return;

    const providerReference = window.prompt(
      "Provider transaction/reference"
    );

    if (!providerReference?.trim()) return;

    const confirmed = window.confirm(
      `Confirm payout #${payout.id} has actually been paid?\n\n` +
        `Amount: ${kes(payout.amount)}\n` +
        `Destination: ${payout.destinationReference}\n` +
        `Provider: ${provider}\n` +
        `Reference: ${providerReference}`
    );

    if (!confirmed) return;

    try {
      setBusy(true);
      setError("");
      setMessage("");

      await financeFetch(
        `/admin/finance/payouts/${payout.id}/paid`,
        {
          method: "POST",
          body: JSON.stringify({
            provider: provider.trim(),
            providerReference: providerReference.trim(),
          }),
        }
      );

      setMessage("Payout marked PAID successfully.");
      await load();
    } catch (e: unknown) {
      setError(
        e instanceof Error ? e.message : "Failed to mark payout paid."
      );
    } finally {
      setBusy(false);
    }
  }

  async function markFailed() {
    if (!payout) return;

    const failureCode = window.prompt(
      "Failure code",
      "PROVIDER_FAILED"
    );

    if (!failureCode?.trim()) return;

    const failureMessage = window.prompt(
      "Describe why the payout failed"
    );

    if (!failureMessage?.trim()) return;

    const confirmed = window.confirm(
      `Mark payout #${payout.id} as FAILED?`
    );

    if (!confirmed) return;

    try {
      setBusy(true);
      setError("");
      setMessage("");

      await financeFetch(
        `/admin/finance/payouts/${payout.id}/fail`,
        {
          method: "POST",
          body: JSON.stringify({
            failureCode: failureCode.trim(),
            failureMessage: failureMessage.trim(),
          }),
        }
      );

      setMessage("Payout marked FAILED.");
      await load();
    } catch (e: unknown) {
      setError(
        e instanceof Error ? e.message : "Failed to mark payout failed."
      );
    } finally {
      setBusy(false);
    }
  }

  return (
    <RouteGuard roles={["ADMIN"]}>
      <DashboardShell
        title={payout ? `Payout #${payout.id}` : "Payout details"}
        subtitle="Review and control the Agent payout lifecycle."
        nav={adminNav}
      >
        <Link
          href="/admin/finance"
          className="font-bold text-primary hover:underline"
        >
          ← Back to Finance
        </Link>

        {error ? <ErrorBox message={error} /> : null}

        {message ? (
          <div className="rounded-3xl border border-green-200 bg-green-50 p-4 text-sm font-semibold text-green-900">
            {message}
          </div>
        ) : null}

        {!payout ? (
          <div className="rounded-3xl border border-border bg-white p-8">
            Loading payout…
          </div>
        ) : (
          <>
            <div className="rounded-3xl border border-border bg-white p-6">
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <p className="text-sm text-muted-foreground">
                    Agent payout
                  </p>

                  <h2 className="mt-1 text-3xl font-black text-navy">
                    {kes(payout.amount)}
                  </h2>

                  <p className="mt-2 text-sm text-muted-foreground">
                    {payout.agentName || payout.agentCode || `Agent #${payout.agentId}`}
                  </p>
                </div>

                <Status value={payout.status} />
              </div>

              <div className="mt-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                <Info
                  label="Destination"
                  value={`${payout.destinationType} · ${payout.destinationReference}`}
                />

                <Info
                  label="Provider"
                  value={payout.provider || "—"}
                />

                <Info
                  label="Provider reference"
                  value={payout.providerReference || "—"}
                />

                <Info
                  label="Requested"
                  value={displayDate(payout.requestedAt)}
                />

                <Info
                  label="Processing"
                  value={displayDate(payout.processingAt)}
                />

                <Info
                  label="Paid"
                  value={displayDate(payout.paidAt)}
                />

                <Info
                  label="Failed"
                  value={displayDate(payout.failedAt)}
                />

                <Info
                  label="Commission allocations"
                  value={
                    payout.commissionIds?.length
                      ? payout.commissionIds
                          .map((commissionId) => `#${commissionId}`)
                          .join(", ")
                      : "—"
                  }
                />
              </div>

              {payout.failureMessage ? (
                <div className="mt-6 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm text-red-900">
                  <strong>
                    {payout.failureCode || "Payout failed"}
                  </strong>

                  <p className="mt-1">
                    {payout.failureMessage}
                  </p>
                </div>
              ) : null}

              <div className="mt-6 flex flex-wrap gap-3">
                {payout.status === "REQUESTED" ? (
                  <button
                    type="button"
                    className="btn btn-primary"
                    disabled={busy}
                    onClick={() => void processPayout()}
                  >
                    {busy ? "Working…" : "Start processing"}
                  </button>
                ) : null}

                {payout.status === "PROCESSING" ? (
                  <>
                    <button
                      type="button"
                      className="btn btn-primary"
                      disabled={busy}
                      onClick={() => void markPaid()}
                    >
                      Mark paid
                    </button>

                    <button
                      type="button"
                      className="btn btn-outline"
                      disabled={busy}
                      onClick={() => void markFailed()}
                    >
                      Mark failed
                    </button>
                  </>
                ) : null}

                {payout.status === "PAID" ? (
                  <div className="rounded-2xl border border-green-200 bg-green-50 px-4 py-3 text-sm font-bold text-green-800">
                    Payout completed
                  </div>
                ) : null}
              </div>
            </div>

            <div className="rounded-3xl border border-border bg-white p-6">
              <h2 className="text-lg font-black text-navy">
                Payout timeline
              </h2>

              <ResponsiveTableWrapper className="mt-5"><OperationalTable className="min-w-[860px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Event</TableHeader><TableHeader>Status</TableHeader><TableHeader>Provider</TableHeader><TableHeader>Reference</TableHeader><TableHeader>Note</TableHeader><TableHeader>Time</TableHeader></TableRow></TableHead><TableBody>{payout.events?.length?payout.events.map(event=><TableRow key={event.id}><TableCell className="font-bold">{event.eventType.replaceAll("_"," ")}</TableCell><TableCell><Status value={payout.status}/></TableCell><TableCell>{payout.provider||"—"}</TableCell><TableCell className="max-w-48 break-all text-xs">{payout.providerReference||"—"}</TableCell><TableCell className="max-w-sm text-muted-foreground">{event.note||"—"}</TableCell><TableCell className="whitespace-nowrap text-xs text-muted-foreground">{displayDate(event.occurredAt)}</TableCell></TableRow>):<TableEmptyState colSpan={6}>No payout events recorded.</TableEmptyState>}</TableBody></OperationalTable></ResponsiveTableWrapper>
            </div>

            <div className="rounded-3xl border border-amber-200 bg-amber-50 p-5 text-sm text-amber-950">
              <strong>Financial control:</strong> Mark a payout PAID only
              after the external payment has actually been completed.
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
      <p className="text-xs font-bold uppercase tracking-wide text-muted-foreground">
        {label}
      </p>

      <p className="mt-2 break-words font-bold text-navy">
        {value}
      </p>
    </div>
  );
}
