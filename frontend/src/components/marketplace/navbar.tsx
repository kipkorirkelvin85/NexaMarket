"use client";

import Link from "next/link";
import {
  ChevronDown,
  CircleUserRound,
  LayoutDashboard,
  LogOut,
  Menu,
  MapPin,
  MessageCircle,
  PackageCheck,
  PackageSearch,
  Search,
  ShoppingBag,
  ShoppingCart,
  Store,
  Truck,
  UserRound,
  UsersRound,
  X,
} from "lucide-react";
import { useState } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import { useCart } from "@/components/cart/cart-provider";
import type { Role, UserResponse } from "@/lib/api";
import { NexaLogo } from "./logo";

const nav = [
  ["Categories", "/marketplace"],
  ["Deals", "/marketplace"],
  ["How it works", "/#how-it-works"],
  ["For Sellers", "/#sellers"],
  ["For Agents", "/#agents"],
] as const;

type AccountLink = {
  label: string;
  href: string;
  icon: React.ComponentType<{ className?: string }>;
};

function roleLinks(user: UserResponse): AccountLink[] {
  const links: AccountLink[] = [
    { label: "My account", href: "/account", icon: CircleUserRound },
  ];

  if (user.roles.includes("ADMIN")) {
    links.push(
      { label: "Admin dashboard", href: "/admin/dashboard", icon: LayoutDashboard },
      { label: "Shipping rates", href: "/admin/shipping", icon: Truck },
    );
  }
  if (user.roles.includes("SELLER")) {
    links.push(
      { label: "Seller dashboard", href: "/seller/dashboard", icon: Store },
      { label: "My products", href: "/seller/products", icon: PackageSearch },
      { label: "Add product", href: "/seller/products/new", icon: ShoppingBag },
      { label: "Delivery settings", href: "/seller/shipping", icon: Truck },
      { label: "Buyer inquiries", href: "/seller/inquiries", icon: MessageCircle },
      { label: "Seller orders", href: "/seller/orders", icon: PackageCheck },
    );
  }
  if (user.roles.includes("AGENT")) {
    links.push(
      { label: "Agent dashboard", href: "/agent/dashboard", icon: UsersRound },
      { label: "Products to promote", href: "/agent/marketplace", icon: PackageSearch },
      { label: "My promotions", href: "/agent/promotions", icon: ShoppingBag },
    );
  }
  if (user.roles.includes("BUYER")) {
    links.push(
      { label: "Marketplace", href: "/marketplace", icon: ShoppingBag },
      { label: "My cart", href: "/cart", icon: ShoppingCart },
      { label: "Delivery addresses", href: "/buyer/addresses", icon: MapPin },
      { label: "My inquiries", href: "/buyer/inquiries", icon: MessageCircle },
      { label: "My orders", href: "/buyer/orders", icon: PackageCheck },
    );
  }

  return links;
}

function primaryRole(roles: Role[]) {
  return (["ADMIN", "SELLER", "AGENT", "BUYER"] as Role[]).find((role) => roles.includes(role)) ?? "BUYER";
}

function DesktopAccountMenu({ user, logout }: { user: UserResponse; logout: () => Promise<void> }) {
  const links = roleLinks(user);
  const role = primaryRole(user.roles);

  return (
    <details className="group relative">
      <summary className="flex cursor-pointer list-none items-center gap-2 rounded-xl border border-border bg-white px-3 py-2 text-left transition hover:border-primary/30 hover:bg-primary/5 [&::-webkit-details-marker]:hidden">
        <span className="grid size-8 place-items-center rounded-full bg-primary/10 text-primary">
          <UserRound className="size-4" />
        </span>
        <span className="hidden min-w-0 xl:block">
          <span className="block max-w-36 truncate text-xs font-black text-navy">{user.firstName} {user.lastName}</span>
          <span className="block text-[10px] font-bold uppercase tracking-[.14em] text-primary">{role}</span>
        </span>
        <ChevronDown className="size-4 text-slate-500 transition group-open:rotate-180" />
      </summary>

      <div className="absolute right-0 mt-2 w-64 overflow-hidden rounded-2xl border border-border bg-white p-2 shadow-xl">
        <div className="border-b border-border px-3 py-3">
          <p className="truncate text-sm font-black text-navy">{user.firstName} {user.lastName}</p>
          <p className="mt-0.5 truncate text-xs text-muted-foreground">{user.email}</p>
          <div className="mt-2 flex flex-wrap gap-1">
            {user.roles.map((item) => (
              <span key={item} className="rounded-full bg-primary/10 px-2 py-1 text-[9px] font-black uppercase tracking-wider text-primary">{item}</span>
            ))}
          </div>
        </div>

        <div className="py-2">
          {links.map(({ label, href, icon: Icon }) => (
            <Link key={`${label}-${href}`} href={href} className="flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-bold text-slate-700 hover:bg-primary/6 hover:text-primary">
              <Icon className="size-4" />
              {label}
            </Link>
          ))}
        </div>

        <div className="border-t border-border pt-2">
          <button type="button" onClick={() => void logout()} className="flex w-full items-center gap-3 rounded-xl px-3 py-2.5 text-left text-sm font-bold text-red-600 hover:bg-red-50">
            <LogOut className="size-4" />
            Logout
          </button>
        </div>
      </div>
    </details>
  );
}

