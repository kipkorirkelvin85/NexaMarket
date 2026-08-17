"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import {
  CheckCircle2,
  Clock3,
  CreditCard,
  LoaderCircle,
  MapPin,
  PackageCheck,
  RefreshCw,
  Truck,
  XCircle,
} from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { Navbar } from "@/components/marketplace/navbar";
import { Footer } from "@/components/marketplace/footer";
import { formatKes } from "@/lib/catalog";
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

  const loadPayment = useCallback(async () => {
    if (!Number.isFinite(orderId)) return;

    try {
      const response = await authFetch<Payment>(
        `/buyer/orders/${orderId}/payment`
      );
      setPayment(response);
    } catch {
      setPayment(null);
    }
  }, [authFetch, orderId]);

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

  async function createOrRetryPayment() {
    if (!order) return;

    setPaymentBusy(true);
    setError(null);

    try {
      const nextAttempt = (payment?.attempts.length ?? 0) + 1;

      const response = await authFetch<Payment>(
        `/buyer/orders/${order.id}/payment`,
        {
          method: "POST",
          body: JSON.stringify({
            method: "MPESA",
            idempotencyKey: `order-${order.id}-attempt-${nextAttempt}`,
          }),
        }
      );

      setPayment(response);
    } catch (cause) {
      setError(
        cause instanceof Error ? cause.message : "Unable to start payment."
      );
    } finally {
      setPaymentBusy(false);
    }
  }

  return (
    <RouteGuard roles={["BUYER"]}>
      <div className="min-h-screen bg-surface-soft">
        <Navbar />

        <main className="page-shell py-10 sm:py-14">
          <Link
            href="/buyer/orders"
            className="text-sm font-bold text-primary hover:underline"
          >
            ← Back to orders
          </Link>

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
                          className={`mt-3 inline-flex rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${orderStatusClasses(
                            order.status
                          )}`}
                        >
                          {orderStatusLabel(order.status)}
                        </span>
                      </div>

                      <PackageCheck className="size-8 text-primary" />
                    </div>

                    {order.status === "PENDING_PAYMENT" &&
                      order.paymentDueAt && (
                        <div className="mt-5 flex items-center gap-2 rounded-2xl bg-amber-50 p-4 text-sm font-bold text-amber-800">
                          <Clock3 className="size-5" />
                          Payment due{" "}
                          {new Date(order.paymentDueAt).toLocaleString()}
                        </div>
                      )}
                  </section>

                  <section className="rounded-[2rem] border bg-white p-6">
                    <h2 className="font-black text-navy">Items</h2>

                    <div className="mt-4 space-y-4">
                      {order.items.map((item) => (
                        <div
                          key={item.id}
                          className="flex justify-between gap-4 border-b pb-4 last:border-0"
                        >
                          <div>
                            <p className="font-black text-navy">
                              {item.productName}
                            </p>
                            <p className="mt-1 text-xs text-muted-foreground">
                              {item.sellerName} · SKU {item.sku}
                            </p>
                            <p className="mt-1 text-xs font-bold text-primary">
                              {fulfillmentLabel(item.fulfillmentType)}
                            </p>
                            <p className="mt-2 text-sm text-slate-700">
                              {item.quantity} × {formatKes(item.unitPrice)}
                            </p>
                          </div>

                          <p className="font-black text-navy">
                            {formatKes(item.lineSubtotal)}
                          </p>
                        </div>
                      ))}
                    </div>
                  </section>

                  <PaymentPanel
                    payment={payment}
                    orderStatus={order.status}
                    busy={paymentBusy}
                    onCreateOrRetry={createOrRetryPayment}
                    onRefresh={loadPayment}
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

                    <div className="mt-5 space-y-4">
                      {shipments.length === 0 ? (
                        <p className="text-sm text-muted-foreground">
                          No operational shipment has been created for this
                          order.
                        </p>
                      ) : (
                        shipments.map((shipment) => (
                          <BuyerShipmentCard
                            key={shipment.id}
                            shipment={shipment}
                          />
                        ))
                      )}
                    </div>
                  </section>

                  <section className="rounded-[2rem] border bg-white p-6">
                    <div className="flex gap-3">
                      <MapPin className="mt-0.5 size-5 shrink-0 text-primary" />

                      <div>
                        <h2 className="font-black text-navy">
                          Delivery address
                        </h2>

                        <p className="mt-2 text-sm font-bold text-slate-800">
                          {order.recipientName} · {order.phoneNumber}
                        </p>

                        <p className="mt-1 text-sm leading-6 text-muted-foreground">
                          {order.addressLine1}
                          {order.addressLine2
                            ? `, ${order.addressLine2}`
                            : ""}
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
                      <span className="font-bold">
                        {formatKes(order.subtotal)}
                      </span>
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
        </main>

        <Footer />
      </div>
    </RouteGuard>
  );
}

