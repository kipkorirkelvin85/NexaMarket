"use client";
/* eslint-disable @next/next/no-img-element */

import Link from "next/link";
import { FormEvent, useEffect, useMemo, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import { Boxes, Check, CircleDollarSign, Heart, LoaderCircle, MessageCircle, Minus, Plus, Send, ShieldCheck, ShoppingCart, Star, Store, Trash2, Truck, X } from "lucide-react";
import { useAuth } from "@/components/auth/auth-provider";
import { useCart } from "@/components/cart/cart-provider";
import { Footer } from "@/components/marketplace/footer";
import { Navbar } from "@/components/marketplace/navbar";
import { firstImage, formatKes, fulfillmentLabels, getPublicProduct, PublicProduct, PublicVariant } from "@/lib/catalog";
import { ReportSafetyDialog } from "@/components/safety/report-safety-dialog";
import type { WishlistStatus } from "@/lib/wishlist";
import { getProductReviews, getReviewSummary, type BuyerReviewMine, type ProductReview, type ReviewEligibility, type ReviewSummary } from "@/lib/reviews";

export default function ProductDetailPage() {
  const params = useParams<{ slug: string }>();
  const router = useRouter();
  const { user, loading: authLoading, authFetch } = useAuth();
  const { addItem } = useCart();
  const [product, setProduct] = useState<PublicProduct | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [selectedVariantId, setSelectedVariantId] = useState<number | null>(null);
  const [quantity, setQuantity] = useState(1);
  const [adding, setAdding] = useState(false);
  const [added, setAdded] = useState(false);
  const [cartError, setCartError] = useState<string | null>(null);
  const [contactOpen, setContactOpen] = useState(false);
  const [contactMessage, setContactMessage] = useState("");
  const [contactError, setContactError] = useState<string | null>(null);
  const [contactSending, setContactSending] = useState(false);
  const [wishlisted, setWishlisted] = useState(false);
  const [wishlistBusy, setWishlistBusy] = useState(false);
  const [reviewSummary, setReviewSummary] = useState<ReviewSummary>({ averageRating: 0, reviewCount: 0 });
  const [reviews, setReviews] = useState<ProductReview[]>([]);
  const [reviewEligibility, setReviewEligibility] = useState<ReviewEligibility | null>(null);
  const [mineReview, setMineReview] = useState<BuyerReviewMine>({ exists: false, review: null });
  const [reviewRating, setReviewRating] = useState(5);
  const [reviewText, setReviewText] = useState("");
  const [reviewBusy, setReviewBusy] = useState(false);
  const [reviewError, setReviewError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    void getPublicProduct(params.slug)
      .then((value) => {
        if (!active) return;
        setProduct(value);
        setSelectedVariantId(value.variants.find((variant) => variant.availableQuantity > 0)?.id ?? value.variants[0]?.id ?? null);
      })
      .catch((cause) => {
        if (active) setError(cause instanceof Error ? cause.message : "Unable to load product.");
      });
    return () => { active = false; };
  }, [params.slug]);

  useEffect(() => {
    if (!product || !user?.roles.includes("BUYER")) { let active = true; void Promise.resolve().then(() => { if (active) setWishlisted(false); }); return () => { active = false; }; }
    let active = true;
    void authFetch<WishlistStatus>(`/buyer/wishlist/products/${product.id}/status`)
      .then((value) => { if (active) setWishlisted(value.wishlisted); })
      .catch(() => { if (active) setWishlisted(false); });
    return () => { active = false; };
  }, [authFetch, product, user]);

  useEffect(() => {
    if (!product) return;
    let active = true;
    void Promise.all([getReviewSummary(product.id), getProductReviews(product.id)])
      .then(([summary, rows]) => { if (active) { setReviewSummary(summary); setReviews(rows); } })
      .catch(() => { if (active) { setReviewSummary({ averageRating: 0, reviewCount: 0 }); setReviews([]); } });
    return () => { active = false; };
  }, [product]);

  useEffect(() => {
    if (!product || !user?.roles.includes("BUYER")) { let active = true; void Promise.resolve().then(() => { if (active) { setReviewEligibility(null); setMineReview({ exists: false, review: null }); } }); return () => { active = false; }; }
    let active = true;
    void Promise.all([
      authFetch<ReviewEligibility>(`/buyer/reviews/products/${product.id}/eligibility`),
      authFetch<BuyerReviewMine>(`/buyer/reviews/products/${product.id}/mine`),
    ]).then(([eligibility, mine]) => {
      if (!active) return;
      setReviewEligibility(eligibility); setMineReview(mine);
      if (mine.review) { setReviewRating(mine.review.rating); setReviewText(mine.review.reviewText); }
    }).catch(() => { if (active) setReviewEligibility(null); });
    return () => { active = false; };
  }, [authFetch, product, user]);

  async function refreshReviews() {
    if (!product) return;
    const [summary, rows] = await Promise.all([getReviewSummary(product.id), getProductReviews(product.id)]);
    setReviewSummary(summary); setReviews(rows);
    if (user?.roles.includes("BUYER")) {
      const [eligibility, mine] = await Promise.all([
        authFetch<ReviewEligibility>(`/buyer/reviews/products/${product.id}/eligibility`),
        authFetch<BuyerReviewMine>(`/buyer/reviews/products/${product.id}/mine`),
      ]);
      setReviewEligibility(eligibility); setMineReview(mine);
      if (mine.review) { setReviewRating(mine.review.rating); setReviewText(mine.review.reviewText); }
    }
  }

  async function submitReview(event: FormEvent) {
    event.preventDefault();
    if (!product || !reviewEligibility?.eligible) return;
    setReviewBusy(true); setReviewError(null);
    try {
      await authFetch(`/buyer/reviews/products/${product.id}`, {
        method: mineReview.exists ? "PUT" : "POST",
        body: JSON.stringify({ rating: reviewRating, reviewText: reviewText.trim() }),
      });
      await refreshReviews();
    } catch (cause) { setReviewError(cause instanceof Error ? cause.message : "Unable to save review."); }
    finally { setReviewBusy(false); }
  }

  async function deleteReview() {
    if (!product || !mineReview.exists) return;
    setReviewBusy(true); setReviewError(null);
    try {
      await authFetch(`/buyer/reviews/products/${product.id}`, { method: "DELETE" });
      setMineReview({ exists: false, review: null }); setReviewRating(5); setReviewText("");
      await refreshReviews();
    } catch (cause) { setReviewError(cause instanceof Error ? cause.message : "Unable to delete review."); }
    finally { setReviewBusy(false); }
  }

  async function toggleWishlist() {
    if (!product) return;
    if (!user) { router.push("/login"); return; }
    if (!user.roles.includes("BUYER")) { setCartError("A Buyer role is required to use Wishlist."); return; }
    setWishlistBusy(true); setCartError(null);
    try {
      if (wishlisted) await authFetch(`/buyer/wishlist/products/${product.id}`, { method: "DELETE" });
      else await authFetch(`/buyer/wishlist/products/${product.id}`, { method: "POST" });
      setWishlisted(!wishlisted);
    } catch (cause) { setCartError(cause instanceof Error ? cause.message : "Unable to update wishlist."); }
    finally { setWishlistBusy(false); }
  }

  const selectedVariant = useMemo(
    () => product?.variants.find((variant) => variant.id === selectedVariantId) ?? null,
    [product, selectedVariantId],
  );

  async function handleAddToCart() {
    if (!user) {
      router.push("/login");
      return;
    }
    if (!user.roles.includes("BUYER")) {
      setCartError("A Buyer role is required to add products to cart.");
      return;
    }
    if (!selectedVariant) {
      setCartError("Choose an available product option first.");
      return;
    }
    setAdding(true);
    setAdded(false);
    setCartError(null);
    try {
      await addItem(selectedVariant.id, quantity);
      setAdded(true);
    } catch (cause) {
      setCartError(cause instanceof Error ? cause.message : "Unable to add this product to your cart.");
    } finally {
      setAdding(false);
    }
  }

  function handleContactSeller() {
    if (!user) { router.push("/login"); return; }
    if (!user.roles.includes("BUYER")) { setCartError("A Buyer role is required to contact a seller."); return; }
    setContactError(null);
    setContactOpen(true);
  }

  async function submitInquiry(event: FormEvent) {
    event.preventDefault();
    if (!product || !contactMessage.trim()) return;
    setContactSending(true);
    setContactError(null);
    try {
      const inquiry = await authFetch<{ id: number }>("/buyer/inquiries", { method: "POST", body: JSON.stringify({ productId: product.id, message: contactMessage.trim() }) });
      setContactOpen(false);
      setContactMessage("");
      router.push(`/buyer/inquiries/${inquiry.id}`);
    } catch (cause) {
      setContactError(cause instanceof Error ? cause.message : "Unable to contact seller.");
    } finally {
      setContactSending(false);
    }
  }

  return <div className="min-h-screen bg-background"><Navbar/><main className="page-shell py-8 sm:py-12">
    {error&&<div className="rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    {!product&&!error?<div className="rounded-3xl border bg-white p-10 text-center text-muted-foreground">Loading product...</div>:product&&<>
      <div className="mb-5 text-sm text-muted-foreground"><Link href="/marketplace" className="font-bold text-primary">Marketplace</Link> / {product.categoryName} / {product.name}</div>
      <div className="grid gap-8 lg:grid-cols-[1.05fr_.95fr]">
        <section><div className="aspect-[4/3] overflow-hidden rounded-[2rem] bg-muted"><img src={firstImage(product.imageUrls)} alt={product.name} className="h-full w-full object-cover"/></div>{product.imageUrls.length>1&&<div className="mt-3 grid grid-cols-4 gap-3">{product.imageUrls.slice(1,5).map(url=><div key={url} className="aspect-square overflow-hidden rounded-2xl bg-muted"><img src={url} alt="" className="h-full w-full object-cover"/></div>)}</div>}</section>
        <section>
          <p className="eyebrow">{product.categoryName}</p><h1 className="mt-2 text-3xl font-black tracking-tight text-navy sm:text-4xl">{product.name}</h1><div className="mt-3 flex flex-wrap items-center gap-2"><Stars rating={reviewSummary.averageRating}/><span className="text-sm font-bold text-slate-600">{reviewSummary.reviewCount ? `${reviewSummary.averageRating.toFixed(1)} · ${reviewSummary.reviewCount} review${reviewSummary.reviewCount===1?"":"s"}` : "No reviews yet"}</span></div><p className="mt-4 text-3xl font-black text-navy">{formatKes(selectedVariant?.price ?? product.price)}</p>
          <div className="mt-5 rounded-3xl border bg-surface-soft p-5"><div className="grid grid-cols-2 gap-4"><Info icon={Store} label="Seller" value={product.sellerName}/><Info icon={Boxes} label="Available" value={`${selectedVariant?.availableQuantity ?? product.availableQuantity}`}/><Info icon={CircleDollarSign} label="Agent commission" value={formatKes(product.agentCommission)}/><Info icon={Truck} label="Fulfilment" value={fulfillmentLabels[product.fulfillmentType]}/></div></div>
          <p className="mt-6 leading-8 text-slate-700">{product.description}</p>
          {Object.keys(product.attributes).length>0&&<div className="mt-6"><h2 className="font-black text-navy">Product details</h2><dl className="mt-3 grid gap-2 sm:grid-cols-2">{Object.entries(product.attributes).map(([key,value])=><div key={key} className="rounded-xl border px-3 py-2"><dt className="text-[10px] font-black uppercase tracking-wider text-muted-foreground">{key.replaceAll("_"," ")}</dt><dd className="mt-1 text-sm font-bold text-navy">{value}</dd></div>)}</dl></div>}

          {product.variants.length > 0 && <div className="mt-6"><h2 className="font-black text-navy">Choose option</h2><div className="mt-3 grid gap-2">{product.variants.map((variant)=><VariantChoice key={variant.id} variant={variant} selected={variant.id===selectedVariantId} onSelect={()=>{setSelectedVariantId(variant.id);setQuantity(1);setAdded(false);setCartError(null)}}/>)}</div></div>}

          <div className="mt-6 flex items-center justify-between rounded-2xl border bg-white p-3">
            <div><p className="text-xs font-black uppercase tracking-wider text-muted-foreground">Quantity</p><p className="mt-1 text-xs text-slate-500">{selectedVariant?.availableQuantity ?? 0} available</p></div>
            <div className="flex items-center gap-2"><button type="button" className="icon-button" onClick={()=>setQuantity((value)=>Math.max(1,value-1))} disabled={quantity<=1}><Minus className="size-4"/></button><span className="min-w-8 text-center font-black text-navy">{quantity}</span><button type="button" className="icon-button" onClick={()=>setQuantity((value)=>Math.min(selectedVariant?.availableQuantity ?? 1,value+1))} disabled={!selectedVariant||quantity>=selectedVariant.availableQuantity}><Plus className="size-4"/></button></div>
          </div>

          {cartError&&<div className="mt-4 rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-semibold text-red-700">{cartError}</div>}
          {added&&<div className="mt-4 flex items-center justify-between gap-3 rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm font-bold text-emerald-800"><span className="flex items-center gap-2"><Check className="size-4"/>Added to cart.</span><Link href="/cart" className="underline">View cart</Link></div>}

          <div className="mt-7 grid gap-3 sm:grid-cols-3"><button type="button" onClick={()=>void handleAddToCart()} disabled={adding||authLoading||!selectedVariant||selectedVariant.availableQuantity<1} className="btn btn-primary">{adding?<LoaderCircle className="size-4 animate-spin"/>:<ShoppingCart className="size-4"/>}{!user?"Sign in to buy":selectedVariant?.availableQuantity?"Add to cart":"Out of stock"}</button><button type="button" onClick={()=>void toggleWishlist()} disabled={wishlistBusy||authLoading} className="btn btn-outline">{wishlistBusy?<LoaderCircle className="size-4 animate-spin"/>:<Heart className={`size-4 ${wishlisted?"fill-current":""}`}/>} {wishlisted?"Saved":"Wishlist"}</button><button type="button" onClick={handleContactSeller} className="btn btn-outline"><MessageCircle className="size-4"/>Contact seller</button></div>{user?.roles.includes("BUYER")&&<div className="mt-4"><ReportSafetyDialog entityType="PRODUCT" entityId={product.id} related={{relatedProductId:product.id}} label="Report product or seller"/></div>}
          <div className="mt-5 flex items-center gap-2 rounded-2xl border border-emerald-200 bg-emerald-50 p-4 text-sm font-bold text-emerald-800"><ShieldCheck className="size-5"/>Your cart validates live stock and pricing with NexaMarket before checkout.</div>
        </section>
      </div>
      <section className="mt-10 rounded-[2rem] border bg-white p-5 shadow-sm sm:p-7">
        <div className="flex flex-wrap items-start justify-between gap-4"><div><p className="eyebrow">Verified reviews</p><h2 className="mt-1 text-2xl font-black text-navy">Customer reviews</h2><p className="mt-2 text-sm text-muted-foreground">Only Buyers with a delivered NexaMarket purchase can publish a review.</p></div><div className="text-right"><div className="flex items-center justify-end gap-2"><Stars rating={reviewSummary.averageRating}/><span className="text-2xl font-black text-navy">{reviewSummary.averageRating.toFixed(1)}</span></div><p className="text-xs text-muted-foreground">{reviewSummary.reviewCount} verified review{reviewSummary.reviewCount===1?"":"s"}</p></div></div>
        {user?.roles.includes("BUYER") && <div className="mt-6 rounded-2xl border bg-surface-soft p-4 sm:p-5">{reviewEligibility?.eligible?<form onSubmit={submitReview}><div className="flex flex-wrap items-center justify-between gap-3"><div><p className="font-black text-navy">{mineReview.exists?"Your verified review":"Review your purchase"}</p><p className="text-xs text-muted-foreground">Your review is linked to your delivered purchase.</p></div><StarInput value={reviewRating} onChange={setReviewRating}/></div><textarea className="field-input mt-4 min-h-28 resize-y" minLength={3} maxLength={2000} required value={reviewText} onChange={e=>setReviewText(e.target.value)} placeholder="Tell other Buyers about the product quality, accuracy and fulfilment experience."/>{reviewError&&<div className="mt-3 rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-semibold text-red-700">{reviewError}</div>}<div className="mt-4 flex flex-wrap gap-2"><button className="btn btn-primary" disabled={reviewBusy||reviewText.trim().length<3}>{reviewBusy?<LoaderCircle className="size-4 animate-spin"/>:<Star className="size-4"/>}{mineReview.exists?"Update review":"Publish review"}</button>{mineReview.exists&&<button type="button" className="btn btn-outline text-red-700" disabled={reviewBusy} onClick={()=>void deleteReview()}><Trash2 className="size-4"/>Delete review</button>}</div></form>:<div><p className="font-black text-navy">Verified purchase required</p><p className="mt-1 text-sm text-muted-foreground">{reviewEligibility?.message??"Buyers can review this product after its Seller order is delivered."}</p></div>}</div>}
        <div className="mt-6 space-y-4">{reviews.length?reviews.map(review=><article key={review.id} className="rounded-2xl border p-4 sm:p-5"><div className="flex flex-wrap items-start justify-between gap-3"><div><p className="font-black text-navy">{review.reviewerName}</p><div className="mt-1 flex items-center gap-2"><Stars rating={review.rating}/>{review.verifiedPurchase&&<span className="rounded-full bg-emerald-50 px-2 py-1 text-[10px] font-black uppercase tracking-wide text-emerald-700">Verified purchase</span>}</div></div><time className="text-xs text-muted-foreground">{new Date(review.updatedAt||review.createdAt).toLocaleDateString()}</time></div><p className="mt-3 whitespace-pre-wrap text-sm leading-6 text-slate-700">{review.reviewText}</p></article>):<div className="rounded-2xl border border-dashed p-8 text-center text-sm text-muted-foreground">No verified reviews yet. Delivered Buyers can be the first to review this product.</div>}</div>
      </section>
    </>}
  </main><Footer/>{contactOpen && product && <div className="fixed inset-0 z-[80] grid place-items-center bg-slate-950/45 p-4" onMouseDown={(event)=>{if(event.target===event.currentTarget)setContactOpen(false)}}><div className="w-full max-w-lg rounded-[2rem] border bg-white p-6 shadow-2xl sm:p-7"><div className="flex items-start justify-between gap-4"><div><p className="eyebrow">Contact seller</p><h2 className="mt-1 text-2xl font-black text-navy">Ask {product.sellerName}</h2><p className="mt-2 text-sm text-muted-foreground">Your inquiry stays inside NexaMarket so both sides have a clear conversation history.</p></div><button type="button" onClick={()=>setContactOpen(false)} className="icon-button"><X className="size-4"/></button></div><div className="mt-5 rounded-2xl bg-surface-soft p-4"><p className="text-xs font-black uppercase tracking-wider text-muted-foreground">Product</p><p className="mt-1 font-black text-navy">{product.name}</p></div><form onSubmit={submitInquiry} className="mt-5"><label className="text-xs font-black uppercase tracking-wider text-muted-foreground">Your message</label><textarea autoFocus value={contactMessage} onChange={(event)=>setContactMessage(event.target.value)} rows={5} minLength={5} maxLength={2000} required placeholder="Example: Is this item still available, and can you tell me more about the warranty?" className="field-input resize-y"/>{contactError&&<div className="mt-3 rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-semibold text-red-700">{contactError}</div>}<div className="mt-5 flex justify-end gap-2"><button type="button" onClick={()=>setContactOpen(false)} className="btn btn-outline">Cancel</button><button type="submit" disabled={contactSending||contactMessage.trim().length<5} className="btn btn-primary">{contactSending?<LoaderCircle className="size-4 animate-spin"/>:<Send className="size-4"/>}{contactSending?"Sending…":"Send inquiry"}</button></div></form></div></div>}</div>;
}

