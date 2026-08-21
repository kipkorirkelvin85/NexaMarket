export type AgentReferralRow = {
  productId: number;
  productName: string;
  productSlug: string;
  referralCode: string;
  referralUrl: string;
  status: string;
  clicks: number;
  createdAt: string;
};

export type AgentReferralDashboard = {
  activeLinks: number;
  totalClicks: number;
  referrals: AgentReferralRow[];
};
