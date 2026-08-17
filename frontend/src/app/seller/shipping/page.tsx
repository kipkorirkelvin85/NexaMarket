"use client";

import { useCallback, useEffect, useState } from "react";
import { CheckCircle2, LoaderCircle, RefreshCw, Save, Truck } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { sellerNav } from "@/components/seller/seller-nav";
import { formatKes } from "@/lib/catalog";
import { fulfillmentLabel, type FulfillmentType, type SellerShippingZone } from "@/lib/shipping";

export default function SellerShippingPage() {
  const { authFetch, user, loading: authLoading } = useAuth();
  const [zones, setZones] = useState<SellerShippingZone[]>([]);
  const [loading, setLoading] = useState(true);
  const [busyKey, setBusyKey] = useState<string | null>(null);
  const [savedKey, setSavedKey] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setZones(await authFetch<SellerShippingZone[]>("/seller/shipping/zones"));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to load your delivery settings.");
    } finally {
      setLoading(false);
    }
  }, [authFetch]);

  useEffect(() => {
    if (authLoading || !user?.roles.includes("SELLER")) return;
    void Promise.resolve().then(load);
  }, [authLoading, user, load]);

  function updateLocal(zoneId: number, fulfillmentType: FulfillmentType, patch: { baseFee?: number; active?: boolean }) {
    setZones((current) => current.map((zone) => zone.id !== zoneId ? zone : ({
      ...zone,
      rates: zone.rates.map((rate) => rate.fulfillmentType !== fulfillmentType ? rate : ({
        ...rate,
        ...patch,
        freeDelivery: patch.baseFee !== undefined ? patch.baseFee === 0 : rate.freeDelivery,
      })),
    })));
  }

  async function save(zoneId: number, fulfillmentType: FulfillmentType) {
    const zone = zones.find((item) => item.id === zoneId);
    const rate = zone?.rates.find((item) => item.fulfillmentType === fulfillmentType);
    if (!rate) return;
    const key = `${zoneId}-${fulfillmentType}`;
    setBusyKey(key); setSavedKey(null); setError(null);
    try {
      const updated = await authFetch<SellerShippingZone>(`/seller/shipping/zones/${zoneId}/rates/${fulfillmentType}`, {
        method: "PUT",
        body: JSON.stringify({ baseFee: rate.baseFee, active: rate.active }),
      });
      setZones((current) => current.map((item) => item.id === updated.id ? updated : item));
      setSavedKey(key);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to save this delivery rate.");
    } finally {
      setBusyKey(null);
    }
  }


  async function makeFree(zoneId: number, fulfillmentType: FulfillmentType) {
    const key = `${zoneId}-${fulfillmentType}`;
    setBusyKey(key); setSavedKey(null); setError(null);
    try {
      const updated = await authFetch<SellerShippingZone>(`/seller/shipping/zones/${zoneId}/rates/${fulfillmentType}`, {
        method: "PUT",
        body: JSON.stringify({ baseFee: 0, active: true }),
      });
      setZones((current) => current.map((item) => item.id === updated.id ? updated : item));
      setSavedKey(key);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to enable free delivery.");
    } finally {
      setBusyKey(null);
    }
  }

  return <RouteGuard roles={["SELLER"]}><DashboardShell title="Delivery settings" subtitle="Choose where you deliver and what buyers pay for each fulfilment method." nav={sellerNav}>
    <section className="mb-6 rounded-3xl border border-emerald-200 bg-emerald-50 p-5">
      <div className="flex items-start gap-3"><span className="grid size-10 shrink-0 place-items-center rounded-xl bg-emerald-600 text-white"><Truck className="size-5"/></span><div><h2 className="font-black text-emerald-950">You control your delivery fees</h2><p className="mt-1 text-sm leading-6 text-emerald-900">Set a fee of <strong>KSh 0</strong> to offer free delivery. Turn a method off when you do not deliver to that area. Pickup remains free automatically.</p></div></div>
    </section>

    <div className="mb-6 flex items-center justify-between gap-4 rounded-2xl border bg-white p-4"><div><p className="font-black text-navy">Seller delivery configuration</p><p className="text-sm text-muted-foreground">NexaMarket supplies the supported zones; your business chooses the actual fee.</p></div><button type="button" onClick={()=>void load()} disabled={loading} className="icon-button"><RefreshCw className={`size-4 ${loading?"animate-spin":""}`}/></button></div>

    {error&&<div className="mb-5 rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-semibold text-red-700">{error}</div>}
    {loading?<div className="flex items-center gap-2 rounded-2xl border bg-white p-6 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading delivery settings…</div>:<div className="space-y-6">{zones.map((zone)=><section key={zone.id} className="rounded-[2rem] border bg-white p-5 sm:p-6">
      <div className="flex flex-wrap items-start justify-between gap-3"><div><p className="text-xs font-black uppercase tracking-wider text-primary">{zone.code}</p><h2 className="mt-1 text-xl font-black text-navy">{zone.name}</h2><p className="mt-1 text-sm text-muted-foreground">{zone.city?`${zone.city}, `:""}{zone.country}</p></div><span className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${zone.active?"bg-emerald-100 text-emerald-700":"bg-slate-100 text-slate-600"}`}>{zone.active?"Marketplace zone active":"Unavailable"}</span></div>
      <div className="mt-5 grid gap-3 lg:grid-cols-2">{zone.rates.map((rate)=>{const key=`${zone.id}-${rate.fulfillmentType}`;return <article key={rate.fulfillmentType} className="rounded-2xl border bg-surface-soft p-4">
        <div className="flex items-start justify-between gap-3"><div><p className="font-black text-navy">{fulfillmentLabel(rate.fulfillmentType)}</p><p className={`mt-1 text-xs font-bold ${rate.active?"text-primary":"text-muted-foreground"}`}>{rate.active?(rate.baseFee===0?"FREE delivery":formatKes(rate.baseFee)):"Not offered in this zone"}</p></div><label className="flex items-center gap-2 text-xs font-bold text-slate-700"><input type="checkbox" checked={rate.active} onChange={(event)=>updateLocal(zone.id,rate.fulfillmentType,{active:event.target.checked})}/>Offer</label></div>
        <div className="mt-4 flex flex-col gap-2 sm:flex-row"><label className="field-label flex-1">Delivery fee (KSh)<input type="number" min="0" step="1" className="field-input" value={rate.baseFee} onChange={(event)=>updateLocal(zone.id,rate.fulfillmentType,{baseFee:Math.max(0,Number(event.target.value))})}/></label><button type="button" onClick={()=>void makeFree(zone.id,rate.fulfillmentType)} disabled={busyKey===key} className="btn btn-outline self-end">{busyKey===key?<LoaderCircle className="size-4 animate-spin"/>:null}Make free</button><button type="button" onClick={()=>void save(zone.id,rate.fulfillmentType)} disabled={busyKey===key} className="btn btn-primary self-end">{busyKey===key?<LoaderCircle className="size-4 animate-spin"/>:savedKey===key?<CheckCircle2 className="size-4"/>:<Save className="size-4"/>}Save</button></div>
      </article>})}</div>
    </section>)}</div>}
  </DashboardShell></RouteGuard>;
}
