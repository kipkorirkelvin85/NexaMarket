"use client";
/* eslint-disable @next/next/no-img-element */

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { ArrowLeft } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { InquiryThread } from "@/components/inquiry/inquiry-thread";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { buyerNav } from "@/components/buyer/buyer-nav";
import type { InquiryDetail } from "@/lib/inquiries";

export default function BuyerInquiryDetailPage() {
  const params = useParams<{ id: string }>(); const { authFetch } = useAuth(); const [inquiry, setInquiry] = useState<InquiryDetail | null>(null); const [error, setError] = useState<string | null>(null);
  const load = useCallback(async () => setInquiry(await authFetch<InquiryDetail>(`/buyer/inquiries/${params.id}`)), [authFetch, params.id]);
  useEffect(() => { void Promise.resolve().then(load).catch((cause) => setError(cause instanceof Error ? cause.message : "Unable to load inquiry.")); }, [load]);
  async function send(message: string) { setInquiry(await authFetch<InquiryDetail>(`/buyer/inquiries/${params.id}/messages`, { method: "POST", body: JSON.stringify({ message }) })); }
  async function close() { setInquiry(await authFetch<InquiryDetail>(`/buyer/inquiries/${params.id}/close`, { method: "POST" })); }
  return <RouteGuard roles={["BUYER"]}><DashboardShell title="Inquiry detail" subtitle="Continue your product conversation with the seller." nav={buyerNav}><Link href="/buyer/inquiries" className="inline-flex items-center gap-2 text-sm font-black text-primary"><ArrowLeft className="size-4"/>My inquiries</Link>{error && <div className="mt-5 error-state">{error}</div>}{inquiry && <><div className="dashboard-card dashboard-card-accent mt-5 flex gap-4"><div className="size-20 shrink-0 overflow-hidden rounded-2xl bg-muted">{inquiry.productImageUrl && <img src={inquiry.productImageUrl} alt="" className="h-full w-full object-cover"/>}</div><div><p className="text-xs font-black uppercase tracking-wider text-primary">Product inquiry</p><Link href={`/products/${inquiry.productSlug}`} className="mt-1 block text-xl font-black text-navy hover:text-primary">{inquiry.productName}</Link><p className="mt-1 text-sm text-muted-foreground">Seller: {inquiry.sellerName}</p></div></div><div className="mt-5"><InquiryThread inquiry={inquiry} perspective="BUYER" onSend={send} onClose={close}/></div></>}</DashboardShell></RouteGuard>;
}
