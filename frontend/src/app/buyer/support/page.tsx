"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { AlertTriangle, LifeBuoy, LoaderCircle, Mail, MessageCircle, PackageCheck, Phone, RefreshCw, RotateCcw, ShieldAlert, ShoppingBag } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard, SectionCard } from "@/components/dashboard/dashboard-ui";
import { buyerNav } from "@/components/buyer/buyer-nav";
import type { PublicMarketplaceSettings } from "@/lib/marketplace-settings";

type SupportCardProps = {
  title: string;
  description: string;
  href: string;
  action: string;
  icon: typeof PackageCheck;
  tone?: "default" | "warning" | "danger" | "success";
};

const DEFAULT_MESSAGE = "Choose the option that best matches your issue. Product questions go to sellers, refunds stay with the Refund Center, and safety concerns go to Trust & Safety.";

export default function BuyerSupportPage() {
  const { authFetch } = useAuth();
  const [settings, setSettings] = useState<PublicMarketplaceSettings | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setSettings(await authFetch<PublicMarketplaceSettings>("/marketplace/settings"));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to load support contact settings.");
    } finally {
      setLoading(false);
    }
  }, [authFetch]);

  useEffect(() => { void Promise.resolve().then(load); }, [load]);

  const supportEmail = clean(settings?.supportEmail);
  const supportPhone = clean(settings?.supportPhone);
  const buyerMessage = clean(settings?.buyerSupportMessage) || DEFAULT_MESSAGE;

  return (
    <RouteGuard roles={["BUYER"]}>
      <DashboardShell
        title="Help & Support"
        subtitle="Get routed to the right NexaMarket support flow without losing your order, refund or safety context."
        nav={buyerNav}
      >
        {error && (
          <div className="error-state mb-5 flex flex-wrap items-center justify-between gap-3">
            <span>{error}</span>
            <button className="btn btn-outline" onClick={() => void load()}><RefreshCw className="size-4"/>Retry</button>
          </div>
        )}

        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <MetricCard icon={PackageCheck} label="Order help" value="Orders" supportingText="Track purchases and open order-specific actions." />
          <MetricCard icon={MessageCircle} label="Seller questions" value="Inquiries" supportingText="Continue conversations with sellers." variant="accent" />
          <MetricCard icon={RotateCcw} label="Refunds" value="Refund Center" supportingText="Request or track post-purchase support." variant="warning" />
          <MetricCard icon={ShieldAlert} label="Safety" value="Trust & Safety" supportingText="Report suspicious or unsafe activity." variant="danger" />
        </div>

        <SectionCard className="mt-6" title="What do you need help with?" description="Pick the route that matches your issue. Each option opens the existing specialist workflow." variant="accent">
          <div className="grid gap-4 lg:grid-cols-2">
            <SupportCard
              icon={PackageCheck}
              title="Order help"
              description="Track delivery, review order details, request eligible refunds, or continue from an existing purchase."
              href="/buyer/orders"
              action="View my orders"
              tone="success"
            />
            <SupportCard
              icon={MessageCircle}
              title="Product or seller question"
              description="Ask about a product or continue an existing conversation with a NexaMarket seller."
              href="/buyer/inquiries"
              action="Open my inquiries"
            />
            <SupportCard
              icon={RotateCcw}
              title="Refunds and disputes"
              description="Start or track refund requests tied to paid orders and existing refund lifecycle rules."
              href="/buyer/refunds"
              action="Open refund center"
              tone="warning"
            />
            <SupportCard
              icon={ShieldAlert}
              title="Safety concern"
              description="Report suspicious sellers, products, inquiries, fulfilment issues or unsafe marketplace behavior."
              href="/safety"
              action="Open Safety Center"
              tone="danger"
            />
          </div>
        </SectionCard>

        <div className="mt-6 grid gap-6 xl:grid-cols-[1.4fr_.8fr]">
          <SectionCard title="Still need help?" description="Contact details and support guidance are controlled by Admin Marketplace Settings.">
            {loading ? (
              <div className="flex items-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading support information...</div>
            ) : (
              <div className="space-y-5">
                <div className="rounded-3xl border border-[#fde68a] bg-[#fffbeb] p-5 text-sm leading-6 text-amber-950">
                  <div className="mb-2 flex items-center gap-2 font-black"><LifeBuoy className="size-5"/>Buyer support guidance</div>
                  <p>{buyerMessage}</p>
                </div>

                <div className="grid gap-3 sm:grid-cols-2">
                  <ContactCard icon={Mail} label="Support email" value={supportEmail} href={supportEmail ? `mailto:${supportEmail}` : undefined} empty="No support email configured yet." />
                  <ContactCard icon={Phone} label="Support phone" value={supportPhone} href={supportPhone ? `tel:${supportPhone.replace(/[^+0-9]/g, "")}` : undefined} empty="No support phone configured yet." />
                </div>
              </div>
            )}
          </SectionCard>

          <SectionCard title="Support rules" description="These routes preserve the correct business context.">
            <div className="space-y-3 text-sm text-slate-700">
              <Rule icon={ShoppingBag} text="For product-specific questions, use product pages or your inquiry history so the seller and product remain linked." />
              <Rule icon={RotateCcw} text="For refunds, use the Refund Center because financial decisions follow the refund lifecycle." />
              <Rule icon={ShieldAlert} text="For fraud, abuse or unsafe behavior, use Safety Center so Trust & Safety can review it confidentially." />
              <Rule icon={AlertTriangle} text="Do not share passwords, OTPs, card details or private payment credentials in messages." />
            </div>
          </SectionCard>
        </div>
      </DashboardShell>
    </RouteGuard>
  );
}

