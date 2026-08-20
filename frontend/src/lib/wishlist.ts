export type WishlistItem = {
  id:number; productId:number; name:string; slug:string; sellerName:string; categoryName:string;
  price:number; imageUrl:string|null; availableQuantity:number; available:boolean;
  availabilityMessage:string|null; savedAt:string;
};
export type WishlistStatus = { productId:number; wishlisted:boolean };
