"use client";

import { AlertCircle, Check, CheckCheck, ChevronLeft, ChevronRight, CircleAlert, Info } from "lucide-react";
import { useCallback, useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { adminNav } from "@/components/admin/admin-nav";
import { agentNav } from "@/components/agent/agent-nav";
import { buyerNav } from "@/components/buyer/buyer-nav";
import { sellerNav } from "@/components/seller/seller-nav";
import { fetchNotifications, markAllNotificationsRead, markNotificationRead, notificationTimestamp, type NotificationItem, type NotificationSeverity } from "@/lib/notifications";

const roles = ["BUYER", "SELLER", "AGENT", "ADMIN"] as const;
const severityStyle: Record<NotificationSeverity, string> = { INFO: "bg-slate-100 text-navy", SUCCESS: "bg-emerald-50 text-emerald-700", WARNING: "bg-amber-50 text-amber-800", ERROR: "bg-red-50 text-red-700" };

export default function NotificationsPage() {
  const { user, authFetch } = useAuth();
  const router = useRouter();
  const [filter, setFilter] = useState<"ALL" | "UNREAD">("ALL");
  const [page, setPage] = useState(0);
  const [data, setData] = useState<{ content: NotificationItem[]; totalPages: number; totalElements: number }>({ content: [], totalPages: 0, totalElements: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const nav = useMemo(() => user?.roles.includes("ADMIN") ? adminNav : user?.roles.includes("SELLER") ? sellerNav : user?.roles.includes("AGENT") ? agentNav : buyerNav, [user]);
  const load = useCallback(async () => {
    setLoading(true); setError(null);
    try { setData(await fetchNotifications(authFetch, { status: filter === "UNREAD" ? "UNREAD" : undefined, page, size: 20 })); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to load notifications."); }
    finally { setLoading(false); }
  }, [authFetch, filter, page]);

  useEffect(() => { if (user) void Promise.resolve().then(load); }, [user, load]);

  async function markRead(item: NotificationItem) {
    if (item.read) return;
    await markNotificationRead(authFetch, item.id);
    if (filter === "UNREAD") await load();
    else setData((value) => ({ ...value, content: value.content.map((row) => row.id === item.id ? { ...row, read: true } : row) }));
  }

  async function markAll() {
    try { await markAllNotificationsRead(authFetch); await load(); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to mark notifications as read."); }
  }

  async function openNotification(item: NotificationItem) {
    try { await markRead(item); }
    finally { if (item.actionUrl) router.push(item.actionUrl); }
  }

  return <RouteGuard roles={[...roles]}><DashboardShell title="Notifications" subtitle="Updates about orders, earnings, payouts, refunds and account activity." nav={nav}>
    <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
      <div className="inline-flex rounded-xl border bg-white p-1" role="group" aria-label="Notification status filter">
        {(["ALL", "UNREAD"] as const).map((value) => <button key={value} type="button" onClick={() => { setFilter(value); setPage(0); }} className={`min-h-9 rounded-lg px-4 text-sm font-bold outline-none focus-visible:ring-2 focus-visible:ring-primary ${filter === value ? "bg-navy text-white" : "text-slate-600 hover:bg-slate-50"}`}>{value === "ALL" ? "All" : "Unread"}</button>)}
      </div>
      <button type="button" onClick={markAll} className="btn btn-outline"><CheckCheck className="size-4"/>Mark all as read</button>
    </div>

    {error && <div className="error-state mb-5 flex items-center justify-between gap-3"><span>{error}</span><button type="button" onClick={load} className="font-black underline">Retry</button></div>}
    {loading ? <div className="space-y-3" aria-label="Loading notifications">{[1,2,3,4].map((n) => <div key={n} className="h-28 animate-pulse rounded-2xl border bg-white p-5"><div className="h-4 w-1/3 rounded bg-slate-100"/><div className="mt-4 h-3 w-2/3 rounded bg-slate-100"/></div>)}</div>
      : data.content.length === 0 ? <div className="empty-state"><CheckCheck className="mx-auto size-9 text-primary"/><h2 className="mt-3 text-lg font-black text-navy">{filter === "UNREAD" ? "No unread notifications." : "No notifications yet."}</h2></div>
      : <div className="space-y-3">{data.content.map((item) => <NotificationRow key={item.id} item={item} onRead={() => markRead(item)} onOpen={() => openNotification(item)} />)}</div>}

    {data.totalPages > 1 && <nav className="mt-6 flex items-center justify-between" aria-label="Notification pages"><p className="text-sm text-muted-foreground">Page {page + 1} of {data.totalPages}</p><div className="flex gap-2"><button type="button" className="icon-button" disabled={page === 0} onClick={() => setPage((value) => value - 1)} aria-label="Previous page"><ChevronLeft className="size-4"/></button><button type="button" className="icon-button" disabled={page + 1 >= data.totalPages} onClick={() => setPage((value) => value + 1)} aria-label="Next page"><ChevronRight className="size-4"/></button></div></nav>}
  </DashboardShell></RouteGuard>;
}

function NotificationRow({ item, onRead, onOpen }: { item: NotificationItem; onRead: () => Promise<void>; onOpen: () => Promise<void> }) {
  const Icon = item.severity === "SUCCESS" ? Check : item.severity === "WARNING" ? CircleAlert : item.severity === "ERROR" ? AlertCircle : Info;
  return <article className={`dashboard-card flex gap-4 ${item.read ? "" : "border-primary/25 bg-primary/[0.025]"}`}>
    <span className={`grid size-10 shrink-0 place-items-center rounded-xl ${severityStyle[item.severity]}`}><Icon className="size-5" aria-hidden="true"/></span>
    <div className="min-w-0 flex-1"><div className="flex flex-wrap items-start justify-between gap-2"><div className="flex items-center gap-2"><h2 className="font-black text-navy">{item.title}</h2>{!item.read && <span className="rounded-full bg-primary/10 px-2 py-0.5 text-[10px] font-black uppercase tracking-wider text-primary">Unread</span>}</div><time className="text-xs font-semibold text-muted-foreground" dateTime={item.createdAt}>{notificationTimestamp(item.createdAt)}</time></div><p className="mt-2 text-sm leading-6 text-slate-600">{item.message}</p><div className="mt-3 flex flex-wrap gap-3">{item.actionUrl && <button type="button" onClick={() => void onOpen()} className="text-sm font-black text-primary hover:underline">View details</button>}{!item.read && <button type="button" onClick={() => void onRead()} className="text-sm font-bold text-slate-600 hover:text-navy">Mark as read</button>}</div></div>
  </article>;
}
