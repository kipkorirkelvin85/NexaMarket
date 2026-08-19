export type PaymentMethod =
  | "MPESA"
  | "CARD";

export type PaymentProvider =
  | "MANUAL_TEST"
  | "MPESA_DARAJA"
  | "CARD_GATEWAY";

export type PaymentStatus =
  | "PENDING"
  | "PROCESSING"
  | "PAID"
  | "FAILED"
  | "CANCELLED"
  | "EXPIRED"
  | "PARTIALLY_REFUNDED"
  | "REFUNDED";

export type PaymentAttemptStatus =
  | "CREATED"
  | "SUBMITTED"
  | "PENDING"
  | "SUCCEEDED"
  | "FAILED"
  | "CANCELLED";

export type PaymentAttempt = {
  id: number;
  attemptNumber: number;
  idempotencyKey: string;
  provider: PaymentProvider;
  method: PaymentMethod;
  status: PaymentAttemptStatus;
  providerReference: string | null;
  merchantRequestId: string | null;
  checkoutRequestId: string | null;
  failureCode: string | null;
  failureMessage: string | null;
  initiatedAt: string;
  completedAt: string | null;
};

export type Payment = {
  id: number;
  orderId: number;
  orderNumber: string;
  paymentReference: string;
  method: PaymentMethod;
  provider: PaymentProvider;
  status: PaymentStatus;
  amount: number;
  currency: string;
  paidAt: string | null;
  createdAt: string | null;
  updatedAt: string | null;
  attempts: PaymentAttempt[];
};

export function paymentStatusLabel(status: PaymentStatus | string) {
  return status
    .replaceAll("_", " ")
    .toLowerCase()
    .replace(/\b\w/g, (letter) => letter.toUpperCase());
}

export function paymentStatusClasses(status: PaymentStatus | string) {
  switch (status) {
    case "PAID":
      return "bg-emerald-100 text-emerald-800";
    case "FAILED":
      return "bg-red-100 text-red-800";
    case "PROCESSING":
    case "PENDING":
      return "bg-amber-100 text-amber-800";
    case "PARTIALLY_REFUNDED":
      return "bg-blue-100 text-blue-800";
    case "REFUNDED":
    case "CANCELLED":
    case "EXPIRED":
      return "bg-slate-100 text-slate-700";
    default:
      return "bg-slate-100 text-slate-700";
  }
}
