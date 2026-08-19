const API_BASE =
  process.env.NEXT_PUBLIC_API_BASE_URL || "http://localhost:8080/api/v1";

function accessToken(): string | null {
  if (typeof window === "undefined") return null;

  return (
    window.sessionStorage.getItem("nexamarket_access_token") ||
    window.localStorage.getItem("accessToken") ||
    window.localStorage.getItem("access_token") ||
    window.localStorage.getItem("token")
  );
}

export async function financeFetch<T = unknown>(
  path: string,
  init: RequestInit = {}
): Promise<T> {
  const token = accessToken();

  const headers = new Headers(init.headers);

  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }

  if (init.body && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...init,
    headers,
  });

  if (!response.ok) {
    let message = `Request failed with HTTP ${response.status}.`;

    try {
      const body = await response.json();
      message = body?.message || message;
    } catch {
      // Keep fallback HTTP error.
    }

    throw new Error(message);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}

export function kes(value: number | string | null | undefined): string {
  const amount = Number(value ?? 0);

  return `Ksh ${amount.toLocaleString("en-KE", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}
