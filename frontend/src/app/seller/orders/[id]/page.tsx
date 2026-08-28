"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { Clock3, LoaderCircle, MapPin, PackageCheck, Truck, WalletCards } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { sellerNav } from "@/components/seller/seller-nav";
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";
import { ReportSafetyDialog } from "@/components/safety/report-safety-dialog";
import { formatKes } from "@/lib/catalog";
import {
  collectionStatusLabel,
  financeStatusClasses,
  settlementStatusLabel,
  type FinancialSnapshot,
  type SellerOrderFinancial,
} from "@/lib/finance";
import { fulfillmentLabel, shipmentStatusClasses, shipmentStatusLabel, type Shipment } from "@/lib/shipping";
import { orderStatusClasses, orderStatusLabel, type SellerOrder } from "@/lib/orders";

export default function SellerOrderDetailPage(){
  const params=useParams<{id:string}>();
  const sellerOrderId=Number(params.id);
  const{authFetch,user,loading:authLoading}=useAuth();
  const[order,setOrder]=useState<SellerOrder|null>(null);
  const[shipment,setShipment]=useState<Shipment|null>(null);
  const[financials,setFinancials]=useState<SellerOrderFinancial|null>(null);
  const[snapshot,setSnapshot]=useState<FinancialSnapshot|null>(null);
  const[loading,setLoading]=useState(true);
  const[shipmentBusy,setShipmentBusy]=useState(false);
  const[error,setError]=useState<string|null>(null);

  const load=useCallback(async()=>{
    if(!Number.isFinite(sellerOrderId))return;
    setLoading(true);setError(null);
    try{
      const[o,s,f,fs]=await Promise.all([
        authFetch<SellerOrder>(`/seller/orders/${sellerOrderId}`),
        authFetch<Shipment>(`/seller/orders/${sellerOrderId}/shipment`),
        authFetch<SellerOrderFinancial>(`/seller/orders/${sellerOrderId}/financials`),
        authFetch<FinancialSnapshot>(`/seller/orders/${sellerOrderId}/financial-snapshot`),
      ]);
      setOrder(o);setShipment(s);setFinancials(f);setSnapshot(fs);
    }catch(cause){setError(cause instanceof Error?cause.message:"Unable to load this seller order.");}
    finally{setLoading(false);}
  },[authFetch,sellerOrderId]);

  useEffect(()=>{if(authLoading||!user?.roles.includes("SELLER"))return;void Promise.resolve().then(load);},[authLoading,user,load]);

  async function markReady(){
    if(!order||!shipment||shipment.status!=="PENDING")return;
    setShipmentBusy(true);setError(null);
    try{
      const updated=await authFetch<Shipment>(`/seller/orders/${sellerOrderId}/shipment/ready-for-pickup`,{method:"POST",body:JSON.stringify({status:"READY_FOR_PICKUP",note:"Seller marked the order ready for courier pickup."})});
      setShipment(updated);
    }catch(cause){setError(cause instanceof Error?cause.message:"Unable to mark this shipment ready for pickup.");}
    finally{setShipmentBusy(false);}
  }

  return <RouteGuard roles={["SELLER"]}><DashboardShell title="Order detail" subtitle="Your fulfilment and earnings view of this NexaMarket order." nav={sellerNav}>
    <div className="flex justify-between gap-3"><Link href="/seller/orders" className="text-sm font-bold text-primary hover:underline">← Back to orders</Link>{order&&<ReportSafetyDialog entityType="SELLER_ORDER" entityId={order.id} subjectKind="BUYER" related={{relatedOrderId:order.orderId,relatedSellerOrderId:order.id}} label="Report buyer"/>}</div>
    {error&&<div className="mt-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-bold text-red-700">{error}</div>}
    {loading?<div className="mt-6 flex items-center gap-2 rounded-3xl border bg-white p-6 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading order...</div>:order&&<div className="mt-6 grid gap-6 lg:grid-cols-[1fr_360px]">
      <div className="space-y-6">
        <section className="rounded-[2rem] border bg-white p-6"><div className="flex flex-wrap items-start justify-between gap-4"><div><p className="eyebrow">Seller order</p><h1 className="mt-2 text-3xl font-black text-navy">{order.orderNumber}</h1><div className="mt-3 flex flex-wrap gap-2"><span className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${orderStatusClasses(order.status)}`}>{orderStatusLabel(order.status)}</span><span className="rounded-full bg-primary/10 px-3 py-1 text-[10px] font-black uppercase tracking-wider text-primary">{fulfillmentLabel(order.fulfillmentType)}</span></div></div><PackageCheck className="size-8 text-primary"/></div>{order.orderStatus==="PENDING_PAYMENT"&&order.paymentDueAt&&<div className="mt-5 flex items-center gap-2 rounded-2xl bg-amber-50 p-4 text-sm font-bold text-amber-800"><Clock3 className="size-5"/>Waiting for Buyer payment · due {new Date(order.paymentDueAt).toLocaleString()}</div>}</section>

        <section className="rounded-[2rem] border bg-white p-6"><h2 className="font-black text-navy">Your items</h2><ResponsiveTableWrapper className="mt-4"><OperationalTable><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Product</TableHeader><TableHeader>SKU</TableHeader><TableHeader>Qty</TableHeader><TableHeader>Unit price</TableHeader><TableHeader>Subtotal</TableHeader></TableRow></TableHead><TableBody>{order.items.map(item=><TableRow key={item.id}><TableCell className="data-table-key">{item.productName}</TableCell><TableCell className="font-mono text-xs">{item.sku}</TableCell><TableCell>{item.quantity}</TableCell><TableCell className="whitespace-nowrap">{formatKes(item.unitPrice)}</TableCell><TableCell className="data-table-value whitespace-nowrap">{formatKes(item.lineSubtotal)}</TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper></section>

        <section className="rounded-[2rem] border bg-white p-6"><div className="flex gap-3"><MapPin className="mt-0.5 size-5 shrink-0 text-primary"/><div><h2 className="font-black text-navy">Delivery details</h2><p className="mt-2 text-sm font-bold text-slate-800">{order.recipientName} · {order.phoneNumber}</p><p className="mt-1 text-sm leading-6 text-muted-foreground">{order.addressLine1}{order.addressLine2?`, ${order.addressLine2}`:""}{order.area?`, ${order.area}`:""}<br/>{order.city}, {order.country}{order.deliveryInstructions?<><br/>Instructions: {order.deliveryInstructions}</>:null}</p></div></div></section>

        {shipment&&<ShipmentTimeline shipment={shipment}/>}

        {snapshot&&<section className="rounded-[2rem] border bg-white p-6"><p className="eyebrow">Financial lifecycle</p><h2 className="mt-1 text-xl font-black text-navy">Collection & settlement</h2><div className="mt-4 flex flex-wrap gap-2"><span className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${financeStatusClasses(snapshot.collectionStatus)}`}>{collectionStatusLabel(snapshot.collectionStatus)}</span><span className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${financeStatusClasses(snapshot.settlementStatus)}`}>{settlementStatusLabel(snapshot.settlementStatus)}</span></div><div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-4"><Mini label="Net collected" value={formatKes(snapshot.netCollected)}/><Mini label="Processing fee" value={formatKes(snapshot.processingFee)}/><Mini label="Refund amount" value={formatKes(snapshot.refundAmount)}/><Mini label="Delivered at" value={snapshot.deliveredAt?new Date(snapshot.deliveredAt).toLocaleString():"—"}/></div><div className="mt-5 rounded-2xl border border-dashed p-4 text-xs leading-5 text-muted-foreground">Settlement is not a payout. It only becomes eligible after the required payment and delivery conditions are satisfied.</div></section>}
      </div>

      <aside className="h-fit space-y-5">
        <section className="rounded-[2rem] border bg-white p-6"><div className="flex items-center gap-3"><span className="grid size-10 place-items-center rounded-xl bg-primary/10 text-primary"><WalletCards className="size-5"/></span><div><p className="text-xs font-black uppercase tracking-wider text-primary">Earnings</p><h2 className="text-lg font-black text-navy">Seller breakdown</h2></div></div>{financials?<div className="mt-5 space-y-3 text-sm"><Row label="Product sales" value={formatKes(financials.itemSubtotal)}/><Row label="Agent commission" value={financials.agentCommissionAmount>0?`- ${formatKes(financials.agentCommissionAmount)}`:formatKes(0)}/><Row label="NexaMarket platform fee (5%)" value={`- ${formatKes(financials.platformFeeAmount)}`} danger/><div className="border-t pt-4"><div className="flex items-end justify-between gap-3"><span className="font-black text-navy">Your product proceeds</span><span className="text-2xl font-black text-emerald-700">{formatKes(financials.sellerProductAmount)}</span></div></div><div className="border-t pt-4"><Row label="Shipping" value={financials.shippingAmount===0?"FREE":formatKes(financials.shippingAmount)}/></div><Row label="Buyer order total" value={formatKes(financials.buyerFacingSellerTotal)}/></div>:<p className="mt-5 text-sm text-muted-foreground">Financial breakdown unavailable.</p>}</section>

        {snapshot&&<section className="rounded-[2rem] border bg-white p-6"><p className="text-xs font-black uppercase tracking-wider text-muted-foreground">Financial status</p><p className="mt-2 font-black text-navy">{settlementStatusLabel(snapshot.settlementStatus)}</p><p className="mt-2 text-xs leading-5 text-muted-foreground">{snapshot.collectionStatus==="UNPAID"?"Payment has not yet been confirmed.":"Payment collection has been recorded."}</p></section>}

        {shipment&&<section className="rounded-[2rem] border bg-white p-6"><p className="text-xs font-black uppercase tracking-wider text-muted-foreground">Shipment</p><p className="mt-2 text-lg font-black text-navy">{shipmentStatusLabel(shipment.status)}</p>{shipment.status==="PENDING"&&order.orderStatus!=="PENDING_PAYMENT"&&<button type="button" onClick={()=>void markReady()} disabled={shipmentBusy} className="btn btn-primary mt-5 w-full">{shipmentBusy?<LoaderCircle className="size-4 animate-spin"/>:<Truck className="size-4"/>}Mark ready for pickup</button>}{shipment.status==="PENDING"&&order.orderStatus==="PENDING_PAYMENT"&&<div className="mt-5 rounded-2xl border border-amber-200 bg-amber-50 p-4 text-xs leading-5 text-amber-900">This shipment is waiting for payment. Do not mark it ready for pickup until the order is paid.</div>}</section>}
      </aside>
    </div>}
  </DashboardShell></RouteGuard>;
}

function ShipmentTimeline({shipment}:{shipment:Shipment}){return <section className="rounded-[2rem] border bg-white p-6"><div className="flex items-start justify-between gap-4"><div><p className="eyebrow">Shipment tracking</p><h2 className="mt-1 text-xl font-black text-navy">Delivery progress</h2></div><span className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${shipmentStatusClasses(shipment.status)}`}>{shipmentStatusLabel(shipment.status)}</span></div><div className="mt-5 space-y-4">{shipment.events.map((event)=><div key={event.id} className="flex gap-3"><span className="mt-1 size-3 shrink-0 rounded-full bg-primary"/><div><p className="text-sm font-black text-navy">{shipmentStatusLabel(event.status)}</p><p className="mt-1 text-xs text-muted-foreground">{new Date(event.occurredAt).toLocaleString()}</p>{event.note&&<p className="mt-1 text-sm text-slate-700">{event.note}</p>}</div></div>)}</div>{shipment.deliveryProof&&<div className="mt-6 rounded-2xl border border-emerald-200 bg-emerald-50 p-4"><p className="font-black text-emerald-900">Delivery proof recorded</p><p className="mt-1 text-sm text-emerald-800">{shipment.deliveryProof.recipientName||"Recipient confirmed"} · {shipment.deliveryProof.proofType.replaceAll("_"," ")}</p>{shipment.deliveryProof.notes&&<p className="mt-2 text-sm text-emerald-800">{shipment.deliveryProof.notes}</p>}</div>}</section>;}
function Row({label,value,danger=false}:{label:string;value:string;danger?:boolean}){return <div className="flex justify-between gap-3"><span className="text-slate-600">{label}</span><span className={`font-bold ${danger?"text-red-600":"text-navy"}`}>{value}</span></div>;}
function Mini({label,value}:{label:string;value:string}){return <div className="rounded-xl bg-surface-soft p-3"><p className="text-[10px] font-black uppercase tracking-wider text-muted-foreground">{label}</p><p className="mt-1 text-sm font-black text-navy">{value}</p></div>;}
