"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import {
  LoaderCircle,
  RotateCcw,
  Search,
  ShieldCheck,
  ShieldOff,
  Users,
  X,
} from "lucide-react";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { MetricCard, SectionCard } from "@/components/dashboard/dashboard-ui";
import { adminNav } from "@/components/admin/admin-nav";
import type { AdminUserResponse, Role } from "@/lib/api";

const roles: Array<"ALL" | Role> = [
  "ALL",
  "BUYER",
  "SELLER",
  "AGENT",
  "ADMIN",
];

type AccountAction = "suspend" | "restore" | "restrict" | "unrestrict";

function actionTitle(action: AccountAction) {
  switch (action) {
    case "suspend":
      return "Suspend account";
    case "restore":
      return "Restore account";
    case "restrict":
      return "Restrict commercial activity";
    case "unrestrict":
      return "Remove commercial restriction";
  }
}

function actionDescription(action: AccountAction) {
  switch (action) {
    case "suspend":
      return "Suspension immediately blocks login, refresh and already-issued access tokens.";
    case "restore":
      return "Restoring the account allows the user to authenticate again.";
    case "restrict":
      return "The user can still sign in and manage existing obligations, but cannot start new commercial activity.";
    case "unrestrict":
      return "The user will again be allowed to start new commercial activity.";
  }
}

function actionReasonPlaceholder(action: AccountAction) {
  switch (action) {
    case "suspend":
      return "Explain why this account is being suspended.";
    case "restore":
      return "Explain why this account is being restored.";
    case "restrict":
      return "Explain why new commercial activity is being restricted.";
    case "unrestrict":
      return "Explain why the commercial restriction is being removed.";
  }
}

