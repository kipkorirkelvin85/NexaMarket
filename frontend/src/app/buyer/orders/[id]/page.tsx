"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useCallback, useEffect, useMemo, useState } from "react";
import {
  CheckCircle2,
  Clock3,
  LoaderCircle,
  MapPin,
  PackageCheck,
  RefreshCw,
  Smartphone,
  Truck,
  XCircle,
} from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { buyerNav } from "@/components/buyer/buyer-nav";
import { formatKes } from "@/lib/catalog";
import { BuyerRefundPanel } from "@/components/refunds/buyer-refund-panel";
import { ReportSafetyDialog } from "@/components/safety/report-safety-dialog";
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableEmptyState, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";
import {
  fulfillmentLabel,
  shipmentStatusClasses,
  shipmentStatusLabel,
  type Shipment,
} from "@/lib/shipping";
import {
  orderStatusClasses,
  orderStatusLabel,
  type BuyerOrder,
} from "@/lib/orders";
import {
  paymentStatusClasses,
  paymentStatusLabel,
  type Payment,
  type PaymentAttempt,
} from "@/lib/payments";

export default function BuyerOrderDetailPage() {
  const params = useParams<{ id: string }>();
  const orderId = Number(params.id);
  const { authFetch, user, loading: authLoading } = useAuth();

  const [order, setOrder] = useState<BuyerOrder | null>(null);
  const [shipments, setShipments] = useState<Shipment[]>([]);
  const [payment, setPayment] = useState<Payment | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [paymentBusy, setPaymentBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const refreshOrderAfterPayment = useCallback(async () => {
    if (!Number.isFinite(orderId)) return;

    try {
      const [orderResponse, shipmentResponse] = await Promise.all([
        authFetch<BuyerOrder>(`/buyer/orders/${orderId}`),
        authFetch<Shipment[]>(`/buyer/orders/${orderId}/shipments`),
      ]);

      setOrder(orderResponse);
      setShipments(shipmentResponse);
    } catch {
      // Payment refresh remains independent from secondary refresh failures.
    }
  }, [authFetch, orderId]);

  const loadPayment = useCallback(async () => {
    if (!Number.isFinite(orderId)) return;

    try {
      const response = await authFetch<Payment>(
        `/buyer/orders/${orderId}/payment`
      );
      setPayment(response);

      if (response.status === "PAID") {
        await refreshOrderAfterPayment();
      }
    } catch {
      setPayment(null);
    }
  }, [authFetch, orderId, refreshOrderAfterPayment]);

  const load = useCallback(async () => {
    if (!Number.isFinite(orderId)) return;

    setLoading(true);
    setError(null);

    try {
      const [orderResponse, shipmentResponse] = await Promise.all([
        authFetch<BuyerOrder>(`/buyer/orders/${orderId}`),
        authFetch<Shipment[]>(`/buyer/orders/${orderId}/shipments`),
      ]);

      setOrder(orderResponse);
      setShipments(shipmentResponse);

      try {
        const paymentResponse = await authFetch<Payment>(
          `/buyer/orders/${orderId}/payment`
        );
        setPayment(paymentResponse);
      } catch {
        setPayment(null);
      }
    } catch (cause) {
      setError(
        cause instanceof Error ? cause.message : "Unable to load this order."
      );
    } finally {
      setLoading(false);
    }
  }, [authFetch, orderId]);

  useEffect(() => {
    if (authLoading || !user?.roles.includes("BUYER")) return;
    void Promise.resolve().then(load);
  }, [authLoading, user, load]);

  useEffect(() => {
    if (!payment || !["PROCESSING", "PENDING"].includes(payment.status)) {
      return;
    }

    const timer = window.setInterval(() => {
      void loadPayment();
    }, 3000);

    return () => window.clearInterval(timer);
  }, [payment, loadPayment]);

  async function cancel() {
    if (!order || order.status !== "PENDING_PAYMENT") return;

    setBusy(true);
    setError(null);

    try {
      setOrder(
        await authFetch<BuyerOrder>(`/buyer/orders/${order.id}/cancel`, {
          method: "POST",
        })
      );

      setShipments(
        await authFetch<Shipment[]>(`/buyer/orders/${order.id}/shipments`)
      );
    } catch (cause) {
      setError(
        cause instanceof Error ? cause.message : "Unable to cancel this order."
      );
    } finally {
      setBusy(false);
    }
  }

  async function createOrRetryPayment(phoneNumber: string) {
    if (!order) return;

    setPaymentBusy(true);
    setError(null);

    try {
      const idempotencyKey =
        typeof crypto !== "undefined" && "randomUUID" in crypto
          ? `order-${order.id}-mpesa-${crypto.randomUUID()}`
          : `order-${order.id}-mpesa-${Date.now()}`;

      const response = await authFetch<Payment>(
        `/buyer/orders/${order.id}/payment`,
        {
          method: "POST",
          body: JSON.stringify({
            method: "MPESA",
            idempotencyKey,
            phoneNumber,
          }),
        }
      );

      setPayment(response);
    } catch (cause) {
      setError(
        cause instanceof Error ? cause.message : "Unable to start payment."
      );
      await loadPayment();
    } finally {
      setPaymentBusy(false);
    }
  }

  return (
    <RouteGuard roles={["BUYER"]}>
      <DashboardShell title="Order detail" subtitle="Payment, fulfilment, delivery and refund information for your order." nav={buyerNav}>
          <Link
            href="/buyer/orders"
            className="text-sm font-bold text-primary hover:underline"
          >
            ← Back to orders
          </Link>
          {order && <div className="mt-3 flex flex-wrap gap-4">{order.sellerOrders.map((sellerOrder) => <ReportSafetyDialog key={sellerOrder.id} entityType="SELLER_ORDER" entityId={sellerOrder.id} subjectKind="SELLER" related={{relatedOrderId:order.id,relatedSellerOrderId:sellerOrder.id}} label={`Report ${sellerOrder.sellerName}`} />)}</div>}

          {error && (
            <div className="mt-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-bold text-red-700">
              {error}
            </div>
          )}

          {loading ? (
            <div className="mt-6 flex items-center gap-2 rounded-3xl border bg-white p-6 text-sm text-muted-foreground">
              <LoaderCircle className="size-4 animate-spin" />
              Loading order...
            </div>
          ) : (
            order && (
              <div className="mt-6 grid gap-6 lg:grid-cols-[1fr_360px]">
                <div className="space-y-6">
                  <section className="rounded-[2rem] border bg-white p-6">
                    <div className="flex flex-wrap items-start justify-between gap-4">
                      <div>
                        <p className="eyebrow">Order</p>
                        <h1 className="mt-2 text-3xl font-black text-navy">
                          {order.orderNumber}
                        </h1>
                        <span
                          className={`mt-3 inline-flex rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${orderStatusClasses(order.status)}`}
                        >
                          {orderStatusLabel(order.status)}
                        </span>
                      </div>
                      <PackageCheck className="size-8 text-primary" />
                    </div>

                    {order.status === "PENDING_PAYMENT" && order.paymentDueAt && (
                      <div className="mt-5 flex items-center gap-2 rounded-2xl bg-amber-50 p-4 text-sm font-bold text-amber-800">
                        <Clock3 className="size-5" />
                        Payment due {new Date(order.paymentDueAt).toLocaleString()}
                      </div>
                    )}
                  </section>

                  <section className="rounded-[2rem] border bg-white p-6">
                    <h2 className="font-black text-navy">Items</h2>
                    <ResponsiveTableWrapper className="mt-4"><OperationalTable className="min-w-[760px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Product</TableHeader><TableHeader>Seller / SKU</TableHeader><TableHeader>Fulfillment</TableHeader><TableHeader>Qty</TableHeader><TableHeader>Unit price</TableHeader><TableHeader>Subtotal</TableHeader></TableRow></TableHead><TableBody>{order.items.map(item=><TableRow key={item.id}><TableCell className="data-table-key">{item.productName}</TableCell><TableCell><p>{item.sellerName}</p><p className="font-mono text-xs text-muted-foreground">{item.sku}</p></TableCell><TableCell>{fulfillmentLabel(item.fulfillmentType)}</TableCell><TableCell>{item.quantity}</TableCell><TableCell className="whitespace-nowrap">{formatKes(item.unitPrice)}</TableCell><TableCell className="data-table-value whitespace-nowrap">{formatKes(item.lineSubtotal)}</TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper>
                  </section>

                  <PaymentPanel
                    payment={payment}
                    orderStatus={order.status}
                    defaultPhoneNumber={order.phoneNumber}
                    busy={paymentBusy}
                    onCreateOrRetry={createOrRetryPayment}
                    onRefresh={loadPayment}
                  />

                  <BuyerRefundPanel
                    orderId={order.id}
                    orderNumber={order.orderNumber}
                    totalAmount={order.totalAmount}
                    orderStatus={order.status}
                  />

                  <section className="rounded-[2rem] border bg-white p-6">
                    <div className="flex items-center gap-3">
                      <Truck className="size-5 text-primary" />
                      <div>
                        <p className="eyebrow">Shipping</p>
                        <h2 className="text-xl font-black text-navy">
                          Track your delivery
                        </h2>
                      </div>
                    </div>

                    {shipments.length > 1 && <ResponsiveTableWrapper className="mt-5"><OperationalTable><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Shipment</TableHeader><TableHeader>Seller</TableHeader><TableHeader>Fulfillment</TableHeader><TableHeader>Zone</TableHeader><TableHeader>Status</TableHeader><TableHeader>Updated</TableHeader></TableRow></TableHead><TableBody>{shipments.map(shipment=><TableRow key={shipment.id}><TableCell className="font-bold">#{shipment.id}</TableCell><TableCell>{shipment.sellerName}</TableCell><TableCell>{fulfillmentLabel(shipment.fulfillmentType)}</TableCell><TableCell>{shipment.shippingZoneName||"—"}</TableCell><TableCell><span className={`status-pill ${shipmentStatusClasses(shipment.status)}`}>{shipmentStatusLabel(shipment.status)}</span></TableCell><TableCell className="whitespace-nowrap text-xs text-muted-foreground">{shipment.updatedAt?new Date(shipment.updatedAt).toLocaleString():"—"}</TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper>}
                    <div className={`${shipments.length > 1 ? "mt-6" : "mt-5"} space-y-4`}>
                      {shipments.length === 0 ? (
                        <p className="text-sm text-muted-foreground">
                          No operational shipment has been created for this order.
                        </p>
                      ) : (
                        shipments.map((shipment) => (
                          <BuyerShipmentCard key={shipment.id} shipment={shipment} />
                        ))
                      )}
                    </div>
                  </section>

                  <section className="rounded-[2rem] border bg-white p-6">
                    <div className="flex gap-3">
                      <MapPin className="mt-0.5 size-5 shrink-0 text-primary" />
                      <div>
                        <h2 className="font-black text-navy">Delivery address</h2>
                        <p className="mt-2 text-sm font-bold text-slate-800">
                          {order.recipientName} · {maskPhone(order.phoneNumber)}
                        </p>
                        <p className="mt-1 text-sm leading-6 text-muted-foreground">
                          {order.addressLine1}
                          {order.addressLine2 ? `, ${order.addressLine2}` : ""}
                          {order.area ? `, ${order.area}` : ""}
                          <br />
                          {order.city}, {order.country}
                          {order.deliveryInstructions ? (
                            <>
                              <br />
                              Instructions: {order.deliveryInstructions}
                            </>
                          ) : null}
                        </p>
                      </div>
                    </div>
                  </section>
                </div>

                <aside className="h-fit rounded-[2rem] border bg-white p-6">
                  <h2 className="text-lg font-black text-navy">Order total</h2>
                  <div className="mt-5 space-y-3 text-sm">
                    <div className="flex justify-between">
                      <span className="text-slate-600">Subtotal</span>
                      <span className="font-bold">{formatKes(order.subtotal)}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-slate-600">Shipping</span>
                      <span className="font-bold">
                        {order.shippingAmount === 0
                          ? "FREE"
                          : formatKes(order.shippingAmount)}
                      </span>
                    </div>
                    <div className="flex items-end justify-between border-t pt-4">
                      <span className="font-black text-navy">Total</span>
                      <span className="text-2xl font-black text-navy">
                        {formatKes(order.totalAmount)}
                      </span>
                    </div>
                  </div>

                  {order.status === "PENDING_PAYMENT" && (
                    <button
                      type="button"
                      onClick={() => void cancel()}
                      disabled={busy || paymentBusy}
                      className="btn btn-outline mt-5 w-full"
                    >
                      {busy ? (
                        <LoaderCircle className="size-4 animate-spin" />
                      ) : (
                        <XCircle className="size-4" />
                      )}
                      Cancel unpaid order
                    </button>
                  )}
                </aside>
              </div>
            )
          )}
      </DashboardShell>
    </RouteGuard>
  );
}

function PaymentPanel({
  payment,
  orderStatus,
  defaultPhoneNumber,
  busy,
  onCreateOrRetry,
  onRefresh,
}: {
  payment: Payment | null;
  orderStatus: string;
  defaultPhoneNumber: string;
  busy: boolean;
  onCreateOrRetry: (phoneNumber: string) => Promise<void>;
  onRefresh: () => Promise<void>;
}) {
  const [phoneNumber, setPhoneNumber] = useState(defaultPhoneNumber ?? "");
  const [phoneError, setPhoneError] = useState<string | null>(null);

  const latestAttempt = useMemo(
    () => payment?.attempts.at(-1) ?? null,
    [payment]
  );

  const activeAttempt = useMemo(
    () => payment?.attempts.findLast((attempt) =>
      ["CREATED", "SUBMITTED", "PENDING"].includes(attempt.status)
    ) ?? null,
    [payment]
  );

  const isReconciling =
    activeAttempt?.failureCode === "DARAJA_RECONCILING";

  const hasUncertainLatestAttempt =
    latestAttempt?.failureCode === "DARAJA_TIMEOUT" ||
    latestAttempt?.failureCode === "DARAJA_RECONCILING";

  const canCreate =
    orderStatus === "PENDING_PAYMENT" &&
    (!payment || (payment.status === "FAILED" && !hasUncertainLatestAttempt));

  const isWaiting =
    payment?.status === "PROCESSING" || payment?.status === "PENDING";

  const failedAttempts = useMemo(
    () => payment?.attempts.filter((attempt) => attempt.status === "FAILED") ?? [],
    [payment]
  );

  const successfulAttempt = useMemo(
    () => payment?.attempts.findLast((attempt) => attempt.status === "SUCCEEDED") ?? null,
    [payment]
  );

  function normalizeKenyanPhone(value: string) {
    let digits = value.replace(/\D/g, "");

    if (digits.startsWith("0") && digits.length === 10) {
      digits = `254${digits.slice(1)}`;
    } else if (
      (digits.startsWith("7") || digits.startsWith("1")) &&
      digits.length === 9
    ) {
      digits = `254${digits}`;
    }

    return digits;
  }

  async function submitPayment() {
    const normalized = normalizeKenyanPhone(phoneNumber);

    if (!/^254(7|1)\d{8}$/.test(normalized)) {
      setPhoneError(
        "Enter a valid Kenyan M-PESA number, for example 0712345678."
      );
      return;
    }

    setPhoneError(null);
    setPhoneNumber(normalized);
    await onCreateOrRetry(normalized);
  }

  const waitingTitle = isReconciling
    ? "Verifying your M-PESA payment"
    : failedAttempts.length > 0
      ? "A new M-PESA request is in progress"
      : "Waiting for M-PESA confirmation";

  const waitingBody = isReconciling
    ? "M-PESA confirmation is delayed. Please do not retry or make another payment while NexaMarket verifies this transaction."
    : failedAttempts.length > 0
      ? "An earlier attempt did not complete. Check your phone for the latest M-PESA prompt. This page will update automatically."
      : "Check your phone and complete the M-PESA prompt. This page will update automatically.";

  return (
    <section className="rounded-[2rem] border bg-white p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="flex items-center gap-3">
          <Smartphone className="size-5 text-primary" />
          <div>
            <p className="eyebrow">Payment</p>
            <h2 className="text-xl font-black text-navy">Pay with M-PESA</h2>
          </div>
        </div>

        {payment && (
          <span
            className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${paymentStatusClasses(payment.status)}`}
          >
            {paymentStatusLabel(payment.status)}
          </span>
        )}
      </div>

      {canCreate && (
        <div className="mt-5 rounded-2xl border bg-surface-soft p-4">
          <label htmlFor="mpesa-phone" className="text-sm font-black text-navy">
            M-PESA phone number
          </label>
          <p className="mt-1 text-xs leading-5 text-muted-foreground">
            We will send a new STK prompt to this number. Previous failed attempts remain in your payment history.
          </p>

          <input
            id="mpesa-phone"
            type="tel"
            inputMode="tel"
            autoComplete="tel"
            value={phoneNumber}
            onChange={(event) => {
              setPhoneNumber(event.target.value);
              setPhoneError(null);
            }}
            placeholder="0712345678"
            className="mt-3 w-full rounded-xl border bg-white px-4 py-3 text-sm font-bold text-navy outline-none transition focus:border-primary"
          />

          {phoneError && (
            <p className="mt-2 text-xs font-bold text-red-700">{phoneError}</p>
          )}

          <button
            type="button"
            disabled={busy}
            onClick={() => void submitPayment()}
            className="btn btn-primary mt-4 w-full sm:w-auto"
          >
            {busy ? (
              <LoaderCircle className="size-4 animate-spin" />
            ) : (
              <Smartphone className="size-4" />
            )}
            {payment ? "Retry M-PESA payment" : "Send M-PESA prompt"}
          </button>
        </div>
      )}

      {!payment && !canCreate && (
        <p className="mt-5 text-sm leading-6 text-muted-foreground">
          This order is not currently awaiting a payment.
        </p>
      )}

      {payment && (
        <>
          <div className="mt-5 grid gap-3 sm:grid-cols-2">
            <Info label="Payment reference" value={maskIdentifier(payment.paymentReference)} />
            <Info label="Method" value="M-PESA" />
            <Info label="Amount" value={formatKes(payment.amount)} />
            <Info label="Currency" value={payment.currency} />
          </div>

          {isWaiting && (
            <div className="mt-5 flex gap-3 rounded-2xl border border-amber-200 bg-amber-50 p-4">
              <LoaderCircle className="mt-0.5 size-5 shrink-0 animate-spin text-amber-700" />
              <div>
                <p className="font-black text-amber-900">{waitingTitle}</p>
                <p className="mt-1 text-sm leading-6 text-amber-800">{waitingBody}</p>
                {activeAttempt && (
                  <p className="mt-2 text-xs font-bold text-amber-900">
                    Active attempt #{activeAttempt.attemptNumber}
                  </p>
                )}
              </div>
            </div>
          )}

          {payment.status === "PAID" && (
            <div className="mt-5 flex gap-3 rounded-2xl border border-emerald-200 bg-emerald-50 p-4">
              <CheckCircle2 className="mt-0.5 size-5 shrink-0 text-emerald-700" />
              <div>
                <p className="font-black text-emerald-900">Payment confirmed</p>
                <p className="mt-1 text-sm text-emerald-800">
                  {payment.paidAt
                    ? `Paid ${new Date(payment.paidAt).toLocaleString()}`
                    : "Your M-PESA payment has been confirmed."}
                </p>
                {successfulAttempt?.providerReference &&
                  successfulAttempt.providerReference !== successfulAttempt.checkoutRequestId && (
                    <p className="mt-2 text-sm font-black text-emerald-900">
                      Receipt ending {lastFour(successfulAttempt.providerReference)}
                    </p>
                  )}
                {successfulAttempt?.providerReference === successfulAttempt?.checkoutRequestId && (
                  <p className="mt-2 text-sm font-bold text-emerald-900">
                    Confirmed by M-PESA status verification.
                  </p>
                )}
              </div>
            </div>
          )}

          {payment.status === "FAILED" && (
            <div className="mt-5 rounded-2xl border border-red-200 bg-red-50 p-4">
              <p className="font-black text-red-900">Payment was not completed</p>
              <p className="mt-1 text-sm leading-6 text-red-700">
                Your order is still waiting for payment. Review the latest attempt below, then retry when you are ready.
              </p>
            </div>
          )}

          <div className="mt-6">
            <p className="text-sm font-black text-navy">Payment attempts</p>
            <ResponsiveTableWrapper className="mt-3"><OperationalTable className="min-w-[820px]"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Attempt</TableHeader><TableHeader>Status</TableHeader><TableHeader>Provider reference</TableHeader><TableHeader>Initiated</TableHeader><TableHeader>Completed</TableHeader><TableHeader>Outcome</TableHeader></TableRow></TableHead><TableBody>{payment.attempts.length===0?<TableEmptyState colSpan={6}>No payment attempts recorded.</TableEmptyState>:payment.attempts.map(attempt=>{const state=attemptPresentation(attempt);return <TableRow key={attempt.id}><TableCell className="font-bold">#{attempt.attemptNumber}</TableCell><TableCell><span className={`status-pill ${state.classes}`}>{state.label}</span></TableCell><TableCell className="text-xs">{attempt.providerReference?`••••${lastFour(attempt.providerReference)}`:maskIdentifier(attempt.checkoutRequestId||attempt.merchantRequestId)}</TableCell><TableCell className="whitespace-nowrap text-xs text-muted-foreground">{new Date(attempt.initiatedAt).toLocaleString()}</TableCell><TableCell className="whitespace-nowrap text-xs text-muted-foreground">{attempt.completedAt?new Date(attempt.completedAt).toLocaleString():"—"}</TableCell><TableCell className="max-w-sm text-xs">{state.message}</TableCell></TableRow>})}</TableBody></OperationalTable></ResponsiveTableWrapper>
          </div>

          <div className="mt-5 flex flex-wrap gap-3">
            <button
              type="button"
              disabled={busy}
              onClick={() => void onRefresh()}
              className="btn btn-outline"
            >
              <RefreshCw className="size-4" />
              Refresh payment
            </button>
          </div>
        </>
      )}
    </section>
  );
}

function attemptPresentation(attempt: PaymentAttempt) {
  if (attempt.status === "SUCCEEDED") {
    return {
      label: "Paid",
      message: "M-PESA confirmed this payment attempt.",
      classes: "bg-emerald-100 text-emerald-800",
    };
  }

  if (attempt.status === "SUBMITTED" || attempt.status === "PENDING" || attempt.status === "CREATED") {
    return {
      label: "In progress",
      message: "Waiting for confirmation from M-PESA. Check your phone for the latest prompt.",
      classes: "bg-amber-100 text-amber-800",
    };
  }

  if (attempt.failureCode === "DARAJA_RECONCILING" || attempt.failureCode === "DARAJA_TIMEOUT") {
    return {
      label: "Verifying",
      message: "M-PESA confirmation is delayed. Do not retry while NexaMarket verifies this transaction.",
      classes: "bg-amber-100 text-amber-800",
    };
  }

  if (attempt.status === "CANCELLED") {
    return {
      label: "Cancelled",
      message: "This payment attempt was cancelled. Your order remains available for payment.",
      classes: "bg-slate-100 text-slate-700",
    };
  }

  return {
    label: "Not completed",
    message: friendlyFailureMessage(attempt.failureMessage),
    classes: "bg-red-100 text-red-800",
  };
}

function friendlyFailureMessage(value: string | null) {
  if (!value) return "M-PESA did not complete this attempt.";

  const lower = value.toLowerCase();
  if (lower.includes("cancel")) {
    return "The M-PESA prompt was cancelled. Your order is still available for payment.";
  }
  if (lower.includes("timeout") || lower.includes("timed out")) {
    return "M-PESA confirmation was delayed. NexaMarket will verify the transaction before another payment is attempted.";
  }
  if (lower.includes("insufficient")) {
    return "M-PESA reported insufficient funds. You can retry when funds are available.";
  }
  if (lower.includes("pin")) {
    return "M-PESA could not complete the payment. Check your PIN and try again.";
  }

  return "M-PESA did not complete this attempt. Retry only when the payment status is confirmed as failed.";
}

function maskIdentifier(value: string | null | undefined) {
  if (!value) return "—";
  const trimmed = value.trim();
  if (trimmed.length <= 8) return `••••${trimmed.slice(-4)}`;
  return `${trimmed.slice(0, 4)}••••${trimmed.slice(-4)}`;
}

function lastFour(value: string) {
  return value.slice(-4);
}

function maskPhone(value: string | null | undefined) {
  if (!value) return "—";
  const digits = value.replace(/\D/g, "");
  if (digits.length < 4) return "••••";
  return `••••••${digits.slice(-4)}`;
}

function Info({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-2xl bg-surface-soft p-4">
      <p className="text-[10px] font-black uppercase tracking-wider text-muted-foreground">
        {label}
      </p>
      <p className="mt-1 break-all text-sm font-black text-navy">{value}</p>
    </div>
  );
}

function BuyerShipmentCard({ shipment }: { shipment: Shipment }) {
  return (
    <article className="rounded-2xl border p-5">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="font-black text-navy">{shipment.sellerName}</p>
          <p className="mt-1 text-xs text-muted-foreground">
            {fulfillmentLabel(shipment.fulfillmentType)}
            {shipment.shippingZoneName ? ` · ${shipment.shippingZoneName}` : ""}
          </p>
        </div>

        <span
          className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${shipmentStatusClasses(shipment.status)}`}
        >
          {shipmentStatusLabel(shipment.status)}
        </span>
      </div>

      <div className="mt-5 space-y-4">
        {shipment.events.map((event) => (
          <div key={event.id} className="flex gap-3">
            <span className="mt-1 size-3 shrink-0 rounded-full bg-primary" />
            <div>
              <p className="text-sm font-black text-navy">
                {shipmentStatusLabel(event.status)}
              </p>
              <p className="mt-1 text-xs text-muted-foreground">
                {new Date(event.occurredAt).toLocaleString()}
              </p>
              {event.note && (
                <p className="mt-1 text-sm text-slate-700">{event.note}</p>
              )}
            </div>
          </div>
        ))}
      </div>

      {shipment.deliveryProof && (
        <div className="mt-5 rounded-2xl border border-emerald-200 bg-emerald-50 p-4">
          <p className="font-black text-emerald-900">Delivery confirmed</p>
          <p className="mt-1 text-sm text-emerald-800">
            {shipment.deliveryProof.recipientName || "Recipient confirmed"} ·{" "}
            {shipment.deliveryProof.proofType.replaceAll("_", " ")}
          </p>

          {shipment.deliveryProof.notes && (
            <p className="mt-2 text-sm text-emerald-800">
              {shipment.deliveryProof.notes}
            </p>
          )}
        </div>
      )}
    </article>
  );
}
