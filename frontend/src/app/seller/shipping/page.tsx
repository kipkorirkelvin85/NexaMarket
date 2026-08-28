"use client";

import { useCallback, useEffect, useState } from "react";
import { CheckCircle2, LoaderCircle, RefreshCw, Save, Truck } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { sellerNav } from "@/components/seller/seller-nav";
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";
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
    {loading?<div className="flex items-center gap-2 rounded-2xl border bg-white p-6 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading delivery settings…</div>:<ResponsiveTableWrapper><OperationalTable className="min-w-[900px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Zone</TableHeader><TableHeader>Fulfillment</TableHeader><TableHeader>Fee</TableHeader><TableHeader>Active</TableHeader><TableHeader className="text-right">Action</TableHeader></TableRow></TableHead><TableBody>{zones.flatMap(zone=>zone.rates.map(rate=>{const key=`${zone.id}-${rate.fulfillmentType}`;return <TableRow key={key}><TableCell><p className="data-table-key">{zone.name}</p><p className="text-xs text-muted-foreground">{zone.code} · {zone.city?`${zone.city}, `:""}{zone.country}{!zone.active?" · unavailable":""}</p></TableCell><TableCell>{fulfillmentLabel(rate.fulfillmentType)}</TableCell><TableCell><label className="sr-only" htmlFor={`seller-fee-${key}`}>Delivery fee for {zone.name} {fulfillmentLabel(rate.fulfillmentType)}</label><input id={`seller-fee-${key}`} type="number" min="0" step="1" className="field-input mt-0 min-h-9 w-32" value={rate.baseFee} onChange={event=>updateLocal(zone.id,rate.fulfillmentType,{baseFee:Math.max(0,Number(event.target.value))})}/><span className={`mt-1 block text-xs font-bold ${rate.active?"text-primary":"text-muted-foreground"}`}>{rate.active?(rate.baseFee===0?"FREE delivery":formatKes(rate.baseFee)):"Not offered"}</span></TableCell><TableCell><label className="flex items-center gap-2 text-xs font-bold"><input type="checkbox" checked={rate.active} onChange={event=>updateLocal(zone.id,rate.fulfillmentType,{active:event.target.checked})}/>Offer</label></TableCell><TableCell><div className="flex justify-end gap-2"><button type="button" onClick={()=>void makeFree(zone.id,rate.fulfillmentType)} disabled={busyKey===key} className="btn btn-outline whitespace-nowrap">Make free</button><button type="button" onClick={()=>void save(zone.id,rate.fulfillmentType)} disabled={busyKey===key} className="btn btn-primary">{busyKey===key?<LoaderCircle className="size-4 animate-spin"/>:savedKey===key?<CheckCircle2 className="size-4"/>:<Save className="size-4"/>}Save</button></div></TableCell></TableRow>}))}</TableBody></OperationalTable></ResponsiveTableWrapper>}
  </DashboardShell></RouteGuard>;
}
