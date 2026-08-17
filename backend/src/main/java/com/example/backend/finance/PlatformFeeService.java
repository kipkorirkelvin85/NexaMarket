package com.example.backend.finance;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.finance.dto.*;
import com.example.backend.order.*;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.seller.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.util.*;

@Service
public class PlatformFeeService {
    private static final long ACTIVE_SETTING_ID=1L;
    private final PlatformFeeSettingRepository settings;
    private final SellerOrderRepository sellerOrders;
    private final SellerProfileRepository sellers;

    public PlatformFeeService(PlatformFeeSettingRepository settings,SellerOrderRepository sellerOrders,SellerProfileRepository sellers){
        this.settings=settings;this.sellerOrders=sellerOrders;this.sellers=sellers;
    }

    @Transactional(readOnly=true)
    public BigDecimal currentFeePercent(){
        return settings.findById(ACTIVE_SETTING_ID).orElseThrow(()->new IllegalStateException("Platform fee configuration is missing.")).getFeePercent();
    }

    @Transactional(readOnly=true)
    public BigDecimal calculateFee(BigDecimal productAmount){
        if(productAmount==null||productAmount.signum()<=0)return BigDecimal.ZERO.setScale(2,RoundingMode.HALF_UP);
        return productAmount.multiply(currentFeePercent()).divide(new BigDecimal("100"),2,RoundingMode.HALF_UP);
    }

    @Transactional(readOnly=true)
    public PlatformFeeSettingResponse getSetting(){return new PlatformFeeSettingResponse(currentFeePercent());}

    @Transactional
    public PlatformFeeSettingResponse updateSetting(UpdatePlatformFeeRequest request){
        PlatformFeeSetting setting=settings.findById(ACTIVE_SETTING_ID).orElseThrow(()->new IllegalStateException("Platform fee configuration is missing."));
        setting.setFeePercent(request.feePercent().setScale(4,RoundingMode.HALF_UP));
        return new PlatformFeeSettingResponse(setting.getFeePercent());
    }

    @Transactional(readOnly=true)
    public SellerOrderFinancialResponse sellerFinancials(Jwt jwt,Long sellerOrderId){
        SellerProfile seller=currentVerifiedSeller(jwt);
        return response(sellerOrders.findByIdAndSellerId(sellerOrderId,seller.getId()).orElseThrow(()->new ResourceNotFoundException("Seller order not found.")));
    }

    @Transactional(readOnly=true)
    public List<SellerOrderFinancialResponse> adminFinancials(){
        return sellerOrders.findAllByOrderByCreatedAtDesc().stream().map(this::response).toList();
    }

    @Transactional(readOnly=true)
    public SellerOrderFinancialResponse adminFinancial(Long sellerOrderId){
        return response(sellerOrders.findById(sellerOrderId).orElseThrow(()->new ResourceNotFoundException("Seller order not found.")));
    }

    private SellerOrderFinancialResponse response(SellerOrder so){
        return new SellerOrderFinancialResponse(
            so.getId(),so.getOrder().getId(),so.getOrder().getOrderNumber(),so.getSellerName(),
            so.getItemSubtotal(),so.getAgentCommissionAmount(),so.getPlatformFeeAmount(),
            so.getSellerProductAmount(),so.getShippingAmount(),so.getTotalAmount()
        );
    }

    private SellerProfile currentVerifiedSeller(Jwt jwt){
        SellerProfile seller=sellers.findByUserId(Long.valueOf(jwt.getSubject())).orElseThrow(()->new ResourceNotFoundException("Seller profile not found."));
        if(seller.getVerificationStatus()!=VerificationStatus.VERIFIED||seller.getStatus()!=ProfileStatus.ACTIVE)throw new IllegalStateException("Seller account must be active and verified.");
        return seller;
    }
}
