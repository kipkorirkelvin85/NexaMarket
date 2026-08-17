"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { LoaderCircle, PackageCheck } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { sellerNav } from "@/components/seller/seller-nav";
import { formatKes } from "@/lib/catalog";
import { fulfillmentLabel } from "@/lib/shipping";
import { orderStatusClasses, orderStatusLabel, type SellerOrder } from "@/lib/orders";

export default function SellerOrdersPage() {
  const { authFetch, user, loading: authLoading } = useAuth();
  const [orders, setOrders] = useState<SellerOrder[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true); setError(null);
    try { setOrders(await authFetch<SellerOrder[]>("/seller/orders")); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to load seller orders."); }
    finally { setLoading(false); }
  }, [authFetch]);

  useEffect(() => {
    if (authLoading || !user?.roles.includes("SELLER")) return;
    void Promise.resolve().then(load);
  }, [authLoading, user, load]);

  return <RouteGuard roles={["SELLER"]}><DashboardShell title="Orders" subtitle="Orders containing products sold by your business." nav={sellerNav}>
    {error&&<div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-bold text-red-700">{error}</div>}
    {loading?<div className="flex items-center gap-2 rounded-3xl border bg-white p-6 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading orders...</div>:orders.length===0?<div className="rounded-[2rem] border bg-white p-10 text-center"><PackageCheck className="mx-auto size-10 text-primary"/><h2 className="mt-4 text-xl font-black text-navy">No seller orders yet</h2><p className="mt-2 text-sm text-muted-foreground">Orders containing your products will appear here.</p></div>:<div className="space-y-3">{orders.map((order)=><Link key={order.id} href={`/seller/orders/${order.id}`} className="block rounded-3xl border bg-white p-5 transition hover:border-primary/30 hover:shadow-sm"><div className="flex flex-wrap items-start justify-between gap-4"><div><div className="flex flex-wrap items-center gap-2"><p className="font-black text-navy">{order.orderNumber}</p><span className={`rounded-full px-2.5 py-1 text-[10px] font-black uppercase tracking-wider ${orderStatusClasses(order.status)}`}>{orderStatusLabel(order.status)}</span></div><p className="mt-2 text-sm text-muted-foreground">{order.items.length} item{order.items.length===1?"":"s"} · {fulfillmentLabel(order.fulfillmentType)}{order.shippingZoneName?` · ${order.shippingZoneName}`:""}</p><p className="mt-1 text-xs text-muted-foreground">Deliver to {order.recipientName}, {order.city}</p></div><div className="text-right"><p className="text-xl font-black text-navy">{formatKes(order.totalAmount)}</p><p className="mt-1 text-xs font-bold text-primary">Shipping {order.shippingAmount===0?"FREE":formatKes(order.shippingAmount)}</p></div></div></Link>)}</div>}
  </DashboardShell></RouteGuard>;
}
