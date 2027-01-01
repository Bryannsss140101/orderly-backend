package com.ordearly.ordearly.empresa.infrastructure;

import com.ordearly.ordearly.empresa.application.InvitacionService;
import com.ordearly.ordearly.empresa.dto.InvitacionRequest;
import com.ordearly.ordearly.empresa.dto.InvitacionResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/invitaciones")
@PreAuthorize("hasRole('ADMIN')")
public class InvitacionController {
    private final InvitacionService invitacionService;

    public InvitacionController(InvitacionService invitacionService) {
        this.invitacionService = invitacionService;
    }

    @GetMapping
    public List<InvitacionResponse> listar(Authentication authentication) {
        return invitacionService.listar(authentication.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InvitacionResponse crear(Authentication authentication, @Valid @RequestBody InvitacionRequest request) {
        return invitacionService.crear(authentication.getName(), request.negocio());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void anular(Authentication authentication, @PathVariable Long id) {
        invitacionService.anular(authentication.getName(), id);
    }
}
