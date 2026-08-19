"use client";

import { useCallback, useState } from "react";
import { BadgeCheck, ShieldX } from "lucide-react";
import { useAuth } from "@/components/auth/auth-provider";

export type VerificationStatus = "PENDING" | "VERIFIED" | "REJECTED";
export type ProfileKind = "sellers" | "agents";

export function VerificationBadge({ status }: { status: VerificationStatus }) {
  const tone = status === "VERIFIED" ? "status-success" : status === "REJECTED" ? "status-danger" : "status-warning";
  return <span className={`status-pill ${tone}`}>{status}</span>;
}

export function useAdminVerification(onSuccess: () => Promise<void>) {
  const { authFetch } = useAuth();
  const [busyKey, setBusyKey] = useState<string | null>(null);
  const [verificationError, setVerificationError] = useState<string | null>(null);

  const decide = useCallback(async (kind: ProfileKind, id: number, status: Exclude<VerificationStatus, "PENDING">) => {
    setBusyKey(`${kind}-${id}`);
    setVerificationError(null);
    try {
      await authFetch(`/admin/${kind}/${id}/verification`, {
        method: "PATCH",
        body: JSON.stringify({ verificationStatus: status }),
      });
      await onSuccess();
    } catch (cause) {
      setVerificationError(cause instanceof Error ? cause.message : "Unable to update verification.");
    } finally {
      setBusyKey(null);
    }
  }, [authFetch, onSuccess]);

  return { busyKey, verificationError, decide };
}

export function VerificationActions({ kind, id, status, busyKey, onDecision }: { kind: ProfileKind; id: number; status: VerificationStatus; busyKey: string | null; onDecision: (kind: ProfileKind, id: number, status: Exclude<VerificationStatus, "PENDING">) => Promise<void> }) {
  const busy = busyKey === `${kind}-${id}`;
  return <div className="flex flex-wrap gap-2">
    {status !== "VERIFIED" && <button type="button" disabled={busy} onClick={() => void onDecision(kind, id, "VERIFIED")} className="btn btn-primary min-h-9 px-3 py-1.5 text-xs"><BadgeCheck className="size-4" />Verify</button>}
    {status !== "REJECTED" && <button type="button" disabled={busy} onClick={() => void onDecision(kind, id, "REJECTED")} className="btn btn-danger min-h-9 px-3 py-1.5 text-xs"><ShieldX className="size-4" />Reject</button>}
  </div>;
}
