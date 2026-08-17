"use client";

import Link from "next/link";
import { Car, Grid2X2, Shirt, Smartphone, Sofa, Sparkles, Sprout, UtensilsCrossed } from "lucide-react";
import { useEffect, useState } from "react";
import { CatalogCategory, getCategories } from "@/lib/catalog";

const icons = { vehicles: Car, fashion: Shirt, electronics: Smartphone, "food-groceries": UtensilsCrossed, "home-living": Sofa, "beauty-personal-care": Sparkles, agriculture: Sprout };

export function CategoryGrid() {
  const [categories, setCategories] = useState<CatalogCategory[]>([]);
  useEffect(() => { let active = true; void getCategories().then((data) => { if (active) setCategories(data.filter((c) => c.active)); }); return () => { active = false; }; }, []);
  return (
    <section id="categories" className="section-space page-shell">
      <div className="section-heading-row">
        <div><p className="eyebrow">Explore the marketplace</p><h2 className="section-title">Everything you need, across every category.</h2></div>
        <Link href="/marketplace" className="text-sm font-bold text-primary">View all categories →</Link>
      </div>
      <div className="mt-8 grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-8">
        {categories.slice(0, 7).map((category) => { const Icon = icons[category.slug as keyof typeof icons] ?? Grid2X2; return <Link key={category.id} href={`/categories/${category.slug}`} className="group rounded-2xl border border-border bg-white p-4 text-center shadow-xs transition hover:-translate-y-1 hover:border-primary/30 hover:shadow-md"><span className="mx-auto grid size-12 place-items-center rounded-2xl bg-primary/8 text-primary transition group-hover:bg-primary group-hover:text-white"><Icon className="size-5" /></span><h3 className="mt-3 text-sm font-extrabold text-navy">{category.name}</h3><p className="mt-1 hidden text-xs leading-5 text-muted-foreground lg:block">{category.description}</p></Link> })}
        <Link href="/marketplace" className="group rounded-2xl border border-border bg-white p-4 text-center shadow-xs transition hover:-translate-y-1 hover:border-primary/30 hover:shadow-md"><span className="mx-auto grid size-12 place-items-center rounded-2xl bg-primary/8 text-primary transition group-hover:bg-primary group-hover:text-white"><Grid2X2 className="size-5"/></span><h3 className="mt-3 text-sm font-extrabold text-navy">More</h3><p className="mt-1 hidden text-xs leading-5 text-muted-foreground lg:block">Explore all categories</p></Link>
      </div>
    </section>
  );
}
