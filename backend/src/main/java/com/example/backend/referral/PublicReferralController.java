package com.example.backend.referral;

import com.example.backend.referral.dto.ReferralClickResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/referrals")
public class PublicReferralController {
    private final PublicReferralService service;

    public PublicReferralController(PublicReferralService service) {
        this.service = service;
    }

    @PostMapping("/{referralCode}/click")
    public ReferralClickResponse click(@PathVariable String referralCode) {
        return service.registerClick(referralCode);
    }
}
