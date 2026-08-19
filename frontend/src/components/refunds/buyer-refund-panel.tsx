"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { AlertTriangle, LoaderCircle, RotateCcw } from "lucide-react";
import { useAuth } from "@/components/auth/auth-provider";
import { RefundStatus, RefundTimeline } from "@/components/refunds/refund-ui";
import {
  money,
  refundReasonLabel,
  refundReasonOptions,
  type RefundReasonCode,
  type RefundRequestType,
  type RefundResponse,
} from "@/lib/refunds";

export function BuyerRefundPanel({
  orderId,
  orderNumber,
  totalAmount,
  orderStatus,
}: {
  orderId: number;
  orderNumber: string;
  totalAmount: number;
  orderStatus: string;
}) {
  const { authFetch } = useAuth();
  const [refunds, setRefunds] = useState<RefundResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [showForm, setShowForm] = useState(false);
  const [type, setType] = useState<RefundRequestType>("REFUND");
  const [reasonCode, setReasonCode] = useState<RefundReasonCode>("OTHER");
  const [reasonDetails, setReasonDetails] = useState("");
  const [requestedAmount, setRequestedAmount] = useState(String(totalAmount));

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const rows = await authFetch<RefundResponse[]>("/buyer/refunds");
      setRefunds(rows.filter((row) => row.orderId === orderId));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to load refund history.");
    } finally {
      setLoading(false);
    }
  }, [authFetch, orderId]);

  useEffect(() => {
    void Promise.resolve().then(load);
  }, [load]);

  const completedTotal = useMemo(
    () => refunds.filter((row) => row.status === "COMPLETED")
      .reduce((sum, row) => sum + Number(row.approvedAmount ?? 0), 0),
    [refunds],
  );

  const remaining = Math.max(0, Number(totalAmount) - completedTotal);
  const active = refunds.some((row) =>
    ["REQUESTED", "UNDER_REVIEW", "APPROVED", "PROCESSING"].includes(row.status)
  );
  const eligibleStatus = ["PAID", "REFUNDED"].includes(orderStatus);
  const canRequest = eligibleStatus && remaining > 0 && !active;

  async function submit() {
    const amount = Number(requestedAmount);
    if (!Number.isFinite(amount) || amount <= 0) {
      setError("Enter a valid refund amount.");
      return;
    }
    if (amount > remaining) {
      setError(`Refund amount cannot exceed ${money(remaining)}.`);
      return;
    }

    setBusy(true);
    setError("");
    try {
      await authFetch<RefundResponse>(`/buyer/refunds/orders/${orderId}`, {
        method: "POST",
        body: JSON.stringify({
          type,
          reasonCode,
          reasonDetails: reasonDetails.trim() || null,
          requestedAmount: amount,
          evidence: reasonDetails.trim()
            ? [{ evidenceType: "NOTE", referenceUrl: null, note: reasonDetails.trim() }]
            : [],
        }),
      });
      setShowForm(false);
      setReasonDetails("");
      setRequestedAmount(String(remaining));
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to submit refund request.");
    } finally {
      setBusy(false);
    }
  }

  async function cancel(id: number) {
    setBusy(true);
    setError("");
    try {
      await authFetch<RefundResponse>(`/buyer/refunds/${id}/cancel`, { method: "POST" });
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to cancel refund request.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="dashboard-section">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <p className="eyebrow">Refunds & disputes</p>
          <h2 className="dashboard-section-title mt-2">Post-purchase support</h2>
          <p className="dashboard-section-description">
            Request a refund or dispute for order {orderNumber}. Completed refunds remain visible for your records.
          </p>
        </div>

        {canRequest && !showForm && (
          <button type="button" className="btn btn-outline" onClick={() => setShowForm(true)}>
            <RotateCcw className="size-4" />
            Request refund
          </button>
        )}
      </div>

      {error && <div className="error-state mt-5">{error}</div>}

      {showForm && (
        <div className="mt-6 rounded-3xl border border-border bg-surface-soft p-5">
          <div className="grid gap-5 sm:grid-cols-2">
            <label>
              <span className="field-label">Request type</span>
              <select className="field-input" value={type} onChange={(e) => setType(e.target.value as RefundRequestType)}>
                <option value="REFUND">Refund</option>
                <option value="DISPUTE">Dispute</option>
                <option value="RETURN">Return</option>
              </select>
            </label>

            <label>
              <span className="field-label">Reason</span>
              <select className="field-input" value={reasonCode} onChange={(e) => setReasonCode(e.target.value as RefundReasonCode)}>
                {refundReasonOptions.map((option) => (
                  <option key={option.value} value={option.value}>{option.label}</option>
                ))}
              </select>
            </label>

            <label>
              <span className="field-label">Amount</span>
              <input
                className="field-input"
                type="number"
                min="0.01"
                step="0.01"
                max={remaining}
                value={requestedAmount}
                onChange={(e) => setRequestedAmount(e.target.value)}
              />
              <span className="mt-2 block text-xs text-muted-foreground">
                Remaining refundable amount: {money(remaining)}
              </span>
            </label>

            <label className="sm:col-span-2">
              <span className="field-label">Details / evidence note</span>
              <textarea
                className="field-input min-h-28 resize-y"
                value={reasonDetails}
                onChange={(e) => setReasonDetails(e.target.value)}
                placeholder="Tell NexaMarket what happened and include any useful evidence details."
              />
            </label>
          </div>

          <div className="mt-5 flex flex-wrap gap-3">
            <button type="button" className="btn btn-primary" disabled={busy} onClick={() => void submit()}>
              {busy && <LoaderCircle className="size-4 animate-spin" />}
              Submit request
            </button>
            <button type="button" className="btn btn-outline" disabled={busy} onClick={() => setShowForm(false)}>
              Cancel
            </button>
          </div>
        </div>
      )}

      {!canRequest && !loading && refunds.length === 0 && (
        <div className="mt-5 flex gap-3 rounded-2xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
          <AlertTriangle className="mt-0.5 size-5 shrink-0" />
          <p>Refund requests become available once the order has been paid and there is a refundable balance.</p>
        </div>
      )}

      <div className="mt-6">
        {loading ? (
          <div className="flex items-center gap-2 text-sm text-muted-foreground">
            <LoaderCircle className="size-4 animate-spin" />
            Loading refund history...
          </div>
        ) : refunds.length === 0 ? (
          <div className="empty-state">No refund or dispute requests have been submitted for this order.</div>
        ) : (
          <div className="space-y-5">
            {refunds.map((refund) => (
              <div key={refund.id} className="rounded-3xl border border-border bg-white p-5">
                <div className="flex flex-wrap items-start justify-between gap-4">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <p className="font-black text-navy">{refund.requestNumber}</p>
                      <RefundStatus status={refund.status} />
                    </div>
                    <p className="mt-2 text-sm text-muted-foreground">
                      {refundReasonLabel(refund.reasonCode)} · Requested {money(refund.requestedAmount, refund.currency)}
                    </p>
                    {refund.adminNote && <p className="mt-2 text-sm leading-6 text-slate-700">{refund.adminNote}</p>}
                  </div>

                  {refund.status === "REQUESTED" && (
                    <button type="button" className="btn btn-outline" disabled={busy} onClick={() => void cancel(refund.id)}>
                      Cancel request
                    </button>
                  )}
                </div>

                <div className="mt-5"><RefundTimeline refund={refund} /></div>
              </div>
            ))}
          </div>
        )}
      </div>
    </section>
  );
}
