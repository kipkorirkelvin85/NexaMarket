"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import type { UserResponse } from "@/lib/api";

export default function AccountPage() {
  const { user, loading, authFetch, refreshSession } = useAuth();
  const [profile, setProfile] = useState<{ userId: number; firstName: string; lastName: string; phoneNumber: string } | null>(null);
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  async function saveProfile(event: FormEvent) {
    event.preventDefault(); setSaving(true); setError(null); setMessage(null);
    try {
      if (!user) return;
      const current = profile?.userId === user.id ? profile : { userId: user.id, firstName: user.firstName, lastName: user.lastName, phoneNumber: user.phoneNumber ?? "" };
      await authFetch<UserResponse>("/account", { method: "PATCH", body: JSON.stringify({ firstName: current.firstName, lastName: current.lastName, phoneNumber: current.phoneNumber || null }) });
      await refreshSession();
      setMessage("Account information updated.");
    } catch (e) { setError(e instanceof Error ? e.message : "Could not update account."); }
    finally { setSaving(false); }
  }

  async function changePassword(event: FormEvent) {
    event.preventDefault(); setError(null); setMessage(null);
    if (newPassword !== confirmPassword) { setError("New passwords do not match."); return; }
    setSaving(true);
    try {
      await authFetch("/account/password", { method: "POST", body: JSON.stringify({ currentPassword, newPassword }) });
      setCurrentPassword(""); setNewPassword(""); setConfirmPassword("");
      setMessage("Password changed successfully.");
    } catch (e) { setError(e instanceof Error ? e.message : "Could not change password."); }
    finally { setSaving(false); }
  }

  if (loading) return <main className="mx-auto max-w-4xl p-6">Loading account…</main>;
  if (!user) return <main className="mx-auto max-w-4xl p-6">Please sign in to manage your account.</main>;

  const currentProfile = profile?.userId === user.id ? profile : { userId: user.id, firstName: user.firstName, lastName: user.lastName, phoneNumber: user.phoneNumber ?? "" };
  const updateProfile = (patch: Partial<Omit<typeof currentProfile, "userId">>) => setProfile({ ...currentProfile, ...patch });
  const buyer = user.roles.includes("BUYER");
  return <main className="mx-auto max-w-4xl space-y-8 p-6">
    <div><h1 className="text-3xl font-semibold">Account Settings</h1><p className="mt-2 text-sm text-gray-600">Manage your personal information and account security.</p></div>
    {message && <div className="rounded-lg border p-3 text-sm">{message}</div>}
    {error && <div className="rounded-lg border p-3 text-sm text-red-700">{error}</div>}

    <section className="rounded-xl border p-5">
      <h2 className="text-xl font-semibold">Personal information</h2>
      <form onSubmit={saveProfile} className="mt-4 grid gap-4 sm:grid-cols-2">
        <label className="text-sm">First name<input className="mt-1 w-full rounded-lg border p-2" value={currentProfile.firstName} onChange={e=>updateProfile({firstName:e.target.value})} required /></label>
        <label className="text-sm">Last name<input className="mt-1 w-full rounded-lg border p-2" value={currentProfile.lastName} onChange={e=>updateProfile({lastName:e.target.value})} required /></label>
        <label className="text-sm sm:col-span-2">Phone number<input className="mt-1 w-full rounded-lg border p-2" value={currentProfile.phoneNumber} onChange={e=>updateProfile({phoneNumber:e.target.value})} placeholder="+254…" /></label>
        <label className="text-sm sm:col-span-2">Email<input className="mt-1 w-full rounded-lg border bg-gray-50 p-2" value={user.email} readOnly /></label>
        <div className="sm:col-span-2 text-xs text-gray-600">Email: {user.emailVerified ? "verified" : "not verified"} · Phone: {user.phoneVerified ? "verified" : "not verified"}</div>
        <button disabled={saving} className="w-fit rounded-lg border px-4 py-2 text-sm font-medium">Save changes</button>
      </form>
    </section>

    <section className="rounded-xl border p-5">
      <h2 className="text-xl font-semibold">Security</h2>
      <form onSubmit={changePassword} className="mt-4 grid max-w-xl gap-4">
        <label className="text-sm">Current password<input type="password" className="mt-1 w-full rounded-lg border p-2" value={currentPassword} onChange={e=>setCurrentPassword(e.target.value)} required /></label>
        <label className="text-sm">New password<input type="password" minLength={8} className="mt-1 w-full rounded-lg border p-2" value={newPassword} onChange={e=>setNewPassword(e.target.value)} required /></label>
        <label className="text-sm">Confirm new password<input type="password" minLength={8} className="mt-1 w-full rounded-lg border p-2" value={confirmPassword} onChange={e=>setConfirmPassword(e.target.value)} required /></label>
        <button disabled={saving} className="w-fit rounded-lg border px-4 py-2 text-sm font-medium">Change password</button>
      </form>
    </section>

    {buyer && <section className="rounded-xl border p-5"><h2 className="text-xl font-semibold">Buyer settings</h2><div className="mt-4 flex flex-wrap gap-3"><Link className="rounded-lg border px-4 py-2 text-sm" href="/buyer/addresses">Delivery addresses</Link><Link className="rounded-lg border px-4 py-2 text-sm" href="/buyer/support">Help & Support</Link><Link className="rounded-lg border px-4 py-2 text-sm" href="/buyer/wishlist">Wishlist</Link></div></section>}
  </main>;
}
