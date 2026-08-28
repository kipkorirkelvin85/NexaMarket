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
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableEmptyState, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";

export default function SellerInquiriesPage() {
  const { authFetch } = useAuth(); const [rows, setRows] = useState<InquirySummary[]>([]); const [filter, setFilter] = useState<"ALL" | InquiryStatus>("ALL"); const [error, setError] = useState<string | null>(null);
  useEffect(() => { let active = true; const query = filter === "ALL" ? "" : `?status=${filter}`; void authFetch<InquirySummary[]>(`/seller/inquiries${query}`).then((value) => { if (active) setRows(value); }).catch((cause) => { if (active) setError(cause instanceof Error ? cause.message : "Unable to load inquiries."); }); return () => { active = false; }; }, [authFetch, filter]);
  return <RouteGuard roles={["SELLER"]}><DashboardShell title="Buyer inquiries" subtitle="Questions buyers have sent about products in your store." nav={sellerNav}>
    <div className="mb-5 flex flex-wrap gap-2">{(["ALL", "OPEN", "RESPONDED", "CLOSED"] as const).map((value) => <button key={value} type="button" onClick={() => setFilter(value)} className={`rounded-full px-4 py-2 text-xs font-black ${filter === value ? "bg-primary text-white" : "border bg-white text-slate-600"}`}>{value === "ALL" ? "All" : value.toLowerCase()}</button>)}</div>
    {error && <div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    <ResponsiveTableWrapper><OperationalTable className="min-w-[820px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Product</TableHeader><TableHeader>Buyer</TableHeader><TableHeader>Last message</TableHeader><TableHeader>Status</TableHeader><TableHeader>Updated</TableHeader><TableHeader className="text-right">Action</TableHeader></TableRow></TableHead><TableBody>{!error&&rows.length===0?<TableEmptyState colSpan={6}><MessageCircle className="mx-auto mb-2 size-6 text-primary"/>No inquiries in this view.</TableEmptyState>:rows.map(row=><TableRow key={row.id}><TableCell><div className="flex items-center gap-3"><div className="size-10 shrink-0 overflow-hidden rounded-lg bg-muted">{row.productImageUrl&&<img src={row.productImageUrl} alt="" className="h-full w-full object-cover"/>}</div><span className="data-table-key">{row.productName}</span></div></TableCell><TableCell>{row.buyerName}</TableCell><TableCell className="max-w-sm"><p className="line-clamp-2 text-muted-foreground">{row.lastMessage}</p></TableCell><TableCell><InquiryStatusBadge status={row.status}/></TableCell><TableCell className="whitespace-nowrap text-xs text-muted-foreground">{new Date(row.updatedAt).toLocaleString()}</TableCell><TableCell className="text-right"><Link href={`/seller/inquiries/${row.id}`} className="font-black text-primary" aria-label={`Open inquiry about ${row.productName}`}>Open →</Link></TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper>
  </DashboardShell></RouteGuard>;
}
