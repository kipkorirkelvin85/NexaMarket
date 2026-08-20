package com.example.backend.trustsafety;
import com.example.backend.catalog.product.*; import com.example.backend.common.exception.ResourceNotFoundException; import com.example.backend.inquiry.*; import com.example.backend.order.*; import com.example.backend.profile.agent.*; import com.example.backend.profile.seller.*; import com.example.backend.user.*; import org.springframework.stereotype.Component;
@Component public class ReportSubjectResolver {
 private final UserRepository users; private final SellerProfileRepository sellers; private final AgentProfileRepository agents; private final ProductRepository products; private final ProductInquiryRepository inquiries; private final SellerOrderRepository sellerOrders; private final MarketplaceOrderRepository orders;
 public ReportSubjectResolver(UserRepository u,SellerProfileRepository s,AgentProfileRepository a,ProductRepository p,ProductInquiryRepository i,SellerOrderRepository so,MarketplaceOrderRepository o){users=u;sellers=s;agents=a;products=p;inquiries=i;sellerOrders=so;orders=o;}
 public User resolve(User reporter,String type,String rawId){Long id=parse(rawId); return switch(type.trim().toUpperCase()){
  case "SELLER_PROFILE" -> sellers.findById(id).map(x->x.getUser()).orElseThrow(()->missing());
  case "AGENT_PROFILE" -> agents.findById(id).map(x->x.getUser()).orElseThrow(()->missing());
  case "PRODUCT" -> products.findById(id).map(x->x.getSeller().getUser()).orElseThrow(()->missing());
  case "SELLER_ORDER" -> { SellerOrder so=sellerOrders.findById(id).orElseThrow(()->missing()); if(so.getSeller().getUser().getId().equals(reporter.getId())) yield so.getOrder().getBuyer(); if(so.getOrder().getBuyer().getId().equals(reporter.getId())) yield so.getSeller().getUser(); throw missing(); }
  case "ORDER" -> { MarketplaceOrder o=orders.findById(id).orElseThrow(()->missing()); if(!o.getBuyer().getId().equals(reporter.getId())) throw missing(); var rows=sellerOrders.findByOrderIdOrderByIdAsc(id); if(rows.size()!=1) throw new IllegalArgumentException("Choose the specific Seller interaction to report."); yield rows.get(0).getSeller().getUser(); }
  case "INQUIRY" -> { ProductInquiry q=inquiries.findById(id).orElseThrow(()->missing()); if(q.getBuyer().getId().equals(reporter.getId())) yield q.getSeller().getUser(); if(q.getSeller().getUser().getId().equals(reporter.getId())) yield q.getBuyer(); throw missing(); }
  case "USER" -> users.findById(id).orElseThrow(()->missing());
  default -> throw new IllegalArgumentException("Unsupported report subject type."); };
 }
 private Long parse(String id){try{return Long.valueOf(id);}catch(Exception e){throw new IllegalArgumentException("Reported entity ID is invalid.");}}
 private ResourceNotFoundException missing(){return new ResourceNotFoundException("Report subject not found.");}
}
