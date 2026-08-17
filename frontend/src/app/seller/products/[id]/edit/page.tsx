"use client";
import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { RouteGuard } from "@/components/auth/route-guard";
import { useAuth } from "@/components/auth/auth-provider";
import { DashboardShell } from "@/components/dashboard/dashboard-shell";
import { ProductForm } from "@/components/seller/product-form";
import { sellerNav } from "@/components/seller/seller-nav";
import { SellerProduct } from "@/lib/catalog";
export default function EditProductPage(){const params=useParams<{id:string}>();const{authFetch}=useAuth();const[product,setProduct]=useState<SellerProduct|null>(null);const[error,setError]=useState<string|null>(null);useEffect(()=>{let active=true;void authFetch<SellerProduct>(`/seller/products/${params.id}`).then(v=>{if(active)setProduct(v)}).catch(e=>{if(active)setError(e instanceof Error?e.message:"Unable to load product.")});return()=>{active=false}},[authFetch,params.id]);return <RouteGuard roles={["SELLER"]}><DashboardShell title="Edit product" subtitle="Update catalogue details while preserving inventory and lifecycle state." nav={sellerNav}>{error&&<div className="rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">{error}</div>}{product?<ProductForm product={product}/>:!error&&<div className="rounded-3xl border bg-white p-8 text-muted-foreground">Loading product...</div>}</DashboardShell></RouteGuard>}
