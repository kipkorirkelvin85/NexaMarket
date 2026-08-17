"use client";
/* eslint-disable @next/next/no-img-element */

import Link from "next/link";
import { useEffect, useState } from "react";
import { MessageCircle } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { InquiryStatusBadge } from "@/components/inquiry/inquiry-status-badge";
import { sellerNav } from "@/components/seller/seller-nav";
import type { InquiryStatus, InquirySummary } from "@/lib/inquiries";

export default function SellerInquiriesPage() {
  const { authFetch } = useAuth(); const [rows, setRows] = useState<InquirySummary[]>([]); const [filter, setFilter] = useState<"ALL" | InquiryStatus>("ALL"); const [error, setError] = useState<string | null>(null);
  useEffect(() => { let active = true; const query = filter === "ALL" ? "" : `?status=${filter}`; void authFetch<InquirySummary[]>(`/seller/inquiries${query}`).then((value) => { if (active) setRows(value); }).catch((cause) => { if (active) setError(cause instanceof Error ? cause.message : "Unable to load inquiries."); }); return () => { active = false; }; }, [authFetch, filter]);
  return <RouteGuard roles={["SELLER"]}><DashboardShell title="Buyer inquiries" subtitle="Questions buyers have sent about products in your store." nav={sellerNav}>
    <div className="mb-5 flex flex-wrap gap-2">{(["ALL", "OPEN", "RESPONDED", "CLOSED"] as const).map((value) => <button key={value} type="button" onClick={() => setFilter(value)} className={`rounded-full px-4 py-2 text-xs font-black ${filter === value ? "bg-primary text-white" : "border bg-white text-slate-600"}`}>{value === "ALL" ? "All" : value.toLowerCase()}</button>)}</div>
    {error && <div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    <div className="space-y-3">{rows.map((row) => <Link key={row.id} href={`/seller/inquiries/${row.id}`} className="flex gap-4 rounded-3xl border bg-white p-4 transition hover:border-primary/30"><div className="size-18 shrink-0 overflow-hidden rounded-2xl bg-muted">{row.productImageUrl && <img src={row.productImageUrl} alt="" className="h-full w-full object-cover"/>}</div><div className="min-w-0 flex-1"><div className="flex flex-wrap items-center gap-2"><InquiryStatusBadge status={row.status}/><span className="text-xs font-bold text-primary">{row.buyerName}</span></div><h2 className="mt-2 font-black text-navy">{row.productName}</h2><p className="mt-1 line-clamp-2 text-sm text-muted-foreground">{row.lastMessage}</p></div><span className="hidden self-center text-sm font-black text-primary sm:block">Open →</span></Link>)}{!error && rows.length === 0 && <div className="rounded-3xl border border-dashed bg-white p-10 text-center"><MessageCircle className="mx-auto size-8 text-primary"/><h2 className="mt-4 text-xl font-black text-navy">No inquiries in this view</h2><p className="mt-2 text-sm text-muted-foreground">Buyer questions about your products will appear here.</p></div>}</div>
  </DashboardShell></RouteGuard>;
}