function SupportCard({ title, description, href, action, icon: Icon, tone = "default" }: SupportCardProps) {
  const toneClass = {
    default: "border-border bg-white",
    success: "border-emerald-100 bg-emerald-50/60",
    warning: "border-amber-100 bg-amber-50/70",
    danger: "border-red-100 bg-red-50/70",
  }[tone];
  return (
    <Link href={href} className={`group block rounded-[2rem] border p-5 transition hover:-translate-y-0.5 hover:border-primary/40 hover:shadow-sm ${toneClass}`}>
      <div className="flex items-start justify-between gap-4">
        <div className="rounded-2xl bg-white p-3 text-primary shadow-sm"><Icon className="size-6"/></div>
        <span className="text-xs font-black uppercase tracking-[.14em] text-primary">Open</span>
      </div>
      <h2 className="mt-5 text-lg font-black text-navy">{title}</h2>
      <p className="mt-2 text-sm leading-6 text-muted-foreground">{description}</p>
      <span className="mt-4 inline-flex text-sm font-black text-primary group-hover:underline">{action} →</span>
    </Link>
  );
}

function ContactCard({ icon: Icon, label, value, href, empty }: { icon: typeof Mail; label: string; value: string | null; href?: string; empty: string }) {
  const body = value ? <span className="font-black text-navy break-words">{value}</span> : <span className="text-muted-foreground">{empty}</span>;
  return <div className="rounded-3xl border border-border bg-white p-4"><div className="mb-2 flex items-center gap-2 text-xs font-black uppercase tracking-[.14em] text-primary"><Icon className="size-4"/>{label}</div>{href ? <a href={href} className="hover:underline">{body}</a> : body}</div>;
}

function Rule({ icon: Icon, text }: { icon: typeof ShoppingBag; text: string }) {
  return <div className="flex gap-3 rounded-2xl bg-surface-soft p-3"><Icon className="mt-0.5 size-4 shrink-0 text-primary"/><p>{text}</p></div>;
}

function clean(value: string | null | undefined) {
  const trimmed = value?.trim();
  return trimmed ? trimmed : null;
}
