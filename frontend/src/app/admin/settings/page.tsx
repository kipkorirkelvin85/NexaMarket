"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import { BadgeCheck, LoaderCircle, Percent, Settings, ShieldCheck, Store, Users, PackagePlus, ShoppingCart, Headphones } from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard, SectionCard } from "@/components/dashboard/dashboard-ui";
import { adminNav } from "@/components/admin/admin-nav";
import type { PlatformFeeSetting } from "@/lib/finance";
import type { MarketplaceSettings } from "@/lib/marketplace-settings";

const emptySettings: MarketplaceSettings = {
  minimumAgentPayout: 0,
  referralAttributionDays: 30,
  referralAttributionModel: "MOST_RECENT_VALID",
  orderingEnabled: true,
  sellerRegistrationEnabled: true,
  agentRegistrationEnabled: true,
  productSubmissionsEnabled: true,
  maintenanceMode: false,
  supportEmail: null,
  supportPhone: null,
  buyerSupportMessage: null,
  updatedAt: "",
};

export default function AdminSettingsPage() {
  const { authFetch } = useAuth();
  const [fee, setFee] = useState<PlatformFeeSetting | null>(null);
  const [feePercent, setFeePercent] = useState("");
  const [settings, setSettings] = useState<MarketplaceSettings>(emptySettings);
  const [loading, setLoading] = useState(true);
  const [savingFee, setSavingFee] = useState(false);
  const [savingSettings, setSavingSettings] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [saved, setSaved] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true); setError(null);
    try {
      const [feeValue, marketplace] = await Promise.all([
        authFetch<PlatformFeeSetting>("/admin/finance/platform-fee"),
        authFetch<MarketplaceSettings>("/admin/settings/marketplace"),
      ]);
      setFee(feeValue); setFeePercent(String(feeValue.feePercent)); setSettings(marketplace);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to load marketplace settings.");
    } finally { setLoading(false); }
  }, [authFetch]);

  useEffect(() => { void Promise.resolve().then(load); }, [load]);

  async function saveFee(event: FormEvent) {
    event.preventDefault(); setSavingFee(true); setError(null); setSaved(null);
    try {
      const value = await authFetch<PlatformFeeSetting>("/admin/finance/platform-fee", { method: "PUT", body: JSON.stringify({ feePercent: Number(feePercent) }) });
      setFee(value); setFeePercent(String(value.feePercent)); setSaved("Platform fee updated and audited.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to update the platform fee."); }
    finally { setSavingFee(false); }
  }

  async function persistMarketplace() {
    setSavingSettings(true); setError(null); setSaved(null);
    try {
      const value = await authFetch<MarketplaceSettings>("/admin/settings/marketplace", {
        method: "PUT",
        body: JSON.stringify({
          minimumAgentPayout: Number(settings.minimumAgentPayout),
          referralAttributionDays: Number(settings.referralAttributionDays),
          referralAttributionModel: settings.referralAttributionModel,
          orderingEnabled: settings.orderingEnabled,
          sellerRegistrationEnabled: settings.sellerRegistrationEnabled,
          agentRegistrationEnabled: settings.agentRegistrationEnabled,
          productSubmissionsEnabled: settings.productSubmissionsEnabled,
          maintenanceMode: settings.maintenanceMode,
          supportEmail: settings.supportEmail || null,
          supportPhone: settings.supportPhone || null,
          buyerSupportMessage: settings.buyerSupportMessage || null,
        }),
      });
      setSettings(value); setSaved("Marketplace settings updated and audited.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to update marketplace settings."); }
    finally { setSavingSettings(false); }
  }

  async function saveMarketplace(event: FormEvent) { event.preventDefault(); await persistMarketplace(); }

  const update = <K extends keyof MarketplaceSettings>(key: K, value: MarketplaceSettings[K]) => setSettings(current => ({ ...current, [key]: value }));

  return <RouteGuard roles={["ADMIN"]}><DashboardShell title="Marketplace settings" subtitle="Control commercial rules, marketplace availability, onboarding and support information." nav={adminNav}>
    {error && <div className="error-state mb-5">{error}</div>}
    {saved && <div className="mb-5 flex items-center gap-2 rounded-2xl border border-emerald-200 bg-emerald-50 p-4 text-sm font-bold text-emerald-800"><BadgeCheck className="size-5"/>{saved}</div>}
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      <MetricCard icon={Settings} label="Configuration areas" value="5 active" supportingText="Commercial, referral attribution, availability, onboarding and support."/>
      <MetricCard icon={Percent} label="Current platform fee" value={fee ? `${fee.feePercent}%` : "—"} variant="accent"/>
      <MetricCard icon={ShoppingCart} label="Ordering" value={settings.orderingEnabled && !settings.maintenanceMode ? "Enabled" : "Paused"} variant={settings.orderingEnabled && !settings.maintenanceMode ? "success" : "warning"}/>
      <MetricCard icon={ShieldCheck} label="Maintenance mode" value={settings.maintenanceMode ? "ON" : "OFF"} variant={settings.maintenanceMode ? "danger" : "success"}/>
    </div>

    {loading ? <div className="mt-6 flex min-h-44 items-center justify-center gap-2 text-sm text-muted-foreground"><LoaderCircle className="size-5 animate-spin"/>Loading settings…</div> : <div className="mt-6 grid gap-6 xl:grid-cols-2">
      <SectionCard title="Commercial rules" description="Applies to future transactions only; historical financial snapshots are preserved." variant="accent">
        <form onSubmit={saveFee} className="space-y-5">
          <label className="field-label">Platform fee percentage<div className="relative mt-2"><input type="number" min="0" max="100" step="0.01" required className="field-input mt-0 pr-10" value={feePercent} onChange={e=>{setFeePercent(e.target.value);setSaved(null)}}/><Percent className="pointer-events-none absolute right-3 top-3.5 size-4 text-muted-foreground"/></div></label>
          <button type="submit" className="btn btn-primary" disabled={savingFee || feePercent === ""}>{savingFee?<LoaderCircle className="size-4 animate-spin"/>:<Settings className="size-4"/>}{savingFee?"Saving…":"Save platform fee"}</button>
        </form>
        <form onSubmit={saveMarketplace} className="mt-7 border-t pt-6">
          
          <p className="mt-2 text-xs leading-5 text-muted-foreground">Agents must have at least this amount before requesting a payout. Existing paid payouts are never rewritten.</p>
          <button type="submit" className="btn btn-primary mt-5" disabled={savingSettings}>{savingSettings?<LoaderCircle className="size-4 animate-spin"/>:<Settings className="size-4"/>}{savingSettings?"Saving…":"Save marketplace settings"}</button>
        </form>
      </SectionCard>

      <SectionCard
        title="Referral attribution"
        description="Controls how long referral credit remains valid and which Agent receives attribution when multiple valid referral links are visited."
      >
        <form onSubmit={saveMarketplace} className="space-y-5">
          <label className="field-label">
            Attribution window (days)
            <input
              type="number"
              min="1"
              max="365"
              required
              className="field-input"
              value={settings.referralAttributionDays}
              onChange={e => update("referralAttributionDays", Number(e.target.value))}
            />
          </label>

          <div>
            <p className="field-label">Attribution model</p>

            <div className="mt-2 grid gap-3">
              <label className={`cursor-pointer rounded-2xl border p-4 ${
                settings.referralAttributionModel === "MOST_RECENT_VALID"
                  ? "border-primary bg-primary/5"
                  : "bg-white"
              }`}>
                <div className="flex items-start gap-3">
                  <input
                    type="radio"
                    name="referralAttributionModel"
                    className="mt-1"
                    checked={settings.referralAttributionModel === "MOST_RECENT_VALID"}
                    onChange={() => update("referralAttributionModel", "MOST_RECENT_VALID")}
                  />
                  <span>
                    <span className="block font-black text-navy">Most recent valid referral</span>
                    <span className="mt-1 block text-xs leading-5 text-muted-foreground">
                      The latest valid Agent referral replaces an earlier active attribution before checkout.
                    </span>
                  </span>
                </div>
              </label>

              <label className={`cursor-pointer rounded-2xl border p-4 ${
                settings.referralAttributionModel === "FIRST_TOUCH"
                  ? "border-primary bg-primary/5"
                  : "bg-white"
              }`}>
                <div className="flex items-start gap-3">
                  <input
                    type="radio"
                    name="referralAttributionModel"
                    className="mt-1"
                    checked={settings.referralAttributionModel === "FIRST_TOUCH"}
                    onChange={() => update("referralAttributionModel", "FIRST_TOUCH")}
                  />
                  <span>
                    <span className="block font-black text-navy">First touch</span>
                    <span className="mt-1 block text-xs leading-5 text-muted-foreground">
                      The first valid referral remains attributed until its attribution window expires.
                    </span>
                  </span>
                </div>
              </label>
            </div>
          </div>

          <p className="text-xs leading-5 text-muted-foreground">
            Changes affect new referral clicks only. Existing order attribution snapshots are preserved.
          </p>

          <button type="submit" className="btn btn-primary" disabled={savingSettings}>
            {savingSettings ? <LoaderCircle className="size-4 animate-spin"/> : <Settings className="size-4"/>}
            {savingSettings ? "Saving…" : "Save referral settings"}
          </button>
        </form>
      </SectionCard>

      <SectionCard title="Marketplace availability" description="Pause new marketplace activity without deleting or rewriting existing transactions.">
        <Toggle icon={ShoppingCart} label="Marketplace ordering" text="Allow Buyers to create new checkouts and orders." checked={settings.orderingEnabled} onChange={v=>update("orderingEnabled",v)}/>
        <Toggle icon={PackagePlus} label="Product submissions" text="Allow verified Sellers to create new product listings." checked={settings.productSubmissionsEnabled} onChange={v=>update("productSubmissionsEnabled",v)}/>
        <Toggle icon={ShieldCheck} label="Maintenance mode" text="Temporarily blocks new registrations, product submissions and new ordering. Admin access remains available." checked={settings.maintenanceMode} onChange={v=>update("maintenanceMode",v)} danger/>
      </SectionCard>

      <SectionCard title="Onboarding availability" description="Existing accounts continue operating; these switches only control new public registrations.">
        <Toggle icon={Store} label="New Seller registrations" text="Allow new users to register with the Seller role." checked={settings.sellerRegistrationEnabled} onChange={v=>update("sellerRegistrationEnabled",v)}/>
        <Toggle icon={Users} label="New Agent registrations" text="Allow new users to register with the Agent role." checked={settings.agentRegistrationEnabled} onChange={v=>update("agentRegistrationEnabled",v)}/>
      </SectionCard>

      <SectionCard title="Support information" description="Safe public-facing support information. Infrastructure secrets never belong here.">
        <div className="space-y-4">
          <label className="field-label">Support email<input type="email" className="field-input" value={settings.supportEmail??""} onChange={e=>update("supportEmail",e.target.value)}/></label>
          <label className="field-label">Support phone<input className="field-input" value={settings.supportPhone??""} onChange={e=>update("supportPhone",e.target.value)}/></label>
          <label className="field-label">Buyer help message<textarea maxLength={1000} className="field-input min-h-28 resize-y" value={settings.buyerSupportMessage??""} onChange={e=>update("buyerSupportMessage",e.target.value)}/></label>
          <button type="button" className="btn btn-primary" disabled={savingSettings} onClick={()=>void persistMarketplace()}><Headphones className="size-4"/>Save support & availability</button>
        </div>
      </SectionCard>
    </div>}
    <p className="mt-5 text-xs leading-5 text-muted-foreground">Security credentials, database configuration, JWT secrets, Daraja passkeys and Trust & Safety thresholds remain server-managed and are intentionally not editable here.</p>
  </DashboardShell></RouteGuard>;
}

function Toggle({icon:Icon,label,text,checked,onChange,danger=false}:{icon:typeof Settings;label:string;text:string;checked:boolean;onChange:(v:boolean)=>void;danger?:boolean}) {
  return <label className={`mb-3 flex cursor-pointer items-start justify-between gap-4 rounded-2xl border p-4 last:mb-0 ${danger&&checked?"border-red-200 bg-red-50":"bg-white"}`}><span className="flex gap-3"><Icon className={`mt-0.5 size-5 shrink-0 ${danger&&checked?"text-red-600":"text-primary"}`}/><span><span className="block font-black text-navy">{label}</span><span className="mt-1 block text-xs leading-5 text-muted-foreground">{text}</span></span></span><input className="mt-1 size-5" type="checkbox" checked={checked} onChange={e=>onChange(e.target.checked)}/></label>;
}
