export type NotificationType = "ORDER" | "PAYMENT" | "SHIPMENT" | "REFUND" | "SETTLEMENT" | "COMMISSION" | "PAYOUT" | "INQUIRY" | "ACCOUNT" | "SYSTEM";
export type NotificationSeverity = "INFO" | "SUCCESS" | "WARNING" | "ERROR";

export type NotificationItem = {
  id: number;
  type: NotificationType;
  severity: NotificationSeverity;
  title: string;
  message: string;
  entityType: string | null;
  entityId: string | null;
  actionUrl: string | null;
  read: boolean;
  readAt: string | null;
  createdAt: string;
};

export type NotificationPage = {
  content: NotificationItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

type AuthFetch = <T>(path: string, init?: RequestInit) => Promise<T>;

export function fetchRecentNotifications(authFetch: AuthFetch) {
  return authFetch<NotificationItem[]>("/notifications/recent");
}

export function fetchNotifications(authFetch: AuthFetch, options: { status?: "READ" | "UNREAD"; page?: number; size?: number } = {}) {
  const query = new URLSearchParams({ page: String(options.page ?? 0), size: String(options.size ?? 20) });
  if (options.status) query.set("status", options.status);
  return authFetch<NotificationPage>(`/notifications?${query.toString()}`);
}

export async function fetchUnreadCount(authFetch: AuthFetch) {
  return (await authFetch<{ count: number }>("/notifications/unread-count")).count;
}

export function markNotificationRead(authFetch: AuthFetch, id: number) {
  return authFetch<NotificationItem>(`/notifications/${id}/read`, { method: "PATCH" });
}

export function markAllNotificationsRead(authFetch: AuthFetch) {
  return authFetch<void>("/notifications/read-all", { method: "PATCH" });
}

export function notificationTimestamp(value: string) {
  const date = new Date(value);
  const elapsed = Date.now() - date.getTime();
  const minute = 60_000;
  if (elapsed >= 0 && elapsed < minute) return "Just now";
  if (elapsed >= minute && elapsed < 60 * minute) return `${Math.floor(elapsed / minute)}m ago`;
  if (elapsed >= 60 * minute && elapsed < 24 * 60 * minute) return `${Math.floor(elapsed / (60 * minute))}h ago`;
  return date.toLocaleString();
}
