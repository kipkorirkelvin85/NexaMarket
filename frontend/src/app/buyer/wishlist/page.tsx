"use client";
/* eslint-disable @next/next/no-img-element */
import Link from "next/link";
import { useCallback,useEffect,useState } from "react";
import { Heart,LoaderCircle,ShoppingBag,Trash2 } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { buyerNav } from "@/components/buyer/buyer-nav";
import { firstImage,formatKes } from "@/lib/catalog";
import type { WishlistItem } from "@/lib/wishlist";

export default function WishlistPage(){
 const {authFetch}=useAuth(); const[rows,setRows]=useState<WishlistItem[]>([]); const[loading,setLoading]=useState(true); const[error,setError]=useState<string|null>(null); const[busy,setBusy]=useState<number|null>(null);
 const load=useCallback(async()=>{setLoading(true);setError(null);try{setRows(await authFetch<WishlistItem[]>("/buyer/wishlist"))}catch(e){setError(e instanceof Error?e.message:"Unable to load wishlist.")}finally{setLoading(false)}},[authFetch]);
 useEffect(()=>{void Promise.resolve().then(load)},[load]);
 async function remove(productId:number){setBusy(productId);setError(null);try{await authFetch(`/buyer/wishlist/products/${productId}`,{method:"DELETE"});setRows(v=>v.filter(x=>x.productId!==productId))}catch(e){setError(e instanceof Error?e.message:"Unable to remove saved product.")}finally{setBusy(null)}}
 return <RouteGuard roles={["BUYER"]}><DashboardShell title="Wishlist" subtitle="Save products you may want to buy later." nav={buyerNav}>
  {error&&<div className="error-state mb-5 flex items-center justify-between gap-3"><span>{error}</span><button className="btn btn-outline" onClick={()=>void load()}>Retry</button></div>}
  {loading?<div className="flex min-h-52 items-center justify-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-5 animate-spin"/>Loading wishlist…</div>:rows.length===0?<div className="rounded-3xl border border-dashed bg-white p-10 text-center"><Heart className="mx-auto size-10 text-primary"/><h2 className="mt-4 text-xl font-black text-navy">Your wishlist is empty</h2><p className="mt-2 text-sm text-muted-foreground">Save products from NexaMarket and return to them here.</p><Link href="/marketplace" className="btn btn-primary mt-6"><ShoppingBag className="size-4"/>Browse marketplace</Link></div>:
  <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">{rows.map(x=><article key={x.id} className="overflow-hidden rounded-3xl border bg-white shadow-sm"><Link href={x.available?`/products/${x.slug}`:"#"} className="block aspect-[4/3] bg-muted"><img src={firstImage(x.imageUrl?[x.imageUrl]:[])} alt={x.name} className="h-full w-full object-cover"/></Link><div className="p-5"><p className="text-xs font-black uppercase tracking-wider text-primary">{x.categoryName}</p><h2 className="mt-1 text-lg font-black text-navy">{x.name}</h2><p className="mt-1 text-sm text-muted-foreground">{x.sellerName}</p><p className="mt-3 text-xl font-black text-navy">{formatKes(Number(x.price))}</p>{x.available?<p className="mt-2 text-xs font-bold text-emerald-700">Available · {x.availableQuantity} in stock</p>:<p className="mt-2 text-xs font-bold text-amber-700">{x.availabilityMessage??"Currently unavailable"}</p>}<div className="mt-5 grid grid-cols-[1fr_auto] gap-2">{x.available?<Link className="btn btn-primary" href={`/products/${x.slug}`}>View product</Link>:<button className="btn btn-outline" disabled>Unavailable</button>}<button type="button" className="icon-button text-red-600" aria-label={`Remove ${x.name} from wishlist`} disabled={busy===x.productId} onClick={()=>void remove(x.productId)}>{busy===x.productId?<LoaderCircle className="size-4 animate-spin"/>:<Trash2 className="size-4"/>}</button></div></div></article>)}</div>}
 </DashboardShell></RouteGuard>
}
