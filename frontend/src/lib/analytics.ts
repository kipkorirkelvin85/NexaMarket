export type AnalyticsRange = { from: string; to: string; preset: "7D" | "30D" | "90D" | "YEAR" | "CUSTOM" };
export type Period = { from: string; to: string; previousFrom: string; previousTo: string; granularity: "DAY" | "WEEK" | "MONTH" };
export type Kpi = { currentValue: number; previousValue: number; changePercent: number | null; comparable: boolean };
export type TrendPoint = { period: string; gmv: number; platformRevenue: number; orders: number; clicks: number; commission: number };
export type StatusCount = { status: string; count: number };
export type CategoryMetric = { categoryId: number; category: string; orders: number; units: number; gmv: number; sharePercent: number };
export type AgentNetwork = { referralClicks: number; attributedOrders: number; conversionRate: number; attributedGmv: number; commissions: number };
export type AgentRank = { agentId: number; agent: string; agentCode: string; referralClicks: number; attributedOrders: number; conversionRate: number; attributedGmv: number; commission: number };
export type Fulfilment = { averageFulfilmentHours: number | null; deliverySuccessRate: number; failedDeliveryRate: number; deliveredShipments: number; failedDeliveries: number };
export type RefundHealth = { requests: number; approved: number; rejected: number; pending: number; completed: number; refundRate: number; refundAmount: number };
export type FinanceSummary = { sellerSettlements: number; agentPayouts: number; pendingSellerSettlements: number; pendingAgentPayouts: number; paidSellerSettlements: number; paidAgentPayouts: number };
export type ProductRank = { productId: number; product: string; seller: string; unitsSold: number; gmv: number; refundRate: number | null };
export type SellerRank = { sellerId: number; seller: string; orders: number; gmv: number; paidSettlements: number; pendingSettlements: number; refundRate: number };

export type AdminAnalytics = {
  period: Period; gmv: Kpi; platformRevenue: Kpi; orders: Kpi; deliverySuccessRate: Kpi;
  gmvRevenueTrend: TrendPoint[]; ordersByStatus: StatusCount[]; salesByCategory: CategoryMetric[];
  agentNetwork: AgentNetwork; agentSalesTrend: TrendPoint[]; topAgents: AgentRank[];
  fulfilment: Fulfilment; refunds: RefundHealth; finance: FinanceSummary;
  topProducts: ProductRank[]; topSellers: SellerRank[]; categoryRankings: CategoryMetric[];
};

export type SellerAnalytics = {
  period: Period;
  summary: { revenue: number; orders: number; unitsSold: number; averageOrderValue: number; cancellationRate: number; refundRate: number };
  trend: TrendPoint[]; topProducts: ProductRank[];
  agentContribution: { attributedOrders: number; nonAgentOrders: number; attributedSales: number; commissionCost: number };
  topPromotingAgents: { agent: string; agentCode: string; orders: number; attributedGmv: number; commission: number }[];
  fulfilment: Fulfilment;
};

export type CommissionBreakdown = { id: number; label: string; orders: number; attributedGmv: number; commission: number };
export type AgentPerformance = {
  period: Period;
  summary: { availableBalance: number; pendingEarnings: number; lifetimeEarnings: number; referralClicks: number; attributedOrders: number; successfulSales: number; conversionRate: number };
  trend: TrendPoint[]; commissionByProduct: CommissionBreakdown[]; commissionByCategory: CommissionBreakdown[]; topProducts: CommissionBreakdown[];
};

type AuthFetch = <T>(path: string, init?: RequestInit) => Promise<T>;
const query = (range: AnalyticsRange) => `?from=${encodeURIComponent(range.from)}&to=${encodeURIComponent(range.to)}`;
export const getAdminAnalytics = (fetcher: AuthFetch, range: AnalyticsRange) => fetcher<AdminAnalytics>(`/admin/analytics${query(range)}`);
export const getSellerAnalytics = (fetcher: AuthFetch, range: AnalyticsRange) => fetcher<SellerAnalytics>(`/seller/analytics${query(range)}`);
export const getAgentPerformance = (fetcher: AuthFetch, range: AnalyticsRange) => fetcher<AgentPerformance>(`/agent/performance${query(range)}`);

export function defaultAnalyticsRange(): AnalyticsRange { return presetRange("30D"); }
export function presetRange(preset: AnalyticsRange["preset"]): AnalyticsRange {
  const now = new Date();
  const today = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()));
  const from = new Date(today);
  if (preset === "7D") from.setUTCDate(from.getUTCDate() - 6);
  else if (preset === "30D" || preset === "CUSTOM") from.setUTCDate(from.getUTCDate() - 29);
  else if (preset === "90D") from.setUTCDate(from.getUTCDate() - 89);
  else from.setUTCMonth(0, 1);
  return { from: from.toISOString().slice(0, 10), to: today.toISOString().slice(0, 10), preset };
}

export const formatMoney = (value: number, compact = false) => new Intl.NumberFormat("en-KE", {
  style: "currency", currency: "KES", currencyDisplay: "code",
  maximumFractionDigits: compact ? 1 : 2, notation: compact ? "compact" : "standard",
}).format(value);
export const formatNumber = (value: number) => new Intl.NumberFormat("en-KE").format(value);
export const formatPercent = (value: number) => `${new Intl.NumberFormat("en-KE", { maximumFractionDigits: 2 }).format(value)}%`;
