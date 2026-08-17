"use client";

import Link from "next/link";
import { ArrowRight, BadgeCheck, Boxes, CircleDollarSign, PackageCheck, ShoppingBag, Store, UsersRound, type LucideIcon } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { DashboardShell } from "./dashboard-shell";
import { Role } from "@/lib/api";

type DashboardConfig = {
  title: string;
  subtitle: string;
  nav: { label: string; href: string }[];
  metrics: [string, string, LucideIcon][];
  next: string;
};

const configs: Record<"SELLER" | "AGENT", DashboardConfig> = {
  SELLER: {
    title: "Seller dashboard",
    subtitle: "Your NexaMarket storefront is ready. Product management arrives in Milestone 4A.",
    nav: [{label:"Overview",href:"/seller/dashboard"},{label:"Products",href:"#products"},{label:"Orders",href:"#orders"},{label:"Shipping",href:"#shipping"},{label:"Earnings",href:"#earnings"}],
    metrics: [["Products","0",Boxes],["Orders","0",PackageCheck],["Agent sales","0",UsersRound],["Revenue","KSh 0",CircleDollarSign]],
    next: "Next: create categories, products, commissions and publishing workflows.",
  },
  AGENT: {
    title: "Agent dashboard",
    subtitle: "Your earning workspace is active. Product discovery and Share Kit arrive after the catalogue foundation.",
    nav: [{label:"Overview",href:"/agent/dashboard"},{label:"Products to promote",href:"#products"},{label:"My links",href:"#links"},{label:"Commissions",href:"#commissions"},{label:"Wallet",href:"#wallet"}],
    metrics: [["Products shared","0",ShoppingBag],["Orders generated","0",PackageCheck],["Pending commission","KSh 0",CircleDollarSign],["Available","KSh 0",BadgeCheck]],
    next: "Next: connect real products, referral links, Share Kit and commission tracking.",
  },
};

export function RoleDashboard({ role }: { role: "SELLER" | "AGENT" }) {
  const c = configs[role];
  return <RouteGuard roles={[role as Role]}><DashboardShell title={c.title} subtitle={c.subtitle} nav={[...c.nav]}>
    <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{c.metrics.map(([label,value,Icon])=><article key={label} className="rounded-3xl border border-border bg-white p-5 shadow-xs"><Icon className="size-5 text-primary"/><p className="mt-4 text-sm font-semibold text-muted-foreground">{label}</p><p className="mt-1 text-2xl font-black text-navy">{value}</p></article>)}</section>
    <section className="mt-6 rounded-3xl border border-primary/15 bg-primary/5 p-6"><div className="flex items-start gap-4"><span className="grid size-11 shrink-0 place-items-center rounded-2xl bg-primary text-white"><Store className="size-5"/></span><div><p className="font-black text-navy">Identity setup complete</p><p className="mt-1 leading-7 text-muted-foreground">{c.next}</p><Link href="/" className="mt-4 inline-flex items-center gap-2 text-sm font-black text-primary">Return to marketplace preview <ArrowRight className="size-4"/></Link></div></div></section>
  </DashboardShell></RouteGuard>;
}
