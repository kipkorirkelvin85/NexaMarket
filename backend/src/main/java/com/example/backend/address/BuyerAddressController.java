package com.example.backend.address;

import com.example.backend.address.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/buyer/addresses")
@PreAuthorize("hasRole('BUYER')")
public class BuyerAddressController {
    private final BuyerAddressService service;
    public BuyerAddressController(BuyerAddressService service){this.service=service;}
    @GetMapping public List<BuyerAddressResponse> list(@AuthenticationPrincipal Jwt jwt){return service.list(jwt);}
    @PostMapping public BuyerAddressResponse create(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody BuyerAddressRequest request){return service.create(jwt,request);}
    @PatchMapping("/{id}") public BuyerAddressResponse update(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@Valid @RequestBody BuyerAddressRequest request){return service.update(jwt,id,request);}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){service.delete(jwt,id);}
}
