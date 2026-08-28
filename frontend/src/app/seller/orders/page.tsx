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
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";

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
    {loading?<div className="flex items-center gap-2 rounded-3xl border bg-white p-6 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading orders...</div>:orders.length===0?<div className="rounded-[2rem] border bg-white p-10 text-center"><PackageCheck className="mx-auto size-10 text-primary"/><h2 className="mt-4 text-xl font-black text-navy">No seller orders yet</h2><p className="mt-2 text-sm text-muted-foreground">Orders containing your products will appear here.</p></div>:<ResponsiveTableWrapper><OperationalTable className="min-w-[960px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Order</TableHeader><TableHeader>Items</TableHeader><TableHeader>Fulfillment</TableHeader><TableHeader>Recipient</TableHeader><TableHeader>Location</TableHeader><TableHeader>Order total</TableHeader><TableHeader>Shipping</TableHeader><TableHeader>Status</TableHeader><TableHeader className="text-right">Action</TableHeader></TableRow></TableHead><TableBody>{orders.map(order=><TableRow key={order.id}><TableCell className="data-table-key">{order.orderNumber}</TableCell><TableCell>{order.items.length}</TableCell><TableCell>{fulfillmentLabel(order.fulfillmentType)}</TableCell><TableCell>{order.recipientName}</TableCell><TableCell>{order.city}{order.shippingZoneName?` · ${order.shippingZoneName}`:""}</TableCell><TableCell className="data-table-value whitespace-nowrap">{formatKes(order.totalAmount)}</TableCell><TableCell className="whitespace-nowrap">{order.shippingAmount===0?"FREE":formatKes(order.shippingAmount)}</TableCell><TableCell><span className={`status-pill ${orderStatusClasses(order.status)}`}>{orderStatusLabel(order.status)}</span></TableCell><TableCell className="text-right"><Link href={`/seller/orders/${order.id}`} className="font-black text-primary" aria-label={`View order ${order.orderNumber}`}>View →</Link></TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper>}
  </DashboardShell></RouteGuard>;
}
