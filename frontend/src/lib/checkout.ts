export type BuyerAddress = {
  id: number;
  label: string;
  recipientName: string;
  phoneNumber: string;
  country: string;
  city: string;
  area: string | null;
  addressLine1: string;
  addressLine2: string | null;
  deliveryInstructions: string | null;
  defaultAddress: boolean;
};

export type BuyerAddressInput = Omit<BuyerAddress, "id">;

export type CheckoutItem = {
  productId: number;
  productName: string;
  variantId: number;
  sku: string;
  sellerName: string;
  fulfillmentType: "STANDARD_DELIVERY" | "LOCAL_DELIVERY" | "HEAVY_DELIVERY" | "PICKUP" | "LEAD_CONTACT_SELLER";
  quantity: number;
  unitPrice: number;
  lineSubtotal: number;
};

export type CheckoutShipment = {
  id: number;
  sellerId: number;
  sellerName: string;
  fulfillmentType: CheckoutItem["fulfillmentType"];
  shippingZoneId: number | null;
  shippingZoneName: string | null;
  shippingAmount: number;
  itemCount: number;
};

export type CheckoutSession = {
  id: number;
  status: "READY" | "CANCELLED" | "EXPIRED" | string;
  subtotal: number;
  shippingAmount: number;
  totalAmount: number;
  expiresAt: string;
  addressId: number | null;
  recipientName: string | null;
  city: string | null;
  country: string | null;
  agentCode: string | null;
  attributedProductId: number | null;
  items: CheckoutItem[];
  shipments: CheckoutShipment[];
};

export type CreateCheckoutInput = {
  addressId: number | null;
  idempotencyKey: string;
  attributionToken: string | null;
  referralCode: string | null;
};

export function makeIdempotencyKey() {
  if (typeof crypto !== "undefined" && "randomUUID" in crypto) return crypto.randomUUID();
  return `checkout-${Date.now()}-${Math.random().toString(36).slice(2)}`;
}
