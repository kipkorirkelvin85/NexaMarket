"use client";

import { useCallback, useEffect, useState } from "react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard, SectionCard } from "@/components/dashboard/dashboard-ui";
import { agentNav } from "@/components/agent/agent-nav";
import { AnalyticsDateRange, AnalyticsError, AnalyticsLineChart, AnalyticsLoading } from "@/components/analytics/analytics-ui";
import { AgentPerformance, AnalyticsRange, CommissionBreakdown, defaultAnalyticsRange, formatMoney, formatNumber, formatPercent, getAgentPerformance } from "@/lib/analytics";

export default function AgentPerformancePage() {
  const { authFetch } = useAuth(); const [range, setRange] = useState<AnalyticsRange>(defaultAnalyticsRange); const [data, setData] = useState<AgentPerformance | null>(null); const [loading, setLoading] = useState(true); const [error, setError] = useState("");
  const load = useCallback(async () => { setLoading(true); setError(""); try { setData(await getAgentPerformance(authFetch, range)); } catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to load performance analytics."); } finally { setLoading(false); } }, [authFetch, range]);
  useEffect(() => { let active = true; void getAgentPerformance(authFetch, range).then((value) => { if (active) setData(value); }).catch((cause) => { if (active) setError(cause instanceof Error ? cause.message : "Unable to load performance analytics."); }).finally(() => { if (active) setLoading(false); }); return () => { active = false; }; }, [authFetch, range]);
  const changeRange = (next: AnalyticsRange) => { setLoading(true); setError(""); setRange(next); };
  return <RouteGuard roles={["AGENT"]}><DashboardShell title="Agent Performance" subtitle="Referral reach, attributed sales and commission performance." nav={agentNav}>
    <AnalyticsDateRange value={range} onChange={changeRange} disabled={loading}/>{loading && !data ? <AnalyticsLoading/> : error ? <AnalyticsError message={error} retry={() => void load()}/> : data && <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4"><MetricCard label="Available balance" value={formatMoney(data.summary.availableBalance, true)} variant="success"/><MetricCard label="Pending earnings" value={formatMoney(data.summary.pendingEarnings, true)} variant="accent"/><MetricCard label="Lifetime earnings" value={formatMoney(data.summary.lifetimeEarnings, true)}/><MetricCard label="Conversion rate" value={formatPercent(data.summary.conversionRate)} variant="success"/></div>
      <div className="grid gap-4 sm:grid-cols-3"><MetricCard label="Referral clicks" value={formatNumber(data.summary.referralClicks)}/><MetricCard label="Attributed orders" value={formatNumber(data.summary.attributedOrders)}/><MetricCard label="Successful sales" value={formatNumber(data.summary.successfulSales)}/></div>
      <div className="grid gap-6 xl:grid-cols-2"><SectionCard title="Referral & Order Trend" description={`Recorded clicks and attributed paid sales, grouped by ${data.period.granularity.toLowerCase()}.`}><AnalyticsLineChart data={data.trend} series={[{ key: "clicks", name: "Referral clicks", color: "#0d1b2a", kind: "number" }, { key: "orders", name: "Successful sales", color: "#16a34a", kind: "number" }]}/></SectionCard><SectionCard title="Commission Trend" description="Commission records attached to paid attributed sales." variant="accent"><AnalyticsLineChart data={data.trend} series={[{ key: "commission", name: "Commission", color: "#f59e0b", kind: "money" }, { key: "gmv", name: "Attributed GMV", color: "#16a34a", kind: "money" }]}/></SectionCard></div>
      <div className="grid gap-6 xl:grid-cols-2"><Breakdown title="Commission by Product" rows={data.commissionByProduct}/><Breakdown title="Commission by Category" rows={data.commissionByCategory}/></div>
      <Breakdown title="Top Performing Products" rows={data.topProducts}/>
    </div>}
  </DashboardShell></RouteGuard>;
}
function Breakdown({ title, rows }: { title: string; rows: CommissionBreakdown[] }) { return <SectionCard title={title} description="Ranked by recorded commission value."><div className="data-table-shell"><table className="data-table"><thead className="data-table-head"><tr><th className="data-table-th">Name</th><th className="data-table-th">Orders</th><th className="data-table-th">GMV</th><th className="data-table-th">Commission</th></tr></thead><tbody>{rows.map((row) => <tr className="data-table-row" key={row.id}><td className="data-table-cell data-table-key">{row.label}</td><td className="data-table-cell">{formatNumber(row.orders)}</td><td className="data-table-cell">{formatMoney(row.attributedGmv)}</td><td className="data-table-cell">{formatMoney(row.commission)}</td></tr>)}</tbody></table>{!rows.length && <p className="p-6 text-sm text-muted-foreground">No attributed commission data is available for this period.</p>}</div></SectionCard>; }
