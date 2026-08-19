"use client";

import { RouteGuard } from "@/components/auth/route-guard";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { ProductForm } from "@/components/seller/product-form";
import { sellerNav } from "@/components/seller/seller-nav";

export default function NewProductPage() {
  return (
    <RouteGuard roles={["SELLER"]}>
      <DashboardShell
        title="Create product"
        subtitle="Start with universal product details; NexaMarket adds category-specific fields automatically."
        nav={sellerNav}
      >
        <ProductForm />
      </DashboardShell>
    </RouteGuard>
  );
}