function PaymentPanel({
  payment,
  orderStatus,
  busy,
  onCreateOrRetry,
  onRefresh,
}: {
  payment: Payment | null;
  orderStatus: string;
  busy: boolean;
  onCreateOrRetry: () => Promise<void>;
  onRefresh: () => Promise<void>;
}) {
  const canCreate =
    orderStatus === "PENDING_PAYMENT" &&
    (!payment || payment.status === "FAILED");

  return (
    <section className="rounded-[2rem] border bg-white p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="flex items-center gap-3">
          <CreditCard className="size-5 text-primary" />
          <div>
            <p className="eyebrow">Payment</p>
            <h2 className="text-xl font-black text-navy">
              Payment lifecycle
            </h2>
          </div>
        </div>

        {payment && (
          <span
            className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${paymentStatusClasses(
              payment.status
            )}`}
          >
            {paymentStatusLabel(payment.status)}
          </span>
        )}
      </div>

      {!payment ? (
        <div className="mt-5">
          <p className="text-sm leading-6 text-muted-foreground">
            No payment has been initiated for this order.
          </p>

          {canCreate && (
            <button
              type="button"
              disabled={busy}
              onClick={() => void onCreateOrRetry()}
              className="btn btn-primary mt-4"
            >
              {busy ? (
                <LoaderCircle className="size-4 animate-spin" />
              ) : (
                <CreditCard className="size-4" />
              )}
              Pay with M-PESA
            </button>
          )}
        </div>
      ) : (
        <>
          <div className="mt-5 grid gap-3 sm:grid-cols-2">
            <Info label="Reference" value={payment.paymentReference} />
            <Info label="Method" value={payment.method} />
            <Info label="Amount" value={formatKes(payment.amount)} />
            <Info label="Currency" value={payment.currency} />
          </div>

          {payment.status === "PAID" && (
            <div className="mt-5 flex gap-3 rounded-2xl border border-emerald-200 bg-emerald-50 p-4">
              <CheckCircle2 className="mt-0.5 size-5 shrink-0 text-emerald-700" />
              <div>
                <p className="font-black text-emerald-900">
                  Payment confirmed
                </p>
                <p className="mt-1 text-sm text-emerald-800">
                  {payment.paidAt
                    ? `Paid ${new Date(payment.paidAt).toLocaleString()}`
                    : "Your payment has been confirmed."}
                </p>
              </div>
            </div>
          )}

          {payment.status === "FAILED" && (
            <div className="mt-5 rounded-2xl border border-red-200 bg-red-50 p-4">
              <p className="font-black text-red-900">
                The last payment attempt failed.
              </p>
              <p className="mt-1 text-sm text-red-700">
                You can safely retry with a new payment attempt.
              </p>
            </div>
          )}

          <div className="mt-6">
            <p className="text-sm font-black text-navy">Payment attempts</p>

            <div className="mt-3 space-y-3">
              {payment.attempts.map((attempt) => (
                <article key={attempt.id} className="rounded-2xl border p-4">
                  <div className="flex flex-wrap justify-between gap-3">
                    <div>
                      <p className="font-black text-navy">
                        Attempt #{attempt.attemptNumber}
                      </p>
                      <p className="mt-1 text-xs text-muted-foreground">
                        {new Date(attempt.initiatedAt).toLocaleString()}
                      </p>
                    </div>

                    <span className="text-xs font-black uppercase tracking-wider text-slate-700">
                      {attempt.status.replaceAll("_", " ")}
                    </span>
                  </div>

                  {attempt.providerReference && (
                    <p className="mt-3 text-xs text-muted-foreground">
                      Provider reference:{" "}
                      <span className="font-bold text-slate-800">
                        {attempt.providerReference}
                      </span>
                    </p>
                  )}

                  {attempt.failureMessage && (
                    <p className="mt-3 text-sm font-semibold text-red-700">
                      {attempt.failureMessage}
                    </p>
                  )}
                </article>
              ))}
            </div>
          </div>

          <div className="mt-5 flex flex-wrap gap-3">
            {canCreate && (
              <button
                type="button"
                disabled={busy}
                onClick={() => void onCreateOrRetry()}
                className="btn btn-primary"
              >
                {busy ? (
                  <LoaderCircle className="size-4 animate-spin" />
                ) : (
                  <CreditCard className="size-4" />
                )}
                Retry with M-PESA
              </button>
            )}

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
            {shipment.shippingZoneName
              ? ` · ${shipment.shippingZoneName}`
              : ""}
          </p>
        </div>

        <span
          className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${shipmentStatusClasses(
            shipment.status
          )}`}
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
