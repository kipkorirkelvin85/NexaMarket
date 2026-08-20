"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { AlertCircle, Bell, Check, CheckCheck, CircleAlert, Info } from "lucide-react";
import { useCallback, useEffect, useRef, useState } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import {
  fetchRecentNotifications,
  fetchUnreadCount,
  markAllNotificationsRead,
  markNotificationRead,
  notificationTimestamp,
  type NotificationItem,
  type NotificationSeverity,
} from "@/lib/notifications";

const severityClasses: Record<NotificationSeverity, string> = {
  INFO: "bg-slate-100 text-navy",
  SUCCESS: "bg-emerald-50 text-emerald-700",
  WARNING: "bg-amber-50 text-amber-800",
  ERROR: "bg-red-50 text-red-700",
};

function SeverityIcon({ severity }: { severity: NotificationSeverity }) {
  const Icon = severity === "SUCCESS" ? Check : severity === "WARNING" ? CircleAlert : severity === "ERROR" ? AlertCircle : Info;
  return <span className={`grid size-8 shrink-0 place-items-center rounded-full ${severityClasses[severity]}`}><Icon className="size-4" aria-hidden="true" /></span>;
}

export function NotificationBell() {
  const { authFetch, user } = useAuth();
  const router = useRouter();
  const rootRef = useRef<HTMLDivElement>(null);
  const [open, setOpen] = useState(false);
  const [count, setCount] = useState(0);
  const [items, setItems] = useState<NotificationItem[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(false);

  const refreshCount = useCallback(async () => {
    try { setCount(await fetchUnreadCount(authFetch)); } catch { setCount(0); }
  }, [authFetch]);

  const loadRecent = useCallback(async () => {
    setLoading(true);
    setError(false);
    try { setItems(await fetchRecentNotifications(authFetch)); } catch { setError(true); }
    finally { setLoading(false); }
  }, [authFetch]);

  useEffect(() => {
    if (!user) return;
    void Promise.resolve().then(refreshCount);
    const timer = window.setInterval(refreshCount, 60_000);
    return () => window.clearInterval(timer);
  }, [user, refreshCount]);

  useEffect(() => {
    if (open) void Promise.resolve().then(loadRecent);
  }, [open, loadRecent]);

  useEffect(() => {
    if (!open) return;
    const closeOutside = (event: MouseEvent) => { if (!rootRef.current?.contains(event.target as Node)) setOpen(false); };
    const closeEscape = (event: KeyboardEvent) => { if (event.key === "Escape") setOpen(false); };
    document.addEventListener("mousedown", closeOutside);
    document.addEventListener("keydown", closeEscape);
    return () => { document.removeEventListener("mousedown", closeOutside); document.removeEventListener("keydown", closeEscape); };
  }, [open]);

  async function openNotification(item: NotificationItem) {
    if (!item.read) {
      try {
        await markNotificationRead(authFetch, item.id);
        setItems((rows) => rows.map((row) => row.id === item.id ? { ...row, read: true } : row));
        setCount((value) => Math.max(0, value - 1));
      } catch { /* Navigation remains available if the read marker fails. */ }
    }
    setOpen(false);
    if (item.actionUrl) router.push(item.actionUrl);
  }

  async function markAll() {
    try {
      await markAllNotificationsRead(authFetch);
      setCount(0);
      setItems((rows) => rows.map((row) => ({ ...row, read: true })));
    } catch { setError(true); }
  }

  return <div ref={rootRef} className="relative">
    <button type="button" className="icon-button relative focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2" aria-label={count ? `Notifications, ${count} unread` : "Notifications"} aria-haspopup="dialog" aria-expanded={open} onClick={() => setOpen((value) => !value)}>
      <Bell className="size-5" aria-hidden="true" />
      {count > 0 && <span className="absolute -right-1.5 -top-1.5 grid min-w-5 place-items-center rounded-full bg-primary px-1 text-[10px] font-black leading-5 text-white ring-2 ring-white">{count > 99 ? "99+" : count}</span>}
    </button>

    {open && <section role="dialog" aria-label="Recent notifications" className="fixed inset-x-3 top-18 z-50 max-h-[min(36rem,calc(100vh-5.5rem))] overflow-hidden rounded-2xl border bg-white text-left shadow-2xl sm:absolute sm:inset-x-auto sm:right-0 sm:top-12 sm:w-[390px]">
      <div className="flex items-center justify-between border-b px-4 py-3">
        <div><p className="font-black text-navy">Recent notifications</p><p className="text-xs text-muted-foreground">Updates from your NexaMarket activity</p></div>
        {count > 0 && <button type="button" onClick={markAll} className="rounded-lg px-2 py-1 text-xs font-bold text-primary outline-none hover:bg-primary/5 focus-visible:ring-2 focus-visible:ring-primary"><CheckCheck className="mr-1 inline size-3.5" />Mark all read</button>}
      </div>
      <div className="max-h-[27rem] overflow-y-auto">
        {loading ? <div className="space-y-3 p-4" aria-label="Loading notifications">{[1,2,3].map((n) => <div key={n} className="h-16 animate-pulse rounded-xl bg-slate-100" />)}</div>
          : error ? <div className="p-6 text-center"><AlertCircle className="mx-auto size-6 text-red-600"/><p className="mt-2 text-sm font-bold text-navy">Unable to load notifications.</p><button type="button" onClick={loadRecent} className="mt-2 text-xs font-bold text-primary">Try again</button></div>
          : items.length === 0 ? <div className="p-8 text-center"><CheckCheck className="mx-auto size-7 text-primary"/><p className="mt-2 text-sm font-bold text-navy">You&apos;re all caught up.</p></div>
          : items.map((item) => <button key={item.id} type="button" onClick={() => openNotification(item)} className={`flex w-full gap-3 border-b p-4 text-left outline-none last:border-0 hover:bg-slate-50 focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-primary ${item.read ? "bg-white" : "bg-primary/[0.045]"}`}>
              <SeverityIcon severity={item.severity} />
              <span className="min-w-0 flex-1"><span className="flex items-start gap-2"><span className="line-clamp-1 flex-1 text-sm font-black text-navy">{item.title}</span>{!item.read && <span className="mt-1.5 size-2 shrink-0 rounded-full bg-primary" aria-label="Unread" />}</span><span className="mt-1 line-clamp-2 text-xs leading-5 text-muted-foreground">{item.message}</span><span className="mt-1 block text-[11px] font-semibold text-slate-500">{notificationTimestamp(item.createdAt)}</span></span>
            </button>)}
      </div>
      <div className="border-t bg-slate-50 p-3"><Link href="/notifications" onClick={() => setOpen(false)} className="flex min-h-10 items-center justify-center rounded-xl text-sm font-black text-primary outline-none hover:bg-primary/5 focus-visible:ring-2 focus-visible:ring-primary">View all notifications</Link></div>
    </section>}
  </div>;
}
