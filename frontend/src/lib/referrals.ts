import { publicApi } from "@/lib/api";

export type AgentShareMedia = {
  imageId: number;
  imageUrl: string;
  originalFilename: string | null;
  primaryImage: boolean;
  downloadable: boolean;
};

export type AgentShareKit = {
  productId: number;
  productName: string;
  productSlug: string;
  imageUrl: string;
  customerPrice: number;
  agentCommission: number;
  agentCode: string;
  referralCode: string;
  referralUrl: string;
  trackedClicks: number;
  media: AgentShareMedia[];
};

export type ReferralClickResponse = {
  attributionToken: string;
  expiresAt: string;
  productId: number;
  productSlug: string;
  productName: string;
  agentCode: string;
};

export type StoredAttribution = ReferralClickResponse & {
  referralCode: string;
  capturedAt: string;
};

export const ATTRIBUTION_STORAGE_KEY = "nexamarket_referral_attribution";
export const ATTRIBUTION_COOKIE_KEY = "nexamarket_attribution";

export async function registerReferralClick(referralCode: string) {
  return publicApi<ReferralClickResponse>(`/referrals/${encodeURIComponent(referralCode)}/click`, {
    method: "POST",
  });
}

export function persistAttribution(referralCode: string, click: ReferralClickResponse) {
  const stored: StoredAttribution = {
    ...click,
    referralCode,
    capturedAt: new Date().toISOString(),
  };
  localStorage.setItem(ATTRIBUTION_STORAGE_KEY, JSON.stringify(stored));

  const expiresAt = new Date(click.expiresAt).getTime();
  const maxAgeSeconds = Math.max(0, Math.floor((expiresAt - Date.now()) / 1000));
  document.cookie = `${ATTRIBUTION_COOKIE_KEY}=${encodeURIComponent(click.attributionToken)}; Path=/; Max-Age=${maxAgeSeconds}; SameSite=Lax`;
}

export function readStoredAttribution(): StoredAttribution | null {
  try {
    const raw = localStorage.getItem(ATTRIBUTION_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as StoredAttribution;
    if (new Date(parsed.expiresAt).getTime() <= Date.now()) {
      localStorage.removeItem(ATTRIBUTION_STORAGE_KEY);
      return null;
    }
    return parsed;
  } catch {
    return null;
  }
}

export function buildPromotionMessage(shareKit: AgentShareKit) {
  return `${shareKit.productName}\nCustomer price: KSh ${Number(shareKit.customerPrice).toLocaleString("en-KE")}\n\nView product: ${shareKit.referralUrl}`;
}
