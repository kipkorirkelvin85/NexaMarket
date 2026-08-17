package com.example.backend.shipping;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CheckoutShipmentGroupRepository extends JpaRepository<CheckoutShipmentGroup,Long>{
 List<CheckoutShipmentGroup> findByCheckoutSessionIdOrderByIdAsc(Long checkoutSessionId);
}
