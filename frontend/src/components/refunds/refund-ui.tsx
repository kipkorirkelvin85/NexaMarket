"use client";

import Link from "next/link";
import { Clock3 } from "lucide-react";
import {
  money,
  refundReasonLabel,
  refundStatusClass,
  refundStatusLabel,
  type RefundResponse,
} from "@/lib/refunds";

export function RefundStatus({ status }: { status: string }) {
  return (
    <span className={`status-pill ${refundStatusClass(status)}`}>
      {refundStatusLabel(status)}
    </span>
  );
}

export function RefundTimeline({ refund }: { refund: RefundResponse }) {
  if (!refund.events.length) return <div className="empty-state">No refund events recorded yet.</div>;

  return (
    <div className="space-y-3">
      {refund.events.map((event) => (
        <div key={event.id} className="flex gap-3 rounded-2xl border border-border bg-white p-4">
          <div className="mt-0.5 rounded-xl bg-primary/10 p-2 text-primary">
            <Clock3 className="size-4" />
          </div>
          <div className="min-w-0">
            <p className="font-black text-navy">
              {refundStatusLabel(event.eventType.replace(/^REFUND_/, ""))}
            </p>
            {event.note && <p className="mt-1 text-sm leading-6 text-muted-foreground">{event.note}</p>}
            <p className="mt-2 text-xs font-semibold text-muted-foreground">
              {new Date(event.occurredAt).toLocaleString()}
            </p>
          </div>
        </div>
      ))}
    </div>
  );
}

export function RefundSummaryCard({ refund, href }: { refund: RefundResponse; href?: string }) {
  const content = (
    <div className="dashboard-card transition hover:border-primary/30 hover:shadow-sm">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <p className="font-black text-navy">{refund.requestNumber}</p>
            <RefundStatus status={refund.status} />
          </div>
          <p className="mt-2 text-sm text-muted-foreground">
            Order {refund.orderNumber} · {refundReasonLabel(refund.reasonCode)}
          </p>
        </div>
        <p className="text-xl font-black text-navy">
          {money(refund.approvedAmount ?? refund.requestedAmount, refund.currency)}
        </p>
      </div>
    </div>
  );

  return href ? <Link href={href}>{content}</Link> : content;
}
