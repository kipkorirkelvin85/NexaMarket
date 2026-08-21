import { Banknote, BookmarkCheck, ChartNoAxesCombined, LayoutDashboard, PackageSearch, ShoppingCart, UsersRound } from "lucide-react";

export const agentNav = [
  { label: "Overview", href: "/agent/dashboard", icon: LayoutDashboard },
  { label: "Products to promote", href: "/agent/marketplace", icon: PackageSearch },
  { label: "My promotions", href: "/agent/promotions", icon: BookmarkCheck },
  { label: "Referrals", href: "/agent/referrals", icon: UsersRound },
  { label: "Orders generated", href: "/agent/orders-generated", icon: ShoppingCart },
  { label: "Earnings", href: "/agent/finance", icon: Banknote },
  { label: "Performance", href: "/agent/performance", icon: ChartNoAxesCombined },
];
