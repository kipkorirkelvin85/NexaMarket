import { publicApi } from "@/lib/api";

export type ProductReview = {
  id: number;
  productId: number;
  reviewerName: string;
  rating: number;
  reviewText: string;
  verifiedPurchase: boolean;
  createdAt: string;
  updatedAt: string;
};

export type ReviewSummary = { averageRating: number; reviewCount: number };
export type ReviewEligibility = { eligible: boolean; hasReview: boolean; message: string | null };
export type BuyerReviewMine = { exists: boolean; review: ProductReview | null };

export function getProductReviews(productId: number) {
  return publicApi<ProductReview[]>(`/catalog/products/${productId}/reviews`);
}

export function getReviewSummary(productId: number) {
  return publicApi<ReviewSummary>(`/catalog/products/${productId}/reviews/summary`);
}
