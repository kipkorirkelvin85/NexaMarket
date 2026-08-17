import type { CheckoutItem } from "@/lib/checkout";

export type OrderStatus =
  | "PENDING_PAYMENT"
  | "PAID"
  | "CANCELLED"
  | "EXPIRED"
  | string;

export type BuyerOrderSummary = {
  id: number;
  orderNumber: string;
  status: OrderStatus;
  totalAmount: number;
  itemCount: number;
  paymentDueAt: string | null;
  createdAt: string | null;
};

export type OrderItem = {
  id: number;
  productId: number;
  productName: string;
  variantId: number;
  sku: string;
  sellerName: string;
  fulfillmentType: CheckoutItem["fulfillmentType"];
  quantity: number;
  unitPrice: number;
  lineSubtotal: number;
  agentCommissionSnapshot: number;
  attributed: boolean;
};

export type SellerOrderSnapshot = {
  id: number;
  sellerId: number;
  sellerName: string;
  fulfillmentType: CheckoutItem["fulfillmentType"];
  shippingZoneCode: string | null;
  shippingZoneName: string | null;
  itemSubtotal: number;
  shippingAmount: number;
  totalAmount: number;
  status: OrderStatus;
};

export type BuyerOrder = {
  id: number;
  orderNumber: string;
  status: OrderStatus;
  subtotal: number;
  shippingAmount: number;
  totalAmount: number;
  paymentDueAt: string | null;
  recipientName: string;
  phoneNumber: string;
  country: string;
  city: string;
  area: string | null;
  addressLine1: string;
  addressLine2: string | null;
  deliveryInstructions: string | null;
  agentCode: string | null;
  referralCode: string | null;
  attributedProductId: number | null;
  sellerOrders: SellerOrderSnapshot[];
  items: OrderItem[];
  createdAt: string | null;
};

export type SellerOrderItem = {
  id: number;
  productId: number;
  productName: string;
  variantId: number;
  sku: string;
  quantity: number;
  unitPrice: number;
  lineSubtotal: number;
};

export type SellerOrder = {
  id: number;
  orderId: number;
  orderNumber: string;
  orderStatus: OrderStatus;
  status: OrderStatus;
  fulfillmentType: CheckoutItem["fulfillmentType"];
  shippingZoneCode: string | null;
  shippingZoneName: string | null;
  itemSubtotal: number;
  shippingAmount: number;
  totalAmount: number;
  recipientName: string;
  phoneNumber: string;
  country: string;
  city: string;
  area: string | null;
  addressLine1: string;
  addressLine2: string | null;
  deliveryInstructions: string | null;
  paymentDueAt: string | null;
  items: SellerOrderItem[];
  createdAt: string | null;
};

export function orderStatusLabel(status: string) {
  return status.replaceAll("_", " ").toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase());
}

export function orderStatusClasses(status: string) {
  switch (status) {
    case "PENDING_PAYMENT":
      return "bg-amber-100 text-amber-800";
    case "PAID":
      return "bg-emerald-100 text-emerald-800";
    case "CANCELLED":
    case "EXPIRED":
      return "bg-slate-100 text-slate-700";
    default:
      return "bg-primary/10 text-primary";
  }
}
