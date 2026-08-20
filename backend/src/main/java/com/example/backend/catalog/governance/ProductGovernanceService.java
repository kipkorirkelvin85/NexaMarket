package com.example.backend.catalog.governance;

import com.example.backend.agent.promotion.*;
import com.example.backend.audit.AdminAuditService;
import com.example.backend.catalog.governance.dto.ProductGovernanceDtos.*;
import com.example.backend.catalog.inventory.*;
import com.example.backend.catalog.product.*;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.notification.*;
import com.example.backend.trustsafety.*;
import com.example.backend.user.*;
import jakarta.persistence.criteria.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service
public class ProductGovernanceService {
    private static final List<RiskCaseStatus> ACTIVE_CASES=List.of(RiskCaseStatus.OPEN,RiskCaseStatus.UNDER_REVIEW,RiskCaseStatus.ESCALATED);
    private final ProductRepository products; private final ProductImageRepository images; private final ProductAttributeValueRepository values;
    private final ProductVariantRepository variants; private final InventoryItemRepository inventory; private final UserSafetyReportRepository reports;
    private final RiskCaseLinkRepository riskLinks; private final ProductModerationEventRepository events; private final AgentPromotionRepository promotions;
    private final NotificationService notifications; private final AdminAuditService audit; private final UserRepository users;

    public ProductGovernanceService(ProductRepository products,ProductImageRepository images,ProductAttributeValueRepository values,
        ProductVariantRepository variants,InventoryItemRepository inventory,UserSafetyReportRepository reports,RiskCaseLinkRepository riskLinks,
        ProductModerationEventRepository events,AgentPromotionRepository promotions,NotificationService notifications,AdminAuditService audit,UserRepository users){
        this.products=products;this.images=images;this.values=values;this.variants=variants;this.inventory=inventory;this.reports=reports;
        this.riskLinks=riskLinks;this.events=events;this.promotions=promotions;this.notifications=notifications;this.audit=audit;this.users=users;
    }

    @Transactional(readOnly=true) public GovernanceSummary summary(){return new GovernanceSummary(products.count(),products.countByStatus(ProductStatus.ACTIVE),products.countByStatus(ProductStatus.SUSPENDED),reports.countDistinctReportedProducts(),riskLinks.countDistinctActiveProductLinks(ACTIVE_CASES));}

    @Transactional(readOnly=true)
    public ProductPage list(String search,ProductStatus status,Long sellerId,Long categoryId,String fulfillmentType,String stockState,
                            Boolean reported,Boolean activeCase,int page,int size){
        Pageable pageable=PageRequest.of(Math.max(0,page),Math.min(Math.max(size,1),100),Sort.by(Sort.Order.desc("updatedAt"),Sort.Order.desc("id")));
        Specification<Product> spec=(root,query,cb)->cb.conjunction();
        if(search!=null&&!search.isBlank()){String q="%"+search.trim().toLowerCase()+"%";spec=spec.and((root,query,cb)->{Join<Object,Object> seller=root.join("seller",JoinType.LEFT);Subquery<Long> sq=query.subquery(Long.class);Root<ProductVariant> variant=sq.from(ProductVariant.class);sq.select(cb.literal(1L)).where(cb.equal(variant.get("product").get("id"),root.get("id")),cb.like(cb.lower(variant.get("sku")),q));return cb.or(cb.like(cb.lower(root.get("name")),q),cb.like(cb.lower(root.get("slug")),q),cb.like(cb.lower(seller.get("businessName")),q),cb.equal(root.get("id").as(String.class),search.trim()),cb.exists(sq));});}
        if(status!=null)spec=spec.and((r,q,c)->c.equal(r.get("status"),status));
        if(sellerId!=null)spec=spec.and((r,q,c)->c.equal(r.get("seller").get("id"),sellerId));
        if(categoryId!=null)spec=spec.and((r,q,c)->c.equal(r.get("category").get("id"),categoryId));
        if(fulfillmentType!=null&&!fulfillmentType.isBlank())spec=spec.and((r,q,c)->c.equal(r.get("fulfillmentType").as(String.class),fulfillmentType.trim()));
        if(reported!=null)spec=spec.and(reportSpec(reported));
        if(activeCase!=null)spec=spec.and(caseSpec(activeCase));
        if(stockState!=null&&!stockState.isBlank())spec=spec.and(stockSpec("IN_STOCK".equalsIgnoreCase(stockState)));
        Page<Product> result=products.findAll(spec,pageable);
        return new ProductPage(result.getContent().stream().map(this::row).toList(),result.getNumber(),result.getSize(),result.getTotalElements(),result.getTotalPages());
    }

