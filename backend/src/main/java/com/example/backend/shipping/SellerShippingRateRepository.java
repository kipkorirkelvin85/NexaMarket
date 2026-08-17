package com.example.backend.shipping;

import com.example.backend.catalog.common.FulfillmentType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface SellerShippingRateRepository extends JpaRepository<SellerShippingRate, Long> {
    Optional<SellerShippingRate> findBySellerIdAndZoneIdAndFulfillmentType(Long sellerId, Long zoneId, FulfillmentType fulfillmentType);
    Optional<SellerShippingRate> findBySellerIdAndZoneIdAndFulfillmentTypeAndActiveTrue(Long sellerId, Long zoneId, FulfillmentType fulfillmentType);
    List<SellerShippingRate> findBySellerIdAndZoneIdOrderByFulfillmentTypeAsc(Long sellerId, Long zoneId);
}
