import { publicApi } from "@/lib/api";

export type AttributeType = "TEXT" | "NUMBER" | "BOOLEAN" | "SELECT";
export type ProductStatus = "DRAFT" | "ACTIVE" | "OUT_OF_STOCK" | "SUSPENDED" | "ARCHIVED";
export type FulfillmentType = "STANDARD_DELIVERY" | "LOCAL_DELIVERY" | "HEAVY_DELIVERY" | "PICKUP" | "LEAD_CONTACT_SELLER";

export type CategoryAttribute = {
  id: number;
  key: string;
  label: string;
  type: AttributeType;
  required: boolean;
  filterable: boolean;
  active: boolean;
  optionsJson: string | null;
  displayOrder: number;
};

export type CatalogCategory = {
  id: number;
  parentId: number | null;
  name: string;
  slug: string;
  description: string | null;
  displayOrder: number;
  active: boolean;
  attributes: CategoryAttribute[];
};

export type SellerProduct = {
  id: number;
  sellerId: number;
  sellerName: string;
  categoryId: number;
  categoryName: string;
  name: string;
  slug: string;
  description: string;
  price: number;
  agentCommission: number;
  fulfillmentType: FulfillmentType;
  status: ProductStatus;
  moderationReason: string | null;
  moderationMessage: string | null;
  suspendedAt: string | null;
  imageUrls: string[];
  attributes: Record<string, string>;
  createdAt: string | null;
  updatedAt: string | null;
};

export type PublicVariant = {
  id: number;
  sku: string;
  name: string;
  price: number;
  availableQuantity: number;
  attributes: Record<string, string>;
};

export type PublicProduct = {
  id: number;
  sellerName: string;
  categoryName: string;
  categorySlug: string;
  name: string;
  slug: string;
  description: string;
  price: number;
  agentCommission: number;
  fulfillmentType: FulfillmentType;
  imageUrls: string[];
  attributes: Record<string, string>;
  variants: PublicVariant[];
  availableQuantity: number;
  publishedAt: string | null;
};

export type Variant = {
  id: number;
  sku: string;
  name: string;
  priceOverride: number | null;
  active: boolean;
  onHandQuantity: number;
  reservedQuantity: number;
  availableQuantity: number;
  soldQuantity: number;
  attributes: Record<string, string>;
};

export type ProductInventory = {
  productId: number;
  status: ProductStatus;
  totalOnHand: number;
  totalReserved: number;
  totalAvailable: number;
  totalSold: number;
  variants: Variant[];
};

export type InventoryMovement = {
  id: number;
  type: string;
  quantity: number;
  reference: string | null;
  note: string | null;
  createdAt: string;
};

export type ProductInput = {
  categoryId: number;
  name: string;
  description: string;
  price: number;
  agentCommission: number;
  fulfillmentType: FulfillmentType;
  imageUrls: string[];
  attributes: Record<string, string>;
};

export const fulfillmentLabels: Record<FulfillmentType, string> = {
  STANDARD_DELIVERY: "Standard delivery",
  LOCAL_DELIVERY: "Local / on-demand delivery",
  HEAVY_DELIVERY: "Heavy delivery",
  PICKUP: "Buyer pickup",
  LEAD_CONTACT_SELLER: "Contact seller / lead",
};

export function formatKes(value: number) {
  return new Intl.NumberFormat("en-KE", {
    style: "currency",
    currency: "KES",
    maximumFractionDigits: 0,
  }).format(value).replace("KES", "KSh");
}

export function firstImage(urls: string[]) {
  return urls.find(Boolean) ?? "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=1200&q=80";
}

export function getPublicProducts(category?: string) {
  return publicApi<PublicProduct[]>(`/catalog/products${category ? `?category=${encodeURIComponent(category)}` : ""}`);
}

export function getPublicProduct(slug: string) {
  return publicApi<PublicProduct>(`/catalog/products/${encodeURIComponent(slug)}`);
}

export function getCategories() {
  return publicApi<CatalogCategory[]>("/catalog/categories");
}
