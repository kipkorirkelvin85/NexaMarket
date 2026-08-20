import { Banknote, ChartNoAxesCombined, ClipboardList, FileClock, LayoutDashboard, PackageSearch, RotateCcw, Settings, ShieldCheck, Store, Truck, UsersRound, WalletCards, Siren } from "lucide-react";

export const adminNav = [
  { label: "Overview", href: "/admin/dashboard", icon: LayoutDashboard },
  { label: "Sellers", href: "/admin/sellers", icon: Store },
  { label: "Agents", href: "/admin/agents", icon: UsersRound },
  { label: "Users", href: "/admin/users", icon: ShieldCheck },
  { label: "Products", href: "/admin/products", icon: PackageSearch },
  { label: "Orders", href: "/admin/orders", icon: ClipboardList },
  { label: "Shipping", href: "/admin/shipping", icon: Truck },
  { label: "Payments", href: "/admin/payments", icon: WalletCards },
  { label: "Refunds", href: "/admin/refunds", icon: RotateCcw },
  { label: "Finance", href: "/admin/finance", icon: Banknote },
  { label: "Analytics", href: "/admin/analytics", icon: ChartNoAxesCombined },
  { label: "Trust & Safety", href: "/admin/trust-safety", icon: Siren },
  { label: "Audit logs", href: "/admin/audit-logs", icon: FileClock },
  { label: "Settings", href: "/admin/settings", icon: Settings },
];
