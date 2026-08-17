import { ProductStatus } from "@/lib/catalog";

const styles: Record<ProductStatus, string> = {
  DRAFT: "bg-slate-100 text-slate-700",
  ACTIVE: "bg-emerald-100 text-emerald-700",
  OUT_OF_STOCK: "bg-amber-100 text-amber-800",
  SUSPENDED: "bg-red-100 text-red-700",
  ARCHIVED: "bg-slate-200 text-slate-600",
};

export function ProductStatusBadge({ status }: { status: ProductStatus }) {
  return <span className={`inline-flex rounded-full px-2.5 py-1 text-[10px] font-black uppercase tracking-wider ${styles[status]}`}>{status.replaceAll("_", " ")}</span>;
}
