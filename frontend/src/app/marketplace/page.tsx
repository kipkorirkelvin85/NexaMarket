"use client";

import { useEffect, useMemo, useState } from "react";
import { Search, ShoppingBag } from "lucide-react";
import { Footer } from "@/components/marketplace/footer";
import { LiveProductCard } from "@/components/marketplace/live-product-card";
import { Navbar } from "@/components/marketplace/navbar";
import { CatalogCategory, getCategories, getPublicProducts, PublicProduct } from "@/lib/catalog";

export default function MarketplacePage(){
  const[categories,setCategories]=useState<CatalogCategory[]>([]);const[products,setProducts]=useState<PublicProduct[]>([]);const[category,setCategory]=useState("");const[query,setQuery]=useState("");const[loading,setLoading]=useState(true);const[error,setError]=useState<string|null>(null);
  useEffect(()=>{let active=true;void Promise.all([getCategories(),getPublicProducts()]).then(([c,p])=>{if(active){setCategories(c.filter(v=>v.active));setProducts(p)}}).catch(e=>{if(active)setError(e instanceof Error?e.message:"Unable to load marketplace.")}).finally(()=>{if(active)setLoading(false)});return()=>{active=false}},[]);
  const filtered=useMemo(()=>products.filter(p=>`${p.name} ${p.sellerName} ${p.categoryName}`.toLowerCase().includes(query.toLowerCase())),[products,query]);
  async function chooseCategory(slug:string){setCategory(slug);setLoading(true);setError(null);try{setProducts(await getPublicProducts(slug||undefined));}catch(e){setError(e instanceof Error?e.message:"Unable to load category.");}finally{setLoading(false)}}
  return <div className="min-h-screen bg-surface-soft"><Navbar/><main className="page-shell py-10 sm:py-14"><div className="max-w-2xl"><p className="eyebrow">Live catalogue</p><h1 className="mt-2 text-4xl font-black tracking-tight text-navy sm:text-5xl">Explore NexaMarket.</h1><p className="mt-4 leading-7 text-muted-foreground">Browse products published by verified sellers across every active marketplace category.</p></div>
    <section className="mt-8 rounded-3xl border bg-white p-5"><div className="relative"><Search className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground"/><input className="field-input pl-10" placeholder="Search products, sellers or categories" value={query} onChange={(e)=>setQuery(e.target.value)}/></div><div id="categories" className="mt-4 flex flex-wrap gap-2"><button onClick={()=>void chooseCategory("")} className={`rounded-full px-3 py-2 text-xs font-black ${!category?"bg-primary text-white":"bg-surface-soft text-navy"}`}>All</button>{categories.map(c=><button key={c.id} onClick={()=>void chooseCategory(c.slug)} className={`rounded-full px-3 py-2 text-xs font-black ${category===c.slug?"bg-primary text-white":"bg-surface-soft text-navy"}`}>{c.name}</button>)}</div></section>
    {error&&<div className="mt-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    {loading?<div className="mt-5 rounded-3xl border bg-white p-8 text-center text-muted-foreground">Loading catalogue...</div>:filtered.length?<div className="mt-5 grid gap-5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">{filtered.map(p=><LiveProductCard key={p.id} product={p}/>)}</div>:<div className="mt-5 rounded-3xl border border-dashed bg-white p-10 text-center"><ShoppingBag className="mx-auto size-10 text-primary"/><h2 className="mt-4 text-xl font-black text-navy">No matching products</h2><p className="mt-2 text-sm text-muted-foreground">Try another category or search term.</p></div>}
  </main><Footer/></div>
}
