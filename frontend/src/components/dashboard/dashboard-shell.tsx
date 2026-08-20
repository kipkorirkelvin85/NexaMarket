"use client";

import Link from "next/link";
import { LogOut, Menu, X, type LucideIcon } from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { usePathname } from "next/navigation";
import { NexaLogo } from "@/components/marketplace/logo";
import { useAuth } from "@/components/auth/auth-provider";
import { NotificationBell } from "@/components/dashboard/notification-bell";

export type NavItem = { label: string; href: string; icon?: LucideIcon };

function navHrefParts(href: string) {
  if (href.startsWith("#")) {
    return { pathname: null, hash: href };
  }

  const [pathname, hash] = href.split("#");
  return {
    pathname,
    hash: hash ? `#${hash}` : "",
  };
}

export function DashboardShell({
  title,
  subtitle,
  nav,
  children,
}: {
  title: string;
  subtitle: string;
  nav: NavItem[];
  children: React.ReactNode;
}) {
  const [open, setOpen] = useState(false);
  const [hash, setHash] = useState("");
  const pathname = usePathname();
  const { user, logout } = useAuth();

  useEffect(() => {
    const syncHash = () => setHash(window.location.hash);
    syncHash();
    window.addEventListener("hashchange", syncHash);
    return () => window.removeEventListener("hashchange", syncHash);
  }, []);

  const activeHref = useMemo(() => {
    const exactHashMatch = nav.find((item) => {
      const parts = navHrefParts(item.href);
      return parts.pathname === pathname && Boolean(parts.hash) && parts.hash === hash;
    });
    if (exactHashMatch) return exactHashMatch.href;

    const pathMatches = nav.filter((item) => {
      const parts = navHrefParts(item.href);
      if (!parts.pathname || parts.hash) return false;
      return pathname === parts.pathname || pathname.startsWith(`${parts.pathname}/`);
    });
    if (pathMatches.length) {
      return pathMatches.sort((a, b) => navHrefParts(b.href).pathname!.length - navHrefParts(a.href).pathname!.length)[0].href;
    }

    for (const item of nav) {
      const parts = navHrefParts(item.href);

      if (parts.pathname === null) {
        if (hash === parts.hash) return item.href;
        continue;
      }

      if (pathname !== parts.pathname) continue;

      if (parts.hash) {
        if (hash === parts.hash) return item.href;
        continue;
      }

      if (!hash) return item.href;
    }

    return null;
  }, [hash, nav, pathname]);

  return (
    <div className="min-h-screen bg-surface-soft lg:grid lg:grid-cols-[250px_minmax(0,1fr)]">
      {open && <button type="button" className="fixed inset-0 z-40 bg-navy/60 backdrop-blur-sm lg:hidden" onClick={() => setOpen(false)} aria-label="Close workspace navigation" />}
      <aside className={[
        "fixed inset-y-0 left-0 z-50 flex w-[min(250px,86vw)] -translate-x-full flex-col bg-[#071b2d] text-white shadow-2xl transition-transform duration-200",
        open ? "translate-x-0" : "",
        "lg:sticky lg:top-0 lg:h-screen lg:w-[250px] lg:translate-x-0 lg:shadow-none",
      ].join(" ")}>
        <div className="flex h-20 items-center justify-between border-b border-white/10 px-5">
          <NexaLogo inverse />
          <button type="button" className="grid size-9 place-items-center rounded-lg text-slate-300 hover:bg-white/10 hover:text-white lg:hidden" onClick={() => setOpen(false)} aria-label="Close workspace navigation"><X className="size-5" /></button>
        </div>
        <div className="px-5 pb-3 pt-5">
          <p className="text-[10px] font-black uppercase tracking-[0.2em] text-green-400">Workspace</p>
          <p className="mt-1 text-base font-black text-white">{title}</p>
        </div>
        <nav className="min-h-0 flex-1 space-y-1 overflow-y-auto px-3 py-2" aria-label={`${title} navigation`}>
          {nav.map((item) => {
            const isActive = activeHref === item.href;
            const Icon = item.icon;
            return <Link key={item.href} href={item.href} onClick={() => setOpen(false)} aria-current={isActive ? "page" : undefined} className={[
              "flex min-h-11 items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-bold outline-none transition-colors focus-visible:ring-2 focus-visible:ring-green-300",
              isActive ? "bg-primary text-white shadow-sm" : "text-slate-300 hover:bg-white/10 hover:text-white",
            ].join(" ")}>
              {Icon ? <Icon className="size-[18px] shrink-0" aria-hidden="true" /> : <span className="size-1.5 rounded-full bg-current opacity-70" />}
              <span>{item.label}</span>
            </Link>;
          })}
        </nav>
        <div className="border-t border-white/10 p-3">
          <div className="mb-2 flex items-center gap-3 rounded-xl bg-white/[0.06] p-3">
            <span className="grid size-9 shrink-0 place-items-center rounded-full bg-primary text-xs font-black text-white">{user?.firstName?.[0]}{user?.lastName?.[0]}</span>
            <div className="min-w-0"><p className="truncate text-sm font-bold text-white">{user?.firstName} {user?.lastName}</p><p className="truncate text-xs text-slate-400">{user?.email}</p></div>
          </div>
          <button onClick={() => logout()} type="button" className="flex min-h-11 w-full items-center gap-3 rounded-xl px-3 py-2.5 text-left text-sm font-bold text-slate-300 hover:bg-white/10 hover:text-white"><LogOut className="size-4 text-green-400" />Log out</button>
        </div>
      </aside>

      <div className="min-w-0">
      <header className="sticky top-0 z-30 border-b border-border bg-white/95 backdrop-blur">
        <div className="flex h-17 items-center justify-between px-5 sm:px-7 lg:px-8">
          <button className="icon-button lg:hidden" onClick={() => setOpen(true)} type="button" aria-label="Open workspace navigation" aria-expanded={open}><Menu className="size-5" /></button>
          <div className="hidden lg:block"><p className="text-xs font-black uppercase tracking-[0.16em] text-primary">NexaMarket workspace</p></div>

          <div className="flex items-center gap-3">
            <NotificationBell />
            <div className="hidden text-right sm:block">
              <p className="text-sm font-black text-navy">
                {user?.firstName} {user?.lastName}
              </p>
              <p className="text-xs text-muted-foreground">{user?.email}</p>
            </div>

            <span className="grid size-9 place-items-center rounded-full bg-primary/10 text-xs font-black text-primary">{user?.firstName?.[0]}{user?.lastName?.[0]}</span>
          </div>
        </div>
      </header>

      <main className="dashboard-workspace min-w-0 px-5 py-6 sm:px-7 lg:px-8 lg:py-8">
          <div className="mb-7">
            <h1 className="text-3xl font-black tracking-tight text-navy sm:text-[2rem]">{title}</h1>
            <p className="mt-2 text-muted-foreground">{subtitle}</p>
          </div>
          {children}
      </main>
      </div>
    </div>
  );
}
