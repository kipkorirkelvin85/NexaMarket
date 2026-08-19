import { Banknote, FileClock, LayoutDashboard, RotateCcw, Settings, ShieldCheck, Store, Truck, UsersRound, WalletCards } from "lucide-react";

export const adminNav = [
  { label: "Overview", href: "/admin/dashboard", icon: LayoutDashboard },
  { label: "Sellers", href: "/admin/sellers", icon: Store },
  { label: "Agents", href: "/admin/agents", icon: UsersRound },
  { label: "Users", href: "/admin/users", icon: ShieldCheck },
  { label: "Shipping", href: "/admin/shipping", icon: Truck },
  { label: "Payments", href: "/admin/payments", icon: WalletCards },
  { label: "Refunds", href: "/admin/refunds", icon: RotateCcw },
  { label: "Finance", href: "/admin/finance", icon: Banknote },
  { label: "Audit logs", href: "/admin/audit-logs", icon: FileClock },
  { label: "Settings", href: "/admin/settings", icon: Settings },
];
