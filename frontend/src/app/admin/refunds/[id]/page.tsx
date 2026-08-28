"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useCallback, useEffect, useMemo, useState } from "react";
import { LoaderCircle } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { adminNav } from "@/components/admin/admin-nav";
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";
import { RefundStatus, RefundTimeline } from "@/components/refunds/refund-ui";
import { money, refundReasonLabel, type RefundResponse } from "@/lib/refunds";

export default function AdminRefundDetailPage() {
  const params = useParams<{ id: string }>();
  const id = Number(params.id);
  const { authFetch, user, loading: authLoading } = useAuth();
  const [refund, setRefund] = useState<RefundResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [adminNote, setAdminNote] = useState("");
  const [approvedAmount, setApprovedAmount] = useState("");
  const [provider, setProvider] = useState("MANUAL_TEST");
  const [providerReference, setProviderReference] = useState("");

  const load = useCallback(async () => {
    if (!Number.isFinite(id)) return;
    setLoading(true); setError("");
    try {
      const row = await authFetch<RefundResponse>(`/admin/refunds/${id}`);
      setRefund(row);
      setApprovedAmount(String(row.approvedAmount ?? row.requestedAmount));
      setAdminNote(row.adminNote ?? "");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to load refund."); }
    finally { setLoading(false); }
  }, [authFetch, id]);

  useEffect(() => {
    if (authLoading || !user?.roles.includes("ADMIN")) return;
    void Promise.resolve().then(load);
  }, [authLoading, user, load]);

  const canReview = refund?.status === "REQUESTED";
  const canDecide = refund && ["REQUESTED", "UNDER_REVIEW"].includes(refund.status);
  const canProcess = refund?.status === "APPROVED";
  const canComplete = refund && ["APPROVED", "PROCESSING"].includes(refund.status);

  async function action(path: string, body?: unknown) {
    setBusy(true); setError("");
    try {
      const row = await authFetch<RefundResponse>(`/admin/refunds/${id}/${path}`, {
        method: "POST",
        ...(body === undefined ? {} : { body: JSON.stringify(body) }),
      });
      setRefund(row);
      setApprovedAmount(String(row.approvedAmount ?? row.requestedAmount));
      setAdminNote(row.adminNote ?? "");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to update refund."); }
    finally { setBusy(false); }
  }

  const allocatedTotal = useMemo(() => refund?.allocations.reduce((sum, row) => sum + Number(row.amount), 0) ?? 0, [refund]);

  return (
    <RouteGuard roles={["ADMIN"]}>
      <DashboardShell title={refund?.requestNumber ?? "Refund detail"} subtitle="Review the request, allocation and financial completion state." nav={adminNav}>
        <Link href="/admin/refunds" className="text-sm font-bold text-primary hover:underline">← Back to refunds</Link>
        {error && <div className="error-state mt-5">{error}</div>}

        {loading ? (
          <div className="dashboard-card mt-5 flex items-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin" />Loading refund...</div>
        ) : refund ? (
          <div className="mt-5 grid gap-6 xl:grid-cols-[1fr_360px]">
            <div className="space-y-6">
              <section className="dashboard-section">
                <div className="flex flex-wrap items-start justify-between gap-4">
                  <div><p className="eyebrow">Refund case</p><h2 className="mt-2 text-2xl font-black text-navy">{refund.orderNumber}</h2><p className="mt-2 text-sm text-muted-foreground">{refundReasonLabel(refund.reasonCode)} · Buyer #{refund.buyerUserId}</p></div>
                  <RefundStatus status={refund.status} />
                </div>
                {refund.reasonDetails && <div className="mt-5 rounded-2xl bg-surface-soft p-4 text-sm leading-6 text-slate-700">{refund.reasonDetails}</div>}
              </section>

              <section className="dashboard-section">
                <h2 className="dashboard-section-title">Evidence</h2>
                <div className="mt-4 space-y-3">
                  {refund.evidence.length === 0 ? <div className="empty-state">No evidence was attached.</div> : refund.evidence.map((item) => (
                    <div key={item.id} className="rounded-2xl border border-border p-4">
                      <p className="font-black text-navy">{item.evidenceType}</p>
                      {item.note && <p className="mt-2 text-sm leading-6 text-muted-foreground">{item.note}</p>}
                      {item.referenceUrl && <a className="mt-2 inline-block text-sm font-bold text-primary hover:underline" href={item.referenceUrl} target="_blank" rel="noreferrer">Open evidence</a>}
                    </div>
                  ))}
                </div>
              </section>

              <section className="dashboard-section"><h2 className="dashboard-section-title">Lifecycle</h2><div className="mt-4"><RefundTimeline refund={refund} /></div></section>
            </div>

            <aside className="space-y-5">
              <section className="dashboard-card">
                <h2 className="dashboard-section-title">Amounts</h2>
                <div className="mt-4 space-y-3 text-sm">
                  <div className="flex justify-between gap-4"><span className="text-muted-foreground">Requested</span><strong className="text-navy">{money(refund.requestedAmount, refund.currency)}</strong></div>
                  <div className="flex justify-between gap-4"><span className="text-muted-foreground">Approved</span><strong className="text-navy">{refund.approvedAmount == null ? "—" : money(refund.approvedAmount, refund.currency)}</strong></div>
                  <div className="flex justify-between gap-4 border-t pt-3"><span className="text-muted-foreground">Allocated</span><strong className="text-navy">{money(allocatedTotal, refund.currency)}</strong></div>
                </div>
              </section>

              <section className="dashboard-card">
                <h2 className="dashboard-section-title">Admin actions</h2>
                <div className="mt-4 space-y-4">
                  <label><span className="field-label">Admin note</span><textarea className="field-input min-h-24 resize-y" value={adminNote} onChange={(e) => setAdminNote(e.target.value)} /></label>
                  {canDecide && <label><span className="field-label">Approved amount</span><input className="field-input" type="number" step="0.01" min="0.01" max={refund.requestedAmount} value={approvedAmount} onChange={(e) => setApprovedAmount(e.target.value)} /></label>}
                  {canComplete && <>
                    <label><span className="field-label">Provider</span><input className="field-input" value={provider} onChange={(e) => setProvider(e.target.value)} /></label>
                    <label><span className="field-label">Provider reference</span><input className="field-input" value={providerReference} onChange={(e) => setProviderReference(e.target.value)} placeholder="Refund transaction reference" /></label>
                  </>}
                  <div className="flex flex-wrap gap-2">
                    {canReview && <button disabled={busy} className="btn btn-outline" onClick={() => void action("review", { adminNote })}>Mark under review</button>}
                    {canDecide && <>
                      <button disabled={busy} className="btn btn-primary" onClick={() => void action("approve", { approvedAmount: Number(approvedAmount), adminNote })}>Approve</button>
                      <button disabled={busy || !adminNote.trim()} className="btn btn-outline" onClick={() => void action("reject", { adminNote })}>Reject</button>
                    </>}
                    {canProcess && <button disabled={busy} className="btn btn-primary" onClick={() => void action("process")}>Start processing</button>}
                    {canComplete && <button disabled={busy || !provider.trim() || !providerReference.trim()} className="btn btn-primary" onClick={() => void action("complete", { provider, providerReference, adminNote })}>Complete refund</button>}
                  </div>
                </div>
              </section>

              {refund.allocations.length > 0 && <section className="dashboard-card">
                <h2 className="dashboard-section-title">Seller allocations</h2>
                <ResponsiveTableWrapper className="mt-4"><OperationalTable className="min-w-[520px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Seller order</TableHeader><TableHeader>Snapshot</TableHeader><TableHeader>Amount</TableHeader></TableRow></TableHead><TableBody>{refund.allocations.map(row=><TableRow key={row.id}><TableCell className="font-bold">#{row.sellerOrderId}</TableCell><TableCell>#{row.financialSnapshotId}</TableCell><TableCell className="data-table-value whitespace-nowrap">{money(row.amount,row.currency)}</TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper>
              </section>}
            </aside>
          </div>
        ) : null}
      </DashboardShell>
    </RouteGuard>
  );
}
