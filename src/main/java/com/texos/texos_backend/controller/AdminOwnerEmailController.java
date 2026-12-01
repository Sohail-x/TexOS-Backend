package com.texos.texos_backend.controller;

import com.texos.texos_backend.dto.AdminOwnerEmailRequest;
import com.texos.texos_backend.service.AdminOwnerEmailService;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/owners")
@RequiredArgsConstructor
public class AdminOwnerEmailController {
    private final AdminOwnerEmailService adminOwnerEmailService;

    @PostMapping("/{ownerId}/email")
    public ResponseEntity<Map<String, String>> emailOwner(
            @PathVariable Long ownerId,
            @Valid @RequestBody AdminOwnerEmailRequest request) {
        adminOwnerEmailService.sendToOwner(ownerId, request);
        return ResponseEntity.ok(Map.of("message", "Email sent to owner."));
    }
}
