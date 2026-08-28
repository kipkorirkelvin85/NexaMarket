import Link from "next/link";
import { ArrowRight, BadgeCheck, Banknote, CheckCircle2, CircleDollarSign, PackageCheck, Search, Share2, ShieldCheck, Store, Truck, UserRoundCheck, UsersRound } from "lucide-react";
import { featuredProducts } from "@/data/marketplace";
import { ProductCard } from "./product-card";

export function ProductSection() {
  return (
    <section id="products" className="section-space bg-surface-soft">
      <div className="page-shell">
        <div className="section-heading-row">
          <div><p className="eyebrow">Popular right now</p><h2 className="section-title">Products people are discovering.</h2></div>
          <a href="#" className="text-[15px] font-bold text-primary">Browse marketplace →</a>
        </div>
        <div className="mt-8 grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {featuredProducts.map((product) => <ProductCard key={product.id} product={product} />)}
        </div>
      </div>
    </section>
  );
}

const roles = [
  { icon: Search, title: "Buy", body: "Discover products from trusted sellers across categories and order with confidence.", cta: "Start shopping", href: "/register?role=BUYER" },
  { icon: Store, title: "Sell", body: "List your products once, reach more customers and let agents extend your distribution.", cta: "Start selling", href: "/register?role=SELLER" },
  { icon: CircleDollarSign, title: "Earn", body: "Promote products you believe in and earn commission when your referrals convert.", cta: "Start earning", href: "/register?role=AGENT" },
];

export function HowItWorks() {
  return (
    <section id="how-it-works" className="section-space page-shell">
      <div className="mx-auto max-w-2xl text-center"><p className="eyebrow">One platform. Three opportunities.</p><h2 className="section-title">Buy what you need. Sell what you offer. Earn through your network.</h2></div>
      <div className="mt-10 grid gap-5 md:grid-cols-3">
        {roles.map(({ icon: Icon, title, body, cta, href }) => (
          <article key={title} className="rounded-3xl border border-border bg-white p-7 shadow-xs">
            <span className="grid size-12 place-items-center rounded-2xl bg-primary/10 text-primary"><Icon className="size-5" /></span>
            <h3 className="mt-5 text-xl font-black text-navy">{title}</h3>
            <p className="mt-2 leading-7 text-muted-foreground">{body}</p>
            <a href={href} className="mt-5 inline-flex items-center gap-1.5 text-[15px] font-bold text-primary">{cta} <ArrowRight className="size-4" /></a>
          </article>
        ))}
      </div>
    </section>
  );
}

export function AgentSection() {
  return (
    <section id="agents" className="section-space bg-navy text-white">
      <div className="page-shell grid items-center gap-12 lg:grid-cols-[1fr_.9fr]">
        <div>
          <p className="eyebrow !text-green-soft">Earn as an agent</p>
          <h2 className="mt-3 max-w-2xl text-3xl font-black tracking-tight sm:text-4xl">Your network has value. Turn recommendations into income.</h2>
          <p className="mt-5 max-w-2xl text-base leading-8 text-slate-300">Find products worth sharing, get a unique referral link and earn transparent commissions when buyers complete successful orders.</p>
          <div className="mt-7 grid gap-4 sm:grid-cols-3">
            {[ [Search,"Find products"], [Share2,"Share your link"], [Banknote,"Earn commission"] ].map(([Icon,label]) => {
              const C = Icon as typeof Search; return <div key={label as string} className="rounded-2xl border border-white/10 bg-white/5 p-4"><C className="size-5 text-green-soft"/><p className="mt-3 text-[15px] font-bold">{label as string}</p></div>
            })}
          </div>
          <Link href="/register?role=AGENT" className="btn mt-7 bg-amber text-navy hover:bg-amber/90">Become an agent <ArrowRight className="size-4" /></Link>
        </div>
        <div className="rounded-[2rem] border border-white/10 bg-white/[0.07] p-5 shadow-2xl">
          <div className="rounded-3xl bg-white p-5 text-navy">
            <div className="flex items-center justify-between"><div><p className="text-xs font-bold uppercase tracking-wider text-primary">Agent earnings preview</p><h3 className="mt-1 text-lg font-black">Toyota RAV4 2019</h3></div><BadgeCheck className="size-6 text-primary" /></div>
            <div className="mt-5 grid grid-cols-2 gap-3"><div className="metric-card"><span>Customer price</span><strong>KSh 2,450,000</strong></div><div className="metric-card"><span>You earn</span><strong className="!text-primary">KSh 24,500</strong></div></div>
            <div className="mt-4 rounded-2xl bg-surface-soft p-4"><p className="text-xs font-semibold text-muted-foreground">Your referral link</p><div className="mt-2 flex items-center justify-between gap-3 rounded-xl border bg-white px-3 py-2 text-xs"><span className="truncate">nexamarket.co.ke/p/rav4?ref=AGT7842</span><span className="font-bold text-primary">Copy</span></div></div>
          </div>
        </div>
      </div>
    </section>
  );
}

