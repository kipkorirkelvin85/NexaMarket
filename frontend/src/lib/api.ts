export const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api/v1";

export type Role = "BUYER" | "SELLER" | "AGENT" | "ADMIN";

export type UserResponse = {
  id: number;
  email: string;
  phoneNumber: string | null;
  firstName: string;
  lastName: string;
  status: string;
  emailVerified: boolean;
  phoneVerified: boolean;
  roles: Role[];
};

export type AuthResponse = {
  tokenType: "Bearer";
  accessToken: string;
  expiresInSeconds: number;
  user: UserResponse;
};

export type SessionRouteResponse = {
  roles: Role[];
  recommendedRoute: string;
  roleRoutes: Record<string, string>;
};

export type SellerProfile = {
  id: number;
  userId: number;
  businessName: string;
  businessDescription?: string | null;
  businessPhone: string;
  country: string;
  city: string;
  addressLine?: string | null;
  verificationStatus: "PENDING" | "VERIFIED" | "REJECTED";
  status: string;
  createdAt: string;
  updatedAt: string;
};

export type AgentProfile = {
  id: number;
  userId: number;
  agentCode: string;
  displayName: string;
  phoneNumber: string;
  city: string;
  verificationStatus: "PENDING" | "VERIFIED" | "REJECTED";
  status: string;
  createdAt: string;
  updatedAt: string;
};

export type AdminUserResponse = {
  id: number;
  email: string;
  phoneNumber: string | null;
  firstName: string;
  lastName: string;
  status: string;
  commercialRestriction: "NONE" | "RESTRICTED";
  emailVerified: boolean;
  phoneVerified: boolean;
  roles: Role[];
  createdAt: string;
  updatedAt: string;
};

export class ApiError extends Error {
  status: number;
  code?: string;
  details?: unknown;

  constructor(message: string, status: number, code?: string, details?: unknown) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.code = code;
    this.details = details;
  }
}

async function parseResponse<T>(response: Response): Promise<T> {
  if (response.ok) {
    if (response.status === 204) return undefined as T;
    const text = await response.text();
    return (text ? JSON.parse(text) : undefined) as T;
  }

  let message = `Request failed with status ${response.status}.`;
  let code: string | undefined;
  let details: unknown;
  try {
    const body = await response.json();
    message = body.message ?? message;
    code = body.code;
    details = body.details;
  } catch {
    // Keep the generic message when the backend does not return JSON.
  }
  throw new ApiError(message, response.status, code, details);
}

export async function publicApi<T>(path: string, init: RequestInit = {}): Promise<T> {
  const isFormData = typeof FormData !== "undefined" && init.body instanceof FormData;
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    credentials: "include",
    headers: {
      Accept: "application/json",
      ...(init.body && !isFormData ? { "Content-Type": "application/json" } : {}),
      ...init.headers,
    },
  });
  return parseResponse<T>(response);
}

export async function authenticatedApi<T>(
  path: string,
  accessToken: string,
  init: RequestInit = {},
): Promise<T> {
  const isFormData = typeof FormData !== "undefined" && init.body instanceof FormData;
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    credentials: "include",
    headers: {
      Accept: "application/json",
      Authorization: `Bearer ${accessToken}`,
      ...(init.body && !isFormData ? { "Content-Type": "application/json" } : {}),
      ...init.headers,
    },
  });
  return parseResponse<T>(response);
}
