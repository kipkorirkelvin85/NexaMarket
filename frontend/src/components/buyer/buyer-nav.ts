import { CircleUserRound, Heart, LifeBuoy, MapPin, MessageCircle, PackageCheck, RotateCcw, ShoppingBag } from "lucide-react";

export const buyerNav = [
  { label: "Marketplace", href: "/marketplace", icon: ShoppingBag },
  { label: "Orders", href: "/buyer/orders", icon: PackageCheck },
  { label: "Wishlist", href: "/buyer/wishlist", icon: Heart },
  { label: "Support", href: "/buyer/support", icon: LifeBuoy },
  { label: "Addresses", href: "/buyer/addresses", icon: MapPin },
  { label: "Inquiries", href: "/buyer/inquiries", icon: MessageCircle },
  { label: "Refunds", href: "/buyer/refunds", icon: RotateCcw },
  { label: "Account", href: "/account", icon: CircleUserRound },
];
