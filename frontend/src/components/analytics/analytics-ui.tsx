"use client";

import { useState } from "react";
import { ArrowDownRight, ArrowUpRight, Minus, RefreshCw } from "lucide-react";
import { Bar, BarChart, CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { MetricCard, type DashboardVariant } from "@/components/dashboard/dashboard-ui";
import { AnalyticsRange, Kpi, formatMoney, formatNumber, formatPercent, presetRange } from "@/lib/analytics";

export function AnalyticsDateRange({ value, onChange, disabled = false }: { value: AnalyticsRange; onChange: (range: AnalyticsRange) => void; disabled?: boolean }) {
  const [custom, setCustom] = useState({ from: value.from, to: value.to });
  const presets: [AnalyticsRange["preset"], string][] = [["7D", "7 days"], ["30D", "30 days"], ["90D", "90 days"], ["YEAR", "This year"]];
  return <div className="dashboard-section dashboard-card-neutral mb-6 flex flex-wrap items-end gap-3 p-4" aria-label="Analytics date range">
    <div className="flex flex-wrap gap-2">{presets.map(([key, label]) => <button key={key} type="button" disabled={disabled} onClick={() => onChange(presetRange(key))} className={`btn min-h-10 ${value.preset === key ? "btn-primary" : "btn-ghost"}`}>{label}</button>)}</div>
    <button type="button" disabled={disabled} onClick={() => onChange({ ...custom, preset: "CUSTOM" })} className={`btn min-h-10 ${value.preset === "CUSTOM" ? "btn-primary" : "btn-ghost"}`}>Custom</button>
    {value.preset === "CUSTOM" && <div className="flex flex-wrap items-end gap-2">
      <label className="field-label text-xs">From<input className="field-input h-10" type="date" value={custom.from} max={custom.to} onChange={(event) => setCustom((current) => ({ ...current, from: event.target.value }))} /></label>
      <label className="field-label text-xs">To<input className="field-input h-10" type="date" value={custom.to} min={custom.from} onChange={(event) => setCustom((current) => ({ ...current, to: event.target.value }))} /></label>
      <button type="button" className="btn btn-outline min-h-10" disabled={disabled || !custom.from || !custom.to || custom.from > custom.to} onClick={() => onChange({ ...custom, preset: "CUSTOM" })}>Apply</button>
    </div>}
    <p className="ml-auto text-xs font-semibold text-muted-foreground">UTC · {value.from} to {value.to}</p>
  </div>;
}

export function AnalyticsMetricCard({ label, value, kpi, variant = "neutral" }: { label: string; value: string; kpi?: Kpi; variant?: DashboardVariant }) {
  let supporting = <span className="inline-flex items-center gap-1 text-slate-500"><Minus className="size-3.5" /> No comparable prior data</span>;
  if (kpi?.comparable && kpi.changePercent !== null) {
    const up = kpi.changePercent > 0;
    supporting = <span className={`inline-flex items-center gap-1 ${up ? "text-emerald-700" : kpi.changePercent < 0 ? "text-red-700" : "text-slate-500"}`}>{up ? <ArrowUpRight className="size-3.5" /> : <ArrowDownRight className="size-3.5" />}{formatPercent(Math.abs(kpi.changePercent))} vs previous period</span>;
  }
  return <MetricCard label={label} value={value} supportingText={supporting} variant={variant} />;
}

export function AnalyticsLoading() { return <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4" aria-label="Loading analytics">{[0,1,2,3].map((item) => <div key={item} className="dashboard-card h-40 animate-pulse border-border bg-white"><div className="h-3 w-24 rounded bg-slate-200"/><div className="mt-6 h-8 w-36 rounded bg-slate-200"/><div className="mt-5 h-3 w-28 rounded bg-slate-100"/></div>)}</div>; }
export function AnalyticsError({ message, retry }: { message: string; retry: () => void }) { return <div className="dashboard-section dashboard-card-danger text-sm text-red-800"><p className="font-bold">Analytics could not be loaded.</p><p className="mt-1">{message}</p><button className="btn mt-4 border border-red-200 bg-white text-red-700" onClick={retry}><RefreshCw className="size-4"/>Retry</button></div>; }
export function AnalyticsEmpty({ message = "No analytics data is available for this period." }: { message?: string }) { return <div className="grid min-h-48 place-items-center rounded-xl border border-dashed border-border bg-slate-50 px-5 text-center text-sm font-semibold text-muted-foreground">{message}</div>; }

type Series = { key: string; name: string; color: string; kind?: "money" | "number" };
export function AnalyticsLineChart({ data, series }: { data: Record<string, string | number>[]; series: Series[] }) {
  if (!data.length) return <AnalyticsEmpty />;
  return <div className="h-80 w-full"><ResponsiveContainer width="100%" height="100%"><LineChart data={data} margin={{ top: 10, right: 12, left: 0, bottom: 4 }}>
    <CartesianGrid stroke="#e2e8f0" strokeDasharray="4 4" vertical={false}/><XAxis dataKey="period" tick={{ fill: "#64748b", fontSize: 11 }} tickLine={false}/><YAxis width={72} tick={{ fill: "#64748b", fontSize: 11 }} tickFormatter={(value) => formatNumber(Number(value))} tickLine={false} axisLine={false}/>
    <Tooltip content={({ active, payload, label }) => active && payload?.length ? <div className="rounded-xl border border-border bg-white p-3 text-xs shadow-lg"><p className="mb-2 font-black text-navy">{label}</p>{payload.map((item) => { const meta = series.find((entry) => entry.key === item.dataKey); return <p key={String(item.dataKey)} style={{ color: item.color }} className="mt-1 font-bold">{item.name}: {meta?.kind === "money" ? formatMoney(Number(item.value)) : formatNumber(Number(item.value))}</p>; })}</div> : null}/><Legend />
    {series.map((item) => <Line key={item.key} type="monotone" dataKey={item.key} name={item.name} stroke={item.color} strokeWidth={3} dot={false} activeDot={{ r: 5 }}/>)}</LineChart></ResponsiveContainer></div>;
}

export function AnalyticsBarChart({ data, dataKey = "value", labelKey = "label", money = false }: { data: Record<string, string | number>[]; dataKey?: string; labelKey?: string; money?: boolean }) {
  if (!data.length) return <AnalyticsEmpty />;
  return <div className="h-80 w-full"><ResponsiveContainer width="100%" height="100%"><BarChart data={data} layout="vertical" margin={{ left: 16, right: 18 }}>
    <CartesianGrid stroke="#e2e8f0" strokeDasharray="4 4" horizontal={false}/><XAxis type="number" tick={{ fill: "#64748b", fontSize: 11 }} tickFormatter={(value) => money ? formatMoney(Number(value), true) : formatNumber(Number(value))}/><YAxis dataKey={labelKey} type="category" width={105} tick={{ fill: "#475569", fontSize: 11 }} tickLine={false} axisLine={false}/>
    <Tooltip formatter={(value) => money ? formatMoney(Number(value)) : formatNumber(Number(value))}/><Bar dataKey={dataKey} fill="#16a34a" radius={[0, 6, 6, 0]}/></BarChart></ResponsiveContainer></div>;
}
