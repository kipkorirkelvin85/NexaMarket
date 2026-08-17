"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { CheckCircle2, LoaderCircle, Percent, RefreshCw, Save, WalletCards } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { formatKes } from "@/lib/catalog";
import {
  collectionStatusLabel,
  financeStatusClasses,
  settlementStatusLabel,
  type FinancialSnapshot,
  type PlatformFeeSetting,
  type SellerOrderFinancial,
} from "@/lib/finance";

const adminNav = [
  { label: "Overview", href: "/admin/dashboard" },
  { label: "Finance", href: "/admin/finance" },
  { label: "Shipping", href: "/admin/shipping" },
  { label: "Sellers", href: "/admin/dashboard#sellers" },
  { label: "Agents", href: "/admin/dashboard#agents" },
];

export default function AdminFinancePage() {
  const { authFetch } = useAuth();
  const [setting, setSetting] = useState<PlatformFeeSetting | null>(null);
  const [feeInput, setFeeInput] = useState("5");
  const [rows, setRows] = useState<SellerOrderFinancial[]>([]);
  const [snapshots, setSnapshots] = useState<FinancialSnapshot[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [fee, financials, snapshotRows] = await Promise.all([
        authFetch<PlatformFeeSetting>("/admin/finance/platform-fee"),
        authFetch<SellerOrderFinancial[]>("/admin/finance/seller-orders"),
        authFetch<FinancialSnapshot[]>("/admin/finance/snapshots"),
      ]);
      setSetting(fee);
      setFeeInput(String(fee.feePercent));
      setRows(financials);
      setSnapshots(snapshotRows);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to load finance data.");
    } finally {
      setLoading(false);
    }
  }, [authFetch]);

  useEffect(() => { void Promise.resolve().then(load); }, [load]);

  async function saveFee() {
    const value = Number(feeInput);
    if (!Number.isFinite(value) || value < 0 || value > 100) {
      setError("Platform fee must be between 0% and 100%.");
      return;
    }
    setSaving(true); setSaved(false); setError(null);
    try {
      const updated = await authFetch<PlatformFeeSetting>("/admin/finance/platform-fee", {
        method: "PUT",
        body: JSON.stringify({ feePercent: value }),
      });
      setSetting(updated);
      setFeeInput(String(updated.feePercent));
      setSaved(true);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to update platform fee.");
    } finally {
      setSaving(false);
    }
  }

  const totals = useMemo(() => rows.reduce((acc, row) => ({
    sales: acc.sales + row.itemSubtotal,
    commissions: acc.commissions + row.agentCommissionAmount,
    fees: acc.fees + row.platformFeeAmount,
    seller: acc.seller + row.sellerProductAmount,
    shipping: acc.shipping + row.shippingAmount,
  }), { sales: 0, commissions: 0, fees: 0, seller: 0, shipping: 0 }), [rows]);

  return <RouteGuard roles={["ADMIN"]}>
    <DashboardShell title="Finance" subtitle="Control platform fees and inspect financial lifecycle snapshots." nav={adminNav}>
      {error&&<div className="mb-5 rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-semibold text-red-700">{error}</div>}

      <section className="rounded-[2rem] border bg-white p-5 sm:p-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="flex items-start gap-3">
            <span className="grid size-11 shrink-0 place-items-center rounded-xl bg-primary/10 text-primary"><Percent className="size-5"/></span>
            <div><p className="eyebrow">Platform fee</p><h2 className="mt-1 text-2xl font-black text-navy">NexaMarket take rate</h2><p className="mt-2 max-w-2xl text-sm leading-6 text-muted-foreground">Applies to product revenue only. Shipping remains separate. New rates affect future orders only.</p></div>
          </div>
          <button type="button" onClick={()=>void load()} disabled={loading} className="icon-button"><RefreshCw className={`size-4 ${loading?"animate-spin":""}`}/></button>
        </div>

        {!loading&&<div className="mt-6 grid gap-4 md:grid-cols-[220px_1fr]">
          <label className="field-label">Platform fee (%)<input type="number" min="0" max="100" step="0.01" className="field-input" value={feeInput} onChange={(event)=>setFeeInput(event.target.value)}/></label>
          <div className="flex items-end gap-3"><button type="button" onClick={()=>void saveFee()} disabled={saving} className="btn btn-primary">{saving?<LoaderCircle className="size-4 animate-spin"/>:saved?<CheckCircle2 className="size-4"/>:<Save className="size-4"/>}Save platform fee</button>{setting&&<p className="pb-2 text-sm text-muted-foreground">Current configured rate: <strong className="text-navy">{setting.feePercent}%</strong></p>}</div>
        </div>}
      </section>

      <section className="mt-6 rounded-[2rem] border bg-white p-5 sm:p-6">
        <div className="flex items-start gap-3"><span className="grid size-11 shrink-0 place-items-center rounded-xl bg-primary/10 text-primary"><WalletCards className="size-5"/></span><div><p className="eyebrow">Commercial snapshots</p><h2 className="mt-1 text-2xl font-black text-navy">Seller order breakdowns</h2></div></div>
        {!loading&&<div className="mt-6 grid gap-3 md:grid-cols-2 xl:grid-cols-5"><Stat label="Product sales" value={formatKes(totals.sales)}/><Stat label="Agent commission" value={formatKes(totals.commissions)}/><Stat label="Platform fees" value={formatKes(totals.fees)}/><Stat label="Seller product amount" value={formatKes(totals.seller)}/><Stat label="Shipping" value={formatKes(totals.shipping)}/></div>}
      </section>

      <section className="mt-6 rounded-[2rem] border bg-white p-5 sm:p-6">
        <div><p className="eyebrow">Financial engine</p><h2 className="mt-1 text-2xl font-black text-navy">Collection & settlement lifecycle</h2><p className="mt-2 text-sm text-muted-foreground">These values prepare NexaMarket for later payment, refund and settlement phases. No provider integration is active yet.</p></div>

        {loading?<div className="mt-6 flex items-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading financial snapshots...</div>:<div className="mt-6 space-y-4">
          {snapshots.length===0?<div className="rounded-2xl bg-surface-soft p-5 text-sm text-muted-foreground">No financial snapshots yet.</div>:snapshots.map((snapshot)=><article key={snapshot.id} className="rounded-2xl border bg-surface-soft p-4 sm:p-5">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div><p className="text-xs font-black uppercase tracking-wider text-primary">Seller order #{snapshot.sellerOrderId}</p><h3 className="mt-1 font-black text-navy">{snapshot.orderNumber}</h3><p className="mt-1 text-sm text-muted-foreground">{snapshot.sellerName}</p></div>
              <div className="flex flex-wrap gap-2"><span className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${financeStatusClasses(snapshot.collectionStatus)}`}>{collectionStatusLabel(snapshot.collectionStatus)}</span><span className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${financeStatusClasses(snapshot.settlementStatus)}`}>{settlementStatusLabel(snapshot.settlementStatus)}</span></div>
            </div>

            <div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
              <Mini label="Buyer total" value={formatKes(snapshot.buyerTotal)}/>
              <Mini label="Net collected" value={formatKes(snapshot.netCollected)}/>
              <Mini label="Processing fee" value={formatKes(snapshot.processingFee)}/>
              <Mini label="Refund amount" value={formatKes(snapshot.refundAmount)}/>
            </div>

            <div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
              <Mini label="Delivered at" value={dateOrDash(snapshot.deliveredAt)}/>
              <Mini label="Paid at" value={dateOrDash(snapshot.paidAt)}/>
              <Mini label="Eligible at" value={dateOrDash(snapshot.eligibleAt)}/>
            </div>

            <div className="mt-5 border-t pt-4"><p className="text-xs font-black uppercase tracking-wider text-muted-foreground">Audit events</p><div className="mt-3 space-y-3">{snapshot.events.map((event)=><div key={event.id} className="flex gap-3"><span className="mt-1.5 size-2.5 shrink-0 rounded-full bg-primary"/><div><p className="text-sm font-black text-navy">{event.eventType.replaceAll("_"," ")}</p><p className="text-xs text-muted-foreground">{new Date(event.occurredAt).toLocaleString()}</p>{event.note&&<p className="mt-1 text-sm text-slate-700">{event.note}</p>}</div></div>)}</div></div>
          </article>)}
        </div>}
      </section>
    </DashboardShell>
  </RouteGuard>;
}

function Stat({label,value}:{label:string;value:string}){return <div className="rounded-2xl border bg-surface-soft p-4"><p className="text-xs font-bold text-muted-foreground">{label}</p><p className="mt-2 text-xl font-black text-navy">{value}</p></div>;}
function Mini({label,value}:{label:string;value:string}){return <div className="rounded-xl bg-white p-3"><p className="text-[10px] font-black uppercase tracking-wider text-muted-foreground">{label}</p><p className="mt-1 text-sm font-black text-navy">{value}</p></div>;}
function dateOrDash(value:string|null){return value?new Date(value).toLocaleString():"—";}
