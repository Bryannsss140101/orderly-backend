package com.ordearly.ordearly.empresa.application;

import com.ordearly.ordearly.empresa.domain.EstadoInvitacion;
import com.ordearly.ordearly.empresa.domain.Invitacion;
import com.ordearly.ordearly.empresa.domain.InvitacionRepository;
import com.ordearly.ordearly.empresa.dto.InvitacionConsultaResponse;
import com.ordearly.ordearly.empresa.dto.InvitacionResponse;
import com.ordearly.ordearly.usuario.application.UsuarioService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InvitacionService {
    static final Duration VIGENCIA = Duration.ofDays(7);

    private final InvitacionRepository invitacionRepository;
    private final UsuarioService usuarioService;
    private final SecureRandom aleatorio = new SecureRandom();

    public InvitacionService(InvitacionRepository invitacionRepository, UsuarioService usuarioService) {
        this.invitacionRepository = invitacionRepository;
        this.usuarioService = usuarioService;
    }

    @Transactional(readOnly = true)
    public List<InvitacionResponse> listar(String username) {
        exigirPlataforma(username);
        LocalDateTime ahora = LocalDateTime.now();
        return invitacionRepository.findTop100ByOrderByIdDesc().stream()
                .map(invitacion -> InvitacionResponse.from(invitacion, ahora, null)).toList();
    }

    @Transactional
    public InvitacionResponse crear(String username, String negocio) {
        exigirPlataforma(username);
        byte[] bytes = new byte[32];
        aleatorio.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        LocalDateTime ahora = LocalDateTime.now();
        Invitacion invitacion = invitacionRepository.save(
                new Invitacion(negocio, huella(token), username, ahora, ahora.plus(VIGENCIA)));
        return InvitacionResponse.from(invitacion, ahora, token);
    }

    @Transactional
    public void anular(String username, Long id) {
        exigirPlataforma(username);
        Invitacion invitacion = invitacionRepository.findForUpdateById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitación no encontrada"));
        LocalDateTime ahora = LocalDateTime.now();
        if (invitacion.estado(ahora) != EstadoInvitacion.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se puede anular una invitación pendiente");
        }
        invitacion.anular(ahora);
    }

    @Transactional(readOnly = true)
    public InvitacionConsultaResponse consultar(String token) {
        Invitacion invitacion = vigente(invitacionRepository.findByTokenHash(huella(token)).orElse(null));
        return new InvitacionConsultaResponse(invitacion.getNegocio(), invitacion.getVenceEn());
    }

    /** Reserva la invitación hasta que termine el registro; si este falla, el enlace sigue sirviendo. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Invitacion reservar(String token) {
        return vigente(invitacionRepository.findForUpdateByTokenHash(huella(token)).orElse(null));
    }

    private Invitacion vigente(Invitacion invitacion) {
        if (invitacion == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Este enlace no es válido. Revisa que esté completo o pide uno nuevo");
        }
        return switch (invitacion.estado(LocalDateTime.now())) {
            case PENDIENTE -> invitacion;
            case USADA -> throw new ResponseStatusException(HttpStatus.GONE,
                    "Este enlace ya se usó. Si creaste tu empresa, inicia sesión");
            case ANULADA -> throw new ResponseStatusException(HttpStatus.GONE,
                    "Este enlace fue anulado. Pide uno nuevo");
            case VENCIDA -> throw new ResponseStatusException(HttpStatus.GONE,
                    "Este enlace venció. Pide uno nuevo");
        };
    }

    private void exigirPlataforma(String username) {
        if (!usuarioService.buscarPorUsername(username).administraPlataforma()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo quien administra Ordearly puede invitar negocios");
        }
    }

    private static String huella(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.trim().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
