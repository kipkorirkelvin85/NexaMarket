package com.example.backend.payment.daraja;

import com.example.backend.payment.PaymentService;
import com.example.backend.payment.daraja.dto.DarajaStkCallbackRequest;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments/daraja")
public class DarajaCallbackController {

    private final PaymentService paymentService;

    public DarajaCallbackController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/callback")
    public Map<String, Object> callback(
            @RequestBody DarajaStkCallbackRequest request
    ) {
        paymentService.handleDarajaCallback(request);

        return Map.of(
                "ResultCode", 0,
                "ResultDesc", "Accepted"
        );
    }
}
