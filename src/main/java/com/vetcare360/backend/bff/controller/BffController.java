package com.vetcare360.backend.bff.controller;

import com.vetcare360.backend.bff.dto.ClienteDashboardResponseDto;
import com.vetcare360.backend.bff.service.BffService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/bff/cliente")
@PreAuthorize("hasRole('Cliente')")
public class BffController {

    private final BffService bffService;

    public BffController(BffService bffService) {
        this.bffService = bffService;
    }

    @GetMapping("/dashboard")
    public ClienteDashboardResponseDto obtenerDashboard(
            @AuthenticationPrincipal Jwt jwt) {

        if (jwt == null) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED
            );
        }

        return bffService.obtenerDashboard(jwt.getSubject());
    }
}
