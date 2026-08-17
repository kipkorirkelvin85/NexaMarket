"use client";

import Link from "next/link";
import { LogOut, Menu, X } from "lucide-react";
import { useState } from "react";
import { NexaLogo } from "@/components/marketplace/logo";
import { useAuth } from "@/components/auth/auth-provider";

export type NavItem = { label: string; href: string };

export function DashboardShell({ title, subtitle, nav, children }: { title: string; subtitle: string; nav: NavItem[]; children: React.ReactNode }) {
  const [open, setOpen] = useState(false);
  const { user, logout } = useAuth();
  return <div className="min-h-screen bg-surface-soft">
    <header className="sticky top-0 z-40 border-b border-border bg-white/95 backdrop-blur"><div className="page-shell flex h-17 items-center justify-between"><NexaLogo/><div className="flex items-center gap-3"><div className="hidden text-right sm:block"><p className="text-sm font-black text-navy">{user?.firstName} {user?.lastName}</p><p className="text-xs text-muted-foreground">{user?.email}</p></div><button onClick={() => logout()} className="icon-button" title="Log out"><LogOut className="size-4"/></button><button className="icon-button lg:hidden" onClick={() => setOpen(v=>!v)}>{open?<X className="size-5"/>:<Menu className="size-5"/>}</button></div></div></header>
    <div className="page-shell grid gap-6 py-6 lg:grid-cols-[220px_1fr] lg:py-8">
      <aside className={`${open?"block":"hidden"} rounded-3xl border border-border bg-white p-3 lg:block lg:self-start`}>
        <div className="px-3 pb-3 pt-2"><p className="text-[10px] font-black uppercase tracking-[.18em] text-primary">Workspace</p><p className="mt-1 font-black text-navy">{title}</p></div>
        <nav className="space-y-1">{nav.map(item=><Link key={item.href} href={item.href} onClick={()=>setOpen(false)} className="block rounded-xl px-3 py-2.5 text-sm font-bold text-slate-600 hover:bg-primary/6 hover:text-primary">{item.label}</Link>)}</nav>
      </aside>
      <main><div className="mb-6"><h1 className="text-3xl font-black tracking-tight text-navy">{title}</h1><p className="mt-2 text-muted-foreground">{subtitle}</p></div>{children}</main>
    </div>
  </div>;
}
