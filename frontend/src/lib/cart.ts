import type { FulfillmentType } from "@/lib/catalog";

export type CartItem = {
  cartItemId: number;
  productId: number;
  productName: string;
  productSlug: string;
  sellerName: string;
  categoryName: string;
  imageUrl: string | null;
  variantId: number;
  sku: string;
  variantName: string;
  variantAttributes: Record<string, string>;
  quantity: number;
  availableQuantity: number;
  stockSufficient: boolean;
  availabilityMessage: string | null;
  unitPrice: number;
  lineSubtotal: number;
  fulfillmentType: FulfillmentType;
};

export type CartResponse = {
  cartId: number;
  itemCount: number;
  distinctItems: number;
  subtotal: number;
  items: CartItem[];
};

export const emptyCart: CartResponse = {
  cartId: 0,
  itemCount: 0,
  distinctItems: 0,
  subtotal: 0,
  items: [],
};
