"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { Clock3, LoaderCircle, PackageCheck, ShoppingBag } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { Navbar } from "@/components/marketplace/navbar";
import { Footer } from "@/components/marketplace/footer";
import { formatKes } from "@/lib/catalog";
import { orderStatusClasses, orderStatusLabel, type BuyerOrderSummary } from "@/lib/orders";

export default function BuyerOrdersPage() {
  const { authFetch, user, loading: authLoading } = useAuth();
  const [orders, setOrders] = useState<BuyerOrderSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setOrders(await authFetch<BuyerOrderSummary[]>("/buyer/orders"));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to load your orders.");
    } finally {
      setLoading(false);
    }
  }, [authFetch]);

  useEffect(() => {
    if (authLoading || !user?.roles.includes("BUYER")) return;
    void Promise.resolve().then(load);
  }, [authLoading, user, load]);

  return <RouteGuard roles={["BUYER"]}><div className="min-h-screen bg-surface-soft"><Navbar/><main className="page-shell py-10 sm:py-14">
    <div className="mb-7"><p className="eyebrow">Buyer account</p><h1 className="mt-2 text-4xl font-black tracking-tight text-navy">My orders</h1><p className="mt-3 max-w-2xl text-sm leading-6 text-muted-foreground">Track orders created from your NexaMarket checkouts. Payment is not enabled yet, so new orders remain pending payment.</p></div>
    {error&&<div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-bold text-red-700">{error}</div>}
    {loading?<div className="flex items-center gap-2 rounded-3xl border bg-white p-6 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading orders...</div>:orders.length===0?<div className="rounded-[2rem] border bg-white p-10 text-center"><PackageCheck className="mx-auto size-10 text-primary"/><h2 className="mt-4 text-xl font-black text-navy">No orders yet</h2><p className="mt-2 text-sm text-muted-foreground">Your completed checkout orders will appear here.</p><Link href="/marketplace" className="btn btn-primary mt-5"><ShoppingBag className="size-4"/>Shop marketplace</Link></div>:<div className="space-y-3">{orders.map((order)=><Link key={order.id} href={`/buyer/orders/${order.id}`} className="block rounded-3xl border bg-white p-5 transition hover:border-primary/30 hover:shadow-sm"><div className="flex flex-wrap items-start justify-between gap-4"><div><div className="flex flex-wrap items-center gap-2"><p className="font-black text-navy">{order.orderNumber}</p><span className={`rounded-full px-2.5 py-1 text-[10px] font-black uppercase tracking-wider ${orderStatusClasses(order.status)}`}>{orderStatusLabel(order.status)}</span></div><p className="mt-2 text-sm text-muted-foreground">{order.itemCount} item{order.itemCount===1?"":"s"}{order.createdAt?` · ${new Date(order.createdAt).toLocaleString()}`:""}</p>{order.status==="PENDING_PAYMENT"&&order.paymentDueAt&&<p className="mt-2 flex items-center gap-1.5 text-xs font-bold text-amber-700"><Clock3 className="size-3.5"/>Payment due {new Date(order.paymentDueAt).toLocaleString()}</p>}</div><p className="text-xl font-black text-navy">{formatKes(order.totalAmount)}</p></div></Link>)}</div>}
  </main><Footer/></div></RouteGuard>;
}
