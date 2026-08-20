"use client";

import { FormEvent, useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { ImagePlus, LoaderCircle, Plus, Trash2, X } from "lucide-react";
import { useAuth } from "@/components/auth/auth-provider";
import { CatalogCategory, FulfillmentType, fulfillmentLabels, getCategories, ProductInput, SellerProduct } from "@/lib/catalog";
import { ProductMedia } from "@/lib/media";

type Props = { product?: SellerProduct };

export function ProductForm({ product }: Props) {
  const router = useRouter();
  const { authFetch } = useAuth();
  const [categories, setCategories] = useState<CatalogCategory[]>([]);
  const [categoryId, setCategoryId] = useState(product?.categoryId ?? 0);
  const [name, setName] = useState(product?.name ?? "");
  const [description, setDescription] = useState(product?.description ?? "");
  const [price, setPrice] = useState(product?.price?.toString() ?? "");
  const [commission, setCommission] = useState(product?.agentCommission?.toString() ?? "0");
  const [fulfillmentType, setFulfillmentType] = useState<FulfillmentType>(product?.fulfillmentType ?? "STANDARD_DELIVERY");
  const [imageUrls, setImageUrls] = useState<string[]>(product?.imageUrls?.length ? product.imageUrls : [""]);
  const [uploadFiles, setUploadFiles] = useState<File[]>([]);
  const [attributes, setAttributes] = useState<Record<string, string>>(product?.attributes ?? {});
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    void getCategories().then((data) => {
      if (!active) return;
      const selectable = data.filter((c) => c.active);
      if (product && !selectable.some((c) => c.id === product.categoryId)) selectable.push({ id: product.categoryId, parentId: null, name: `${product.categoryName} (inactive; retained)`, slug: "inactive-existing-category", description: "Existing product category", displayOrder: Number.MAX_SAFE_INTEGER, active: false, attributes: [] });
      setCategories(selectable);
      if (!categoryId && data.length) setCategoryId(data[0].id);
    }).catch((err) => { if (active) setError(err instanceof Error ? err.message : "Unable to load categories."); });
    return () => { active = false; };
  }, [categoryId, product]);

  const selectedCategory = useMemo(() => categories.find((c) => c.id === categoryId), [categories, categoryId]);

  function updateImage(index: number, value: string) {
    setImageUrls((items) => items.map((item, i) => i === index ? value : item));
  }

  function addFiles(files: FileList | null) {
    if (!files) return;
    const selected = Array.from(files);
    const invalid = selected.find((file) => !["image/jpeg", "image/png"].includes(file.type) || file.size > 5 * 1024 * 1024);
    if (invalid) {
      setError("Upload JPEG or PNG images only, up to 5 MB each.");
      return;
    }
    setUploadFiles((current) => [...current, ...selected].slice(0, 8));
  }

  async function uploadSelected(productId: number) {
    if (uploadFiles.length === 0) return;
    const form = new FormData();
    uploadFiles.forEach((file) => form.append("files", file));
    await authFetch<ProductMedia[]>(`/seller/products/${productId}/media`, { method: "POST", body: form });
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    const payload: ProductInput = {
      categoryId,
      name: name.trim(),
      description: description.trim(),
      price: Number(price),
      agentCommission: Number(commission),
      fulfillmentType,
      imageUrls: imageUrls.map((v) => v.trim()).filter(Boolean),
      attributes,
    };
    try {
      const saved = await authFetch<SellerProduct>(product ? `/seller/products/${product.id}` : "/seller/products", {
        method: product ? "PUT" : "POST",
        body: JSON.stringify(payload),
      });
      await uploadSelected(saved.id);
      router.push(`/seller/products/${saved.id}`);
      router.refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to save product.");
    } finally {
      setBusy(false);
    }
  }

  return <form onSubmit={submit} className="space-y-6">
    {error && <div className="rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}
    <section className="rounded-3xl border bg-white p-6">
      <h2 className="text-lg font-black text-navy">Product information</h2>
      <div className="mt-5 grid gap-5 md:grid-cols-2">
        <label className="field-label md:col-span-2">Product name<input className="field-input" value={name} onChange={(e)=>setName(e.target.value)} required maxLength={180}/></label>
        <label className="field-label">Category<select className="field-input" value={categoryId} onChange={(e)=>{setCategoryId(Number(e.target.value));setAttributes({});}} required>{categories.map((c)=><option key={c.id} value={c.id}>{c.name}</option>)}</select></label>
        <label className="field-label">Fulfilment<select className="field-input" value={fulfillmentType} onChange={(e)=>setFulfillmentType(e.target.value as FulfillmentType)}>{Object.entries(fulfillmentLabels).map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label>
        <label className="field-label">Price (KSh)<input className="field-input" type="number" min="0.01" step="0.01" value={price} onChange={(e)=>setPrice(e.target.value)} required/></label>
        <label className="field-label">Agent commission (KSh)<input className="field-input" type="number" min="0" step="0.01" value={commission} onChange={(e)=>setCommission(e.target.value)} required/></label>
        <label className="field-label md:col-span-2">Description<textarea className="field-input min-h-32 resize-y" value={description} onChange={(e)=>setDescription(e.target.value)} required maxLength={10000}/></label>
      </div>
    </section>

    <section className="rounded-3xl border bg-white p-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div><h2 className="text-lg font-black text-navy">Product images</h2><p className="mt-1 text-sm text-muted-foreground">Upload real product photos from your computer. JPEG/PNG, up to 5 MB each and 8 images per product.</p></div>
        <label className="btn btn-primary cursor-pointer"><ImagePlus className="size-4"/>Choose photos<input className="hidden" type="file" accept="image/jpeg,image/png" multiple onChange={(e)=>{addFiles(e.target.files);e.currentTarget.value="";}}/></label>
      </div>
      {uploadFiles.length>0&&<div className="mt-5 grid gap-2 sm:grid-cols-2">{uploadFiles.map((file,index)=><div key={`${file.name}-${index}`} className="flex items-center justify-between gap-3 rounded-xl bg-surface-soft px-3 py-2 text-sm"><span className="truncate font-semibold text-navy">{file.name}</span><button type="button" onClick={()=>setUploadFiles((items)=>items.filter((_,i)=>i!==index))} className="text-muted-foreground hover:text-red-600"><X className="size-4"/></button></div>)}</div>}

      <div className="mt-6 border-t pt-5">
        <div className="flex items-center justify-between"><div><p className="text-sm font-black text-navy">External image URLs</p><p className="mt-1 text-xs text-muted-foreground">Optional. Keep this for externally hosted images while we migrate products to uploaded media.</p></div><button type="button" className="btn btn-outline" onClick={()=>setImageUrls((v)=>[...v,""])}><Plus className="size-4"/>Add URL</button></div>
        <div className="mt-4 space-y-3">{imageUrls.map((url,index)=><div key={index} className="flex gap-2"><input className="field-input" placeholder="https://..." value={url} onChange={(e)=>updateImage(index,e.target.value)}/>{imageUrls.length>1&&<button type="button" className="icon-button shrink-0" onClick={()=>setImageUrls((v)=>v.filter((_,i)=>i!==index))}><Trash2 className="size-4"/></button>}</div>)}</div>
      </div>
    </section>

    {selectedCategory && selectedCategory.attributes.length > 0 && <section className="rounded-3xl border bg-white p-6"><h2 className="text-lg font-black text-navy">{selectedCategory.name} details</h2><p className="mt-1 text-sm text-muted-foreground">These fields come from the category schema configured by NexaMarket.</p><div className="mt-5 grid gap-5 md:grid-cols-2">{selectedCategory.attributes.map((attribute)=><label key={attribute.id} className="field-label">{attribute.label}{attribute.required&&<span className="text-red-500"> *</span>}<input className="field-input" type={attribute.type==="NUMBER"?"number":"text"} required={attribute.required} value={attributes[attribute.key]??""} onChange={(e)=>setAttributes((v)=>({...v,[attribute.key]:e.target.value}))}/></label>)}</div></section>}

    <div className="flex justify-end"><button className="btn btn-primary min-w-40" disabled={busy}>{busy&&<LoaderCircle className="size-4 animate-spin"/>}{product?"Save changes":"Create draft product"}</button></div>
  </form>;
}
