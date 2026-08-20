package com.example.backend.admin.orderops;

import com.example.backend.admin.orderops.dto.AdminOrderDtos.*;
import com.example.backend.audit.AdminAuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/admin/orders")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderOperationsController {
    private final AdminOrderOperationsService service;
    private final AdminAuditService audit;

    public AdminOrderOperationsController(AdminOrderOperationsService service,AdminAuditService audit){this.service=service;this.audit=audit;}

    @GetMapping("/summary") public SummaryResponse summary(){return service.summary();}

    @GetMapping public PageResponse<OrderListItem> list(
            @RequestParam(required=false) String search,@RequestParam(required=false) String status,
            @RequestParam(required=false) String paymentStatus,@RequestParam(required=false) String shipmentStatus,
            @RequestParam(required=false) String refundStatus,@RequestParam(required=false) Long sellerId,
            @RequestParam(required=false) Boolean attributed,@RequestParam(required=false) Boolean exceptionOnly,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
        return service.list(search,status,paymentStatus,shipmentStatus,refundStatus,sellerId,attributed,exceptionOnly,from,to,page,size);
    }

    @GetMapping("/{id}") public OrderDetailResponse get(@PathVariable Long id){return service.get(id);}

    @PostMapping("/{id}/notes")
    public SupportNoteResponse addNote(@AuthenticationPrincipal Jwt jwt,HttpServletRequest http,@PathVariable Long id,@Valid @RequestBody CreateSupportNoteRequest request){
        SupportNoteResponse note=service.addNote(id,Long.valueOf(jwt.getSubject()),request.note());
        audit.record(jwt,http,"ORDER_SUPPORT_NOTE_ADD","ORDER",id,null,note,AdminAuditService.metadata("noteId",note.id()));
        return note;
    }
}
