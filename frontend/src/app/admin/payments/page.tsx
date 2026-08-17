"use client";

import { useCallback, useEffect, useState } from "react";
import {
  CheckCircle2,
  CircleX,
  CreditCard,
  LoaderCircle,
  RefreshCw,
} from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { formatKes } from "@/lib/catalog";
import {
  paymentStatusClasses,
  paymentStatusLabel,
  type Payment,
} from "@/lib/payments";

const adminNav = [
  { label: "Overview", href: "/admin/dashboard" },
  { label: "Payments", href: "/admin/payments" },
  { label: "Finance", href: "/admin/finance" },
  { label: "Shipping", href: "/admin/shipping" },
  { label: "Sellers", href: "/admin/dashboard#sellers" },
  { label: "Agents", href: "/admin/dashboard#agents" },
];

export default function AdminPaymentsPage() {
  const { authFetch } = useAuth();

  const [payments, setPayments] = useState<Payment[]>([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);

    try {
      setPayments(
        await authFetch<Payment[]>("/admin/payments")
      );
    } catch (cause) {
      setError(
        cause instanceof Error
          ? cause.message
          : "Unable to load payments."
      );
    } finally {
      setLoading(false);
    }
  }, [authFetch]);

  useEffect(() => {
    void Promise.resolve().then(load);
  }, [load]);

  async function confirm(payment: Payment) {
    setBusyId(payment.id);
    setError(null);

    try {
      const updated = await authFetch<Payment>(
        `/admin/payments/${payment.id}/manual-confirm`,
        {
          method: "POST",
          body: JSON.stringify({
            providerReference:
              `ADMIN-MANUAL-${payment.id}-${Date.now()}`,
          }),
        }
      );

      setPayments((current) =>
        current.map((row) =>
          row.id === updated.id ? updated : row
        )
      );
    } catch (cause) {
      setError(
        cause instanceof Error
          ? cause.message
          : "Unable to confirm payment."
      );
    } finally {
      setBusyId(null);
    }
  }

  async function fail(payment: Payment) {
    setBusyId(payment.id);
    setError(null);

    try {
      const updated = await authFetch<Payment>(
        `/admin/payments/${payment.id}/manual-fail`,
        {
          method: "POST",
          body: JSON.stringify({
            failureCode: "ADMIN_MANUAL_TEST_FAILURE",
            failureMessage:
              "Payment failed during MANUAL_TEST validation.",
          }),
        }
      );

      setPayments((current) =>
        current.map((row) =>
          row.id === updated.id ? updated : row
        )
      );
    } catch (cause) {
      setError(
        cause instanceof Error
          ? cause.message
          : "Unable to fail payment."
      );
    } finally {
      setBusyId(null);
    }
  }

  return (
    <RouteGuard roles={["ADMIN"]}>
      <DashboardShell
        title="Payments"
        subtitle="Inspect Buyer payment attempts and validate the provider-neutral payment lifecycle."
        nav={adminNav}
      >
        <div className="mb-5 flex flex-wrap items-center justify-between gap-4 rounded-2xl border bg-white p-4">
          <div>
            <p className="font-black text-navy">
              Payment operations
            </p>
            <p className="text-sm text-muted-foreground">
              Phase 23 uses MANUAL_TEST confirmation before
              real provider integration.
            </p>
          </div>

          <button
            type="button"
            onClick={() => void load()}
            disabled={loading}
            className="icon-button"
          >
            <RefreshCw
              className={`size-4 ${
                loading ? "animate-spin" : ""
              }`}
            />
          </button>
        </div>

        {error && (
          <div className="mb-5 rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-semibold text-red-700">
            {error}
          </div>
        )}

        {loading ? (
          <div className="flex items-center gap-2 rounded-3xl border bg-white p-6 text-sm text-muted-foreground">
            <LoaderCircle className="size-4 animate-spin" />
            Loading payments...
          </div>
        ) : payments.length === 0 ? (
          <div className="rounded-3xl border bg-white p-6 text-sm text-muted-foreground">
            No payments have been created yet.
          </div>
        ) : (
          <div className="space-y-5">
            {payments.map((payment) => (
              <PaymentCard
                key={payment.id}
                payment={payment}
                busy={busyId === payment.id}
                onConfirm={confirm}
                onFail={fail}
              />
            ))}
          </div>
        )}
      </DashboardShell>
    </RouteGuard>
  );
}

