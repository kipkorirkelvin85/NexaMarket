"use client";

import { useCallback, useEffect, useState } from "react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard, SectionCard } from "@/components/dashboard/dashboard-ui";
import { adminNav } from "@/components/admin/admin-nav";
import { AnalyticsBarChart, AnalyticsDateRange, AnalyticsError, AnalyticsLineChart, AnalyticsLoading, AnalyticsMetricCard } from "@/components/analytics/analytics-ui";
import { AdminAnalytics, AnalyticsRange, defaultAnalyticsRange, formatMoney, formatNumber, formatPercent, getAdminAnalytics } from "@/lib/analytics";

type RankingTab = "products" | "sellers" | "agents" | "categories";

export default function AdminAnalyticsPage() {
  const { authFetch } = useAuth();
  const [range, setRange] = useState<AnalyticsRange>(defaultAnalyticsRange);
  const [data, setData] = useState<AdminAnalytics | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [tab, setTab] = useState<RankingTab>("products");
  const load = useCallback(async () => { setLoading(true); setError(""); try { setData(await getAdminAnalytics(authFetch, range)); } catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to load analytics."); } finally { setLoading(false); } }, [authFetch, range]);
  useEffect(() => { let active = true; void getAdminAnalytics(authFetch, range).then((value) => { if (active) setData(value); }).catch((cause) => { if (active) setError(cause instanceof Error ? cause.message : "Unable to load analytics."); }).finally(() => { if (active) setLoading(false); }); return () => { active = false; }; }, [authFetch, range]);
  const changeRange = (next: AnalyticsRange) => { setLoading(true); setError(""); setRange(next); };

  return <RouteGuard roles={["ADMIN"]}><DashboardShell title="Reports & Analytics" subtitle="Marketplace performance, financial health and operational trends." nav={adminNav}>
    <AnalyticsDateRange value={range} onChange={changeRange} disabled={loading}/>
    {loading && !data ? <AnalyticsLoading/> : error ? <AnalyticsError message={error} retry={() => void load()}/> : data && <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <AnalyticsMetricCard label="Gross GMV" value={formatMoney(data.gmv.currentValue, true)} kpi={data.gmv} variant="success"/>
        <AnalyticsMetricCard label="Platform revenue" value={formatMoney(data.platformRevenue.currentValue, true)} kpi={data.platformRevenue} variant="accent"/>
        <AnalyticsMetricCard label="Orders placed" value={formatNumber(data.orders.currentValue)} kpi={data.orders}/>
        <AnalyticsMetricCard label="Successful delivery rate" value={formatPercent(data.deliverySuccessRate.currentValue)} kpi={data.deliverySuccessRate}/>
      </div>

      <SectionCard title="GMV & Revenue Trend" description={`Historical gross GMV and fee snapshots, grouped by ${data.period.granularity.toLowerCase()}.`} variant="accent">
        <AnalyticsLineChart data={data.gmvRevenueTrend} series={[{ key: "gmv", name: "Gross GMV", color: "#16a34a", kind: "money" }, { key: "platformRevenue", name: "Platform revenue", color: "#f59e0b", kind: "money" }]}/>
      </SectionCard>

      <div className="grid gap-6 xl:grid-cols-2">
        <SectionCard title="Orders by Status" description="Orders placed during the selected period."><AnalyticsBarChart data={data.ordersByStatus.map((row) => ({ label: row.status.replaceAll("_", " "), value: row.count }))}/></SectionCard>
        <SectionCard title="Sales by Category" description="Historical merchandise sales grouped by each product's current category."><AnalyticsBarChart data={data.salesByCategory.map((row) => ({ label: row.category, value: row.gmv }))} money/></SectionCard>
      </div>

      <section className="space-y-4"><div><h2 className="text-xl font-black text-navy">Agent Network Performance</h2><p className="mt-1 text-sm text-muted-foreground">Referral reach, attribution and realised marketplace value.</p></div>
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <MetricCard label="Referral clicks" value={formatNumber(data.agentNetwork.referralClicks)}/><MetricCard label="Attributed orders" value={formatNumber(data.agentNetwork.attributedOrders)}/><MetricCard label="Conversion rate" value={formatPercent(data.agentNetwork.conversionRate)} variant="success"/><MetricCard label="Agent commissions" value={formatMoney(data.agentNetwork.commissions, true)} variant="accent"/>
        </div>
        <div className="grid gap-6 xl:grid-cols-[minmax(0,1.35fr)_minmax(0,1fr)]">
          <SectionCard title="Agent-generated Sales Trend" description="Paid sales and recorded commissions from valid agent attribution."><AnalyticsLineChart data={data.agentSalesTrend} series={[{ key: "gmv", name: "Attributed GMV", color: "#16a34a", kind: "money" }, { key: "commission", name: "Commission", color: "#f59e0b", kind: "money" }]}/></SectionCard>
          <SectionCard title="Top Agents" description="Ranked by paid attributed GMV."><div className="data-table-shell"><table className="data-table"><thead className="data-table-head"><tr><th className="data-table-th">Agent</th><th className="data-table-th">Clicks / orders</th><th className="data-table-th">GMV</th><th className="data-table-th">Commission</th></tr></thead><tbody>{data.topAgents.map((row) => <tr className="data-table-row" key={row.agentId}><td className="data-table-cell"><span className="data-table-key">{row.agent}</span><span className="block text-xs text-muted-foreground">{row.agentCode} · {formatPercent(row.conversionRate)}</span></td><td className="data-table-cell">{formatNumber(row.referralClicks)} / {formatNumber(row.attributedOrders)}</td><td className="data-table-cell">{formatMoney(row.attributedGmv)}</td><td className="data-table-cell">{formatMoney(row.commission)}</td></tr>)}</tbody></table>{!data.topAgents.length && <p className="p-6 text-sm text-muted-foreground">No agent activity is available for this period.</p>}</div></SectionCard>
        </div>
      </section>

      <div className="grid gap-6 xl:grid-cols-3">
        <SectionCard title="Fulfilment Analytics" description="Payment-to-ready time and terminal delivery outcomes." variant="success"><dl className="grid grid-cols-2 gap-4"><Stat label="Average fulfilment" value={data.fulfilment.averageFulfilmentHours === null ? "Unavailable" : `${data.fulfilment.averageFulfilmentHours.toFixed(1)} h`}/><Stat label="Delivery success" value={formatPercent(data.fulfilment.deliverySuccessRate)}/><Stat label="Delivered" value={formatNumber(data.fulfilment.deliveredShipments)}/><Stat label="Failed deliveries" value={formatNumber(data.fulfilment.failedDeliveries)}/></dl></SectionCard>
        <SectionCard title="Refund Health" description="Requests in-period; rate uses the paid-order cohort." variant={data.refunds.pending ? "warning" : "neutral"}><dl className="grid grid-cols-2 gap-4"><Stat label="Requests" value={formatNumber(data.refunds.requests)}/><Stat label="Pending review" value={formatNumber(data.refunds.pending)}/><Stat label="Completed" value={formatNumber(data.refunds.completed)}/><Stat label="Refund rate" value={formatPercent(data.refunds.refundRate)}/><Stat label="Approved / rejected" value={`${data.refunds.approved} / ${data.refunds.rejected}`}/><Stat label="Completed amount" value={formatMoney(data.refunds.refundAmount)}/></dl></SectionCard>
        <SectionCard title="Finance Analytics" description="Settlement and payout requests opened in-period." variant="accent"><dl className="grid grid-cols-2 gap-4"><Stat label="Seller settlements" value={formatMoney(data.finance.sellerSettlements)}/><Stat label="Agent payouts" value={formatMoney(data.finance.agentPayouts)}/><Stat label="Pending settlements" value={formatNumber(data.finance.pendingSellerSettlements)}/><Stat label="Pending payouts" value={formatNumber(data.finance.pendingAgentPayouts)}/><Stat label="Paid settlements" value={formatNumber(data.finance.paidSellerSettlements)}/><Stat label="Paid payouts" value={formatNumber(data.finance.paidAgentPayouts)}/></dl></SectionCard>
      </div>

      <SectionCard title="Marketplace Performance" description="Transactional rankings for the selected period.">
        <div className="mb-5 flex flex-wrap gap-2" role="tablist">{(["products","sellers","agents","categories"] as RankingTab[]).map((key) => <button key={key} role="tab" aria-selected={tab === key} className={`btn ${tab === key ? "btn-primary" : "btn-ghost"}`} onClick={() => setTab(key)}>{key[0].toUpperCase()+key.slice(1)}</button>)}</div>
        <div className="data-table-shell"><table className="data-table"><RankingHead tab={tab}/><tbody>{tab === "products" && data.topProducts.map((row) => <tr className="data-table-row" key={row.productId}><td className="data-table-cell"><span className="data-table-key">{row.product}</span><span className="block text-xs text-muted-foreground">{row.seller}</span></td><td className="data-table-cell">{formatNumber(row.unitsSold)}</td><td className="data-table-cell">{formatMoney(row.gmv)}</td></tr>)}{tab === "sellers" && data.topSellers.map((row) => <tr className="data-table-row" key={row.sellerId}><td className="data-table-cell data-table-key">{row.seller}</td><td className="data-table-cell">{formatNumber(row.orders)}</td><td className="data-table-cell">{formatMoney(row.gmv)}</td><td className="data-table-cell">{formatMoney(row.paidSettlements)} / {formatMoney(row.pendingSettlements)}</td><td className="data-table-cell">{formatPercent(row.refundRate)}</td></tr>)}{tab === "agents" && data.topAgents.map((row) => <tr className="data-table-row" key={row.agentId}><td className="data-table-cell"><span className="data-table-key">{row.agent}</span><span className="block text-xs text-muted-foreground">{row.agentCode}</span></td><td className="data-table-cell">{formatNumber(row.attributedOrders)}</td><td className="data-table-cell">{formatMoney(row.attributedGmv)}</td><td className="data-table-cell">{formatMoney(row.commission)}</td></tr>)}{tab === "categories" && data.categoryRankings.map((row) => <tr className="data-table-row" key={row.categoryId}><td className="data-table-cell data-table-key">{row.category}</td><td className="data-table-cell">{formatNumber(row.orders)}</td><td className="data-table-cell">{formatMoney(row.gmv)}</td><td className="data-table-cell">{formatPercent(row.sharePercent)}</td></tr>)}</tbody></table></div>
      </SectionCard>
    </div>}
  </DashboardShell></RouteGuard>;
}

function Stat({ label, value }: { label: string; value: string }) { return <div className="rounded-xl bg-slate-50 p-3"><dt className="text-xs font-bold text-muted-foreground">{label}</dt><dd className="mt-1 font-black text-navy">{value}</dd></div>; }
function RankingHead({ tab }: { tab: RankingTab }) { if (tab === "products") return <thead className="data-table-head"><tr><th className="data-table-th">Product / seller</th><th className="data-table-th">Units</th><th className="data-table-th">GMV</th></tr></thead>; if (tab === "sellers") return <thead className="data-table-head"><tr><th className="data-table-th">Seller</th><th className="data-table-th">Orders</th><th className="data-table-th">GMV</th><th className="data-table-th">Paid / pending settlement</th><th className="data-table-th">Refund rate</th></tr></thead>; if (tab === "agents") return <thead className="data-table-head"><tr><th className="data-table-th">Agent</th><th className="data-table-th">Orders</th><th className="data-table-th">GMV</th><th className="data-table-th">Commission</th></tr></thead>; return <thead className="data-table-head"><tr><th className="data-table-th">Category</th><th className="data-table-th">Orders</th><th className="data-table-th">GMV</th><th className="data-table-th">Share</th></tr></thead>; }
