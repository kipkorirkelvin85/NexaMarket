import Link from "next/link";
import { AtSign, Globe2, Mail, Share2 } from "lucide-react";
import { NexaLogo } from "./logo";

const groups = {
  Marketplace: ["Shop", "Categories", "Deals", "Orders"],
  "Sell & Earn": ["Become a Seller", "Become an Agent", "How Commissions Work", "Seller Guide"],
  Support: ["Help Centre", "Shipping", "Returns & Refunds", "Contact"],
};

export function Footer() {
  return (
    <footer className="border-t border-border bg-white">
      <div className="page-shell grid gap-10 py-12 md:grid-cols-[1.2fr_2fr]">
        <div><NexaLogo/><p className="mt-5 max-w-sm text-sm leading-7 text-muted-foreground">A multi-seller marketplace connecting buyers, sellers and independent agents across categories.</p><div className="mt-5 flex gap-2">{[Globe2,Share2,AtSign,Mail].map((Icon,i)=><a href="#" key={i} className="icon-button"><Icon className="size-4"/></a>)}</div></div>
        <div className="grid gap-7 sm:grid-cols-3">{Object.entries(groups).map(([group,items])=><div key={group}><h3 className="text-sm font-black text-navy">{group}</h3><ul className="mt-4 space-y-3">{items.map(item=><li key={item}><Link href="#" className="text-sm text-muted-foreground hover:text-primary">{item}</Link></li>)}</ul></div>)}</div>
      </div>
      <div className="border-t border-border"><div className="page-shell flex flex-col gap-3 py-5 text-xs text-muted-foreground sm:flex-row sm:items-center sm:justify-between"><p>© {new Date().getFullYear()} NexaMarket. All rights reserved.</p><div className="flex gap-4"><a href="#">Privacy</a><a href="#">Terms</a><a href="#">Seller Terms</a><a href="#">Agent Terms</a></div></div></div>
    </footer>
  );
}
