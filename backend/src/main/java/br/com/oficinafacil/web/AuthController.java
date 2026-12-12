package br.com.oficinafacil.web;

import br.com.oficinafacil.common.CurrentOficina;
import br.com.oficinafacil.service.AuthService;
import br.com.oficinafacil.service.OtpAuthService;
import br.com.oficinafacil.web.dto.AuthDtos;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final OtpAuthService otpAuthService;

    public AuthController(AuthService authService, OtpAuthService otpAuthService) {
        this.authService = authService;
        this.otpAuthService = otpAuthService;
    }

    @PostMapping("/register")
    public AuthDtos.AuthResponse register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return authService.registrar(request);
    }

    @PostMapping("/login")
    public AuthDtos.AuthResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/cadastro/solicitar")
    public AuthDtos.OtpSolicitarResponse solicitarCadastro(@Valid @RequestBody AuthDtos.CadastroSolicitarRequest request) {
        return otpAuthService.solicitarCadastro(request);
    }

    @PostMapping("/cadastro/confirmar")
    public AuthDtos.AuthResponse confirmarCadastro(@Valid @RequestBody AuthDtos.OtpVerificarRequest request) {
        return otpAuthService.confirmarCadastro(request);
    }

    @PostMapping("/otp/solicitar")
    public AuthDtos.OtpSolicitarResponse solicitarLogin(@Valid @RequestBody AuthDtos.OtpSolicitarRequest request) {
        return otpAuthService.solicitarLogin(request);
    }

    @PostMapping("/otp/verificar")
    public AuthDtos.AuthResponse verificarLogin(@Valid @RequestBody AuthDtos.OtpVerificarRequest request) {
        return otpAuthService.verificarLogin(request);
    }

    @GetMapping("/me")
    public AuthDtos.OficinaResponse me() {
        return authService.perfil(CurrentOficina.id());
    }

    @PatchMapping("/me")
    public AuthDtos.OficinaResponse atualizar(@Valid @RequestBody AuthDtos.AtualizarPerfilRequest request) {
        return authService.atualizarPerfil(CurrentOficina.id(), request);
    }

    @PostMapping(value = "/me/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AuthDtos.OficinaResponse logo(@RequestPart("file") MultipartFile file) {
        return authService.atualizarLogo(CurrentOficina.id(), file);
    }
}