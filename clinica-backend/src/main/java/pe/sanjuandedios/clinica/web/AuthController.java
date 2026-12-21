package pe.sanjuandedios.clinica.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.sanjuandedios.clinica.dto.LoginResponse;
import pe.sanjuandedios.clinica.dto.LoginResponse.UsuarioSesionDTO;
import pe.sanjuandedios.clinica.dto.Requests.LoginRequest;
import pe.sanjuandedios.clinica.security.JwtService;
import pe.sanjuandedios.clinica.security.LimiteIntentosLogin;
import pe.sanjuandedios.clinica.security.UsuarioAutenticado;
import pe.sanjuandedios.clinica.web.error.AccesoDenegadoException;
import pe.sanjuandedios.clinica.web.error.DemasiadosIntentosException;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Inicio de sesión y emisión del JWT")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final LimiteIntentosLogin limiteIntentos;

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Inicia sesión", description = "Valida usuario y contraseña y devuelve un JWT (Bearer). "
            + "401 si el usuario no existe o la contraseña es incorrecta; 403 si existe pero su especialidad no usa "
            + "el sistema. Tras varios intentos fallidos responde 429 con la cabecera Retry-After.")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest peticion) {
        String ip = peticion.getRemoteAddr();
        limiteIntentos.bloqueo(ip, request.usuario()).ifPresent(espera -> {
            throw new DemasiadosIntentosException(espera);
        });
        Authentication autenticacion;
        try {
            autenticacion = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.usuario(), request.clave()));
        } catch (UsernameNotFoundException | BadCredentialsException | DisabledException e) {
            limiteIntentos.registrarFallo(ip, request.usuario());
            throw e;
        }
        limiteIntentos.registrarExito(ip, request.usuario());
        UsuarioAutenticado usuario = (UsuarioAutenticado) autenticacion.getPrincipal();
        // La contraseña es correcta, pero su especialidad no usa el sistema (o falta asignarla): no recibe token.
        if (usuario.getMotivoNoAutorizado() != null) {
            throw new AccesoDenegadoException(usuario.getMotivoNoAutorizado());
        }
        return new LoginResponse(
                jwtService.generar(usuario),
                "Bearer",
                jwtService.segundosDeVigencia(),
                new UsuarioSesionDTO(usuario.getId(), usuario.getUsername(), usuario.getRol().name(),
                        usuario.getProfesionalId(), usuario.getEspecialidadId()));
    }
}
