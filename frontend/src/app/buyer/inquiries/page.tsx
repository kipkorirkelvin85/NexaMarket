"use client";
/* eslint-disable @next/next/no-img-element */

import Link from "next/link";
import { useEffect, useState } from "react";
import { MessageCircle, ShoppingBag } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { Navbar } from "@/components/marketplace/navbar";
import { Footer } from "@/components/marketplace/footer";
import { InquiryStatusBadge } from "@/components/inquiry/inquiry-status-badge";
import type { InquirySummary } from "@/lib/inquiries";

export default function BuyerInquiriesPage() {
  const { authFetch } = useAuth();
  const [rows, setRows] = useState<InquirySummary[]>([]);
  const [error, setError] = useState<string | null>(null);
  useEffect(() => { let active = true; void authFetch<InquirySummary[]>("/buyer/inquiries").then((value) => { if (active) setRows(value); }).catch((cause) => { if (active) setError(cause instanceof Error ? cause.message : "Unable to load inquiries."); }); return () => { active = false; }; }, [authFetch]);

  return <RouteGuard roles={["BUYER"]}><div className="min-h-screen bg-surface-soft"><Navbar/><main className="page-shell py-10 sm:py-14"><div className="mx-auto max-w-5xl"><p className="eyebrow">Buyer account</p><h1 className="mt-2 text-4xl font-black tracking-tight text-navy">My inquiries</h1><p className="mt-3 text-muted-foreground">Questions you have sent to NexaMarket sellers about their products.</p>
    {error && <div className="mt-6 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    <div className="mt-7 space-y-3">{rows.map((row) => <Link key={row.id} href={`/buyer/inquiries/${row.id}`} className="flex gap-4 rounded-3xl border bg-white p-4 transition hover:border-primary/30 hover:shadow-sm"><div className="size-20 shrink-0 overflow-hidden rounded-2xl bg-muted">{row.productImageUrl && <img src={row.productImageUrl} alt="" className="h-full w-full object-cover"/>}</div><div className="min-w-0 flex-1"><div className="flex flex-wrap items-center gap-2"><InquiryStatusBadge status={row.status}/><span className="text-xs font-bold text-primary">{row.sellerName}</span></div><h2 className="mt-2 font-black text-navy">{row.productName}</h2><p className="mt-1 line-clamp-2 text-sm text-muted-foreground">{row.lastMessage}</p><p className="mt-2 text-[11px] text-slate-400">Updated {new Date(row.updatedAt).toLocaleString()}</p></div></Link>)}
      {!error && rows.length === 0 && <div className="rounded-3xl border border-dashed bg-white p-10 text-center"><MessageCircle className="mx-auto size-8 text-primary"/><h2 className="mt-4 text-xl font-black text-navy">No product inquiries yet</h2><p className="mt-2 text-sm text-muted-foreground">Use Contact seller on any product when you need more information.</p><Link href="/marketplace" className="btn btn-primary mt-5"><ShoppingBag className="size-4"/>Browse marketplace</Link></div>}
    </div></div></main><Footer/></div></RouteGuard>;
}
