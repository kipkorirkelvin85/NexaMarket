"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { Clock3, LoaderCircle, PackageCheck, ShoppingBag } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { buyerNav } from "@/components/buyer/buyer-nav";
import { formatKes } from "@/lib/catalog";
import { orderStatusClasses, orderStatusLabel, type BuyerOrderSummary } from "@/lib/orders";
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";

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

  return <RouteGuard roles={["BUYER"]}><DashboardShell title="My orders" subtitle="Track orders created from your NexaMarket checkouts." nav={buyerNav}>
    {error&&<div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-bold text-red-700">{error}</div>}
    {loading?<div className="flex items-center gap-2 rounded-3xl border bg-white p-6 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading orders...</div>:orders.length===0?<div className="rounded-[2rem] border bg-white p-10 text-center"><PackageCheck className="mx-auto size-10 text-primary"/><h2 className="mt-4 text-xl font-black text-navy">No orders yet</h2><p className="mt-2 text-sm text-muted-foreground">Your completed checkout orders will appear here.</p><Link href="/marketplace" className="btn btn-primary mt-5"><ShoppingBag className="size-4"/>Shop marketplace</Link></div>:<ResponsiveTableWrapper><OperationalTable className="min-w-[840px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Order</TableHeader><TableHeader>Items</TableHeader><TableHeader>Date</TableHeader><TableHeader>Status</TableHeader><TableHeader>Payment due</TableHeader><TableHeader>Total</TableHeader><TableHeader className="text-right">Action</TableHeader></TableRow></TableHead><TableBody>{orders.map(order=><TableRow key={order.id}><TableCell className="data-table-key">{order.orderNumber}</TableCell><TableCell>{order.itemCount}</TableCell><TableCell className="whitespace-nowrap text-xs text-muted-foreground">{order.createdAt?new Date(order.createdAt).toLocaleString():"—"}</TableCell><TableCell><span className={`status-pill ${orderStatusClasses(order.status)}`}>{orderStatusLabel(order.status)}</span></TableCell><TableCell className="text-xs">{order.status==="PENDING_PAYMENT"&&order.paymentDueAt?<span className="inline-flex items-center gap-1.5 font-bold text-amber-700"><Clock3 className="size-3.5"/>{new Date(order.paymentDueAt).toLocaleString()}</span>:"—"}</TableCell><TableCell className="data-table-value whitespace-nowrap">{formatKes(order.totalAmount)}</TableCell><TableCell className="text-right"><Link href={`/buyer/orders/${order.id}`} className="font-black text-primary" aria-label={`View order ${order.orderNumber}`}>View →</Link></TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper>}
  </DashboardShell></RouteGuard>;
}
