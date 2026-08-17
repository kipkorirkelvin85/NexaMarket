"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { Role } from "@/lib/api";
import { useAuth } from "./auth-provider";

export function RouteGuard({ roles, children }: { roles?: Role[]; children: React.ReactNode }) {
  const { user, loading, routeForCurrentUser } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (loading) return;
    if (!user) {
      router.replace("/login");
      return;
    }
    if (roles && !roles.some((role) => user.roles.includes(role))) {
      routeForCurrentUser().then((route) => router.replace(route.recommendedRoute)).catch(() => router.replace("/login"));
    }
  }, [loading, user, roles, router, routeForCurrentUser]);

  if (loading || !user || (roles && !roles.some((role) => user.roles.includes(role)))) {
    return <div className="grid min-h-[70vh] place-items-center"><div className="text-center"><div className="mx-auto size-9 animate-spin rounded-full border-4 border-primary/20 border-t-primary"/><p className="mt-4 text-sm font-semibold text-muted-foreground">Loading your NexaMarket workspace…</p></div></div>;
  }
  return <>{children}</>;
}
