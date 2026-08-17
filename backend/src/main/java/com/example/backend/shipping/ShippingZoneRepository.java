package com.example.backend.shipping;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ShippingZoneRepository extends JpaRepository<ShippingZone,Long>{
 List<ShippingZone> findByActiveTrueOrderByPriorityAscIdAsc();
}
