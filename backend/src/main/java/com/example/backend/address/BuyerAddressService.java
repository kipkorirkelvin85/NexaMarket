package com.example.backend.address;

import com.example.backend.address.dto.*;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.user.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BuyerAddressService {
    private final BuyerAddressRepository addresses;
    private final UserRepository users;
    public BuyerAddressService(BuyerAddressRepository addresses, UserRepository users){this.addresses=addresses;this.users=users;}

    @Transactional(readOnly=true)
    public List<BuyerAddressResponse> list(Jwt jwt){
        User buyer=currentBuyer(jwt);
        return addresses.findByBuyerIdAndActiveTrueOrderByDefaultAddressDescIdAsc(buyer.getId()).stream().map(this::response).toList();
    }

    @Transactional
    public BuyerAddressResponse create(Jwt jwt, BuyerAddressRequest request){
        User buyer=currentBuyer(jwt);
        BuyerAddress address=new BuyerAddress();
        address.setBuyer(buyer);
        apply(address,request);
        if(!addresses.existsByBuyerIdAndActiveTrue(buyer.getId())) address.setDefaultAddress(true);
        if(address.isDefaultAddress()) clearDefaults(buyer.getId(), null);
        return response(addresses.save(address));
    }

    @Transactional
    public BuyerAddressResponse update(Jwt jwt, Long id, BuyerAddressRequest request){
        User buyer=currentBuyer(jwt);
        BuyerAddress address=addresses.findByIdAndBuyerIdAndActiveTrue(id,buyer.getId()).orElseThrow(()->new ResourceNotFoundException("Address not found."));
        apply(address,request);
        if(address.isDefaultAddress()) clearDefaults(buyer.getId(), address.getId());
        return response(address);
    }

    @Transactional
    public void delete(Jwt jwt, Long id){
        User buyer=currentBuyer(jwt);
        BuyerAddress address=addresses.findByIdAndBuyerIdAndActiveTrue(id,buyer.getId()).orElseThrow(()->new ResourceNotFoundException("Address not found."));
        address.setActive(false);
        address.setDefaultAddress(false);
    }

    private void apply(BuyerAddress a, BuyerAddressRequest r){
        a.setLabel(r.label().trim()); a.setRecipientName(r.recipientName().trim()); a.setPhoneNumber(r.phoneNumber().trim());
        a.setCountry(r.country().trim()); a.setCity(r.city().trim()); a.setArea(clean(r.area())); a.setAddressLine1(r.addressLine1().trim());
        a.setAddressLine2(clean(r.addressLine2())); a.setDeliveryInstructions(clean(r.deliveryInstructions())); a.setDefaultAddress(r.defaultAddress());
    }
    private void clearDefaults(Long buyerId, Long exceptId){
        for(BuyerAddress a:addresses.findByBuyerIdAndActiveTrueOrderByDefaultAddressDescIdAsc(buyerId)){
            if(a.isDefaultAddress() && (exceptId==null || !a.getId().equals(exceptId))) a.setDefaultAddress(false);
        }
    }
    private String clean(String v){return v==null||v.isBlank()?null:v.trim();}
    private User currentBuyer(Jwt jwt){
        User u=users.findById(Long.valueOf(jwt.getSubject())).orElseThrow(()->new ResourceNotFoundException("Buyer account not found."));
        if(u.getStatus()!=UserStatus.ACTIVE) throw new IllegalStateException("Buyer account is not active.");
        return u;
    }
    private BuyerAddressResponse response(BuyerAddress a){return new BuyerAddressResponse(a.getId(),a.getLabel(),a.getRecipientName(),a.getPhoneNumber(),a.getCountry(),a.getCity(),a.getArea(),a.getAddressLine1(),a.getAddressLine2(),a.getDeliveryInstructions(),a.isDefaultAddress());}
}
