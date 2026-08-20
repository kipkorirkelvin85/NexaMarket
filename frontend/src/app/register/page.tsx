"use client";

import Link from "next/link";
import { FormEvent, Suspense, useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { CircleDollarSign, ShoppingBag, Store } from "lucide-react";
import { AuthShell } from "@/components/auth/auth-shell";
import { Field, FormError } from "@/components/auth/form-fields";
import { useAuth } from "@/components/auth/auth-provider";
import { Role } from "@/lib/api";
import type { PublicMarketplaceSettings } from "@/lib/marketplace-settings";

type PublicRole = Exclude<Role, "ADMIN">;

const roleInfo = {
  BUYER: {
    icon: ShoppingBag,
    label: "Buyer",
    text: "Shop across NexaMarket.",
  },
  SELLER: {
    icon: Store,
    label: "Seller",
    text: "List products and grow reach.",
  },
  AGENT: {
    icon: CircleDollarSign,
    label: "Agent",
    text: "Promote and earn commission.",
  },
} as const;

export default function RegisterPage() {
  return (
    <Suspense
      fallback={
        <AuthShell
          eyebrow="Create account"
          title="Choose how you want to use NexaMarket"
          description="Loading registration..."
        >
          <div className="py-10 text-center text-sm text-muted-foreground">
            Loading registration...
          </div>
        </AuthShell>
      }
    >
      <RegisterForm />
    </Suspense>
  );
}

function RegisterForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const { register } = useAuth();

  const requestedRole = searchParams.get("role")?.toUpperCase();

  const initialRole: PublicRole =
    requestedRole === "SELLER" || requestedRole === "AGENT"
      ? requestedRole
      : "BUYER";

  const [role, setRole] = useState<PublicRole>(initialRole);

  const [form, setForm] = useState({
    firstName: "",
    lastName: "",
    email: "",
    phoneNumber: "",
    password: "",
  });

  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [marketSettings, setMarketSettings] = useState<PublicMarketplaceSettings | null>(null);

  useEffect(() => {
    fetch(`${process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api/v1"}/marketplace/settings`)
      .then(r => r.ok ? r.json() : null)
      .then(v => setMarketSettings(v))
      .catch(() => setMarketSettings(null));
  }, []);

  function change(name: string, value: string) {
    setForm((current) => ({
      ...current,
      [name]: value,
    }));
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (marketSettings?.maintenanceMode) { setError("NexaMarket is temporarily in maintenance mode. Registration is unavailable."); return; }

    setBusy(true);
    setError(null);

    try {
      const route = await register({
        ...form,
        role,
      });

      router.replace(route.recommendedRoute);
    } catch (cause) {
      setError(
        cause instanceof Error
          ? cause.message
          : "Unable to register."
      );
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell
      eyebrow="Create account"
      title="Choose how you want to use NexaMarket"
      description="You can join as a buyer, seller or agent. Seller and agent accounts complete onboarding before dashboard access."
    >
      <div className="grid gap-2 sm:grid-cols-3">
        {(Object.keys(roleInfo) as PublicRole[]).map((candidateRole) => {
          const info = roleInfo[candidateRole];
          const Icon = info.icon;

          const unavailable = marketSettings?.maintenanceMode || (candidateRole === "SELLER" && marketSettings?.sellerRegistrationEnabled === false) || (candidateRole === "AGENT" && marketSettings?.agentRegistrationEnabled === false);

          return (
            <button
              key={candidateRole}
              type="button"
              onClick={() => !unavailable && setRole(candidateRole)}
              disabled={Boolean(unavailable)}
              className={`rounded-2xl border p-4 text-left disabled:cursor-not-allowed disabled:opacity-50 ${
                role === candidateRole
                  ? "border-primary bg-primary/6"
                  : "border-border hover:border-primary/30"
              }`}
            >
              <Icon
                className={`size-5 ${
                  role === candidateRole
                    ? "text-primary"
                    : "text-slate-500"
                }`}
              />

              <p className="mt-3 font-black text-navy">
                {info.label}
              </p>

              <p className="mt-1 text-xs leading-5 text-muted-foreground">
                {unavailable ? "Temporarily unavailable." : info.text}
              </p>
            </button>
          );
        })}
      </div>

      <form
        onSubmit={submit}
        className="mt-6 space-y-4"
      >
        <FormError message={error} />

        <div className="grid gap-4 sm:grid-cols-2">
          <Field
            label="First name"
            required
            value={form.firstName}
            onChange={(event) =>
              change("firstName", event.target.value)
            }
          />

          <Field
            label="Last name"
            required
            value={form.lastName}
            onChange={(event) =>
              change("lastName", event.target.value)
            }
          />
        </div>

        <Field
          label="Email address"
          type="email"
          required
          value={form.email}
          onChange={(event) =>
            change("email", event.target.value)
          }
        />

        <Field
          label="Phone number (optional)"
          value={form.phoneNumber}
          onChange={(event) =>
            change("phoneNumber", event.target.value)
          }
          placeholder="+2547…"
        />

        <Field
          label="Password"
          type="password"
          minLength={8}
          required
          value={form.password}
          onChange={(event) =>
            change("password", event.target.value)
          }
          hint="At least 8 characters."
        />

        <button
          disabled={busy}
          className="btn btn-primary w-full"
        >
          {busy
            ? "Creating account…"
            : `Continue as ${roleInfo[role].label}`}
        </button>
      </form>

      <p className="mt-5 text-sm text-muted-foreground">
        Already registered?{" "}
        <Link
          href="/login"
          className="font-black text-primary"
        >
          Sign in
        </Link>
      </p>
    </AuthShell>
  );
}
