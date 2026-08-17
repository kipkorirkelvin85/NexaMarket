export type Category = {
  name: string;
  icon: string;
  description: string;
};

export type ProductCardData = {
  id: number;
  name: string;
  category: string;
  price: number;
  previousPrice?: number;
  rating: number;
  reviews: number;
  image: string;
  badge?: string;
  location?: string;
};

export const categories: Category[] = [
  { name: "Vehicles", icon: "Car", description: "Cars, bikes & parts" },
  { name: "Fashion", icon: "Shirt", description: "Clothing & accessories" },
  { name: "Electronics", icon: "Smartphone", description: "Phones, TVs & gadgets" },
  { name: "Food", icon: "UtensilsCrossed", description: "Meals & groceries" },
  { name: "Home & Living", icon: "Sofa", description: "Furniture & decor" },
  { name: "Beauty", icon: "Sparkles", description: "Beauty & personal care" },
  { name: "Agriculture", icon: "Sprout", description: "Farm products & inputs" },
  { name: "More", icon: "Grid2X2", description: "Explore all categories" },
];

export const featuredProducts: ProductCardData[] = [
  {
    id: 1,
    name: "Toyota RAV4 2019",
    category: "Vehicles",
    price: 2450000,
    rating: 4.8,
    reviews: 34,
    location: "Nairobi",
    image: "https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?auto=format&fit=crop&w=900&q=85",
    badge: "Verified seller",
  },
  {
    id: 2,
    name: "iPhone 15 128GB",
    category: "Electronics",
    price: 125000,
    previousPrice: 132000,
    rating: 4.9,
    reviews: 158,
    location: "Nairobi",
    image: "https://images.unsplash.com/photo-1696446701796-da61225697cc?auto=format&fit=crop&w=900&q=85",
    badge: "Popular",
  },
  {
    id: 3,
    name: "Family Pizza",
    category: "Food",
    price: 1450,
    rating: 4.9,
    reviews: 210,
    location: "30-45 min delivery",
    image: "https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?auto=format&fit=crop&w=900&q=85",
    badge: "Fast delivery",
  },
  {
    id: 4,
    name: "Modern Lounge Sofa",
    category: "Home & Living",
    price: 32000,
    rating: 4.7,
    reviews: 76,
    location: "Nakuru",
    image: "https://images.unsplash.com/photo-1555041469-a586c61ea9bc?auto=format&fit=crop&w=900&q=85",
    badge: "Made locally",
  },
];
