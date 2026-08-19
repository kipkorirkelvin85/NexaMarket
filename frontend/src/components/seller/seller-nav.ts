import { Banknote, Boxes, CirclePlus, LayoutDashboard, MessageCircle, PackageCheck, RotateCcw, Truck } from "lucide-react";

export const sellerNav = [
  { label: "Overview", href: "/seller/dashboard", icon: LayoutDashboard },
  { label: "Products", href: "/seller/products", icon: Boxes },
  { label: "Add product", href: "/seller/products/new", icon: CirclePlus },
  { label: "Delivery", href: "/seller/shipping", icon: Truck },
  { label: "Inquiries", href: "/seller/inquiries", icon: MessageCircle },
  { label: "Orders", href: "/seller/orders", icon: PackageCheck },
  { label: "Refunds", href: "/seller/refunds", icon: RotateCcw },
  { label: "Earnings", href: "/seller/finance", icon: Banknote },
];
