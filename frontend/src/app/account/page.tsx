"use client";

import Link from "next/link";
import { CircleUserRound, LayoutDashboard, Mail, MapPin, ShieldCheck, Store, UsersRound } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { Navbar } from "@/components/marketplace/navbar";
import { Footer } from "@/components/marketplace/footer";

export default function AccountPage() {
  const { user } = useAuth();

  return (
    <RouteGuard roles={["BUYER", "SELLER", "AGENT", "ADMIN"]}>
      <div className="min-h-screen bg-surface-soft">
        <Navbar />
        <main className="page-shell py-10 sm:py-14">
          <div className="mx-auto max-w-4xl">
            <p className="eyebrow">My NexaMarket</p>
            <h1 className="mt-2 text-4xl font-black tracking-tight text-navy">Account</h1>
            <p className="mt-3 text-muted-foreground">Your identity and shortcuts to the NexaMarket workspaces available to your account.</p>

            <section className="mt-8 rounded-[2rem] border border-border bg-white p-6 sm:p-8">
              <div className="flex flex-col gap-5 sm:flex-row sm:items-center">
                <div className="grid size-16 shrink-0 place-items-center rounded-2xl bg-primary/10 text-primary">
                  <CircleUserRound className="size-8" />
                </div>
                <div className="min-w-0 flex-1">
                  <h2 className="text-2xl font-black text-navy">{user?.firstName} {user?.lastName}</h2>
                  <div className="mt-2 flex items-center gap-2 text-sm text-muted-foreground"><Mail className="size-4" />{user?.email}</div>
                  <div className="mt-3 flex flex-wrap gap-2">
                    {user?.roles.map((role) => <span key={role} className="rounded-full bg-primary/10 px-3 py-1 text-[10px] font-black uppercase tracking-wider text-primary">{role}</span>)}
                  </div>
                </div>
                <div className="flex items-center gap-2 rounded-xl bg-emerald-50 px-3 py-2 text-xs font-bold text-emerald-700"><ShieldCheck className="size-4" />Active account</div>
              </div>
            </section>

            <section className="mt-6 grid gap-4 sm:grid-cols-2">
              {user?.roles.includes("ADMIN") && <Workspace href="/admin/dashboard" icon={LayoutDashboard} title="Admin dashboard" description="Manage marketplace verification and platform operations." />}
              {user?.roles.includes("SELLER") && <Workspace href="/seller/dashboard" icon={Store} title="Seller workspace" description="Manage products, inventory and seller operations." />}
              {user?.roles.includes("AGENT") && <Workspace href="/agent/dashboard" icon={UsersRound} title="Agent workspace" description="Access your agent dashboard. Promotion tools come in the next roadmap phase." />}
              {user?.roles.includes("BUYER") && <><Workspace href="/marketplace" icon={CircleUserRound} title="Buyer marketplace" description="Continue browsing products from verified NexaMarket sellers." /><Workspace href="/buyer/addresses" icon={MapPin} title="Delivery addresses" description="Manage addresses used during checkout." /></>}
            </section>

            <section className="mt-6 rounded-3xl border border-dashed bg-white p-6">
              <h2 className="font-black text-navy">Coming in later roadmap phases</h2>
              <p className="mt-2 text-sm leading-6 text-muted-foreground">Buyer orders, Agent earnings, Seller orders and earnings, and full account-profile editing will be activated as their corresponding backend modules are implemented.</p>
            </section>
          </div>
        </main>
        <Footer />
      </div>
    </RouteGuard>
  );
}

function Workspace({ href, icon: Icon, title, description }: { href: string; icon: React.ComponentType<{ className?: string }>; title: string; description: string }) {
  return <Link href={href} className="group rounded-3xl border border-border bg-white p-5 transition hover:-translate-y-0.5 hover:border-primary/30 hover:shadow-md"><Icon className="size-6 text-primary"/><h2 className="mt-4 font-black text-navy group-hover:text-primary">{title}</h2><p className="mt-2 text-sm leading-6 text-muted-foreground">{description}</p></Link>;
}
