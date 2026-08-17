"use client";
/* eslint-disable @next/next/no-img-element */

import Link from "next/link";
import { useParams } from "next/navigation";
import { useCallback, useEffect, useMemo, useState } from "react";
import { Check, Copy, Download, ExternalLink, MessageCircle, MousePointerClick, Share2, ShieldCheck } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { agentNav } from "@/components/agent/agent-nav";
import { formatKes } from "@/lib/catalog";
import { AgentShareKit, buildPromotionMessage } from "@/lib/referrals";
import { downloadAgentMedia } from "@/lib/media";

export default function AgentShareKitPage() {
  const params = useParams<{ productId: string }>();
  const { authFetch, accessToken } = useAuth();
  const [shareKit, setShareKit] = useState<AgentShareKit | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [copied, setCopied] = useState<"link" | "message" | null>(null);

  const loadShareKit = useCallback(async () => {
    try {
      const data = await authFetch<AgentShareKit>(`/agent/promotions/${params.productId}/share-kit`);
      setShareKit(data);
      setError(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to load Share Kit.");
    }
  }, [authFetch, params.productId]);

  useEffect(() => {
    void Promise.resolve().then(loadShareKit);
  }, [loadShareKit]);

  const promotionMessage = useMemo(() => shareKit ? buildPromotionMessage(shareKit) : "", [shareKit]);

  async function copy(value: string, type: "link" | "message") {
    try {
      await navigator.clipboard.writeText(value);
      setCopied(type);
      window.setTimeout(() => setCopied(current => current === type ? null : current), 1600);
    } catch {
      setError("Copy is unavailable in this browser. Select the text manually instead.");
    }
  }

  async function nativeShare() {
    if (!shareKit) return;
    if (!navigator.share) {
      await copy(shareKit.referralUrl, "link");
      return;
    }
    try {
      await navigator.share({ title: shareKit.productName, text: promotionMessage, url: shareKit.referralUrl });
    } catch (err) {
      if (err instanceof DOMException && err.name === "AbortError") return;
      setError("Unable to open the device share menu.");
    }
  }

  return <RouteGuard roles={["AGENT"]}>
    <DashboardShell title="Share Kit" subtitle="Everything you need to promote a product with your own tracked referral." nav={agentNav}>
      {error && <div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
      {!shareKit ? <div className="rounded-3xl border bg-white p-8 text-center text-muted-foreground">Loading Share Kit…</div> :
        <div className="grid gap-6 xl:grid-cols-[.9fr_1.1fr]">
          <section className="overflow-hidden rounded-3xl border bg-white shadow-sm">
            <div className="aspect-[4/3] bg-muted"><img src={shareKit.imageUrl} alt={shareKit.productName} className="h-full w-full object-cover" /></div>
            <div className="p-6">
              <p className="text-xs font-black uppercase tracking-[.18em] text-primary">Your promotion</p>
              <h1 className="mt-2 text-2xl font-black tracking-tight text-navy">{shareKit.productName}</h1>
              <div className="mt-5 grid grid-cols-2 gap-3">
                <div className="rounded-2xl bg-surface-soft p-4"><p className="text-[10px] font-black uppercase tracking-wider text-muted-foreground">Customer price</p><p className="mt-1 text-xl font-black text-navy">{formatKes(shareKit.customerPrice)}</p></div>
                <div className="rounded-2xl bg-primary/8 p-4"><p className="text-[10px] font-black uppercase tracking-wider text-primary">You earn per sale</p><p className="mt-1 text-xl font-black text-primary">{formatKes(shareKit.agentCommission)}</p></div>
              </div>
              <div className="mt-4 flex items-center gap-2 rounded-2xl border p-4 text-sm font-semibold text-slate-600"><MousePointerClick className="size-5 text-primary"/><span><strong className="text-navy">{shareKit.trackedClicks}</strong> tracked referral click{shareKit.trackedClicks === 1 ? "" : "s"}</span></div>
            </div>
          </section>

          <section className="rounded-3xl border bg-white p-6 shadow-sm sm:p-8">
            <div className="flex items-start justify-between gap-4"><div><p className="text-xs font-black uppercase tracking-[.18em] text-primary">Tracked referral</p><h2 className="mt-2 text-2xl font-black text-navy">Share this product</h2><p className="mt-2 text-sm leading-6 text-muted-foreground">Every visit through this link is attributed to your Agent identity. A click is not a commission; earnings are created later only from qualifying orders.</p></div><ShieldCheck className="size-8 shrink-0 text-primary"/></div>

            <div className="mt-6 grid gap-4 sm:grid-cols-2">
              <Info label="Agent code" value={shareKit.agentCode}/>
              <Info label="Referral code" value={shareKit.referralCode}/>
            </div>

            <div className="mt-5 rounded-2xl border bg-surface-soft p-4">
              <p className="text-[10px] font-black uppercase tracking-wider text-muted-foreground">Referral URL</p>
              <p className="mt-2 break-all text-sm font-bold text-navy">{shareKit.referralUrl}</p>
              <div className="mt-4 grid gap-2 sm:grid-cols-2">
                <button type="button" onClick={() => void copy(shareKit.referralUrl, "link")} className="btn btn-primary">{copied === "link" ? <Check className="size-4"/> : <Copy className="size-4"/>}{copied === "link" ? "Copied" : "Copy referral link"}</button>
                <a href={shareKit.referralUrl} target="_blank" rel="noreferrer" className="btn btn-outline"><ExternalLink className="size-4"/>Open referral link</a>
              </div>
            </div>

            <div className="mt-5 rounded-2xl border p-4">
              <p className="text-[10px] font-black uppercase tracking-wider text-muted-foreground">Promotional message</p>
              <pre className="mt-3 whitespace-pre-wrap font-sans text-sm leading-6 text-slate-700">{promotionMessage}</pre>
              <button type="button" onClick={() => void copy(promotionMessage, "message")} className="btn btn-outline mt-4 w-full">{copied === "message" ? <Check className="size-4"/> : <Copy className="size-4"/>}{copied === "message" ? "Message copied" : "Copy promotional message"}</button>
            </div>

            <div className="mt-5 grid gap-3 sm:grid-cols-2">
              <a className="btn btn-primary" target="_blank" rel="noreferrer" href={`https://wa.me/?text=${encodeURIComponent(promotionMessage)}`}><MessageCircle className="size-4"/>Share on WhatsApp</a>
              <button type="button" onClick={() => void nativeShare()} className="btn btn-outline"><Share2 className="size-4"/>Share from device</button>
            </div>

            {shareKit.media?.length>0&&<div className="mt-6 border-t pt-5"><div className="flex items-center justify-between gap-3"><div><p className="text-xs font-black uppercase tracking-[.18em] text-primary">Product media</p><h3 className="mt-1 font-black text-navy">Download seller photos</h3></div><span className="text-xs font-bold text-muted-foreground">{shareKit.media.length} image{shareKit.media.length===1?"":"s"}</span></div><div className="mt-4 grid gap-3 sm:grid-cols-2">{shareKit.media.map((image)=><div key={image.imageId} className="overflow-hidden rounded-2xl border"><div className="aspect-[4/3] bg-muted"><img src={image.imageUrl} alt={image.originalFilename||shareKit.productName} className="h-full w-full object-cover"/></div><div className="p-3"><p className="truncate text-xs font-bold text-navy">{image.originalFilename||"Product image"}</p>{image.downloadable?<button type="button" className="btn btn-outline mt-3 w-full" onClick={()=>{if(!accessToken){setError("Please sign in again to download product media.");return;}void downloadAgentMedia(accessToken,shareKit.productId,image.imageId,image.originalFilename).catch((err)=>setError(err instanceof Error?err.message:"Unable to download image."));}}><Download className="size-4"/>Download image</button>:<a href={image.imageUrl} target="_blank" rel="noreferrer" className="btn btn-outline mt-3 w-full"><ExternalLink className="size-4"/>Open image</a>}</div></div>)}</div></div>}

            <div className="mt-6 flex flex-wrap gap-3 border-t pt-5">
              <button type="button" onClick={() => void loadShareKit()} className="text-sm font-black text-primary hover:underline">Refresh click count</button>
              <Link href="/agent/promotions" className="text-sm font-black text-navy hover:text-primary">Back to My Promotions</Link>
            </div>
          </section>
        </div>}
    </DashboardShell>
  </RouteGuard>;
}

function Info({ label, value }: { label: string; value: string }) {
  return <div className="rounded-2xl bg-surface-soft p-4"><p className="text-[10px] font-black uppercase tracking-wider text-muted-foreground">{label}</p><p className="mt-1 break-all text-sm font-black text-navy">{value}</p></div>;
}
