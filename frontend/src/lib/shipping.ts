export type FulfillmentType = "STANDARD_DELIVERY" | "LOCAL_DELIVERY" | "HEAVY_DELIVERY" | "PICKUP" | "LEAD_CONTACT_SELLER";

export type ShippingRate = {
  id: number;
  fulfillmentType: FulfillmentType;
  baseFee: number;
  active: boolean;
};

export type ShippingZone = {
  id: number;
  code: string;
  name: string;
  country: string;
  city: string | null;
  priority: number;
  active: boolean;
  rates: ShippingRate[];
};

export type SellerShippingRate = {
  id: number | null;
  fulfillmentType: FulfillmentType;
  baseFee: number;
  active: boolean;
  freeDelivery: boolean;
};

export type SellerShippingZone = {
  id: number;
  code: string;
  name: string;
  country: string;
  city: string | null;
  priority: number;
  active: boolean;
  rates: SellerShippingRate[];
};

export type ShipmentStatus =
  | "PENDING"
  | "READY_FOR_PICKUP"
  | "PICKED_UP"
  | "IN_TRANSIT"
  | "OUT_FOR_DELIVERY"
  | "DELIVERED"
  | "FAILED_DELIVERY"
  | "RETURNED"
  | "CANCELLED";

export type ShipmentEvent = {
  id: number;
  status: ShipmentStatus;
  eventType: string;
  note: string | null;
  occurredAt: string;
};

export type DeliveryProof = {
  id: number;
  proofType: string;
  referenceUrl: string | null;
  recipientName: string | null;
  notes: string | null;
  capturedAt: string;
};

export type Shipment = {
  id: number;
  sellerOrderId: number;
  orderId: number;
  orderNumber: string;
  sellerName: string;
  status: ShipmentStatus;
  fulfillmentType: FulfillmentType;
  shippingZoneCode: string | null;
  shippingZoneName: string | null;
  shippingAmount: number;
  events: ShipmentEvent[];
  deliveryProof: DeliveryProof | null;
  createdAt: string | null;
  updatedAt: string | null;
};

export function fulfillmentLabel(type: FulfillmentType) {
  switch (type) {
    case "STANDARD_DELIVERY": return "Standard delivery";
    case "LOCAL_DELIVERY": return "Local delivery";
    case "HEAVY_DELIVERY": return "Heavy delivery";
    case "PICKUP": return "Pickup";
    case "LEAD_CONTACT_SELLER": return "Contact seller";
  }
}

export function fulfillmentDescription(type: FulfillmentType) {
  switch (type) {
    case "STANDARD_DELIVERY": return "Regular Seller-managed delivery to the selected address.";
    case "LOCAL_DELIVERY": return "Seller-local delivery, normally limited to the Seller's city.";
    case "HEAVY_DELIVERY": return "Seller-managed special handling for bulky or heavy products.";
    case "PICKUP": return "Buyer collects from the Seller. No delivery fee is charged.";
    case "LEAD_CONTACT_SELLER": return "This product is handled through a Seller inquiry rather than direct checkout.";
  }
}

export function shipmentStatusLabel(status: ShipmentStatus | string) {
  return status.replaceAll("_", " ").toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase());
}

export function shipmentStatusClasses(status: ShipmentStatus | string) {
  switch (status) {
    case "DELIVERED":
      return "bg-emerald-100 text-emerald-800";
    case "OUT_FOR_DELIVERY":
    case "IN_TRANSIT":
    case "PICKED_UP":
      return "bg-blue-100 text-blue-800";
    case "READY_FOR_PICKUP":
      return "bg-amber-100 text-amber-800";
    case "FAILED_DELIVERY":
      return "bg-red-100 text-red-800";
    case "RETURNED":
    case "CANCELLED":
      return "bg-slate-100 text-slate-700";
    default:
      return "bg-primary/10 text-primary";
  }
}

export const shipmentHappyPath: ShipmentStatus[] = [
  "PENDING",
  "READY_FOR_PICKUP",
  "PICKED_UP",
  "IN_TRANSIT",
  "OUT_FOR_DELIVERY",
  "DELIVERED",
];
