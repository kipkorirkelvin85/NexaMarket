"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import { AuthShell } from "@/components/auth/auth-shell";
import { Field, FormError } from "@/components/auth/form-fields";
import { useAuth } from "@/components/auth/auth-provider";

export default function LoginPage() {
  const router = useRouter();
  const { login } = useAuth();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault(); setBusy(true); setError(null);
    try { const route = await login(email, password); router.replace(route.recommendedRoute); }
    catch (err) { setError(err instanceof Error ? err.message : "Unable to sign in."); }
    finally { setBusy(false); }
  }

  return <AuthShell eyebrow="Welcome back" title="Sign in to NexaMarket" description="One login routes buyers, sellers and agents to the correct experience. Administrators can use the dedicated Admin sign-in.">
    <form onSubmit={submit} className="space-y-4"><FormError message={error}/><Field label="Email address" type="email" required value={email} onChange={e=>setEmail(e.target.value)} placeholder="you@example.com"/><Field label="Password" type="password" required value={password} onChange={e=>setPassword(e.target.value)} placeholder="Your password"/><button disabled={busy} className="btn btn-primary w-full">{busy?"Signing in…":"Sign in"}</button></form>
    <div className="mt-5 flex flex-col gap-2 text-sm text-muted-foreground sm:flex-row sm:justify-between"><span>New to NexaMarket? <Link href="/register" className="font-black text-primary">Create account</Link></span><Link href="/admin/login" className="font-bold text-navy">Admin sign-in</Link></div>
  </AuthShell>;
}