    @Transactional(readOnly=true) public ProductDetail detail(Long id){Product p=get(id);List<InventoryVariant> inventoryRows=new ArrayList<>();int onHand=0,reserved=0,available=0,sold=0;for(ProductVariant v:variants.findByProductIdOrderByIdAsc(id)){InventoryItem i=inventory.findByVariantId(v.getId()).orElse(null);if(i==null)continue;int avail=i.availableQuantity();onHand+=i.getOnHandQuantity();reserved+=i.getReservedQuantity();available+=v.isActive()?avail:0;sold+=i.getSoldQuantity();inventoryRows.add(new InventoryVariant(v.getId(),v.getSku(),v.getName(),v.isActive(),i.getOnHandQuantity(),i.getReservedQuantity(),avail,i.getSoldQuantity(),v.getPriceOverride()));}
        List<UserSafetyReport> productReports=reports.findByRelatedProductIdOrderByCreatedAtDesc(id);Map<Long,RiskCase> caseMap=new LinkedHashMap<>();for(RiskCaseLink link:riskLinks.findByEntityTypeAndEntityIdOrderByCreatedAtDesc("PRODUCT",id.toString()))caseMap.put(link.getRiskCase().getId(),link.getRiskCase());for(UserSafetyReport report:productReports)if(report.getRiskCase()!=null)caseMap.put(report.getRiskCase().getId(),report.getRiskCase());
        var safeReports=productReports.stream().map(r->new TrustSafetyReport(r.getId(),r.getReportNumber(),r.getReasonCode().name(),r.getStatus().name(),r.getRiskCase()==null?null:r.getRiskCase().getId(),r.getRiskCase()==null?null:r.getRiskCase().getCaseNumber(),r.getCreatedAt())).toList();
        var cases=caseMap.values().stream().map(c->new TrustSafetyCase(c.getId(),c.getCaseNumber(),c.getSeverity(),c.getStatus(),c.getPrimaryDomain(),c.getSummary(),reports.countDistinctReportersByCaseId(c.getId()))).toList();
        var history=events.findByProductIdOrderByCreatedAtDescIdDesc(id).stream().map(e->new ModerationHistory(e.getId(),e.getAction(),e.getPreviousStatus(),e.getNewStatus(),e.getReasonCode(),e.getAdminUser().getEmail(),e.getAdminNote(),e.getCreatedAt())).toList();
        Map<String,String> attrs=new LinkedHashMap<>();values.findByProductId(id).forEach(v->attrs.put(v.getDefinition().getLabel(),v.getValue()));
        var seller=p.getSeller();var category=p.getCategory();return new ProductDetail(p.getId(),p.getName(),p.getSlug(),p.getDescription(),p.getStatus(),p.getGovernancePreviousStatus(),p.getModerationReasonCode(),p.getModerationPublicMessage(),p.getSuspendedAt(),p.getCreatedAt(),p.getUpdatedAt(),new SellerContext(seller.getId(),seller.getBusinessName(),seller.getVerificationStatus(),seller.getStatus(),seller.getCountry(),seller.getCity(),seller.getBusinessPhone(),seller.getCreatedAt()),category.getId(),category.getName(),category.getParent()==null?null:category.getParent().getId(),category.getParent()==null?null:category.getParent().getName(),p.getPrice(),p.getAgentCommission(),p.getFulfillmentType(),images.findByProductIdOrderByDisplayOrderAsc(id).stream().map(ProductImage::getImageUrl).toList(),onHand,reserved,available,sold,inventoryRows,attrs,productReports.size(),reports.countDistinctReportersByRelatedProductId(id),safeReports,cases,history);
    }

