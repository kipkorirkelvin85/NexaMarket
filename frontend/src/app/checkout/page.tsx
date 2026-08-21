"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useCallback, useEffect, useMemo, useState } from "react";
import { CheckCircle2, Clock3, LoaderCircle, MapPin, PackageCheck, Plus, ShieldCheck, Truck, XCircle } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { useCart } from "@/components/cart/cart-provider";
import { Navbar } from "@/components/marketplace/navbar";
import { Footer } from "@/components/marketplace/footer";
import { formatKes } from "@/lib/catalog";
import { readStoredAttribution } from "@/lib/referrals";
import type { BuyerAddress, BuyerAddressInput, CheckoutSession } from "@/lib/checkout";
import { makeIdempotencyKey } from "@/lib/checkout";
import { fulfillmentDescription, fulfillmentLabel } from "@/lib/shipping";
import type { BuyerOrder } from "@/lib/orders";

const emptyAddress: BuyerAddressInput = {
  label: "Home",
  recipientName: "",
  phoneNumber: "",
  country: "Kenya",
  city: "",
  area: "",
  addressLine1: "",
  addressLine2: "",
  deliveryInstructions: "",
  defaultAddress: true,
};

export default function CheckoutPage() {
  const { authFetch, user } = useAuth();
  const { cart, loading: cartLoading, refreshCart } = useCart();
  const [addresses, setAddresses] = useState<BuyerAddress[]>([]);
  const [selectedAddressId, setSelectedAddressId] = useState<number | null>(null);
  const [addressForm, setAddressForm] = useState<BuyerAddressInput>(emptyAddress);
  const [showAddressForm, setShowAddressForm] = useState(false);
  const [loadingAddresses, setLoadingAddresses] = useState(true);
  const [savingAddress, setSavingAddress] = useState(false);
  const [creating, setCreating] = useState(false);
  const [checkout, setCheckout] = useState<CheckoutSession | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [idempotencyKey, setIdempotencyKey] = useState(() => makeIdempotencyKey());
  const [manualReferralCode, setManualReferralCode] = useState("");

  const loadAddresses = useCallback(async () => {
    setLoadingAddresses(true);
    try {
      const list = await authFetch<BuyerAddress[]>("/buyer/addresses");
      setAddresses(list);
      const preferred = list.find((item) => item.defaultAddress) ?? list[0];
      setSelectedAddressId((current) => current ?? preferred?.id ?? null);
      if (list.length === 0) setShowAddressForm(true);
    } finally {
      setLoadingAddresses(false);
    }
  }, [authFetch]);

  useEffect(() => { void Promise.resolve().then(loadAddresses); }, [loadAddresses]);

  const requiresAddress = useMemo(() => cart.items.some((item) => item.fulfillmentType !== "PICKUP"), [cart.items]);
  const attribution = typeof window === "undefined" ? null : readStoredAttribution();
  const attributionApplies = Boolean(attribution && cart.items.some((item) => item.productId === attribution.productId));

  function toggleAddressForm() {
    if (!showAddressForm && user) {
      setAddressForm((current) => ({
        ...current,
        recipientName: current.recipientName || `${user.firstName} ${user.lastName}`.trim(),
        phoneNumber: current.phoneNumber || user.phoneNumber || "",
      }));
    }
    setShowAddressForm((value) => !value);
  }

  async function saveAddress(event: React.FormEvent) {
    event.preventDefault();
    setSavingAddress(true);
    setError(null);
    try {
      const created = await authFetch<BuyerAddress>("/buyer/addresses", { method: "POST", body: JSON.stringify(addressForm) });
      await loadAddresses();
      setSelectedAddressId(created.id);
      setShowAddressForm(false);
      setAddressForm((current) => ({ ...emptyAddress, recipientName: current.recipientName, phoneNumber: current.phoneNumber }));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to save delivery address.");
    } finally { setSavingAddress(false); }
  }

  async function createCheckout() {
    setCreating(true);
    setError(null);
    try {
      if (cart.items.length === 0) throw new Error("Your cart is empty.");
      if (cart.items.some((item) => !item.stockSufficient)) throw new Error("Update unavailable cart quantities before checkout.");
      if (requiresAddress && !selectedAddressId) throw new Error("Choose or add a delivery address.");

      const currentAttribution = readStoredAttribution();
      const currentAttributionApplies = Boolean(
        currentAttribution &&
        cart.items.some((item) => item.productId === currentAttribution.productId)
      );

      const response = await authFetch<CheckoutSession>("/buyer/checkout/sessions", {
        method: "POST",
        body: JSON.stringify({
          addressId: selectedAddressId,
          idempotencyKey,
          attributionToken: currentAttributionApplies
            ? currentAttribution?.attributionToken ?? null
            : null,
          referralCode:
            !currentAttributionApplies && manualReferralCode.trim()
              ? manualReferralCode.trim()
              : null,
        }),
      });
      setCheckout(response);
      await refreshCart();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to prepare checkout.");
    } finally { setCreating(false); }
  }

  async function cancelCheckout() {
    if (!checkout) return;
    setCreating(true);
    setError(null);
    try {
      const response = await authFetch<CheckoutSession>(`/buyer/checkout/sessions/${checkout.id}/cancel`, { method: "POST" });
      setCheckout(response);
      setIdempotencyKey(makeIdempotencyKey());
      await refreshCart();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to cancel checkout.");
    } finally { setCreating(false); }
  }

  return <RouteGuard roles={["BUYER"]}><div className="min-h-screen bg-surface-soft"><Navbar/><main className="page-shell py-10 sm:py-14">
    <div className="mb-7"><p className="eyebrow">Buyer checkout</p><h1 className="mt-2 text-4xl font-black tracking-tight text-navy">Review and reserve your order</h1><p className="mt-3 max-w-2xl text-sm leading-6 text-muted-foreground">NexaMarket rechecks live prices and stock, calculates shipping on the server, and temporarily reserves inventory before the later payment step.</p></div>
    {error&&<div className="mb-6 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-bold text-red-700">{error}</div>}
    {checkout?<CheckoutReady session={checkout} busy={creating} onCancel={cancelCheckout}/>:<div className="grid gap-6 lg:grid-cols-[1fr_380px]">
      <div className="space-y-6">
        <section className="rounded-[2rem] border bg-white p-5 sm:p-6"><div className="flex items-center justify-between gap-4"><div><p className="text-xs font-black uppercase tracking-wider text-primary">Step 1</p><h2 className="mt-1 text-xl font-black text-navy">Delivery address</h2></div><button type="button" onClick={toggleAddressForm} className="btn btn-outline"><Plus className="size-4"/>Add address</button></div>
          {loadingAddresses?<div className="mt-5 flex items-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading addressesâ€¦</div>:addresses.length>0&&<div className="mt-5 grid gap-3 sm:grid-cols-2">{addresses.map((address)=><button key={address.id} type="button" onClick={()=>setSelectedAddressId(address.id)} className={`rounded-2xl border p-4 text-left transition ${selectedAddressId===address.id?"border-primary bg-primary/5 ring-2 ring-primary/10":"hover:border-primary/30"}`}><div className="flex items-start justify-between gap-3"><div><p className="font-black text-navy">{address.label}</p><p className="mt-1 text-sm font-semibold text-slate-700">{address.recipientName}</p></div>{address.defaultAddress&&<span className="rounded-full bg-primary/10 px-2 py-1 text-[9px] font-black uppercase tracking-wider text-primary">Default</span>}</div><p className="mt-2 text-xs leading-5 text-muted-foreground">{address.addressLine1}{address.area?`, ${address.area}`:""}<br/>{address.city}, {address.country}<br/>{address.phoneNumber}</p></button>)}</div>}
          {showAddressForm&&<AddressForm value={addressForm} onChange={setAddressForm} onSubmit={saveAddress} busy={savingAddress}/>}</section>
        <section className="rounded-[2rem] border bg-white p-5 sm:p-6"><p className="text-xs font-black uppercase tracking-wider text-primary">Step 2</p><h2 className="mt-1 text-xl font-black text-navy">Items</h2><div className="mt-5 space-y-3">{cartLoading?<p className="text-sm text-muted-foreground">Loading cartâ€¦</p>:cart.items.map((item)=><div key={item.cartItemId} className="flex items-start justify-between gap-4 rounded-2xl bg-surface-soft p-4"><div><p className="font-black text-navy">{item.productName}</p><p className="mt-1 text-xs text-muted-foreground">{item.sellerName} Â· {item.variantName} Â· {item.quantity} Ã— {formatKes(item.unitPrice)}</p><p className="mt-1 text-xs font-bold text-primary">{fulfillmentLabel(item.fulfillmentType)}</p></div><p className="shrink-0 font-black text-navy">{formatKes(item.lineSubtotal)}</p></div>)}</div></section>
        {attribution&&<section className={`rounded-3xl border p-5 ${attributionApplies?"border-emerald-200 bg-emerald-50":"border-slate-200 bg-white"}`}><div className="flex gap-3"><ShieldCheck className={`mt-0.5 size-5 shrink-0 ${attributionApplies?"text-emerald-600":"text-slate-400"}`}/><div><p className="font-black text-navy">Agent referral attribution</p><p className="mt-1 text-sm leading-6 text-muted-foreground">{attributionApplies?`This checkout will securely validate referral ${attribution.referralCode} on the server. No commission is created until a later qualifying order/payment phase.`:"A referral exists in this browser, but it does not match a product currently in this cart, so it will not be attached to checkout."}</p></div></div></section>}
        {!attributionApplies&&<section className="rounded-3xl border bg-white p-5 sm:p-6"><div className="flex gap-3"><ShieldCheck className="mt-0.5 size-5 shrink-0 text-primary"/><div className="flex-1"><p className="font-black text-navy">Have an Agent referral code?</p><p className="mt-1 text-sm leading-6 text-muted-foreground">Enter the referral code from the Agent Share Kit. NexaMarket will verify it on the server before attribution is accepted.</p><label className="field-label mt-4">Referral code<input type="text" className="field-input" value={manualReferralCode} onChange={(event)=>setManualReferralCode(event.target.value.toUpperCase())} maxLength={32} placeholder="Enter referral code" autoComplete="off"/></label><p className="mt-2 text-xs text-muted-foreground">Optional. Leave blank for a normal direct purchase.</p></div></div></section>}
      </div>
      <aside className="h-fit rounded-[2rem] border bg-white p-6 lg:sticky lg:top-24"><h2 className="text-lg font-black text-navy">Checkout summary</h2><div className="mt-5 space-y-3 text-sm"><div className="flex justify-between text-slate-600"><span>Cart subtotal</span><span>{formatKes(cart.subtotal)}</span></div><div className="flex justify-between text-slate-500"><span>Shipping</span><span>Calculated securely next</span></div><div className="border-t pt-4"><p className="text-xs leading-5 text-muted-foreground">NexaMarket will match your address to a shipping zone and group delivery charges by Seller and fulfilment type.</p></div></div><button type="button" onClick={()=>void createCheckout()} disabled={creating||cartLoading||cart.items.length===0||cart.items.some((item)=>!item.stockSufficient)} className="btn btn-primary mt-6 w-full">{creating?<LoaderCircle className="size-4 animate-spin"/>:<PackageCheck className="size-4"/>}Prepare checkout</button><Link href="/cart" className="mt-3 flex justify-center text-sm font-bold text-primary hover:underline">Back to cart</Link></aside>
    </div>}
  </main><Footer/></div></RouteGuard>;
}

function AddressForm({value,onChange,onSubmit,busy}:{value:BuyerAddressInput;onChange:(value:BuyerAddressInput)=>void;onSubmit:(event:React.FormEvent)=>void;busy:boolean}) {
  const field=(key:keyof BuyerAddressInput,label:string,required=false)=><label className="field-label">{label}<input required={required} className="field-input" value={String(value[key]??"")} onChange={(event)=>onChange({...value,[key]:event.target.value})}/></label>;
  return <form onSubmit={onSubmit} className="mt-5 rounded-2xl border bg-surface-soft p-4 sm:p-5"><div className="grid gap-4 sm:grid-cols-2">{field("label","Label",true)}{field("recipientName","Recipient name",true)}{field("phoneNumber","Phone number",true)}{field("country","Country",true)}{field("city","City",true)}{field("area","Area / neighbourhood")}{field("addressLine1","Address line 1",true)}{field("addressLine2","Address line 2")}</div><label className="field-label mt-4">Delivery instructions<textarea className="field-input min-h-24 resize-y" value={value.deliveryInstructions??""} onChange={(event)=>onChange({...value,deliveryInstructions:event.target.value})}/></label><label className="mt-4 flex items-center gap-2 text-sm font-bold text-slate-700"><input type="checkbox" checked={value.defaultAddress} onChange={(event)=>onChange({...value,defaultAddress:event.target.checked})}/>Use as default address</label><button type="submit" disabled={busy} className="btn btn-primary mt-5">{busy?<LoaderCircle className="size-4 animate-spin"/>:<MapPin className="size-4"/>}Save address</button></form>;
}

function ShipmentBreakdown({shipments}:{shipments:CheckoutSession["shipments"]}) {
  return <section className="rounded-[2rem] border bg-white p-6"><div className="flex items-center gap-3"><span className="grid size-10 place-items-center rounded-xl bg-primary/10 text-primary"><Truck className="size-5"/></span><div><p className="text-xs font-black uppercase tracking-wider text-primary">Shipping plan</p><h2 className="text-lg font-black text-navy">Seller fulfilment groups</h2></div></div><p className="mt-3 text-sm leading-6 text-muted-foreground">Shipping is calculated per Seller and fulfilment type. Each group below has its own delivery zone and fee.</p><div className="mt-5 space-y-3">{shipments.length===0?<div className="rounded-2xl bg-surface-soft p-4 text-sm text-muted-foreground">No delivery shipment is required for this checkout.</div>:shipments.map((shipment)=><article key={shipment.id} className="rounded-2xl border p-4"><div className="flex items-start justify-between gap-4"><div><p className="font-black text-navy">{shipment.sellerName}</p><p className="mt-1 text-sm font-bold text-primary">{fulfillmentLabel(shipment.fulfillmentType)}</p></div><p className="shrink-0 text-lg font-black text-navy">{shipment.shippingAmount===0?"FREE":formatKes(shipment.shippingAmount)}</p></div><div className="mt-3 grid gap-3 rounded-xl bg-surface-soft p-3 text-xs sm:grid-cols-2"><div><p className="font-black uppercase tracking-wider text-muted-foreground">Delivery zone</p><p className="mt-1 font-bold text-navy">{shipment.shippingZoneName ?? (shipment.fulfillmentType==="PICKUP"?"Pickup / no delivery zone":"Not applicable")}</p></div><div><p className="font-black uppercase tracking-wider text-muted-foreground">Items in group</p><p className="mt-1 font-bold text-navy">{shipment.itemCount}</p></div></div><p className="mt-3 text-xs leading-5 text-muted-foreground">{fulfillmentDescription(shipment.fulfillmentType)}</p></article>)}</div></section>;
}

function CheckoutReady({session,busy,onCancel}:{session:CheckoutSession;busy:boolean;onCancel:()=>Promise<void>}) {
  const ready=session.status==="READY";
  const { authFetch } = useAuth();
  const { refreshCart } = useCart();
  const router = useRouter();
  const [placing,setPlacing] = useState(false);
  const [orderError,setOrderError] = useState<string | null>(null);

  async function createOrder() {
    setPlacing(true);
    setOrderError(null);
    try {
      const order = await authFetch<BuyerOrder>("/buyer/orders", {
        method: "POST",
        body: JSON.stringify({ checkoutSessionId: session.id }),
      });
      await refreshCart();
      router.push(`/buyer/orders/${order.id}`);
    } catch (cause) {
      setOrderError(cause instanceof Error ? cause.message : "Unable to create order.");
    } finally {
      setPlacing(false);
    }
  }

  return <div className="grid gap-6 lg:grid-cols-[1fr_380px]"><div className="space-y-6"><section className={`rounded-[2rem] border p-6 sm:p-8 ${ready?"border-emerald-200 bg-emerald-50":"bg-white"}`}><div className="flex gap-4">{ready?<CheckCircle2 className="size-8 shrink-0 text-emerald-600"/>:<XCircle className="size-8 shrink-0 text-slate-500"/>}<div><p className="text-xs font-black uppercase tracking-wider text-primary">Checkout #{session.id}</p><h2 className="mt-1 text-2xl font-black text-navy">{ready?"Inventory reserved":"Checkout reservation closed"}</h2><p className="mt-2 text-sm leading-6 text-muted-foreground">{ready?"Your prices, delivery plan and inventory are validated. Create the order to lock these snapshots and continue to the later payment step.":`This checkout is ${session.status.toLowerCase()}. Any inventory reservation has been released.`}</p></div></div>{ready&&<div className="mt-5 flex items-center gap-2 rounded-2xl bg-white/80 p-4 text-sm font-bold text-amber-800"><Clock3 className="size-5"/>Reservation expires {new Date(session.expiresAt).toLocaleString()}</div>}</section>
    <section className="rounded-[2rem] border bg-white p-6"><h2 className="font-black text-navy">Delivery & items</h2>{session.addressId&&<div className="mt-4 flex gap-3 rounded-2xl bg-surface-soft p-4"><MapPin className="mt-0.5 size-5 shrink-0 text-primary"/><div><p className="font-bold text-navy">{session.recipientName}</p><p className="mt-1 text-sm text-muted-foreground">{session.city}, {session.country}</p></div></div>}<div className="mt-4 space-y-3">{session.items.map((item)=><div key={`${item.productId}-${item.variantId}`} className="flex justify-between gap-4 border-b pb-3 last:border-0"><div><p className="text-sm font-black text-navy">{item.productName}</p><p className="text-xs text-muted-foreground">{item.sellerName} Â· {item.quantity} Ã— {formatKes(item.unitPrice)}</p><p className="mt-1 text-[11px] font-bold text-primary">{fulfillmentLabel(item.fulfillmentType)}</p></div><p className="text-sm font-black text-navy">{formatKes(item.lineSubtotal)}</p></div>)}</div></section>
    <ShipmentBreakdown shipments={session.shipments}/>
    {session.agentCode&&<section className="rounded-3xl border border-emerald-200 bg-emerald-50 p-5"><p className="font-black text-navy">Referral verified</p><p className="mt-1 text-sm text-muted-foreground">Agent {session.agentCode} is attributed to product #{session.attributedProductId}. This is attribution onlyâ€”no commission has been earned yet.</p></section>}</div>
    <aside className="h-fit rounded-[2rem] border bg-white p-6"><h2 className="text-lg font-black text-navy">Server totals</h2><div className="mt-5 space-y-3 text-sm"><div className="flex justify-between"><span className="text-slate-600">Subtotal</span><span className="font-bold">{formatKes(session.subtotal)}</span></div><div className="flex justify-between"><span className="text-slate-600">Shipping</span><span className="font-bold">{session.shippingAmount===0?"FREE":formatKes(session.shippingAmount)}</span></div><div className="border-t pt-4"><div className="flex items-end justify-between"><span className="font-black text-navy">Total</span><span className="text-2xl font-black text-navy">{formatKes(session.totalAmount)}</span></div></div></div>{orderError&&<div className="mt-5 rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-bold text-red-700">{orderError}</div>}{ready?<><div className="mt-5 rounded-2xl border border-dashed p-4 text-xs leading-5 text-muted-foreground"><PackageCheck className="mb-2 size-5 text-primary"/>Creating the order freezes these item, address and Seller-shipping snapshots. Payment is still a later milestone.</div><button type="button" onClick={()=>void createOrder()} disabled={busy||placing} className="btn btn-primary mt-5 w-full">{placing?<LoaderCircle className="size-4 animate-spin"/>:<PackageCheck className="size-4"/>}Create order</button><button type="button" onClick={()=>void onCancel()} disabled={busy||placing} className="btn btn-outline mt-3 w-full">{busy?<LoaderCircle className="size-4 animate-spin"/>:<XCircle className="size-4"/>}Cancel checkout</button></>:<Link href="/cart" className="btn btn-primary mt-5 w-full">Return to cart</Link>}</aside></div>;
}

