"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import { BadgeCheck, LoaderCircle, Percent, Settings } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard, SectionCard } from "@/components/dashboard/dashboard-ui";
import { adminNav } from "@/components/admin/admin-nav";
import type { PlatformFeeSetting } from "@/lib/finance";

export default function AdminSettingsPage() {
  const { authFetch } = useAuth();
  const [setting, setSetting] = useState<PlatformFeeSetting | null>(null);
  const [feePercent, setFeePercent] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [saved, setSaved] = useState(false);

  const load = useCallback(async () => {
    setLoading(true); setError(null);
    try { const value = await authFetch<PlatformFeeSetting>("/admin/finance/platform-fee"); setSetting(value); setFeePercent(String(value.feePercent)); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to load marketplace settings."); }
    finally { setLoading(false); }
  }, [authFetch]);

  useEffect(() => { void Promise.resolve().then(load); }, [load]);

  async function save(event: FormEvent) {
    event.preventDefault(); setSaving(true); setError(null); setSaved(false);
    try {
      const value = await authFetch<PlatformFeeSetting>("/admin/finance/platform-fee", { method: "PUT", body: JSON.stringify({ feePercent: Number(feePercent) }) });
      setSetting(value); setFeePercent(String(value.feePercent)); setSaved(true);
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to update the platform fee."); }
    finally { setSaving(false); }
  }

  return <RouteGuard roles={["ADMIN"]}><DashboardShell title="Marketplace settings" subtitle="Manage implemented platform-wide commercial rules." nav={adminNav}>
    {error && <div className="error-state mb-5">{error}</div>}
    {saved && <div className="mb-5 flex items-center gap-2 rounded-2xl border border-emerald-200 bg-emerald-50 p-4 text-sm font-bold text-emerald-800"><BadgeCheck className="size-5"/>Platform fee updated. The change is recorded in Admin audit logs.</div>}
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4"><MetricCard icon={Settings} label="Configuration areas" value="1 active" supportingText="Only implemented settings are shown."/><MetricCard icon={Percent} label="Current platform fee" value={setting ? `${setting.feePercent}%` : "—"} variant="accent"/></div>
    <SectionCard className="mt-6 max-w-3xl" title="Platform fee" description="Applied by the existing financial engine when Seller-order amounts are calculated." variant="accent">
      {loading ? <div className="flex items-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-4 animate-spin"/>Loading platform fee...</div> : <form onSubmit={save} className="max-w-md"><label className="field-label">Fee percentage<div className="relative mt-2"><input type="number" min="0" max="100" step="0.01" required className="field-input mt-0 pr-10" value={feePercent} onChange={(event) => { setFeePercent(event.target.value); setSaved(false); }}/><Percent className="pointer-events-none absolute right-3 top-3.5 size-4 text-muted-foreground"/></div></label><p className="mt-3 text-xs leading-5 text-muted-foreground">This uses the existing audited platform-fee configuration. It does not retroactively rewrite historical order snapshots.</p><button type="submit" className="btn btn-primary mt-5" disabled={saving || feePercent === ""}>{saving ? <LoaderCircle className="size-4 animate-spin"/> : <Settings className="size-4"/>}{saving ? "Saving..." : "Save platform fee"}</button></form>}
    </SectionCard>
  </DashboardShell></RouteGuard>;
}
