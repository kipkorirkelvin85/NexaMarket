"use client";
/* eslint-disable @next/next/no-img-element */

import Link from "next/link";
import { useEffect, useState } from "react";
import { MessageCircle } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { buyerNav } from "@/components/buyer/buyer-nav";
import { InquiryStatusBadge } from "@/components/inquiry/inquiry-status-badge";
import type { InquirySummary } from "@/lib/inquiries";
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableEmptyState, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";

export default function BuyerInquiriesPage() {
  const { authFetch } = useAuth();
  const [rows, setRows] = useState<InquirySummary[]>([]);
  const [error, setError] = useState<string | null>(null);
  useEffect(() => { let active = true; void authFetch<InquirySummary[]>("/buyer/inquiries").then((value) => { if (active) setRows(value); }).catch((cause) => { if (active) setError(cause instanceof Error ? cause.message : "Unable to load inquiries."); }); return () => { active = false; }; }, [authFetch]);

  return <RouteGuard roles={["BUYER"]}><DashboardShell title="My inquiries" subtitle="Questions you have sent to NexaMarket sellers about their products." nav={buyerNav}>
    {error && <div className="mt-6 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    <ResponsiveTableWrapper className="mt-7"><OperationalTable className="min-w-[820px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Product</TableHeader><TableHeader>Seller</TableHeader><TableHeader>Last message</TableHeader><TableHeader>Status</TableHeader><TableHeader>Updated</TableHeader><TableHeader className="text-right">Action</TableHeader></TableRow></TableHead><TableBody>{!error&&rows.length===0?<TableEmptyState colSpan={6}><MessageCircle className="mx-auto mb-2 size-6 text-primary"/>No product inquiries yet. <Link href="/marketplace" className="font-black text-primary">Browse marketplace</Link></TableEmptyState>:rows.map(row=><TableRow key={row.id}><TableCell><div className="flex items-center gap-3"><div className="size-10 shrink-0 overflow-hidden rounded-lg bg-muted">{row.productImageUrl&&<img src={row.productImageUrl} alt="" className="h-full w-full object-cover"/>}</div><span className="data-table-key">{row.productName}</span></div></TableCell><TableCell>{row.sellerName}</TableCell><TableCell className="max-w-sm"><p className="line-clamp-2 text-muted-foreground">{row.lastMessage}</p></TableCell><TableCell><InquiryStatusBadge status={row.status}/></TableCell><TableCell className="whitespace-nowrap text-xs text-muted-foreground">{new Date(row.updatedAt).toLocaleString()}</TableCell><TableCell className="text-right"><Link href={`/buyer/inquiries/${row.id}`} className="font-black text-primary" aria-label={`Open inquiry about ${row.productName}`}>Open →</Link></TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper></DashboardShell></RouteGuard>;
}
