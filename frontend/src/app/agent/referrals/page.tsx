"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Copy, ExternalLink, Link2, MousePointerClick, ShoppingCart, UsersRound } from "lucide-react";

import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard, SectionCard } from "@/components/dashboard/dashboard-ui";
import { agentNav } from "@/components/agent/agent-nav";

import type { AgentReferralDashboard } from "@/lib/agent-referrals";
import {
  defaultAnalyticsRange,
  formatNumber,
  formatPercent,
  getAgentPerformance,
  type AgentPerformance,
} from "@/lib/analytics";

export default function AgentReferralsPage() {
  const { authFetch } = useAuth();
  const [referrals, setReferrals] = useState<AgentReferralDashboard | null>(null);
  const [performance, setPerformance] = useState<AgentPerformance | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [copied, setCopied] = useState<string | null>(null);

  useEffect(() => {
    let active = true;

    Promise.all([
      authFetch<AgentReferralDashboard>("/agent/referrals"),
      getAgentPerformance(authFetch, defaultAnalyticsRange()),
    ])
      .then(([referralData, performanceData]) => {
        if (!active) return;
        setReferrals(referralData);
        setPerformance(performanceData);
      })
      .catch((cause) => {
        if (active) {
          setError(cause instanceof Error ? cause.message : "Unable to load referral activity.");
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [authFetch]);

  async function copyReferral(url: string, code: string) {
    try {
      await navigator.clipboard.writeText(url);
      setCopied(code);
      window.setTimeout(() => {
        setCopied((current) => (current === code ? null : current));
      }, 1600);
    } catch {
      setError("Copy is unavailable in this browser. Open the Share Kit and copy the link manually.");
    }
  }

  return (
    <RouteGuard roles={["AGENT"]}>
      <DashboardShell
        title="Referrals"
        subtitle="Track your referral links, clicks and attributed marketplace activity."
        nav={agentNav}
      >
        {error && (
          <div className="mb-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">
            {error}
          </div>
        )}

        {loading ? (
          <div className="rounded-3xl border bg-white p-8 text-center text-muted-foreground">
            Loading referral activity…
          </div>
        ) : (
          <div className="space-y-6">
            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
              <MetricCard
                icon={Link2}
                label="Active referral links"
                value={formatNumber(referrals?.activeLinks ?? 0)}
              />
              <MetricCard
                icon={MousePointerClick}
                label="Referral clicks"
                value={formatNumber(referrals?.totalClicks ?? 0)}
              />
              <MetricCard
                icon={ShoppingCart}
                label="Attributed orders"
                value={formatNumber(performance?.summary.attributedOrders ?? 0)}
                variant="success"
              />
              <MetricCard
                icon={UsersRound}
                label="Conversion rate"
                value={formatPercent(performance?.summary.conversionRate ?? 0)}
                variant="accent"
              />
            </div>

            <SectionCard
              title="Your referral links"
              description="Each saved promotion has its own tracked referral code and link."
            >
              {referrals?.referrals.length ? (
                <div className="data-table-shell">
                  <table className="data-table">
                    <thead className="data-table-head">
                      <tr>
                        <th className="data-table-th">Product</th>
                        <th className="data-table-th">Referral code</th>
                        <th className="data-table-th">Clicks</th>
                        <th className="data-table-th">Status</th>
                        <th className="data-table-th">Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {referrals.referrals.map((row) => (
                        <tr key={row.referralCode} className="data-table-row">
                          <td className="data-table-cell">
                            <div>
                              <p className="font-black text-navy">{row.productName}</p>
                              <p className="mt-1 text-xs text-muted-foreground">
                                Product #{row.productId}
                              </p>
                            </div>
                          </td>

                          <td className="data-table-cell">
                            <code className="rounded-lg bg-surface-soft px-2 py-1 text-xs font-bold text-navy">
                              {row.referralCode}
                            </code>
                          </td>

                          <td className="data-table-cell">
                            {formatNumber(row.clicks)}
                          </td>

                          <td className="data-table-cell">
                            <span className="rounded-full bg-emerald-50 px-3 py-1 text-xs font-black text-emerald-700">
                              {row.status}
                            </span>
                          </td>

                          <td className="data-table-cell">
                            <div className="flex flex-wrap gap-2">
                              <button
                                type="button"
                                onClick={() => void copyReferral(row.referralUrl, row.referralCode)}
                                className="btn btn-outline"
                              >
                                <Copy className="size-4" />
                                {copied === row.referralCode ? "Copied" : "Copy link"}
                              </button>

                              <a
                                href={row.referralUrl}
                                target="_blank"
                                rel="noreferrer"
                                className="btn btn-outline"
                              >
                                <ExternalLink className="size-4" />
                                Open
                              </a>

                              <Link
                                href={`/agent/promotions/${row.productId}/share-kit`}
                                className="btn btn-primary"
                              >
                                Share Kit
                              </Link>
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <div className="rounded-2xl border border-dashed p-8 text-center">
                  <UsersRound className="mx-auto size-10 text-primary" />
                  <h2 className="mt-4 text-xl font-black text-navy">
                    No referral links yet
                  </h2>
                  <p className="mt-2 text-sm text-muted-foreground">
                    Save a product to My Promotions and open its Share Kit to start promoting it.
                  </p>
                  <Link href="/agent/marketplace" className="btn btn-primary mt-5">
                    Browse products
                  </Link>
                </div>
              )}
            </SectionCard>

            <div className="flex flex-wrap gap-3">
              <Link href="/agent/promotions" className="btn btn-primary">
                My promotions
              </Link>
              <Link href="/agent/performance" className="btn btn-outline">
                View performance analytics
              </Link>
            </div>
          </div>
        )}
      </DashboardShell>
    </RouteGuard>
  );
}
