package com.example.backend.shipping;
import com.example.backend.catalog.common.FulfillmentType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ShippingRateRepository extends JpaRepository<ShippingRate,Long>{
 Optional<ShippingRate> findByZoneIdAndFulfillmentTypeAndActiveTrue(Long zoneId,FulfillmentType fulfillmentType);
 List<ShippingRate> findByZoneIdOrderByFulfillmentTypeAsc(Long zoneId);
 Optional<ShippingRate> findByZoneIdAndFulfillmentType(Long zoneId,FulfillmentType fulfillmentType);
}
