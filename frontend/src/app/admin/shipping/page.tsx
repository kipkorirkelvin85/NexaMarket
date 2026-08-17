"use client";

import { useCallback, useEffect, useState } from "react";
import { CheckCircle2, LoaderCircle, RefreshCw, Save, Truck } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { formatKes } from "@/lib/catalog";
import {
  fulfillmentLabel,
  shipmentStatusClasses,
  shipmentStatusLabel,
  type FulfillmentType,
  type Shipment,
  type ShipmentStatus,
  type ShippingZone,
} from "@/lib/shipping";

const adminNav = [
  { label: "Overview", href: "/admin/dashboard" },
  { label: "Shipping", href: "/admin/shipping" },
  { label: "Sellers", href: "/admin/dashboard#sellers" },
  { label: "Agents", href: "/admin/dashboard#agents" },
];

const nextStatus: Partial<Record<ShipmentStatus, ShipmentStatus>> = {
  READY_FOR_PICKUP: "PICKED_UP",
  PICKED_UP: "IN_TRANSIT",
  IN_TRANSIT: "OUT_FOR_DELIVERY",
  OUT_FOR_DELIVERY: "DELIVERED",
};

export default function AdminShippingPage() {
  const { authFetch } = useAuth();
  const [zones, setZones] = useState<ShippingZone[]>([]);
  const [shipments, setShipments] = useState<Shipment[]>([]);
  const [loading, setLoading] = useState(true);
  const [busyKey, setBusyKey] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [savedKey, setSavedKey] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true); setError(null);
    try {
      const [zoneResponse, shipmentResponse] = await Promise.all([
        authFetch<ShippingZone[]>("/admin/shipping/zones"),
        authFetch<Shipment[]>("/admin/shipments"),
      ]);
      setZones(zoneResponse);
      setShipments(shipmentResponse);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to load shipping operations.");
    } finally {
      setLoading(false);
    }
  }, [authFetch]);

  useEffect(() => { void Promise.resolve().then(load); }, [load]);

  function updateLocal(zoneId: number, fulfillmentType: FulfillmentType, patch: { baseFee?: number; active?: boolean }) {
    setZones((current) => current.map((zone) => zone.id !== zoneId ? zone : ({
      ...zone,
      rates: zone.rates.map((rate) => rate.fulfillmentType !== fulfillmentType ? rate : ({ ...rate, ...patch })),
    })));
  }

  async function save(zoneId: number, fulfillmentType: FulfillmentType) {
    const zone = zones.find((item) => item.id === zoneId);
    const rate = zone?.rates.find((item) => item.fulfillmentType === fulfillmentType);
    if (!rate) return;
    const key = `${zoneId}-${fulfillmentType}`;
    setBusyKey(key); setSavedKey(null); setError(null);
    try {
      const updated = await authFetch<ShippingZone>(`/admin/shipping/zones/${zoneId}/rates/${fulfillmentType}`, {
        method: "PUT",
        body: JSON.stringify({ baseFee: rate.baseFee, active: rate.active }),
      });
      setZones((current) => current.map((item) => item.id === updated.id ? updated : item));
      setSavedKey(key);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to update shipping rate.");
    } finally {
      setBusyKey(null);
    }
  }

  async function transition(shipment: Shipment, target: ShipmentStatus) {
    const key = `shipment-${shipment.id}`;
    setBusyKey(key); setError(null);
    try {
      const updated = await authFetch<Shipment>(`/admin/shipments/${shipment.id}/transition`, {
        method: "POST",
        body: JSON.stringify({
          status: target,
          note: `Admin moved shipment to ${shipmentStatusLabel(target)}.`,
        }),
      });
      setShipments((current) => current.map((item) => item.id === updated.id ? updated : item));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to update shipment status.");
    } finally {
      setBusyKey(null);
    }
  }

  async function captureProof(shipment: Shipment) {
    const recipientName = window.prompt("Recipient name for delivery proof:");
    if (recipientName === null) return;
    const notes = window.prompt("Delivery proof notes (optional):") ?? "";
    const key = `proof-${shipment.id}`;
    setBusyKey(key); setError(null);
    try {
      const updated = await authFetch<Shipment>(`/admin/shipments/${shipment.id}/delivery-proof`, {
        method: "POST",
        body: JSON.stringify({
          proofType: "RECIPIENT_CONFIRMATION",
          referenceUrl: null,
          recipientName: recipientName.trim() || null,
          notes: notes.trim() || null,
        }),
      });
      setShipments((current) => current.map((item) => item.id === updated.id ? updated : item));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to record delivery proof.");
    } finally {
      setBusyKey(null);
    }
  }

  return <RouteGuard roles={["ADMIN"]}><DashboardShell title="Shipping & fulfilment" subtitle="Manage marketplace shipping configuration and track operational shipments." nav={adminNav}>
    <div className="mb-6 flex items-center justify-between gap-4 rounded-2xl border bg-white p-4"><div className="flex items-center gap-3"><span className="grid size-10 place-items-center rounded-xl bg-primary/10 text-primary"><Truck className="size-5"/></span><div><p className="font-black text-navy">Shipping operations</p><p className="text-sm text-muted-foreground">Zones and Seller delivery pricing stay separate from operational shipment tracking.</p></div></div><button type="button" onClick={()=>void load()} disabled={loading} className="icon-button"><RefreshCw className={`size-4 ${loading?"animate-spin":""}`}/></button></div>

    {error&&<div className="mb-5 rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-semibold text-red-700">{error}</div>}

    <section className="mb-8 rounded-[2rem] border bg-white p-5 sm:p-6">
      <div><p className="eyebrow">Operations</p><h2 className="mt-1 text-2xl font-black text-navy">Active shipments</h2><p className="mt-2 text-sm text-muted-foreground">Advance shipments only through valid backend-enforced lifecycle transitions.</p></div>
      {loading?<div className="mt-5 flex items-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading shipments...</div>:<div className="mt-5 space-y-4">{shipments.length===0?<p className="text-sm text-muted-foreground">No operational shipments yet.</p>:shipments.map((shipment)=><ShipmentOperations key={shipment.id} shipment={shipment} busy={busyKey===`shipment-${shipment.id}`||busyKey===`proof-${shipment.id}`} onTransition={transition} onProof={captureProof}/>)}</div>}
    </section>

    <section>
      <div className="mb-4"><p className="eyebrow">Configuration</p><h2 className="mt-1 text-2xl font-black text-navy">Shipping zone templates</h2><p className="mt-2 text-sm text-muted-foreground">These are platform default templates. Sellers own the delivery fees charged by their businesses.</p></div>
      {loading?<div className="flex items-center gap-2 rounded-2xl border bg-white p-6 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading shipping zones...</div>:<div className="space-y-6">{zones.map((zone)=><section key={zone.id} className="rounded-[2rem] border bg-white p-5 sm:p-6"><div className="flex flex-wrap items-start justify-between gap-3"><div><p className="text-xs font-black uppercase tracking-wider text-primary">{zone.code}</p><h2 className="mt-1 text-xl font-black text-navy">{zone.name}</h2><p className="mt-1 text-sm text-muted-foreground">{zone.city?`${zone.city}, `:""}{zone.country} · priority {zone.priority}</p></div><span className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${zone.active?"bg-emerald-100 text-emerald-700":"bg-slate-100 text-slate-600"}`}>{zone.active?"Active":"Inactive"}</span></div><div className="mt-5 grid gap-3 lg:grid-cols-2">{zone.rates.map((rate)=>{const key=`${zone.id}-${rate.fulfillmentType}`;return <article key={rate.id} className="rounded-2xl border bg-surface-soft p-4"><div className="flex items-center justify-between gap-3"><div><p className="font-black text-navy">{fulfillmentLabel(rate.fulfillmentType)}</p><p className="mt-1 text-xs text-muted-foreground">Default template {formatKes(rate.baseFee)}</p></div><label className="flex items-center gap-2 text-xs font-bold text-slate-700"><input type="checkbox" checked={rate.active} onChange={(event)=>updateLocal(zone.id,rate.fulfillmentType,{active:event.target.checked})}/>Active</label></div><div className="mt-4 flex gap-2"><label className="field-label flex-1">Default fee (KSh)<input type="number" min="0" step="1" className="field-input" value={rate.baseFee} onChange={(event)=>updateLocal(zone.id,rate.fulfillmentType,{baseFee:Number(event.target.value)})}/></label><button type="button" onClick={()=>void save(zone.id,rate.fulfillmentType)} disabled={busyKey===key} className="btn btn-primary self-end">{busyKey===key?<LoaderCircle className="size-4 animate-spin"/>:savedKey===key?<CheckCircle2 className="size-4"/>:<Save className="size-4"/>}Save</button></div></article>})}</div></section>)}</div>}
    </section>
  </DashboardShell></RouteGuard>;
}

function ShipmentOperations({shipment,busy,onTransition,onProof}:{shipment:Shipment;busy:boolean;onTransition:(shipment:Shipment,target:ShipmentStatus)=>Promise<void>;onProof:(shipment:Shipment)=>Promise<void>}) {
  const next = nextStatus[shipment.status];
  return <article className="rounded-2xl border bg-surface-soft p-4 sm:p-5">
    <div className="flex flex-wrap items-start justify-between gap-4"><div><p className="text-xs font-black uppercase tracking-wider text-primary">Shipment #{shipment.id} · Order {shipment.orderNumber}</p><h3 className="mt-1 font-black text-navy">{shipment.sellerName}</h3><p className="mt-1 text-xs text-muted-foreground">{fulfillmentLabel(shipment.fulfillmentType)}{shipment.shippingZoneName?` · ${shipment.shippingZoneName}`:""}</p></div><span className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${shipmentStatusClasses(shipment.status)}`}>{shipmentStatusLabel(shipment.status)}</span></div>
    <div className="mt-4 space-y-3">{shipment.events.map((event)=><div key={event.id} className="flex gap-3 text-sm"><span className="mt-1.5 size-2.5 shrink-0 rounded-full bg-primary"/><div><p className="font-bold text-navy">{shipmentStatusLabel(event.status)}</p><p className="text-xs text-muted-foreground">{new Date(event.occurredAt).toLocaleString()}</p>{event.note&&<p className="mt-1 text-slate-700">{event.note}</p>}</div></div>)}</div>
    <div className="mt-5 flex flex-wrap gap-2">
      {next&&<button type="button" className="btn btn-primary" disabled={busy} onClick={()=>void onTransition(shipment,next)}>{busy?<LoaderCircle className="size-4 animate-spin"/>:<Truck className="size-4"/>}Move to {shipmentStatusLabel(next)}</button>}
      {shipment.status==="DELIVERED"&&!shipment.deliveryProof&&<button type="button" className="btn btn-outline" disabled={busy} onClick={()=>void onProof(shipment)}>Record delivery proof</button>}
      {shipment.deliveryProof&&<span className="rounded-xl bg-emerald-100 px-3 py-2 text-xs font-black text-emerald-800">Delivery proof recorded</span>}
    </div>
  </article>;
}
