export type AdminAuditLog = {
  id: number;
  actorUserId: number | null;
  actorEmail: string | null;
  actorRole: string | null;
  action: string;
  entityType: string;
  entityId: string;
  oldValue: string | null;
  newValue: string | null;
  metadata: string | null;
  ipAddress: string | null;
  userAgent: string | null;
  occurredAt: string;
};

export function auditLabel(value: string) {
  return value.replaceAll("_", " ").toLowerCase().replace(/\b\w/g, (c) => c.toUpperCase());
}

export function prettyJson(raw: string | null) {
  if (!raw) return null;
  try { return JSON.stringify(JSON.parse(raw), null, 2); }
  catch { return raw; }
}