export function Navbar() {
  const [open, setOpen] = useState(false);
  const { user, loading, logout } = useAuth();
  const { cart } = useCart();
  const accountLinks = user ? roleLinks(user) : [];

  return (
    <header className="sticky top-0 z-50 border-b border-border/70 bg-white/90 backdrop-blur-xl">
      <div className="page-shell flex h-18 items-center justify-between gap-4">
        <NexaLogo />

        <nav className="hidden items-center gap-6 lg:flex" aria-label="Primary navigation">
          {nav.map(([label, href]) => (
            <Link key={label} href={href} className="text-sm font-semibold text-slate-600 transition hover:text-primary">
              {label}
            </Link>
          ))}
        </nav>

        <div className="hidden items-center gap-2 sm:flex">
          <button className="icon-button" aria-label="Search"><Search className="size-4.5" /></button>
          <Link href={user?.roles.includes("BUYER") ? "/cart" : user ? "/marketplace" : "/login"} className="icon-button relative" aria-label="Shopping cart">
            <ShoppingCart className="size-4.5" />
            {user?.roles.includes("BUYER") && cart.itemCount > 0 && <span className="absolute -right-1 -top-1 grid min-w-4 place-items-center rounded-full bg-primary px-1 text-[9px] font-bold text-white">{cart.itemCount > 99 ? "99+" : cart.itemCount}</span>}
          </Link>

          {loading ? (
            <div className="h-11 w-28 animate-pulse rounded-xl bg-muted" aria-label="Loading account" />
          ) : user ? (
            <DesktopAccountMenu user={user} logout={logout} />
          ) : (
            <>
              <Link href="/login" className="btn btn-outline hidden md:inline-flex">Login</Link>
              <Link href="/register" className="btn btn-primary">Sign Up</Link>
            </>
          )}
        </div>

        <button className="icon-button sm:hidden" onClick={() => setOpen((v) => !v)} aria-expanded={open} aria-label="Toggle menu">
          {open ? <X className="size-5" /> : <Menu className="size-5" />}
        </button>
      </div>

      {open && (
        <div className="border-t border-border bg-white px-5 py-5 sm:hidden">
          <nav className="mx-auto flex max-w-xl flex-col gap-1">
            {nav.map(([label, href]) => (
              <Link key={label} href={href} onClick={() => setOpen(false)} className="rounded-xl px-3 py-3 text-sm font-semibold text-slate-700 hover:bg-muted">
                {label}
              </Link>
            ))}
            {user?.roles.includes("BUYER") && (
              <Link href="/cart" onClick={() => setOpen(false)} className="flex items-center justify-between rounded-xl px-3 py-3 text-sm font-semibold text-slate-700 hover:bg-muted">
                <span className="flex items-center gap-2"><ShoppingCart className="size-4" /> Cart</span>
                {cart.itemCount > 0 && <span className="rounded-full bg-primary px-2 py-0.5 text-xs font-black text-white">{cart.itemCount}</span>}
              </Link>
            )}

            {!loading && user && (
              <div className="mt-3 rounded-2xl border border-border bg-surface-soft p-3">
                <div className="px-2 pb-2">
                  <p className="font-black text-navy">{user.firstName} {user.lastName}</p>
                  <p className="text-xs text-muted-foreground">{user.email}</p>
                </div>
                {accountLinks.map(({ label, href, icon: Icon }) => (
                  <Link key={`${label}-${href}`} href={href} onClick={() => setOpen(false)} className="flex items-center gap-3 rounded-xl px-2 py-2.5 text-sm font-bold text-slate-700 hover:bg-white hover:text-primary">
                    <Icon className="size-4" />
                    {label}
                  </Link>
                ))}
                <button type="button" onClick={() => { setOpen(false); void logout(); }} className="mt-1 flex w-full items-center gap-3 rounded-xl px-2 py-2.5 text-left text-sm font-bold text-red-600 hover:bg-red-50">
                  <LogOut className="size-4" />
                  Logout
                </button>
              </div>
            )}

            {!loading && !user && (
              <div className="mt-3 grid grid-cols-2 gap-2">
                <Link href="/login" onClick={() => setOpen(false)} className="btn btn-outline">Login</Link>
                <Link href="/register" onClick={() => setOpen(false)} className="btn btn-primary">Sign Up</Link>
              </div>
            )}
          </nav>
        </div>
      )}
    </header>
  );
}
