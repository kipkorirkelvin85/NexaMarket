"use client";
/* eslint-disable @next/next/no-img-element */

import { useCallback, useEffect, useState } from "react";
import { ArrowDown, ArrowUp, ImagePlus, LoaderCircle, Star, Trash2 } from "lucide-react";
import { useAuth } from "@/components/auth/auth-provider";
import { formatBytes, ProductMedia } from "@/lib/media";

export function ProductMediaManager({ productId }: { productId: number }) {
  const { authFetch } = useAuth();
  const [media, setMedia] = useState<ProductMedia[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setMedia(await authFetch<ProductMedia[]>(`/seller/products/${productId}/media`));
      setError(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to load product images.");
    }
  }, [authFetch, productId]);

  useEffect(() => { void Promise.resolve().then(load); }, [load]);

  async function upload(files: FileList | null) {
    if (!files || files.length === 0) return;
    setBusy(true); setError(null);
    try {
      const form = new FormData();
      Array.from(files).forEach((file) => form.append("files", file));
      setMedia(await authFetch<ProductMedia[]>(`/seller/products/${productId}/media`, { method: "POST", body: form }));
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to upload product images.");
    } finally { setBusy(false); }
  }

  async function setPrimary(imageId: number) {
    setBusy(true); setError(null);
    try { setMedia(await authFetch<ProductMedia[]>(`/seller/products/${productId}/media/${imageId}/primary`, { method: "POST" })); }
    catch (err) { setError(err instanceof Error ? err.message : "Unable to set primary image."); }
    finally { setBusy(false); }
  }

  async function remove(imageId: number) {
    if (!window.confirm("Remove this product image?")) return;
    setBusy(true); setError(null);
    try { await authFetch(`/seller/products/${productId}/media/${imageId}`, { method: "DELETE" }); await load(); }
    catch (err) { setError(err instanceof Error ? err.message : "Unable to remove product image."); }
    finally { setBusy(false); }
  }

  async function move(index: number, direction: -1 | 1) {
    const target = index + direction;
    if (target < 0 || target >= media.length) return;
    const reordered = [...media];
    [reordered[index], reordered[target]] = [reordered[target], reordered[index]];
    setBusy(true); setError(null);
    try {
      setMedia(await authFetch<ProductMedia[]>(`/seller/products/${productId}/media/order`, {
        method: "PUT", body: JSON.stringify({ imageIds: reordered.map((item) => item.id) }),
      }));
    } catch (err) { setError(err instanceof Error ? err.message : "Unable to reorder product images."); }
    finally { setBusy(false); }
  }

  return <section className="mt-5 rounded-3xl border bg-white p-6">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <div><h2 className="text-lg font-black text-navy">Product media</h2><p className="mt-1 text-sm text-muted-foreground">Upload JPEG/PNG product photos, choose the primary image, and control their order.</p></div>
      <label className="btn btn-primary cursor-pointer">{busy?<LoaderCircle className="size-4 animate-spin"/>:<ImagePlus className="size-4"/>}Upload photos<input className="hidden" type="file" accept="image/jpeg,image/png" multiple disabled={busy} onChange={(e)=>{void upload(e.target.files);e.currentTarget.value="";}}/></label>
    </div>
    {error&&<div className="mt-4 rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-semibold text-red-700">{error}</div>}
    {media.length===0?<div className="mt-5 rounded-2xl border border-dashed p-8 text-center text-sm text-muted-foreground">No product images yet. Upload at least one image before publishing.</div>:<div className="mt-5 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{media.map((image,index)=><article key={image.id} className="overflow-hidden rounded-2xl border bg-white"><div className="relative aspect-square bg-muted"><img src={image.imageUrl} alt={image.originalFilename||"Product image"} className="h-full w-full object-cover"/>{image.primaryImage&&<span className="absolute left-2 top-2 rounded-full bg-navy px-2 py-1 text-[10px] font-black text-white">PRIMARY</span>}</div><div className="p-3"><p className="truncate text-xs font-bold text-navy">{image.originalFilename||"External image"}</p><p className="mt-1 text-[10px] text-muted-foreground">{image.uploaded?`${formatBytes(image.fileSize)} · Uploaded`:`External URL`}</p><div className="mt-3 flex flex-wrap gap-1"><button type="button" disabled={busy||image.primaryImage} onClick={()=>void setPrimary(image.id)} className="icon-button" title="Set primary"><Star className="size-3.5"/></button><button type="button" disabled={busy||index===0} onClick={()=>void move(index,-1)} className="icon-button" title="Move up"><ArrowUp className="size-3.5"/></button><button type="button" disabled={busy||index===media.length-1} onClick={()=>void move(index,1)} className="icon-button" title="Move down"><ArrowDown className="size-3.5"/></button><button type="button" disabled={busy} onClick={()=>void remove(image.id)} className="icon-button text-red-600" title="Remove"><Trash2 className="size-3.5"/></button></div></div></article>)}</div>}
  </section>;
}
