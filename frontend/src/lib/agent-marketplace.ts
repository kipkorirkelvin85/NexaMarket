import type { FulfillmentType } from "@/lib/catalog";

export type AgentMarketProduct = {
  id: number;
  sellerName: string;
  categoryName: string;
  categorySlug: string;
  name: string;
  slug: string;
  description: string;
  customerPrice: number;
  agentCommission: number;
  fulfillmentType: FulfillmentType;
  imageUrls: string[];
  attributes: Record<string, string>;
  availableStock: number;
  savedForPromotion: boolean;
};

export type AgentPromotionSummary = {
  eligibleProducts: number;
  savedProducts: number;
  highestCommission: number;
};
