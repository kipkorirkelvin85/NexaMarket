export type AgentGeneratedOrder = {
  commissionId: number;
  orderId: number;
  orderNumber: string;
  sellerOrderId: number;
  sellerName: string;
  referralCode: string | null;
  orderStatus: string;
  sellerOrderStatus: string;
  orderTotal: number;
  commissionAmount: number;
  commissionCurrency: string;
  commissionStatus: string;
  confirmedAt: string | null;
  availableAt: string | null;
  paidAt: string | null;
  createdAt: string;
};
