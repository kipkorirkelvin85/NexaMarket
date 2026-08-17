import { API_BASE_URL } from "@/lib/api";

export type ProductMedia = {
  id: number;
  imageUrl: string;
  originalFilename: string | null;
  contentType: string | null;
  fileSize: number | null;
  displayOrder: number;
  primaryImage: boolean;
  uploaded: boolean;
};

export function formatBytes(value: number | null) {
  if (!value) return "";
  if (value < 1024) return `${value} B`;
  if (value < 1024 * 1024) return `${(value / 1024).toFixed(1)} KB`;
  return `${(value / (1024 * 1024)).toFixed(1)} MB`;
}

export async function downloadAgentMedia(accessToken: string, productId: number, imageId: number, filename?: string | null) {
  const response = await fetch(`${API_BASE_URL}/agent/promotions/${productId}/media/${imageId}/download`, {
    headers: { Authorization: `Bearer ${accessToken}` },
  });
  if (!response.ok) throw new Error("Unable to download the product image.");
  const blob = await response.blob();
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = filename || `nexamarket-product-${productId}-${imageId}`;
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  URL.revokeObjectURL(url);
}
