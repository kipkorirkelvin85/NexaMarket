export type MarketplaceSettings = {
  minimumAgentPayout: number;
  orderingEnabled: boolean;
  sellerRegistrationEnabled: boolean;
  agentRegistrationEnabled: boolean;
  productSubmissionsEnabled: boolean;
  maintenanceMode: boolean;
  supportEmail: string | null;
  supportPhone: string | null;
  buyerSupportMessage: string | null;
  updatedAt: string;
};

export type PublicMarketplaceSettings = Omit<MarketplaceSettings, "updatedAt">;
