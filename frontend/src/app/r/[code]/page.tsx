"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { LoaderCircle, ShieldCheck } from "lucide-react";
import { NexaLogo } from "@/components/marketplace/logo";
import { persistAttribution, registerReferralClick } from "@/lib/referrals";

export default function ReferralLandingPage() {
  const params = useParams<{ code: string }>();
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    void registerReferralClick(params.code)
      .then(click => {
        if (!active) return;
        persistAttribution(params.code, click);
        router.replace(`/products/${click.productSlug}`);
      })
      .catch(err => {
        if (active) setError(err instanceof Error ? err.message : "This referral link is unavailable.");
      });
    return () => { active = false; };
  }, [params.code, router]);

  return <main className="grid min-h-screen place-items-center bg-surface-soft px-5 py-12">
    <div className="w-full max-w-lg rounded-3xl border bg-white p-8 text-center shadow-xl shadow-slate-200/50">
      <NexaLogo />
      {!error ? <>
        <LoaderCircle className="mx-auto mt-8 size-10 animate-spin text-primary"/>
        <h1 className="mt-5 text-2xl font-black text-navy">Opening your product</h1>
        <p className="mt-2 text-sm leading-6 text-muted-foreground">We are securely recording the referral and taking you to the product page.</p>
        <div className="mx-auto mt-5 inline-flex items-center gap-2 rounded-full bg-primary/8 px-4 py-2 text-xs font-black text-primary"><ShieldCheck className="size-4"/>Referral attribution active</div>
      </> : <>
        <h1 className="mt-8 text-2xl font-black text-navy">Referral unavailable</h1>
        <p className="mt-3 text-sm leading-6 text-muted-foreground">{error}</p>
        <Link href="/marketplace" className="btn btn-primary mt-6">Browse marketplace</Link>
      </>}
    </div>
  </main>;
}
