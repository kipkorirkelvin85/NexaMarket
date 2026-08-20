"use client";
/* eslint-disable @next/next/no-img-element */

import Link from "next/link";
import { LoaderCircle, Minus, PackageOpen, Plus, ShoppingBag, Trash2, TriangleAlert } from "lucide-react";
import { useState } from "react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useCart } from "@/components/cart/cart-provider";
import { Footer } from "@/components/marketplace/footer";
import { Navbar } from "@/components/marketplace/navbar";
import { formatKes } from "@/lib/catalog";
import type { CartItem } from "@/lib/cart";

export default function CartPage() {
  const { cart, loading, refreshing, updateItem, removeItem, clearCart } = useCart();
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function changeQuantity(item: CartItem, quantity: number) {
    if (quantity < 1 || quantity > item.availableQuantity) return;
    setBusy(`qty-${item.cartItemId}`);
    setError(null);
    try { await updateItem(item.cartItemId, quantity); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to update quantity."); }
    finally { setBusy(null); }
  }

  async function remove(itemId: number) {
    setBusy(`remove-${itemId}`);
    setError(null);
    try { await removeItem(itemId); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to remove cart item."); }
    finally { setBusy(null); }
  }

  async function clear() {
    setBusy("clear");
    setError(null);
    try { await clearCart(); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to clear cart."); }
    finally { setBusy(null); }
  }

  return <RouteGuard roles={["BUYER"]}><div className="min-h-screen bg-background"><Navbar/><main className="page-shell py-8 sm:py-12">
    <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between"><div><p className="eyebrow">Buyer cart</p><h1 className="mt-2 text-3xl font-black tracking-tight text-navy sm:text-4xl">Your cart</h1><p className="mt-2 text-sm text-muted-foreground">Prices and stock are validated by NexaMarket before checkout.</p></div>{cart.items.length>0&&<button type="button" onClick={()=>void clear()} disabled={busy==="clear"} className="btn btn-outline text-red-600"><Trash2 className="size-4"/>{busy==="clear"?"Clearing...":"Clear cart"}</button>}</div>

    {error&&<div className="mt-6 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    {(loading||refreshing)&&cart.cartId===0?<div className="mt-8 flex items-center justify-center gap-2 rounded-3xl border bg-white p-12 text-muted-foreground"><LoaderCircle className="size-5 animate-spin"/>Loading cart...</div>:cart.items.length===0?<EmptyCart/>:<div className="mt-8 grid gap-8 lg:grid-cols-[1fr_360px]"><section className="space-y-4">{cart.items.map(item=><CartRow key={item.cartItemId} item={item} busy={busy} onQuantity={changeQuantity} onRemove={remove}/>)}</section><aside className="h-fit rounded-3xl border bg-white p-6 lg:sticky lg:top-24"><h2 className="text-lg font-black text-navy">Order summary</h2><div className="mt-5 space-y-3 text-sm"><div className="flex justify-between text-slate-600"><span>Items ({cart.itemCount})</span><span>{formatKes(cart.subtotal)}</span></div><div className="flex justify-between text-slate-500"><span>Shipping</span><span>Calculated at checkout</span></div><div className="border-t pt-4"><div className="flex items-end justify-between"><span className="font-black text-navy">Subtotal</span><span className="text-2xl font-black text-navy">{formatKes(cart.subtotal)}</span></div></div></div>{cart.items.some(item=>!item.stockSufficient)&&<div className="mt-5 flex gap-2 rounded-2xl border border-amber-200 bg-amber-50 p-3 text-xs font-bold text-amber-800"><TriangleAlert className="mt-0.5 size-4 shrink-0"/>One or more products are unavailable. Remove or update them before checkout.</div>}{cart.items.some(item=>!item.stockSufficient)?<button type="button" disabled className="btn btn-primary mt-6 w-full opacity-60">Resolve unavailable products</button>:<Link href="/checkout" className="btn btn-primary mt-6 w-full">Proceed to checkout</Link>}<Link href="/marketplace" className="mt-3 flex justify-center text-sm font-bold text-primary hover:underline">Continue shopping</Link></aside></div>}
  </main><Footer/></div></RouteGuard>;
}

function EmptyCart(){return <div className="mt-8 rounded-[2rem] border bg-white px-6 py-16 text-center"><span className="mx-auto grid size-16 place-items-center rounded-2xl bg-primary/10 text-primary"><PackageOpen className="size-8"/></span><h2 className="mt-5 text-2xl font-black text-navy">Your cart is empty</h2><p className="mx-auto mt-2 max-w-md text-sm leading-6 text-muted-foreground">Browse the marketplace and add products you want to purchase. Your cart will stay linked to your Buyer account.</p><Link href="/marketplace" className="btn btn-primary mt-6"><ShoppingBag className="size-4"/>Browse marketplace</Link></div>}

function CartRow({item,busy,onQuantity,onRemove}:{item:CartItem;busy:string|null;onQuantity:(item:CartItem,quantity:number)=>Promise<void>;onRemove:(itemId:number)=>Promise<void>}) {
  const qtyBusy=busy===`qty-${item.cartItemId}`;
  const removeBusy=busy===`remove-${item.cartItemId}`;
  return <article className={`rounded-3xl border bg-white p-4 sm:p-5 ${!item.stockSufficient?"border-amber-300":""}`}><div className="flex gap-4"><Link href={`/products/${item.productSlug}`} className="size-24 shrink-0 overflow-hidden rounded-2xl bg-muted sm:size-28">{item.imageUrl?<img src={item.imageUrl} alt={item.productName} className="h-full w-full object-cover"/>:<div className="grid h-full place-items-center text-xs font-bold text-muted-foreground">No image</div>}</Link><div className="min-w-0 flex-1"><div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between"><div><p className="text-xs font-black uppercase tracking-wider text-primary">{item.categoryName}</p><Link href={`/products/${item.productSlug}`} className="mt-1 block font-black text-navy hover:text-primary">{item.productName}</Link><p className="mt-1 text-xs text-muted-foreground">{item.sellerName} · {item.variantName} · SKU {item.sku}</p>{Object.keys(item.variantAttributes).length>0&&<p className="mt-1 text-xs font-semibold text-slate-600">{Object.entries(item.variantAttributes).map(([key,value])=>`${key}: ${value}`).join(" · ")}</p>}</div><div className="sm:text-right"><p className="font-black text-navy">{formatKes(item.lineSubtotal)}</p><p className="text-xs text-muted-foreground">{formatKes(item.unitPrice)} each</p></div></div><div className="mt-4 flex flex-wrap items-center justify-between gap-3"><div className="flex items-center gap-2"><button type="button" className="icon-button" onClick={()=>void onQuantity(item,item.quantity-1)} disabled={qtyBusy||item.quantity<=1}><Minus className="size-4"/></button><span className="min-w-8 text-center text-sm font-black text-navy">{qtyBusy?<LoaderCircle className="mx-auto size-4 animate-spin"/>:item.quantity}</span><button type="button" className="icon-button" onClick={()=>void onQuantity(item,item.quantity+1)} disabled={qtyBusy||item.quantity>=item.availableQuantity}><Plus className="size-4"/></button><span className="ml-2 text-xs text-muted-foreground">{item.availableQuantity} available</span></div><button type="button" onClick={()=>void onRemove(item.cartItemId)} disabled={removeBusy} className="flex items-center gap-1.5 text-sm font-bold text-red-600 hover:text-red-700">{removeBusy?<LoaderCircle className="size-4 animate-spin"/>:<Trash2 className="size-4"/>}Remove</button></div>{!item.stockSufficient&&<div className="mt-3 flex items-center gap-2 rounded-xl bg-amber-50 px-3 py-2 text-xs font-bold text-amber-800"><TriangleAlert className="size-4"/>{item.availabilityMessage||"This product is no longer available on NexaMarket."}</div>}</div></div></article>;
}
