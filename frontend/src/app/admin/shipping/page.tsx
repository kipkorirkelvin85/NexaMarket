"use client";

import { useCallback, useEffect, useState } from "react";
import { CheckCircle2, LoaderCircle, RefreshCw, Save, Truck } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { adminNav } from "@/components/admin/admin-nav";
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableEmptyState, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";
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
      {loading?<div className="mt-5 flex items-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading shipments...</div>:<ResponsiveTableWrapper className="mt-5"><OperationalTable className="min-w-[980px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Shipment / order</TableHeader><TableHeader>Seller</TableHeader><TableHeader>Fulfillment</TableHeader><TableHeader>Zone</TableHeader><TableHeader>Status</TableHeader><TableHeader>Updated</TableHeader><TableHeader>History</TableHeader><TableHeader className="text-right">Action</TableHeader></TableRow></TableHead><TableBody>{shipments.length===0?<TableEmptyState colSpan={8}>No operational shipments yet.</TableEmptyState>:shipments.map(shipment=>{const next=nextStatus[shipment.status];const busy=busyKey===`shipment-${shipment.id}`||busyKey===`proof-${shipment.id}`;return <TableRow key={shipment.id}><TableCell><p className="data-table-key">Shipment #{shipment.id}</p><p className="text-xs text-muted-foreground">{shipment.orderNumber}</p></TableCell><TableCell>{shipment.sellerName}</TableCell><TableCell>{fulfillmentLabel(shipment.fulfillmentType)}</TableCell><TableCell>{shipment.shippingZoneName??"—"}</TableCell><TableCell><span className={`status-pill ${shipmentStatusClasses(shipment.status)}`}>{shipmentStatusLabel(shipment.status)}</span>{shipment.deliveryProof&&<p className="mt-1 text-xs font-bold text-emerald-700">Proof recorded</p>}</TableCell><TableCell className="whitespace-nowrap text-xs text-muted-foreground">{shipment.updatedAt?new Date(shipment.updatedAt).toLocaleString():"—"}</TableCell><TableCell><details><summary className="cursor-pointer font-bold text-primary">{shipment.events.length} events</summary><div className="mt-2 w-72 space-y-2">{shipment.events.map(event=><div key={event.id} className="border-l-2 border-primary/30 pl-3 text-xs"><p className="font-bold">{shipmentStatusLabel(event.status)}</p><p className="text-muted-foreground">{new Date(event.occurredAt).toLocaleString()}</p>{event.note&&<p>{event.note}</p>}</div>)}</div></details></TableCell><TableCell><div className="flex justify-end gap-2">{next&&<button type="button" className="btn btn-primary whitespace-nowrap" disabled={busy} onClick={()=>void transition(shipment,next)}>{busy?<LoaderCircle className="size-4 animate-spin"/>:<Truck className="size-4"/>}Move to {shipmentStatusLabel(next)}</button>}{shipment.status==="DELIVERED"&&!shipment.deliveryProof&&<button type="button" className="btn btn-outline whitespace-nowrap" disabled={busy} onClick={()=>void captureProof(shipment)}>Record proof</button>}{!next&&(shipment.status!=="DELIVERED"||!!shipment.deliveryProof)&&<span className="text-xs text-muted-foreground">No action</span>}</div></TableCell></TableRow>})}</TableBody></OperationalTable></ResponsiveTableWrapper>}
    </section>

    <section>
      <div className="mb-4"><p className="eyebrow">Configuration</p><h2 className="mt-1 text-2xl font-black text-navy">Shipping zone templates</h2><p className="mt-2 text-sm text-muted-foreground">These are platform default templates. Sellers own the delivery fees charged by their businesses.</p></div>
      {loading?<div className="flex items-center gap-2 rounded-2xl border bg-white p-6 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading shipping zones...</div>:<ResponsiveTableWrapper><OperationalTable className="min-w-[900px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Zone</TableHeader><TableHeader>City / country</TableHeader><TableHeader>Fulfillment</TableHeader><TableHeader>Base fee</TableHeader><TableHeader>Active</TableHeader><TableHeader className="text-right">Save</TableHeader></TableRow></TableHead><TableBody>{zones.flatMap(zone=>zone.rates.map(rate=>{const key=`${zone.id}-${rate.fulfillmentType}`;return <TableRow key={key}><TableCell><p className="data-table-key">{zone.name}</p><p className="text-xs text-muted-foreground">{zone.code} · priority {zone.priority}{!zone.active?" · zone inactive":""}</p></TableCell><TableCell>{zone.city?`${zone.city}, `:""}{zone.country}</TableCell><TableCell>{fulfillmentLabel(rate.fulfillmentType)}</TableCell><TableCell><label className="sr-only" htmlFor={`fee-${key}`}>Base fee for {zone.name} {fulfillmentLabel(rate.fulfillmentType)}</label><input id={`fee-${key}`} type="number" min="0" step="1" className="field-input mt-0 min-h-9 w-32" value={rate.baseFee} onChange={event=>updateLocal(zone.id,rate.fulfillmentType,{baseFee:Number(event.target.value)})}/><span className="mt-1 block text-xs text-muted-foreground">{formatKes(rate.baseFee)}</span></TableCell><TableCell><label className="flex items-center gap-2 text-xs font-bold"><input type="checkbox" checked={rate.active} onChange={event=>updateLocal(zone.id,rate.fulfillmentType,{active:event.target.checked})}/>Active</label></TableCell><TableCell><div className="flex justify-end"><button type="button" onClick={()=>void save(zone.id,rate.fulfillmentType)} disabled={busyKey===key} className="btn btn-primary">{busyKey===key?<LoaderCircle className="size-4 animate-spin"/>:savedKey===key?<CheckCircle2 className="size-4"/>:<Save className="size-4"/>}Save</button></div></TableCell></TableRow>}))}</TableBody></OperationalTable></ResponsiveTableWrapper>}
    </section>
  </DashboardShell></RouteGuard>;
}
