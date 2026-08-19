export type RefundRequestType = "REFUND" | "DISPUTE" | "RETURN";

export type RefundRequestStatus =
  | "REQUESTED"
  | "UNDER_REVIEW"
  | "APPROVED"
  | "REJECTED"
  | "PROCESSING"
  | "COMPLETED"
  | "CANCELLED";

export type RefundReasonCode =
  | "ITEM_NOT_RECEIVED"
  | "ITEM_DAMAGED"
  | "ITEM_NOT_AS_DESCRIBED"
  | "WRONG_ITEM"
  | "MISSING_ITEMS"
  | "DELIVERY_ISSUE"
  | "DUPLICATE_PAYMENT"
  | "OTHER";

export type RefundEvidence = {
  id: number;
  evidenceType: string;
  referenceUrl: string | null;
  note: string | null;
  createdAt: string | null;
};

export type RefundAllocation = {
  id: number;
  sellerOrderId: number;
  financialSnapshotId: number;
  amount: number;
  currency: string;
};

export type RefundEvent = {
  id: number;
  eventType: string;
  note: string | null;
  occurredAt: string;
};

export type RefundResponse = {
  id: number;
  requestNumber: string;
  orderId: number;
  orderNumber: string;
  buyerUserId: number;
  type: RefundRequestType;
  status: RefundRequestStatus;
  reasonCode: RefundReasonCode;
  reasonDetails: string | null;
  requestedAmount: number;
  approvedAmount: number | null;
  currency: string;
  adminNote: string | null;
  provider: string | null;
  providerReference: string | null;
  requestedAt: string;
  reviewedAt: string | null;
  approvedAt: string | null;
  rejectedAt: string | null;
  processingAt: string | null;
  completedAt: string | null;
  cancelledAt: string | null;
  evidence: RefundEvidence[];
  allocations: RefundAllocation[];
  events: RefundEvent[];
};

export type SellerRefundResponse = {
  refundId: number;
  requestNumber: string;
  orderId: number;
  orderNumber: string;
  sellerOrderId: number;
  allocatedAmount: number;
  currency: string;
  status: RefundRequestStatus;
  reasonCode: RefundReasonCode;
  requestedAt: string;
  completedAt: string | null;
};

export const refundReasonOptions: Array<{ value: RefundReasonCode; label: string }> = [
  { value: "ITEM_NOT_RECEIVED", label: "Item not received" },
  { value: "ITEM_DAMAGED", label: "Item arrived damaged" },
  { value: "ITEM_NOT_AS_DESCRIBED", label: "Item not as described" },
  { value: "WRONG_ITEM", label: "Wrong item received" },
  { value: "MISSING_ITEMS", label: "Missing items" },
  { value: "DELIVERY_ISSUE", label: "Delivery issue" },
  { value: "DUPLICATE_PAYMENT", label: "Duplicate payment" },
  { value: "OTHER", label: "Other" },
];

export function refundStatusLabel(value: string) {
  return value
    .replaceAll("_", " ")
    .toLowerCase()
    .replace(/\b\w/g, (letter) => letter.toUpperCase());
}

export function refundReasonLabel(value: string) {
  return refundReasonOptions.find((option) => option.value === value)?.label ??
    value.replaceAll("_", " ").toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase());
}

export function refundStatusClass(status: RefundRequestStatus | string) {
  if (status === "COMPLETED") return "status-success";
  if (status === "REJECTED" || status === "CANCELLED") return "status-danger";
  if (status === "REQUESTED" || status === "UNDER_REVIEW" || status === "PROCESSING") return "status-warning";
  if (status === "APPROVED") return "status-primary";
  return "status-neutral";
}

export function money(value: number | string | null | undefined, currency = "KES") {
  const amount = Number(value ?? 0);
  return new Intl.NumberFormat("en-KE", {
    style: "currency",
    currency,
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(amount).replace("KES", "KSh");
}
