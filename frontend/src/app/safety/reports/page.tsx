"use client";

import { Flag, LoaderCircle } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { adminNav } from "@/components/admin/admin-nav";
import { agentNav } from "@/components/agent/agent-nav";
import { buyerNav } from "@/components/buyer/buyer-nav";
import { sellerNav } from "@/components/seller/seller-nav";
import { OperationalTable, ResponsiveTableWrapper, TableBody, TableCell, TableEmptyState, TableHead, TableHeader, TableRow, TableStatusBadge } from "@/components/ui/operational-table";
import { createSafetyReport, fetchMyReports, type SafetyReport } from "@/lib/trust-safety";

export default function ReportsPage() {
  const { user, authFetch } = useAuth();
  const nav = user?.roles.includes("ADMIN") ? adminNav : user?.roles.includes("SELLER") ? sellerNav : user?.roles.includes("AGENT") ? agentNav : buyerNav;
  const [rows, setRows] = useState<SafetyReport[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [type, setType] = useState("PRODUCT");
  const [entityId, setEntityId] = useState("");
  const [reason, setReason] = useState("OTHER");
  const [description, setDescription] = useState("");
  const [reference, setReference] = useState<string | null>(null);
  const load = useCallback(async () => { setLoading(true); try { setRows(await fetchMyReports(authFetch)); } catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to load reports."); } finally { setLoading(false); } }, [authFetch]);
  useEffect(() => { void Promise.resolve().then(load); }, [load]);
  async function submit(event: React.FormEvent) { event.preventDefault(); setError(null); try { const report = await createSafetyReport(authFetch, { reportedEntityType: type, reportedEntityId: entityId, reasonCode: reason, description }); setReference(report.reportNumber); setDescription(""); await load(); } catch (cause) { setError(cause instanceof Error ? cause.message : "Unable to submit report."); } }

  return <RouteGuard roles={["BUYER", "SELLER", "AGENT", "ADMIN"]}><DashboardShell title="My safety reports" subtitle="Track reports you submitted without exposing confidential investigation details." nav={nav}>
    {error && <div className="error-state mb-5">{error}</div>}
    <section id="new-report" className="dashboard-section"><h2 className="dashboard-section-title">Report suspicious activity</h2><p className="dashboard-section-description">Contextual report buttons on products, inquiries and orders pre-fill these identifiers when possible.</p>{reference && <div className="mt-4 rounded-xl bg-emerald-50 p-4 text-sm font-bold text-emerald-800">Report received: {reference}</div>}<form onSubmit={submit} className="mt-5 grid gap-4 md:grid-cols-2"><label className="field-label">What are you reporting?<select className="field-input" value={type} onChange={(event) => setType(event.target.value)}><option value="PRODUCT">Product / Seller</option><option value="INQUIRY">Inquiry participant</option><option value="SELLER_ORDER">Order interaction</option><option value="SELLER_PROFILE">Seller</option><option value="AGENT_PROFILE">Agent</option></select></label><label className="field-label">NexaMarket entity ID<input required inputMode="numeric" className="field-input" value={entityId} onChange={(event) => setEntityId(event.target.value)} placeholder="Shown in the relevant page URL" /></label><label className="field-label">Reason<select className="field-input" value={reason} onChange={(event) => setReason(event.target.value)}><option value="OTHER">Other concern</option><option value="OFF_PLATFORM_PAYMENT_REQUEST">Off-platform payment request</option><option value="IMPERSONATION">Impersonation</option><option value="HARASSMENT">Harassment</option><option value="MISLEADING_LISTING">Misleading listing</option><option value="SUSPICIOUS_REFUND_BEHAVIOR">Suspicious refund behaviour</option></select></label><label className="field-label md:col-span-2">Description<textarea required minLength={20} maxLength={4000} rows={4} className="field-input" value={description} onChange={(event) => setDescription(event.target.value)} /></label><button className="btn btn-primary md:w-fit"><Flag className="size-4" />Submit report</button></form></section>
    <section className="dashboard-section mt-6"><h2 className="dashboard-section-title">Submitted reports</h2>{loading ? <p className="mt-5 flex gap-2"><LoaderCircle className="size-4 animate-spin" />Loading…</p> : <ResponsiveTableWrapper className="mt-5"><OperationalTable><TableHead><TableRow className="hover:bg-transparent"><TableHeader>Report reference</TableHeader><TableHeader>Entity type</TableHeader><TableHeader>Reason</TableHeader><TableHeader>Status</TableHeader><TableHeader>Submitted</TableHeader></TableRow></TableHead><TableBody>{rows.length === 0 ? <TableEmptyState colSpan={5}>You have not submitted any safety reports.</TableEmptyState> : rows.map((report) => <TableRow key={report.id}><TableCell className="data-table-key">{report.reportNumber}</TableCell><TableCell>{report.reportedEntityType.replaceAll("_", " ")}</TableCell><TableCell>{report.reasonCode.replaceAll("_", " ")}</TableCell><TableCell><TableStatusBadge tone={report.status === "RESOLVED" ? "success" : report.status === "DISMISSED" ? "neutral" : "warning"}>{report.status.replaceAll("_", " ")}</TableStatusBadge></TableCell><TableCell className="whitespace-nowrap text-xs text-muted-foreground">{new Date(report.createdAt).toLocaleString()}</TableCell></TableRow>)}</TableBody></OperationalTable></ResponsiveTableWrapper>}</section>
  </DashboardShell></RouteGuard>;
}