export default function AdminUsersPage() {
  const { authFetch, user } = useAuth();

  const [rows, setRows] = useState<AdminUserResponse[]>([]);
  const [query, setQuery] = useState("");
  const [role, setRole] = useState<"ALL" | Role>("ALL");
  const [status, setStatus] = useState("ALL");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [selected, setSelected] = useState<AdminUserResponse | null>(null);
  const [action, setAction] = useState<AccountAction | null>(null);
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);

    try {
      setRows(await authFetch<AdminUserResponse[]>("/admin/users"));
    } catch (cause) {
      setError(
        cause instanceof Error ? cause.message : "Unable to load users."
      );
    } finally {
      setLoading(false);
    }
  }, [authFetch]);

  useEffect(() => {
    void Promise.resolve().then(load);
  }, [load]);

  const statuses = useMemo(
    () => ["ALL", ...Array.from(new Set(rows.map((row) => row.status))).sort()],
    [rows]
  );

  const visible = useMemo(
    () =>
      rows.filter((row) => {
        const text =
          `${row.id} ${row.firstName} ${row.lastName} ${row.email} ${row.phoneNumber ?? ""}`.toLowerCase();

        return (
          (role === "ALL" || row.roles.includes(role)) &&
          (status === "ALL" || row.status === status) &&
          text.includes(query.trim().toLowerCase())
        );
      }),
    [query, role, rows, status]
  );

  function openAction(account: AdminUserResponse, next: AccountAction) {
    setSelected(account);
    setAction(next);
    setReason("");
    setActionError(null);
  }

  function closeAction() {
    if (busy) return;

    setSelected(null);
    setAction(null);
    setReason("");
    setActionError(null);
  }

  async function submitAction() {
    if (!selected || !action) return;

    const cleanReason = reason.trim();

    if (cleanReason.length < 5) {
      setActionError("Add a meaningful reason of at least 5 characters.");
      return;
    }

    setBusy(true);
    setActionError(null);

    try {
      const updated = await authFetch<AdminUserResponse>(
        `/admin/users/${selected.id}/${action}`,
        {
          method: "PATCH",
          body: JSON.stringify({
            reason: cleanReason,
          }),
        }
      );

      setRows((current) =>
        current.map((row) => (row.id === updated.id ? updated : row))
      );

      closeAction();
    } catch (cause) {
      setActionError(
        cause instanceof Error
          ? cause.message
          : `Unable to ${action} account.`
      );
    } finally {
      setBusy(false);
    }
  }

  return (
    <RouteGuard roles={["ADMIN"]}>
      <DashboardShell
        title="User administration"
        subtitle="Review NexaMarket identities, roles and account enforcement state."
        nav={adminNav}
      >
        {error && <div className="error-state mb-5">{error}</div>}

        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <MetricCard
            icon={Users}
            label="User accounts"
            value={rows.length}
          />

          <MetricCard
            icon={ShieldCheck}
            label="Active accounts"
            value={rows.filter((row) => row.status === "ACTIVE").length}
            variant="success"
          />

          <MetricCard
            label="Email verified"
            value={rows.filter((row) => row.emailVerified).length}
          />

          <MetricCard
            label="Commercially restricted"
            value={
              rows.filter(
                (row) => row.commercialRestriction === "RESTRICTED"
              ).length
            }
            variant="danger"
          />
        </div>

        <SectionCard
          className="mt-6"
          title="User directory"
          description="Account enforcement is audited. Passwords, tokens and other authentication secrets are never exposed."
          action={
            <button
              type="button"
              className="btn btn-outline"
              onClick={() => void load()}
              disabled={loading}
            >
              Refresh
            </button>
          }
        >
          <div className="mb-5 grid gap-3 lg:grid-cols-[minmax(0,1fr)_180px_200px]">
            <label className="relative">
              <span className="sr-only">Search users</span>
              <Search className="pointer-events-none absolute left-3 top-3.5 size-4 text-slate-400" />
              <input
                className="field-input mt-0 pl-10"
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Search name, email, phone or user ID"
              />
            </label>

            <label>
              <span className="sr-only">Role</span>
              <select
                className="field-input mt-0"
                value={role}
                onChange={(event) =>
                  setRole(event.target.value as "ALL" | Role)
                }
              >
                {roles.map((value) => (
                  <option key={value} value={value}>
                    {value === "ALL" ? "All roles" : value}
                  </option>
                ))}
              </select>
            </label>

            <label>
              <span className="sr-only">Account status</span>
              <select
                className="field-input mt-0"
                value={status}
                onChange={(event) => setStatus(event.target.value)}
              >
                {statuses.map((value) => (
                  <option key={value} value={value}>
                    {value === "ALL"
                      ? "All account statuses"
                      : value.replaceAll("_", " ")}
                  </option>
                ))}
              </select>
            </label>
          </div>

          {loading ? (
            <div className="flex items-center gap-2 text-sm text-muted-foreground">
              <LoaderCircle className="size-4 animate-spin" />
              Loading users...
            </div>
          ) : visible.length === 0 ? (
            <div className="empty-state">No users match this filter.</div>
          ) : (
            <div className="data-table-shell">
              <table className="data-table">
                <thead className="data-table-head">
                  <tr className="data-table-head-row">
                    <th className="data-table-th">User</th>
                    <th className="data-table-th">Contact</th>
                    <th className="data-table-th">Roles</th>
                    <th className="data-table-th">Account status</th>
                    <th className="data-table-th">Commercial activity</th>
                    <th className="data-table-th">Verification</th>
                    <th className="data-table-th">Created</th>
                    <th className="data-table-th">Enforcement</th>
                  </tr>
                </thead>

                <tbody>
                  {visible.map((account) => {
                    const ownAccount =
                      user?.id != null && Number(user.id) === account.id;

                    return (
                      <tr key={account.id} className="data-table-row">
                        <td className="data-table-cell">
                          <p className="data-table-key">
                            {account.firstName} {account.lastName}
                          </p>
                          <p className="mt-1 text-xs text-muted-foreground">
                            User #{account.id}
                          </p>
                        </td>

                        <td className="data-table-cell">
                          <p className="font-medium text-navy">
                            {account.email}
                          </p>
                          <p className="mt-1 text-xs text-muted-foreground">
                            {account.phoneNumber || "No phone number"}
                          </p>
                        </td>

                        <td className="data-table-cell">
                          <div className="flex flex-wrap gap-1.5">
                            {account.roles.map((value) => (
                              <span
                                key={value}
                                className="status-pill status-primary"
                              >
                                {value}
                              </span>
                            ))}
                          </div>
                        </td>

                        <td className="data-table-cell">
                          <span
                            className={`status-pill ${
                              account.status === "ACTIVE"
                                ? "status-success"
                                : account.status === "PENDING_VERIFICATION"
                                  ? "status-warning"
                                  : "status-danger"
                            }`}
                          >
                            {account.status.replaceAll("_", " ")}
                          </span>
                        </td>

                        <td className="data-table-cell">
                          <span
                            className={`status-pill ${
                              account.commercialRestriction === "RESTRICTED"
                                ? "status-warning"
                                : "status-success"
                            }`}
                          >
                            {account.commercialRestriction === "RESTRICTED"
                              ? "RESTRICTED"
                              : "ALLOWED"}
                          </span>
                        </td>

                        <td className="data-table-cell">
                          <div className="flex flex-col gap-1.5">
                            <span
                              className={`text-xs font-bold ${
                                account.emailVerified
                                  ? "text-emerald-700"
                                  : "text-slate-500"
                              }`}
                            >
                              Email{" "}
                              {account.emailVerified
                                ? "verified"
                                : "unverified"}
                            </span>

                            <span
                              className={`text-xs font-bold ${
                                account.phoneVerified
                                  ? "text-emerald-700"
                                  : "text-slate-500"
                              }`}
                            >
                              Phone{" "}
                              {account.phoneVerified
                                ? "verified"
                                : "unverified"}
                            </span>
                          </div>
                        </td>

                        <td className="data-table-cell data-table-muted">
                          {new Date(account.createdAt).toLocaleDateString()}
                        </td>

                        <td className="data-table-cell">
                          {ownAccount ? (
                            <span className="text-xs font-semibold text-muted-foreground">
                              Current Admin
                            </span>
                          ) : (
                            <div className="flex flex-wrap gap-2">
                              {account.status === "SUSPENDED" ? (
                                <button
                                  type="button"
                                  className="btn btn-outline"
                                  onClick={() => openAction(account, "restore")}
                                >
                                  <RotateCcw className="size-4" />
                                  Restore
                                </button>
                              ) : account.status === "ACTIVE" ? (
                                <>
                                  <button
                                    type="button"
                                    className="btn btn-outline text-red-700"
                                    onClick={() => openAction(account, "suspend")}
                                  >
                                    <ShieldOff className="size-4" />
                                    Suspend
                                  </button>

                                  {account.commercialRestriction === "RESTRICTED" ? (
                                    <button
                                      type="button"
                                      className="btn btn-outline"
                                      onClick={() => openAction(account, "unrestrict")}
                                    >
                                      <RotateCcw className="size-4" />
                                      Unrestrict
                                    </button>
                                  ) : (
                                    <button
                                      type="button"
                                      className="btn btn-outline text-amber-700"
                                      onClick={() => openAction(account, "restrict")}
                                    >
                                      <ShieldCheck className="size-4" />
                                      Restrict
                                    </button>
                                  )}
                                </>
                              ) : (
                                <span className="text-xs text-muted-foreground">
                                  No manual action
                                </span>
                              )}
                            </div>
                          )}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </SectionCard>

        {selected && action && (
          <div
            className="fixed inset-0 z-[80] grid place-items-center bg-navy/60 p-4"
            role="dialog"
            aria-modal="true"
            aria-label={`${action} account`}
            onMouseDown={(event) => {
              if (event.target === event.currentTarget) closeAction();
            }}
          >
            <div className="w-full max-w-lg rounded-3xl bg-white p-6 shadow-2xl">
              <div className="flex items-start justify-between gap-4">
                <div>
                  <p className="eyebrow">Account enforcement</p>
                  <h2 className="mt-1 text-xl font-black text-navy">
                    {actionTitle(action)}
                  </h2>
                </div>

                <button
                  type="button"
                  className="icon-button"
                  onClick={closeAction}
                  disabled={busy}
                  aria-label="Close"
                >
                  <X className="size-4" />
                </button>
              </div>

              <div className="mt-5 rounded-2xl bg-surface-soft p-4">
                <p className="font-black text-navy">
                  {selected.firstName} {selected.lastName}
                </p>
                <p className="mt-1 text-sm text-muted-foreground">
                  {selected.email}
                </p>
                <p className="mt-1 text-xs text-muted-foreground">
                  User #{selected.id} · {selected.roles.join(", ")}
                </p>
              </div>

              <div className="mt-4 rounded-2xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">
                {actionDescription(action)}
                <span className="mt-1 block">
                  Historical orders, payments, refunds and financial records remain intact.
                </span>
              </div>

              {actionError && (
                <div className="error-state mt-4">{actionError}</div>
              )}

              <label className="field-label mt-5">
                Administrative reason
                <textarea
                  className="field-input min-h-28"
                  value={reason}
                  onChange={(event) => setReason(event.target.value)}
                  minLength={5}
                  maxLength={500}
                  placeholder={actionReasonPlaceholder(action)}
                />
              </label>

              <p className="mt-2 text-xs text-muted-foreground">
                This reason is recorded in the Admin audit trail and may be
                included in the account notification.
              </p>

              <div className="mt-6 flex justify-end gap-2">
                <button
                  type="button"
                  className="btn btn-outline"
                  disabled={busy}
                  onClick={closeAction}
                >
                  Cancel
                </button>

                <button
                  type="button"
                  className={
                    action === "suspend"
                      ? "btn border border-red-200 bg-red-600 text-white"
                      : action === "restrict"
                        ? "btn border border-amber-200 bg-amber-500 text-white"
                        : "btn btn-primary"
                  }
                  disabled={busy || reason.trim().length < 5}
                  onClick={() => void submitAction()}
                >
                  {busy && (
                    <LoaderCircle className="size-4 animate-spin" />
                  )}

                  {action === "suspend" && <ShieldOff className="size-4" />}
                  {action !== "suspend" && <RotateCcw className="size-4" />}
                  {actionTitle(action)}
                </button>
              </div>
            </div>
          </div>
        )}
      </DashboardShell>
    </RouteGuard>
  );
}