    @Transactional public ProductDetail suspend(Long id,SuspendRequest request,Jwt jwt,HttpServletRequest http){Product p=get(id);if(p.getStatus()==ProductStatus.SUSPENDED)throw new IllegalStateException("Product is already suspended.");String note=clean(request.note());if((request.reasonCode()==ProductModerationReason.OTHER||request.reasonCode()==ProductModerationReason.PROHIBITED_PRODUCT||request.reasonCode()==ProductModerationReason.SAFETY_CONCERN)&& (note==null||note.length()<10))throw new IllegalArgumentException("A meaningful Admin note is required for this moderation reason.");ProductStatus old=p.getStatus();User admin=admin(jwt);p.setGovernancePreviousStatus(old);p.setStatus(ProductStatus.SUSPENDED);p.setModerationReasonCode(request.reasonCode());p.setModerationPublicMessage("This listing is currently unavailable following an administrative review.");p.setSuspendedAt(Instant.now());p.setSuspendedByAdmin(admin);String eventKey="product-governance:"+id+":suspend:"+p.getSuspendedAt().toEpochMilli();event(p,admin,"PRODUCT_SUSPEND",old,ProductStatus.SUSPENDED,request.reasonCode(),note);List<AgentPromotion> affected=promotions.findByProductIdAndStatus(id,AgentPromotionStatus.ACTIVE);for(AgentPromotion promotion:affected){promotion.setStatus(AgentPromotionStatus.SUSPENDED);notifications.notifyUser(promotion.getAgent().getUser().getId(),NotificationType.ACCOUNT,NotificationSeverity.WARNING,"Promotion unavailable","A product you were promoting is currently unavailable on NexaMarket.","PRODUCT",id.toString(),"/agent/promotions",null,eventKey+":agent:"+promotion.getAgent().getId());}notifications.notifyUser(p.getSeller().getUser().getId(),NotificationType.ACCOUNT,NotificationSeverity.WARNING,"Product suspended","Your listing \""+p.getName()+"\" is currently unavailable on NexaMarket following an administrative review.","PRODUCT",id.toString(),"/seller/products/"+id,null,eventKey+":seller");audit.record(jwt,http,"PRODUCT_SUSPEND","PRODUCT",id,Map.of("status",old),Map.of("status",ProductStatus.SUSPENDED,"reason",request.reasonCode()),AdminAuditService.metadata("sellerId",p.getSeller().getId(),"note",note));return detail(id);}

    @Transactional public ProductDetail restore(Long id,RestoreRequest request,Jwt jwt,HttpServletRequest http){Product p=get(id);if(p.getStatus()!=ProductStatus.SUSPENDED)throw new IllegalStateException("Only a suspended product can be restored.");ProductStatus target=p.getGovernancePreviousStatus();if(target==null||target==ProductStatus.SUSPENDED)target=ProductStatus.DRAFT;ProductStatus old=p.getStatus();User admin=admin(jwt);ProductModerationReason reason=p.getModerationReasonCode();long cycle=p.getSuspendedAt()==null?Instant.now().toEpochMilli():p.getSuspendedAt().toEpochMilli();p.setStatus(target);p.setGovernancePreviousStatus(null);p.setModerationReasonCode(null);p.setModerationPublicMessage(null);p.setSuspendedAt(null);p.setSuspendedByAdmin(null);event(p,admin,"PRODUCT_RESTORE",old,target,reason,request.note().trim());for(AgentPromotion promotion:promotions.findByProductIdAndStatus(id,AgentPromotionStatus.SUSPENDED))promotion.setStatus(AgentPromotionStatus.ACTIVE);notifications.notifyUser(p.getSeller().getUser().getId(),NotificationType.ACCOUNT,NotificationSeverity.SUCCESS,"Product restored","Your listing \""+p.getName()+"\" has been restored to its previous catalog state.","PRODUCT",id.toString(),"/seller/products/"+id,null,"product-governance:"+id+":restore:"+cycle+":seller");audit.record(jwt,http,"PRODUCT_RESTORE","PRODUCT",id,Map.of("status",old),Map.of("status",target),AdminAuditService.metadata("sellerId",p.getSeller().getId(),"note",request.note().trim()));return detail(id);}

