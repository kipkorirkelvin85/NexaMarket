"use client";

import { useEffect, useState } from "react";
import { financeFetch, kes } from "@/lib/finance-api";
import {
  Empty,
  ErrorBox,
  Metric,
  Section,
  Status,
} from "@/components/finance/FinanceUI";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { RouteGuard } from "@/components/auth/route-guard";
import { sellerNav } from "@/components/seller/seller-nav";

type Settlement = {
  id: number;
  sellerOrderId: number;
  sellerId: number;
  amount: number;
  currency: string;
  destinationType: string;
  destinationReference: string;
  status: string;
  provider?: string;
  providerReference?: string;
  requestedAt: string;
  processingAt?: string;
  paidAt?: string;
  failedAt?: string;
  failureMessage?: string;
};

export default function SellerFinancePage() {
  const [rows, setRows] = useState<Settlement[]>([]);
  const [error, setError] = useState("");

  useEffect(() => {
    financeFetch<Settlement[]>("/seller/settlements")
      .then(setRows)
      .catch((e) => setError(e.message));
  }, []);

  const paid = rows
    .filter((x) => x.status === "PAID")
    .reduce((a, b) => a + Number(b.amount), 0);

  const pending = rows
    .filter((x) => x.status === "REQUESTED" || x.status === "PROCESSING")
    .reduce((a, b) => a + Number(b.amount), 0);

  return (
    <RouteGuard roles={["SELLER"]}>
      <DashboardShell
        title="Seller finance"
        subtitle="See settlement requests and completed seller payouts."
        nav={sellerNav}
      >
        {error ? <ErrorBox message={error} /> : null}

        <div className="grid gap-4 sm:grid-cols-2">
          <Metric
            label="Paid settlements"
            value={paid}
            note="Completed seller proceeds"
          />
          <Metric
            label="In progress"
            value={pending}
            note="Requested or processing settlements"
          />
        </div>

        <Section title="Settlement history">
          {rows.length === 0 ? (
            <Empty>No settlements yet.</Empty>
          ) : (
            <div className="data-table-shell">
              <table className="data-table">
                <thead className="data-table-head">
                  <tr className="data-table-head-row">
                    <th className="data-table-th">Seller order</th>
                    <th className="data-table-th">Amount</th>
                    <th className="data-table-th">Status</th>
                    <th className="data-table-th">Destination</th>
                    <th className="data-table-th">Provider ref</th>
                    <th className="data-table-th">Paid at</th>
                  </tr>
                </thead>

                <tbody>
                  {rows.map((r) => (
                    <tr
                      key={r.id}
                      className="data-table-row"
                    >
                      <td className="data-table-cell data-table-key">
                        #{r.sellerOrderId}
                      </td>

                      <td className="data-table-cell data-table-value">
                        {kes(r.amount)}
                      </td>

                      <td className="data-table-cell">
                        <Status value={r.status} />
                      </td>

                      <td className="data-table-cell data-table-muted">
                        {r.destinationType} · {r.destinationReference}
                      </td>

                      <td className="data-table-cell data-table-muted">
                        {r.providerReference || "—"}
                      </td>

                      <td className="data-table-cell data-table-muted">
                        {r.paidAt
                          ? new Date(r.paidAt).toLocaleString()
                          : "—"}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Section>
      </DashboardShell>
    </RouteGuard>
  );
}
