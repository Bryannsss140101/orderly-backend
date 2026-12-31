package com.ordearly.ordearly.seguridad.application;

import com.ordearly.ordearly.local.domain.LocalRepository;
import com.ordearly.ordearly.seguridad.dto.AuthResponse;
import com.ordearly.ordearly.seguridad.dto.RegisterRequest;
import com.ordearly.ordearly.seguridad.infrastructure.JwtService;
import com.ordearly.ordearly.usuario.application.UsuarioService;
import com.ordearly.ordearly.usuario.domain.Usuario;
import com.ordearly.ordearly.usuario.dto.UsuarioResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final UsuarioService usuarioService;
    private final LocalRepository localRepository;
    private final JwtService jwtService;
    private final CodigoServidor codigoRecuperacion;

    public AuthService(AuthenticationManager authenticationManager, UsuarioService usuarioService,
            LocalRepository localRepository, JwtService jwtService,
            @Value("${app.recuperacion.codigo:}") String codigoRecuperacion) {
        this.authenticationManager = authenticationManager;
        this.usuarioService = usuarioService;
        this.localRepository = localRepository;
        this.jwtService = jwtService;
        this.codigoRecuperacion = new CodigoServidor("RECUPERACION_CODIGO", codigoRecuperacion,
                "La recuperación está cerrada. Pídele a quien administra el servidor que la active");
    }

    @Transactional(readOnly = true)
    public AuthResponse login(String username, String password) {
        // Primero la contraseña: así un usuario inexistente tarda lo mismo que uno real.
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));
        Usuario usuario;
        try {
            usuario = usuarioService.buscarPorUsername(username);
        } catch (ResponseStatusException exception) {
            throw new BadCredentialsException("Credenciales inválidas");
        }
        if (!usuario.isActivo() || !usuario.getEmpresa().isActiva()) {
            throw new BadCredentialsException("Credenciales inválidas");
        }
        return sesion(usuario);
    }

    private AuthResponse sesion(Usuario usuario) {
        Long localId = usuario.getLocal() == null
                ? localRepository.findByEmpresaIdOrderByNombreAsc(usuario.getEmpresa().getId()).stream()
                        .filter(local -> local.isActivo()).findFirst()
                        .orElseThrow(() -> new BadCredentialsException("La empresa no tiene locales activos")).getId()
                : usuario.getLocal().getId();
        return new AuthResponse(jwtService.generateToken(usuario), usuario.getId(), usuario.getUsername(),
                usuario.getNombre(), usuario.getRol().name(), usuario.getEmpresa().getId(), localId);
    }

    @Transactional
    public AuthResponse cambiarClave(String username, String actual, String nueva) {
        return sesion(usuarioService.cambiarClavePropia(username, actual, nueva));
    }

    @Transactional
    public AuthResponse recuperar(String username, String codigo, String nueva) {
        codigoRecuperacion.exigir(codigo);
        return sesion(usuarioService.recuperarClaveAdmin(username.trim(), nueva));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse me(Authentication authentication) {
        Usuario usuario = usuarioService.buscarPorUsername(authentication.getName());
        if (!usuario.isActivo() || !usuario.getEmpresa().isActiva())
            throw new BadCredentialsException("Usuario inactivo o inexistente");
        return UsuarioResponse.from(usuario);
    }

    public UsuarioResponse register(RegisterRequest request, String usernameAdmin) {
        return usuarioService.crearUsuario(usernameAdmin, request.nombre(), request.username(), request.password(),
                request.rol(), request.localId());
    }
}
