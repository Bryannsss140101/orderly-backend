package com.ordearly.ordearly.seguridad.infrastructure;

import com.ordearly.ordearly.empresa.application.InvitacionService;
import com.ordearly.ordearly.empresa.dto.InvitacionConsultaRequest;
import com.ordearly.ordearly.empresa.dto.InvitacionConsultaResponse;
import com.ordearly.ordearly.seguridad.application.AuthService;
import com.ordearly.ordearly.seguridad.application.LimitadorIntentos;
import com.ordearly.ordearly.seguridad.application.LimitadorIntentos.Limite;
import com.ordearly.ordearly.seguridad.application.OnboardingService;
import com.ordearly.ordearly.seguridad.dto.AuthResponse;
import com.ordearly.ordearly.seguridad.dto.CambiarClaveRequest;
import com.ordearly.ordearly.seguridad.dto.RecuperarClaveRequest;
import com.ordearly.ordearly.seguridad.dto.EmpresaRegistroRequest;
import com.ordearly.ordearly.seguridad.dto.LoginRequest;
import com.ordearly.ordearly.seguridad.dto.RegisterRequest;
import com.ordearly.ordearly.usuario.dto.UsuarioResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final OnboardingService onboardingService;
    private final InvitacionService invitacionService;
    private final LimitadorIntentos limitador;

    public AuthController(AuthService authService, OnboardingService onboardingService,
            InvitacionService invitacionService, LimitadorIntentos limitador) {
        this.authService = authService;
        this.onboardingService = onboardingService;
        this.invitacionService = invitacionService;
        this.limitador = limitador;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        String usuario = LimitadorIntentos.normalizar(request.username());
        String ip = http.getRemoteAddr();
        List<Limite> limites = List.of(new Limite("login|" + ip + "|" + usuario, 10),
                new Limite("login-ip|" + ip, 100), new Limite("login-usuario|" + usuario, 100));
        limitador.registrar(limites);
        AuthResponse respuesta = authService.login(request.username(), request.password());
        limitador.acierto(limites);
        return respuesta;
    }

    @PostMapping("/registro-empresa")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registrarEmpresa(@Valid @RequestBody EmpresaRegistroRequest request,
            HttpServletRequest http) {
        limitador.registrar(List.of(new Limite("registro|" + http.getRemoteAddr(), 10)));
        return onboardingService.registrar(request);
    }

    @PostMapping("/invitacion")
    public InvitacionConsultaResponse consultarInvitacion(@Valid @RequestBody InvitacionConsultaRequest request,
            HttpServletRequest http) {
        limitador.registrar(List.of(new Limite("invitacion|" + http.getRemoteAddr(), 60)));
        return invitacionService.consultar(request.token());
    }

    @PutMapping("/clave")
    public AuthResponse cambiarClave(@Valid @RequestBody CambiarClaveRequest request, Authentication authentication) {
        List<Limite> limites = List.of(new Limite("clave|" + LimitadorIntentos.normalizar(authentication.getName()), 10));
        limitador.registrar(limites);
        AuthResponse respuesta = authService.cambiarClave(authentication.getName(), request.actual(), request.nueva());
        limitador.acierto(limites);
        return respuesta;
    }

    @PostMapping("/recuperar")
    public AuthResponse recuperar(@Valid @RequestBody RecuperarClaveRequest request, HttpServletRequest http) {
        limitador.registrar(List.of(new Limite("recuperar|" + http.getRemoteAddr(), 10)));
        AuthResponse respuesta = authService.recuperar(request.username(), request.codigo(), request.nueva());
        limitador.liberarUsuario(request.username());
        return respuesta;
    }

    @GetMapping("/me")
    public UsuarioResponse me(Authentication authentication) {
        return authService.me(authentication);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse register(@Valid @RequestBody RegisterRequest request, Authentication authentication) {
        return authService.register(request, authentication.getName());
    }
}
