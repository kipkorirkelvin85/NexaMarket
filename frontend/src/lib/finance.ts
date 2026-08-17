export type PlatformFeeSetting = {
  feePercent: number;
};

export type SellerOrderFinancial = {
  sellerOrderId: number;
  orderId: number;
  orderNumber: string;
  sellerName: string;
  itemSubtotal: number;
  agentCommissionAmount: number;
  platformFeeAmount: number;
  sellerProductAmount: number;
  shippingAmount: number;
  buyerFacingSellerTotal: number;
};

export type CollectionStatus =
  | "UNPAID"
  | "PAID"
  | "PARTIALLY_REFUNDED"
  | "REFUNDED";

export type SettlementStatus =
  | "NOT_ELIGIBLE"
  | "AWAITING_PAYMENT"
  | "ELIGIBLE"
  | "HELD"
  | "SETTLED"
  | "CANCELLED"
  | "REFUNDED";

export type FinancialEvent = {
  id: number;
  eventType: string;
  note: string | null;
  occurredAt: string;
};

export type FinancialSnapshot = {
  id: number;
  sellerOrderId: number;
  orderId: number;
  orderNumber: string;
  sellerName: string;
  productSubtotal: number;
  shippingFee: number;
  buyerTotal: number;
  agentCommission: number;
  platformFee: number;
  sellerProductAmount: number;
  processingFee: number;
  refundAmount: number;
  netCollected: number;
  collectionStatus: CollectionStatus;
  settlementStatus: SettlementStatus;
  deliveredAt: string | null;
  paidAt: string | null;
  eligibleAt: string | null;
  settledAt: string | null;
  events: FinancialEvent[];
  createdAt: string | null;
  updatedAt: string | null;
};

export function collectionStatusLabel(status: CollectionStatus | string) {
  return status.replaceAll("_", " ").toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase());
}

export function settlementStatusLabel(status: SettlementStatus | string) {
  return status.replaceAll("_", " ").toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase());
}

export function financeStatusClasses(status: string) {
  switch (status) {
    case "PAID":
    case "ELIGIBLE":
    case "SETTLED":
      return "bg-emerald-100 text-emerald-800";
    case "AWAITING_PAYMENT":
    case "NOT_ELIGIBLE":
      return "bg-amber-100 text-amber-800";
    case "PARTIALLY_REFUNDED":
    case "HELD":
      return "bg-blue-100 text-blue-800";
    case "REFUNDED":
    case "CANCELLED":
      return "bg-slate-100 text-slate-700";
    default:
      return "bg-slate-100 text-slate-700";
  }
}
