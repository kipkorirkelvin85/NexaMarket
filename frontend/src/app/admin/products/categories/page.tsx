"use client";

import Link from "next/link";
import { FormEvent, useCallback, useEffect, useState } from "react";
import { ArrowLeft, LoaderCircle, Plus, RefreshCw } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { SectionCard } from "@/components/dashboard/dashboard-ui";
import { adminNav } from "@/components/admin/admin-nav";
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableEmptyState, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";
import {
  createGovernanceAttribute, createGovernanceCategory, fetchGovernanceCategories,
  setAttributeStatus, setCategoryStatus, updateGovernanceAttribute, updateGovernanceCategory,
  type CategoryAttribute, type GovernanceCategory,
} from "@/lib/product-governance";

export default function CategoryGovernancePage() {
  const { authFetch } = useAuth();
  const [rows, setRows] = useState<GovernanceCategory[]>([]);
  const [selected, setSelected] = useState<GovernanceCategory | null>(null);
  const [editingCategory, setEditingCategory] = useState<GovernanceCategory | "new" | null>(null);
  const [editingAttribute, setEditingAttribute] = useState<CategoryAttribute | "new" | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState("");

  const load = useCallback(async () => {
    setLoading(true); setError(null);
    try {
      const query = new URLSearchParams({ size: "100" });
      if (search.trim()) query.set("search", search.trim());
      const data = await fetchGovernanceCategories(authFetch, query.toString());
      setRows(data.content);
      setSelected((current) => current ? data.content.find((row) => row.id === current.id) ?? null : null);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to load category governance.");
    } finally { setLoading(false); }
  }, [authFetch, search]);

  useEffect(() => { void Promise.resolve().then(load); }, [load]);

  function replace(updated: GovernanceCategory) {
    setRows((current) => current.map((row) => row.id === updated.id ? updated : row));
    setSelected(updated);
  }

  async function toggleCategory(category: GovernanceCategory) {
    const note = window.prompt(`${category.active ? "Deactivate" : "Activate"} ${category.name}. Enter an audit note:`);
    if (!note) return;
    try { replace(await setCategoryStatus(authFetch, category.id, !category.active, note)); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to update category."); }
  }

  async function toggleAttribute(attribute: CategoryAttribute) {
    if (!selected) return;
    const note = window.prompt(`${attribute.active ? "Deactivate" : "Activate"} ${attribute.label}. Enter an audit note:`);
    if (!note) return;
    try { replace(await setAttributeStatus(authFetch, selected.id, attribute.id, !attribute.active, note)); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to update attribute."); }
  }

  return <RouteGuard roles={["ADMIN"]}><DashboardShell title="Categories & Attributes" subtitle="Govern catalog taxonomy without deleting historical product data." nav={adminNav}>
    <Link href="/admin/products" className="mb-5 inline-flex items-center gap-2 text-sm font-black text-primary"><ArrowLeft className="size-4" />Back to Product Governance</Link>
    {error && <div className="error-state mb-5">{error}</div>}
    <div className="grid gap-6 xl:grid-cols-[.85fr_1.15fr]">
      <SectionCard title="Categories" description="Inactive categories disappear from public navigation and cannot be assigned to new products." action={<button className="btn btn-primary" onClick={() => setEditingCategory("new")}><Plus className="size-4" />New category</button>}>
        <div className="flex gap-2"><input className="field-input" placeholder="Search categories" value={search} onChange={(event) => setSearch(event.target.value)} /><button className="icon-button" onClick={() => void load()} aria-label="Refresh categories"><RefreshCw className="size-4" /></button></div>
        {loading ? <div className="flex min-h-40 items-center justify-center"><LoaderCircle className="size-5 animate-spin" /></div> : <ResponsiveTableWrapper className="mt-4"><OperationalTable className="min-w-[620px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Name</TableHeader><TableHeader>Slug / parent</TableHeader><TableHeader>Products</TableHeader><TableHeader>Status</TableHeader><TableHeader className="text-right">Actions</TableHeader></TableRow></TableHead><TableBody>{!rows.length?<TableEmptyState colSpan={5}>No categories match this search.</TableEmptyState>:rows.map(category=><TableRow key={category.id} className={selected?.id===category.id?"bg-green-50/40":""}><TableCell><button className="font-black text-navy hover:text-primary focus-visible:outline-2 focus-visible:outline-primary" onClick={()=>setSelected(category)}>{category.name}</button></TableCell><TableCell><span className="text-xs text-muted-foreground">/{category.slug}</span><span className="block text-xs">{category.parentName??"Top level"}</span></TableCell><TableCell>{category.productCount}</TableCell><TableCell><State active={category.active}/></TableCell><TableCell><div className="flex justify-end gap-2"><button className="btn btn-outline text-xs" onClick={()=>setEditingCategory(category)}>Edit</button><button className="btn btn-outline text-xs" onClick={()=>void toggleCategory(category)}>{category.active?"Deactivate":"Activate"}</button></div></TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper>}
      </SectionCard>
      <SectionCard title={selected?.name ?? "Category attributes"} description="Deactivate definitions instead of deleting values referenced by historical products." action={selected ? <button className="btn btn-primary" onClick={() => setEditingAttribute("new")}><Plus className="size-4" />Add attribute</button> : undefined}>
        {!selected ? <div className="empty-state">Select a category to inspect its attributes.</div> : <ResponsiveTableWrapper><OperationalTable className="min-w-[720px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Label</TableHeader><TableHeader>Key</TableHeader><TableHeader>Type</TableHeader><TableHeader>Required</TableHeader><TableHeader>Filterable</TableHeader><TableHeader>Status</TableHeader><TableHeader className="text-right">Actions</TableHeader></TableRow></TableHead><TableBody>{!selected.attributes.length?<TableEmptyState colSpan={7}>No attributes configured for this category.</TableEmptyState>:selected.attributes.map(attribute=><TableRow key={attribute.id}><TableCell className="data-table-key">{attribute.label}</TableCell><TableCell className="font-mono text-xs">{attribute.key}</TableCell><TableCell>{attribute.type}</TableCell><TableCell>{attribute.required?"Yes":"No"}</TableCell><TableCell>{attribute.filterable?"Yes":"No"}</TableCell><TableCell><State active={attribute.active}/></TableCell><TableCell><div className="flex justify-end gap-2"><button className="btn btn-outline text-xs" onClick={()=>setEditingAttribute(attribute)}>Edit</button><button className="btn btn-outline text-xs" onClick={()=>void toggleAttribute(attribute)}>{attribute.active?"Deactivate":"Activate"}</button></div></TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper>}
      </SectionCard>
    </div>
    {editingCategory && <CategoryDialog current={editingCategory === "new" ? null : editingCategory} categories={rows} close={() => setEditingCategory(null)} save={async (body) => { const updated = editingCategory === "new" ? await createGovernanceCategory(authFetch, body) : await updateGovernanceCategory(authFetch, editingCategory.id, body); setEditingCategory(null); replace(updated); if (!rows.some((row) => row.id === updated.id)) await load(); }} />}
    {editingAttribute && selected && <AttributeDialog current={editingAttribute === "new" ? null : editingAttribute} close={() => setEditingAttribute(null)} save={async (body) => { replace(editingAttribute === "new" ? await createGovernanceAttribute(authFetch, selected.id, body) : await updateGovernanceAttribute(authFetch, selected.id, editingAttribute.id, body)); setEditingAttribute(null); }} />}
  </DashboardShell></RouteGuard>;
}

function State({ active }: { active: boolean }) { return <span className={`status-pill ${active ? "bg-green-100 text-green-800" : "bg-slate-200 text-slate-700"}`}>{active ? "ACTIVE" : "INACTIVE"}</span>; }

function CategoryDialog({ current, categories, close, save }: { current: GovernanceCategory | null; categories: GovernanceCategory[]; close: () => void; save: (body: Record<string, unknown>) => Promise<void> }) {
  const [name, setName] = useState(current?.name ?? ""); const [slug, setSlug] = useState(current?.slug ?? ""); const [description, setDescription] = useState(current?.description ?? ""); const [parent, setParent] = useState(current?.parentId?.toString() ?? ""); const [busy, setBusy] = useState(false); const [error, setError] = useState<string | null>(null);
  async function submit(event: FormEvent) { event.preventDefault(); setBusy(true); try { await save({ name, slug, description, parentId: parent ? Number(parent) : null, displayOrder: current?.displayOrder ?? 0, active: current?.active ?? true }); } catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to save category."); setBusy(false); } }
  return <Modal title={current ? "Edit category" : "Create category"} close={close}><form onSubmit={submit} className="space-y-4">{error && <p className="text-sm text-red-700">{error}</p>}<label className="field-label">Name<input autoFocus className="field-input" required value={name} onChange={(event) => setName(event.target.value)} /></label><label className="field-label">Slug<input className="field-input" required pattern="[a-z0-9]+(?:-[a-z0-9]+)*" value={slug} onChange={(event) => setSlug(event.target.value)} /></label><label className="field-label">Parent<select className="field-input" value={parent} onChange={(event) => setParent(event.target.value)}><option value="">None</option>{categories.filter((category) => category.id !== current?.id).map((category) => <option value={category.id} key={category.id}>{category.name}</option>)}</select></label><label className="field-label">Description<textarea className="field-input" value={description} onChange={(event) => setDescription(event.target.value)} /></label><Actions busy={busy} close={close} label="Save category" /></form></Modal>;
}

function AttributeDialog({ current, close, save }: { current: CategoryAttribute | null; close: () => void; save: (body: Record<string, unknown>) => Promise<void> }) {
  const [key, setKey] = useState(current?.key ?? ""); const [label, setLabel] = useState(current?.label ?? ""); const [type, setType] = useState<CategoryAttribute["type"]>(current?.type ?? "TEXT"); const [required, setRequired] = useState(current?.required ?? false); const [filterable, setFilterable] = useState(current?.filterable ?? false); const [options, setOptions] = useState(current?.optionsJson ?? ""); const [busy, setBusy] = useState(false); const [error, setError] = useState<string | null>(null);
  async function submit(event: FormEvent) { event.preventDefault(); setBusy(true); try { await save({ key, label, type, required, filterable, active: current?.active ?? true, optionsJson: options || null, displayOrder: current?.displayOrder ?? 0 }); } catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to save attribute."); setBusy(false); } }
  return <Modal title={current ? "Edit attribute" : "Add attribute"} close={close}><form onSubmit={submit} className="space-y-4">{error && <p className="text-sm text-red-700">{error}</p>}<label className="field-label">Key<input autoFocus className="field-input" required pattern="[a-z][a-z0-9_]*" value={key} onChange={(event) => setKey(event.target.value)} /></label><label className="field-label">Label<input className="field-input" required value={label} onChange={(event) => setLabel(event.target.value)} /></label><label className="field-label">Type<select className="field-input" value={type} onChange={(event) => setType(event.target.value as CategoryAttribute["type"])}>{["TEXT", "NUMBER", "BOOLEAN", "SELECT"].map((value) => <option key={value}>{value}</option>)}</select></label>{type === "SELECT" && <label className="field-label">Options JSON<textarea className="field-input" value={options} onChange={(event) => setOptions(event.target.value)} placeholder='["Red","Blue"]' /></label>}<div className="flex gap-5"><label className="flex items-center gap-2 text-sm font-bold"><input type="checkbox" checked={required} onChange={(event) => setRequired(event.target.checked)} />Required</label><label className="flex items-center gap-2 text-sm font-bold"><input type="checkbox" checked={filterable} onChange={(event) => setFilterable(event.target.checked)} />Filterable</label></div><Actions busy={busy} close={close} label="Save attribute" /></form></Modal>;
}

function Modal({ title, close, children }: { title: string; close: () => void; children: React.ReactNode }) { return <div className="fixed inset-0 z-50 grid place-items-center bg-navy/60 p-4" role="dialog" aria-modal="true" aria-label={title} onKeyDown={(event) => { if (event.key === "Escape") close(); }}><div className="w-full max-w-lg rounded-3xl bg-white p-6"><h2 className="mb-5 text-xl font-black text-navy">{title}</h2>{children}</div></div>; }
function Actions({ busy, close, label }: { busy: boolean; close: () => void; label: string }) { return <div className="flex justify-end gap-2"><button type="button" className="btn btn-outline" onClick={close}>Cancel</button><button className="btn btn-primary" disabled={busy}>{busy && <LoaderCircle className="size-4 animate-spin" />}{label}</button></div>; }
