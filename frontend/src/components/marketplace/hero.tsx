import { ArrowRight, BadgeCheck, Car, Headphones, ShieldCheck, ShoppingBag, Smartphone, Sofa, UtensilsCrossed } from "lucide-react";

export function Hero() {
  return (
    <section className="relative overflow-hidden bg-white">
      <div className="hero-glow" />
      <div className="page-shell relative grid min-h-[650px] items-center gap-10 py-14 lg:grid-cols-[.95fr_1.05fr] lg:py-20">
        <div className="max-w-2xl">
          <span className="inline-flex items-center gap-2 rounded-full border border-primary/15 bg-primary/6 px-3 py-1.5 text-xs font-bold text-primary"><BadgeCheck className="size-4"/> Multi-seller social commerce marketplace</span>
          <h1 className="mt-6 text-4xl font-black leading-[1.04] tracking-[-0.045em] text-navy sm:text-5xl lg:text-6xl">One marketplace.<br/>More ways to <span className="text-primary">buy, sell</span> and <span className="text-amber-dark">earn.</span></h1>
          <p className="mt-6 max-w-xl text-base leading-8 text-muted-foreground sm:text-lg">From cars and fashion to food, electronics, home products and everything in between. Discover what you need, grow what you sell, or earn by connecting products with buyers.</p>
          <div className="mt-8 flex flex-col gap-3 sm:flex-row"><a href="/register?role=BUYER" className="btn btn-primary">Start shopping <ArrowRight className="size-4"/></a><a href="/register?role=SELLER" className="btn btn-outline">Start selling</a><a href="/register?role=AGENT" className="btn btn-accent">Start earning</a></div>
          <div className="mt-8 flex flex-wrap gap-x-5 gap-y-3 text-xs font-semibold text-slate-600"><span className="flex items-center gap-1.5"><ShieldCheck className="size-4 text-primary"/> Secure payments</span><span className="flex items-center gap-1.5"><ShoppingBag className="size-4 text-primary"/> Multi-category</span><span className="flex items-center gap-1.5"><BadgeCheck className="size-4 text-primary"/> Trusted sellers</span></div>
        </div>

        <div className="relative mx-auto w-full max-w-[620px]">
          <div className="absolute -left-5 top-10 hidden rounded-2xl bg-white p-3 shadow-xl sm:block"><p className="text-[10px] font-semibold text-muted-foreground">Earn per sale</p><p className="mt-1 text-xl font-black text-primary">Up to 15%</p><p className="text-[10px] text-muted-foreground">on selected products</p></div>
          <div className="grid grid-cols-2 gap-3 rounded-[2rem] bg-gradient-to-br from-primary/10 via-green-soft/15 to-amber/15 p-4 sm:grid-cols-3 sm:p-6">
            {[
              [Car,"Vehicles","from KSh 350K","bg-sky-50 text-sky-700"],
              [ShoppingBag,"Fashion","new arrivals","bg-rose-50 text-rose-700"],
              [Smartphone,"Electronics","phones & tech","bg-violet-50 text-violet-700"],
              [UtensilsCrossed,"Food","local delivery","bg-orange-50 text-orange-700"],
              [Sofa,"Home & Living","furniture & decor","bg-emerald-50 text-emerald-700"],
              [Headphones,"More","beauty, sports +","bg-slate-100 text-slate-700"],
            ].map(([Icon,title,sub,tone],i)=>{const C=Icon as typeof Car; return <div key={title as string} className={`group min-h-36 rounded-3xl p-5 ${tone} ${i===0?'sm:translate-y-6':''} ${i===2?'sm:translate-y-3':''}`}><C className="size-8" strokeWidth={1.7}/><p className="mt-8 text-base font-black">{title as string}</p><p className="mt-1 text-xs opacity-70">{sub as string}</p></div>})}
          </div>
          <div className="absolute -bottom-5 right-1 hidden rounded-2xl bg-navy p-4 text-white shadow-2xl sm:block"><p className="text-[10px] text-white/60">Marketplace promise</p><p className="mt-1 flex items-center gap-2 text-sm font-bold"><ShieldCheck className="size-4 text-green-soft"/> Protected transactions</p></div>
        </div>
      </div>
    </section>
  );
}
