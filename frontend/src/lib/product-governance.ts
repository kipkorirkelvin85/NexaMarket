import type { FulfillmentType, ProductStatus } from "@/lib/catalog";
type AuthFetch=<T>(path:string,init?:RequestInit)=>Promise<T>;

export type GovernanceSummary={totalProducts:number;activeProducts:number;suspendedProducts:number;reportedProducts:number;requiringReview:number};
export type GovernanceProduct={id:number;name:string;slug:string;sellerId:number;sellerName:string;categoryId:number;categoryName:string;price:number;availableStock:number;fulfillmentType:FulfillmentType;status:ProductStatus;reportCount:number;openRiskCaseCount:number;createdAt:string;updatedAt:string};
export type ProductPage={content:GovernanceProduct[];page:number;size:number;totalElements:number;totalPages:number};
export type ProductDetail=GovernanceProduct&{description:string;previousStatus:ProductStatus|null;moderationReason:string|null;sellerSafeMessage:string|null;suspendedAt:string|null;seller:{id:number;businessName:string;verificationStatus:string;status:string;country:string;city:string;businessPhone:string;createdAt:string};parentCategoryId:number|null;parentCategoryName:string|null;agentCommission:number;imageUrls:string[];totalOnHand:number;totalReserved:number;totalAvailable:number;totalSold:number;variants:{id:number;sku:string;name:string;active:boolean;onHand:number;reserved:number;available:number;sold:number;priceOverride:number|null}[];attributes:Record<string,string>;uniqueReporters:number;reports:{id:number;reportNumber:string;reason:string;status:string;caseId:number|null;caseNumber:string|null;createdAt:string}[];riskCases:{id:number;caseNumber:string;severity:string;status:string;domain:string;summary:string;uniqueReporters:number}[];moderationHistory:{id:number;action:string;previousStatus:ProductStatus;newStatus:ProductStatus;reasonCode:string|null;adminEmail:string;adminNote:string|null;createdAt:string}[]};
export type CategoryAttribute={id:number;key:string;label:string;type:"TEXT"|"NUMBER"|"BOOLEAN"|"SELECT";required:boolean;filterable:boolean;active:boolean;optionsJson:string|null;displayOrder:number};
export type GovernanceCategory={id:number;parentId:number|null;parentName?:string|null;name:string;slug:string;description:string|null;displayOrder:number;active:boolean;productCount:number;attributes:CategoryAttribute[]};
export type CategoryPage={content:GovernanceCategory[];page:number;size:number;totalElements:number;totalPages:number};

export const fetchGovernanceSummary=(f:AuthFetch)=>f<GovernanceSummary>("/admin/products/summary");
export const fetchGovernanceProducts=(f:AuthFetch,query:string)=>f<ProductPage>(`/admin/products${query?`?${query}`:""}`);
export const fetchGovernanceProduct=(f:AuthFetch,id:number)=>f<ProductDetail>(`/admin/products/${id}`);
export const suspendProduct=(f:AuthFetch,id:number,reasonCode:string,note:string)=>f<ProductDetail>(`/admin/products/${id}/suspend`,{method:"PATCH",body:JSON.stringify({reasonCode,note})});
export const restoreProduct=(f:AuthFetch,id:number,note:string)=>f<ProductDetail>(`/admin/products/${id}/restore`,{method:"PATCH",body:JSON.stringify({note})});
export const fetchGovernanceCategories=(f:AuthFetch,query="")=>f<CategoryPage>(`/admin/products/categories${query?`?${query}`:""}`);
export const setCategoryStatus=(f:AuthFetch,id:number,active:boolean,note:string)=>f<GovernanceCategory>(`/admin/products/categories/${id}/status`,{method:"PATCH",body:JSON.stringify({active,note})});
export const createGovernanceCategory=(f:AuthFetch,body:Record<string,unknown>)=>f<GovernanceCategory>("/admin/products/categories",{method:"POST",body:JSON.stringify(body)});
export const updateGovernanceCategory=(f:AuthFetch,id:number,body:Record<string,unknown>)=>f<GovernanceCategory>(`/admin/products/categories/${id}`,{method:"PUT",body:JSON.stringify(body)});
export const createGovernanceAttribute=(f:AuthFetch,categoryId:number,body:Record<string,unknown>)=>f<GovernanceCategory>(`/admin/products/categories/${categoryId}/attributes`,{method:"POST",body:JSON.stringify(body)});
export const updateGovernanceAttribute=(f:AuthFetch,categoryId:number,id:number,body:Record<string,unknown>)=>f<GovernanceCategory>(`/admin/products/categories/${categoryId}/attributes/${id}`,{method:"PUT",body:JSON.stringify(body)});
export const setAttributeStatus=(f:AuthFetch,categoryId:number,id:number,active:boolean,note:string)=>f<GovernanceCategory>(`/admin/products/categories/${categoryId}/attributes/${id}/status`,{method:"PATCH",body:JSON.stringify({active,note})});