    private ProductRow row(Product p){return new ProductRow(p.getId(),p.getName(),p.getSlug(),p.getSeller().getId(),p.getSeller().getBusinessName(),p.getCategory().getId(),p.getCategory().getName(),p.getPrice(),available(p.getId()),p.getFulfillmentType(),p.getStatus(),reports.countByRelatedProductId(p.getId()),activeCases(p.getId()),p.getCreatedAt(),p.getUpdatedAt());}
    private int available(Long productId){int n=0;for(ProductVariant v:variants.findByProductIdOrderByIdAsc(productId))if(v.isActive())n+=inventory.findByVariantId(v.getId()).map(InventoryItem::availableQuantity).orElse(0);return n;}
    private long activeCases(Long productId){return riskLinks.findByEntityTypeAndEntityIdOrderByCreatedAtDesc("PRODUCT",productId.toString()).stream().map(RiskCaseLink::getRiskCase).filter(c->ACTIVE_CASES.contains(c.getStatus())).map(RiskCase::getId).distinct().count();}
    private Product get(Long id){return products.findById(id).orElseThrow(()->new ResourceNotFoundException("Product not found."));}
    private User admin(Jwt jwt){return users.findById(Long.valueOf(jwt.getSubject())).orElseThrow(()->new ResourceNotFoundException("Admin user not found."));}
    private void event(Product p,User admin,String action,ProductStatus old,ProductStatus next,ProductModerationReason reason,String note){ProductModerationEvent e=new ProductModerationEvent();e.setProduct(p);e.setAdminUser(admin);e.setAction(action);e.setPreviousStatus(old);e.setNewStatus(next);e.setReasonCode(reason);e.setAdminNote(note);events.save(e);}
    private String clean(String v){return v==null||v.isBlank()?null:v.trim();}
    private Specification<Product> reportSpec(boolean expected){return (root,query,cb)->{Subquery<Long> sq=query.subquery(Long.class);Root<UserSafetyReport> r=sq.from(UserSafetyReport.class);sq.select(cb.literal(1L)).where(cb.equal(r.get("relatedProductId"),root.get("id")));return expected?cb.exists(sq):cb.not(cb.exists(sq));};}
    private Specification<Product> caseSpec(boolean expected){return (root,query,cb)->{Subquery<Long> sq=query.subquery(Long.class);Root<RiskCaseLink> l=sq.from(RiskCaseLink.class);sq.select(cb.literal(1L)).where(cb.equal(l.get("entityType"),"PRODUCT"),cb.equal(l.get("entityId"),root.get("id").as(String.class)),l.get("riskCase").get("status").in(ACTIVE_CASES));return expected?cb.exists(sq):cb.not(cb.exists(sq));};}
    private Specification<Product> stockSpec(boolean inStock){return (root,query,cb)->{Subquery<Long> sq=query.subquery(Long.class);Root<InventoryItem> i=sq.from(InventoryItem.class);sq.select(cb.literal(1L)).where(cb.equal(i.get("variant").get("product").get("id"),root.get("id")),cb.isTrue(i.get("variant").get("active")),cb.greaterThan(cb.diff(i.get("onHandQuantity"),i.get("reservedQuantity")),0));return inStock?cb.exists(sq):cb.not(cb.exists(sq));};}
}