function PaymentCard({
  payment,
  busy,
  onConfirm,
  onFail,
}: {
  payment: Payment;
  busy: boolean;
  onConfirm: (payment: Payment) => Promise<void>;
  onFail: (payment: Payment) => Promise<void>;
}) {
  const canOperate =
    payment.provider === "MANUAL_TEST" &&
    payment.status !== "PAID" &&
    payment.status !== "CANCELLED" &&
    payment.status !== "EXPIRED" &&
    payment.status !== "REFUNDED";

  return (
    <article className="rounded-[2rem] border bg-white p-5 sm:p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="flex gap-3">
          <span className="grid size-11 shrink-0 place-items-center rounded-xl bg-primary/10 text-primary">
            <CreditCard className="size-5" />
          </span>

          <div>
            <p className="text-xs font-black uppercase tracking-wider text-primary">
              Payment #{payment.id}
            </p>

            <h2 className="mt-1 text-xl font-black text-navy">
              {payment.orderNumber}
            </h2>

            <p className="mt-1 text-sm text-muted-foreground">
              Order #{payment.orderId}
            </p>
          </div>
        </div>

        <span
          className={`rounded-full px-3 py-1 text-[10px] font-black uppercase tracking-wider ${paymentStatusClasses(
            payment.status
          )}`}
        >
          {paymentStatusLabel(payment.status)}
        </span>
      </div>

      <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Info
          label="Amount"
          value={formatKes(payment.amount)}
        />

        <Info
          label="Method"
          value={payment.method.replaceAll("_", " ")}
        />

        <Info
          label="Provider"
          value={payment.provider.replaceAll("_", " ")}
        />

        <Info
          label="Payment reference"
          value={payment.paymentReference}
        />
      </div>

      {payment.paidAt && (
        <div className="mt-4 flex gap-3 rounded-2xl border border-emerald-200 bg-emerald-50 p-4">
          <CheckCircle2 className="mt-0.5 size-5 shrink-0 text-emerald-700" />

          <div>
            <p className="font-black text-emerald-900">
              Payment confirmed
            </p>

            <p className="mt-1 text-sm text-emerald-800">
              {new Date(payment.paidAt).toLocaleString()}
            </p>
          </div>
        </div>
      )}

      <div className="mt-6">
        <p className="text-xs font-black uppercase tracking-wider text-muted-foreground">
          Attempts
        </p>

        <div className="mt-3 space-y-3">
          {payment.attempts.map((attempt) => (
            <div
              key={attempt.id}
              className="rounded-2xl border bg-surface-soft p-4"
            >
              <div className="flex flex-wrap justify-between gap-3">
                <div>
                  <p className="font-black text-navy">
                    Attempt #{attempt.attemptNumber}
                  </p>

                  <p className="mt-1 text-xs text-muted-foreground">
                    {new Date(
                      attempt.initiatedAt
                    ).toLocaleString()}
                  </p>
                </div>

                <span className="text-xs font-black uppercase tracking-wider text-slate-700">
                  {attempt.status.replaceAll("_", " ")}
                </span>
              </div>

              <div className="mt-3 grid gap-2 text-xs sm:grid-cols-2">
                <Detail
                  label="Idempotency key"
                  value={attempt.idempotencyKey}
                />

                <Detail
                  label="Provider reference"
                  value={attempt.providerReference || "—"}
                />

                <Detail
                  label="Failure code"
                  value={attempt.failureCode || "—"}
                />

                <Detail
                  label="Completed"
                  value={
                    attempt.completedAt
                      ? new Date(
                          attempt.completedAt
                        ).toLocaleString()
                      : "—"
                  }
                />
              </div>

              {attempt.failureMessage && (
                <div className="mt-3 rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-semibold text-red-700">
                  {attempt.failureMessage}
                </div>
              )}
            </div>
          ))}
        </div>
      </div>

      {canOperate && (
        <div className="mt-6 flex flex-wrap gap-3 border-t pt-5">
          <button
            type="button"
            disabled={busy}
            onClick={() => void onConfirm(payment)}
            className="btn btn-primary"
          >
            {busy ? (
              <LoaderCircle className="size-4 animate-spin" />
            ) : (
              <CheckCircle2 className="size-4" />
            )}
            Manual confirm
          </button>

          <button
            type="button"
            disabled={busy}
            onClick={() => void onFail(payment)}
            className="btn border border-red-200 bg-red-50 text-red-700 hover:bg-red-100"
          >
            <CircleX className="size-4" />
            Manual fail
          </button>
        </div>
      )}
    </article>
  );
}

function Info({
  label,
  value,
}: {
  label: string;
  value: string;
}) {
  return (
    <div className="rounded-2xl bg-surface-soft p-4">
      <p className="text-[10px] font-black uppercase tracking-wider text-muted-foreground">
        {label}
      </p>

      <p className="mt-1 break-all text-sm font-black text-navy">
        {value}
      </p>
    </div>
  );
}

function Detail({
  label,
  value,
}: {
  label: string;
  value: string;
}) {
  return (
    <p className="text-muted-foreground">
      {label}:{" "}
      <span className="break-all font-bold text-slate-800">
        {value}
      </span>
    </p>
  );
}
