"use client";

import { useCallback, useEffect, useState } from "react";
import {
  CheckCircle2,
  CircleX,
  LoaderCircle,
  RefreshCw,
} from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { adminNav } from "@/components/admin/admin-nav";
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableEmptyState, TableHead, TableHeader, TableRow } from "@/components/ui/operational-table";
import { formatKes } from "@/lib/catalog";
import {
  paymentStatusClasses,
  paymentStatusLabel,
  type Payment,
} from "@/lib/payments";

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
          <ResponsiveTableWrapper>
            <OperationalTable className="min-w-[1100px]">
              <TableHead><TableRow className="hover:bg-transparent"><TableHeader>Payment reference</TableHeader><TableHeader>Order</TableHeader><TableHeader>Amount</TableHeader><TableHeader>Method / provider</TableHeader><TableHeader>Status</TableHeader><TableHeader>Created / updated</TableHeader><TableHeader>Attempts</TableHeader><TableHeader className="text-right">Action</TableHeader></TableRow></TableHead>
              <TableBody>{payments.map((payment) => <TableRow key={payment.id}>
                <TableCell><p className="data-table-key">{payment.paymentReference}</p><p className="text-xs text-muted-foreground">Payment #{payment.id}</p></TableCell>
                <TableCell><p className="font-bold">{payment.orderNumber}</p><p className="text-xs text-muted-foreground">Order #{payment.orderId}</p></TableCell>
                <TableCell className="data-table-value whitespace-nowrap">{formatKes(payment.amount)}</TableCell>
                <TableCell><p>{payment.method.replaceAll("_", " ")}</p><p className="text-xs text-muted-foreground">{payment.provider.replaceAll("_", " ")}</p></TableCell>
                <TableCell><span className={`status-pill ${paymentStatusClasses(payment.status)}`}>{paymentStatusLabel(payment.status)}</span>{payment.paidAt && <p className="mt-1 whitespace-nowrap text-xs text-emerald-700">Paid {new Date(payment.paidAt).toLocaleString()}</p>}</TableCell>
                <TableCell className="whitespace-nowrap text-xs text-muted-foreground"><p>{payment.createdAt ? new Date(payment.createdAt).toLocaleString() : "—"}</p><p>{payment.updatedAt ? new Date(payment.updatedAt).toLocaleString() : "—"}</p></TableCell>
                <TableCell><details><summary className="cursor-pointer font-bold text-primary">{payment.attempts.length} attempt{payment.attempts.length === 1 ? "" : "s"}</summary><div className="mt-3 w-[760px] max-w-[75vw]"><AttemptsTable payment={payment} /></div></details></TableCell>
                <TableCell><PaymentActions payment={payment} busy={busyId === payment.id} onConfirm={confirm} onFail={fail} /></TableCell>
              </TableRow>)}</TableBody>
            </OperationalTable>
          </ResponsiveTableWrapper>
        )}
      </DashboardShell>
    </RouteGuard>
  );
}

function PaymentActions({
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
      canOperate ? <div className="flex justify-end gap-2">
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
            <span className="sr-only">Manual confirm payment {payment.paymentReference}</span><span aria-hidden="true">Confirm</span>
          </button>

          <button
            type="button"
            disabled={busy}
            onClick={() => void onFail(payment)}
            className="btn border border-red-200 bg-red-50 text-red-700 hover:bg-red-100"
          >
            <CircleX className="size-4" />
            <span className="sr-only">Manual fail payment {payment.paymentReference}</span><span aria-hidden="true">Fail</span>
          </button>
        </div> : <span className="block text-right text-xs text-muted-foreground">No action</span>
  );
}

function AttemptsTable({ payment }: { payment: Payment }) {
  return <ResponsiveTableWrapper><OperationalTable className="min-w-[720px] bg-white"><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Attempt</TableHeader><TableHeader>Status</TableHeader><TableHeader>Provider reference</TableHeader><TableHeader>Initiated</TableHeader><TableHeader>Completed</TableHeader><TableHeader>Failure</TableHeader></TableRow></TableHead><TableBody>{payment.attempts.length === 0 ? <TableEmptyState colSpan={6}>No attempts recorded.</TableEmptyState> : payment.attempts.map((attempt) => <TableRow key={attempt.id}><TableCell className="font-bold">#{attempt.attemptNumber}</TableCell><TableCell>{attempt.status.replaceAll("_", " ")}</TableCell><TableCell className="max-w-48 break-all text-xs">{attempt.providerReference || "—"}</TableCell><TableCell className="whitespace-nowrap text-xs">{new Date(attempt.initiatedAt).toLocaleString()}</TableCell><TableCell className="whitespace-nowrap text-xs">{attempt.completedAt ? new Date(attempt.completedAt).toLocaleString() : "—"}</TableCell><TableCell className="max-w-56 text-xs text-red-700">{attempt.failureCode ? `${attempt.failureCode}${attempt.failureMessage ? ` · ${attempt.failureMessage}` : ""}` : "—"}</TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper>;
}