export function SellerSection() {
  const benefits = ["Upload products once and reach beyond your followers", "Choose the commission agents earn per successful sale", "Track inventory, orders, shipping and settlements", "See which products and agents drive revenue"];
  return (
    <section id="sellers" className="section-space page-shell grid items-center gap-10 lg:grid-cols-2">
      <div className="rounded-[2rem] bg-gradient-to-br from-primary/10 via-green-soft/20 to-amber/15 p-7">
        <div className="rounded-3xl bg-white p-5 shadow-lg">
          <div className="flex items-center gap-3"><span className="grid size-10 place-items-center rounded-xl bg-primary text-white"><Store className="size-5" /></span><div><p className="text-xs text-muted-foreground">Seller dashboard</p><h3 className="font-black text-navy">Growth at a glance</h3></div></div>
          <div className="mt-5 grid grid-cols-2 gap-3 sm:grid-cols-4">{[["Orders","128"],["Products","48"],["Agent sales","54"],["Revenue","KSh 1.25M"]].map(([a,b])=><div key={a} className="metric-card"><span>{a}</span><strong>{b}</strong></div>)}</div>
          <div className="mt-4 rounded-2xl border border-border p-4"><div className="flex items-end gap-1.5 h-24">{[30,48,38,66,57,80,72,92].map((h,i)=><span key={i} className="flex-1 rounded-t-md bg-primary/80" style={{height:`${h}%`}} />)}</div><p className="mt-3 text-xs font-semibold text-muted-foreground">Sales trend</p></div>
        </div>
      </div>
      <div>
        <p className="eyebrow">Built for sellers</p><h2 className="section-title mt-2">Your customers should not be limited to your own followers.</h2>
        <p className="mt-4 max-w-xl leading-8 text-muted-foreground">NexaMarket gives sellers a storefront plus a distributed network of agents who can help products reach buyers across social channels.</p>
        <ul className="mt-6 space-y-3">{benefits.map((item)=><li key={item} className="flex gap-3 text-base font-semibold text-slate-700"><CheckCircle2 className="mt-0.5 size-5 shrink-0 text-primary" />{item}</li>)}</ul>
        <Link href="/register?role=SELLER" className="btn btn-primary mt-7">Start selling <ArrowRight className="size-4" /></Link>
      </div>
    </section>
  );
}

export function DeliveryTrustSection() {
  return (
    <section className="section-space bg-surface-soft">
      <div className="page-shell">
        <div className="mx-auto max-w-2xl text-center"><p className="eyebrow">From discovery to your doorstep</p><h2 className="section-title">A transaction you can follow from start to finish.</h2></div>
        <div className="mt-9 grid gap-4 md:grid-cols-4">{[[Search,"Discover","Browse products across categories."],[ShieldCheck,"Pay securely","Protected checkout and verified transactions."],[Truck,"Track delivery","Follow fulfilment and delivery progress."],[PackageCheck,"Receive","Delivery unlocks settlement and commission rules."]].map(([Icon,title,body],i)=>{const C=Icon as typeof Search; return <article key={title as string} className="relative rounded-3xl border bg-white p-5"><span className="grid size-10 place-items-center rounded-xl bg-primary/10 text-primary"><C className="size-5" /></span><span className="absolute right-5 top-5 text-xs font-black text-primary/50">0{i+1}</span><h3 className="mt-4 text-xl font-bold text-navy">{title as string}</h3><p className="mt-2 text-base leading-7 text-muted-foreground">{body as string}</p></article>})}</div>
        <div className="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">{[[ShieldCheck,"Secure payments"],[Truck,"Flexible delivery"],[UserRoundCheck,"Trusted sellers"],[UsersRound,"Transparent commissions"]].map(([Icon,label])=>{const C=Icon as typeof Search; return <div key={label as string} className="flex items-center gap-3 rounded-2xl bg-white px-4 py-3 text-[15px] font-bold text-navy"><C className="size-5 text-primary"/>{label as string}</div>})}</div>
      </div>
    </section>
  );
}

export function FinalCta() {
  return (
    <section className="page-shell py-16 sm:py-20"><div className="overflow-hidden rounded-[2rem] bg-primary px-6 py-10 text-center text-white shadow-xl sm:px-12 sm:py-14"><p className="text-xs font-bold uppercase tracking-[0.2em] text-white/70">NexaMarket</p><h2 className="mx-auto mt-3 max-w-2xl text-3xl font-black tracking-tight sm:text-4xl">One marketplace. More ways to buy, sell and earn.</h2><p className="mx-auto mt-4 max-w-2xl leading-7 text-white/80">Join the marketplace as a buyer, grow your business as a seller, or create income opportunities as an agent.</p><div className="mt-7 flex flex-col justify-center gap-3 sm:flex-row"><a href="/register?role=BUYER" className="btn bg-white text-primary hover:bg-white/90">Start shopping</a><a href="/register?role=SELLER" className="btn border border-white/35 bg-white/10 text-white hover:bg-white/20">Start selling</a><a href="/register?role=AGENT" className="btn bg-amber text-navy hover:bg-amber/90">Start earning</a></div></div></section>
  );
}