function VariantChoice({variant,selected,onSelect}:{variant:PublicVariant;selected:boolean;onSelect:()=>void}) {
  return <button type="button" onClick={onSelect} disabled={variant.availableQuantity<1} className={`flex items-center justify-between gap-4 rounded-2xl border p-4 text-left transition ${selected?"border-primary bg-primary/5 ring-2 ring-primary/10":"bg-white hover:border-primary/30"} ${variant.availableQuantity<1?"cursor-not-allowed opacity-50":""}`}><div><p className="font-black text-navy">{variant.name}</p><p className="mt-1 text-xs text-muted-foreground">SKU {variant.sku}</p>{Object.keys(variant.attributes).length>0&&<p className="mt-2 text-xs font-semibold text-slate-600">{Object.entries(variant.attributes).map(([key,value])=>`${key}: ${value}`).join(" · ")}</p>}</div><div className="text-right"><p className="font-black text-primary">{formatKes(variant.price)}</p><p className="mt-1 text-xs text-muted-foreground">{variant.availableQuantity} available</p></div></button>;
}

function Info({icon:Icon,label,value}:{icon:typeof Store;label:string;value:string}){return <div><Icon className="size-4 text-primary"/><p className="mt-2 text-[10px] font-black uppercase tracking-wider text-muted-foreground">{label}</p><p className="mt-1 text-sm font-bold text-navy">{value}</p></div>}

function Stars({rating}:{rating:number}){return <div className="flex items-center gap-0.5" aria-label={`${rating.toFixed(1)} out of 5 stars`}>{[1,2,3,4,5].map(n=><Star key={n} className={`size-4 ${n<=Math.round(rating)?"fill-amber-400 text-amber-400":"text-slate-300"}`}/>)}</div>}

function StarInput({value,onChange}:{value:number;onChange:(value:number)=>void}){return <div className="flex items-center gap-1" role="radiogroup" aria-label="Review rating">{[1,2,3,4,5].map(n=><button key={n} type="button" role="radio" aria-checked={value===n} aria-label={`${n} star${n===1?"":"s"}`} onClick={()=>onChange(n)} className="rounded-lg p-1 focus:outline-none focus:ring-2 focus:ring-primary"><Star className={`size-6 ${n<=value?"fill-amber-400 text-amber-400":"text-slate-300"}`}/></button>)}</div>}
