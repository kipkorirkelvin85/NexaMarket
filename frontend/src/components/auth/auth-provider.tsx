"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { AuthResponse, authenticatedApi, publicApi, Role, SessionRouteResponse, UserResponse } from "@/lib/api";

type RegisterInput = {
  email: string;
  phoneNumber?: string;
  password: string;
  firstName: string;
  lastName: string;
  role: Exclude<Role, "ADMIN">;
};

type AuthContextValue = {
  user: UserResponse | null;
  accessToken: string | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<SessionRouteResponse>;
  register: (input: RegisterInput) => Promise<SessionRouteResponse>;
  logout: () => Promise<void>;
  refreshSession: () => Promise<boolean>;
  routeForCurrentUser: () => Promise<SessionRouteResponse>;
  authFetch: <T>(path: string, init?: RequestInit) => Promise<T>;
};

const AuthContext = createContext<AuthContextValue | null>(null);
const TOKEN_KEY = "nexamarket_access_token";

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const [user, setUser] = useState<UserResponse | null>(null);
  const [accessToken, setAccessToken] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const saveSession = useCallback((auth: AuthResponse) => {
    setAccessToken(auth.accessToken);
    setUser(auth.user);
    sessionStorage.setItem(TOKEN_KEY, auth.accessToken);
  }, []);

  const clearSession = useCallback(() => {
    setAccessToken(null);
    setUser(null);
    sessionStorage.removeItem(TOKEN_KEY);
  }, []);

  const refreshSession = useCallback(async () => {
    try {
      const auth = await publicApi<AuthResponse>("/auth/refresh", { method: "POST" });
      saveSession(auth);
      return true;
    } catch {
      clearSession();
      return false;
    }
  }, [clearSession, saveSession]);

  useEffect(() => {
    let active = true;
    async function restore() {
      const token = sessionStorage.getItem(TOKEN_KEY);
      if (token) {
        try {
          const me = await authenticatedApi<UserResponse>("/auth/me", token);
          if (active) {
            setAccessToken(token);
            setUser(me);
            setLoading(false);
          }
          return;
        } catch {
          sessionStorage.removeItem(TOKEN_KEY);
        }
      }
      await refreshSession();
      if (active) setLoading(false);
    }
    restore();
    return () => {
      active = false;
    };
  }, [refreshSession]);

  const routeWithToken = useCallback(async (token: string) => {
    return authenticatedApi<SessionRouteResponse>("/session/route", token);
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    const auth = await publicApi<AuthResponse>("/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    });
    saveSession(auth);
    return routeWithToken(auth.accessToken);
  }, [routeWithToken, saveSession]);

  const register = useCallback(async (input: RegisterInput) => {
    const auth = await publicApi<AuthResponse>("/auth/register", {
      method: "POST",
      body: JSON.stringify({ ...input, phoneNumber: input.phoneNumber || null }),
    });
    saveSession(auth);
    return routeWithToken(auth.accessToken);
  }, [routeWithToken, saveSession]);

  const logout = useCallback(async () => {
    try {
      await publicApi("/auth/logout", { method: "POST" });
    } finally {
      clearSession();
      router.push("/");
      router.refresh();
    }
  }, [clearSession, router]);

  const routeForCurrentUser = useCallback(async () => {
    let token = accessToken;
    if (!token) {
      const restored = await refreshSession();
      if (!restored) throw new Error("Authentication required.");
      token = sessionStorage.getItem(TOKEN_KEY);
    }
    if (!token) throw new Error("Authentication required.");
    return routeWithToken(token);
  }, [accessToken, refreshSession, routeWithToken]);

  const authFetch = useCallback(async <T,>(path: string, init: RequestInit = {}) => {
    let token = accessToken ?? sessionStorage.getItem(TOKEN_KEY);
    if (!token) {
      const restored = await refreshSession();
      token = restored ? sessionStorage.getItem(TOKEN_KEY) : null;
    }
    if (!token) throw new Error("Authentication required.");

    try {
      return await authenticatedApi<T>(path, token, init);
    } catch (error) {
      if (error instanceof Error && "status" in error && (error as { status?: number }).status === 401) {
        const restored = await refreshSession();
        const retryToken = restored ? sessionStorage.getItem(TOKEN_KEY) : null;
        if (retryToken) return authenticatedApi<T>(path, retryToken, init);
      }
      throw error;
    }
  }, [accessToken, refreshSession]);

  const value = useMemo<AuthContextValue>(() => ({
    user,
    accessToken,
    loading,
    login,
    register,
    logout,
    refreshSession,
    routeForCurrentUser,
    authFetch,
  }), [user, accessToken, loading, login, register, logout, refreshSession, routeForCurrentUser, authFetch]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth must be used inside AuthProvider.");
  return context;
}
