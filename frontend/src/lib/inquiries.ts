export type InquiryStatus = "OPEN" | "RESPONDED" | "CLOSED";
export type InquirySenderType = "BUYER" | "SELLER";

export type InquiryMessage = {
  id: number;
  senderType: InquirySenderType;
  authorName: string;
  message: string;
  createdAt: string;
};

export type InquirySummary = {
  id: number;
  productId: number;
  productName: string;
  productSlug: string;
  productImageUrl: string | null;
  sellerId: number;
  sellerName: string;
  buyerName: string;
  status: InquiryStatus;
  lastMessage: string;
  createdAt: string;
  updatedAt: string;
};

export type InquiryDetail = {
  id: number;
  productId: number;
  productName: string;
  productSlug: string;
  productImageUrl: string | null;
  sellerId: number;
  sellerName: string;
  buyerName: string;
  buyerEmail: string;
  status: InquiryStatus;
  createdAt: string;
  updatedAt: string;
  closedAt: string | null;
  messages: InquiryMessage[];
};

export function inquiryStatusLabel(status: InquiryStatus) {
  if (status === "RESPONDED") return "Seller responded";
  if (status === "CLOSED") return "Closed";
  return "Open";
}
