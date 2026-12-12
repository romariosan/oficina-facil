package br.com.oficinafacil.service;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.common.WhatsAppUtil;
import br.com.oficinafacil.domain.Oficina;
import br.com.oficinafacil.domain.Papel;
import br.com.oficinafacil.domain.PlanoOficina;
import br.com.oficinafacil.domain.Usuario;
import br.com.oficinafacil.repository.OficinaRepository;
import br.com.oficinafacil.repository.UsuarioRepository;
import br.com.oficinafacil.security.JwtService;
import br.com.oficinafacil.storage.MediaStore;
import br.com.oficinafacil.web.dto.AuthDtos;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
public class AuthService {

    private final OficinaRepository oficinaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PlanoLimiteService planoLimiteService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final MediaStore mediaStore;

    public AuthService(
            OficinaRepository oficinaRepository,
            UsuarioRepository usuarioRepository,
            PlanoLimiteService planoLimiteService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            MediaStore mediaStore) {
        this.oficinaRepository = oficinaRepository;
        this.usuarioRepository = usuarioRepository;
        this.planoLimiteService = planoLimiteService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mediaStore = mediaStore;
    }

    @Transactional
    public AuthDtos.AuthResponse registrar(AuthDtos.RegisterRequest request) {
        if (oficinaRepository.existsByEmailIgnoreCase(request.email())) {
            throw new AppException(HttpStatus.CONFLICT, "Este e-mail já está cadastrado.");
        }
        String whatsapp = WhatsAppUtil.canonicoNacional(request.telefoneWhatsapp());
        if (!whatsapp.isBlank() && oficinaRepository.existsByTelefoneWhatsappIn(WhatsAppUtil.variantesParaBusca(whatsapp))) {
            throw new AppException(HttpStatus.CONFLICT, "Este WhatsApp já tem conta.");
        }
        Oficina oficina = novaOficina(
                request.nome().trim(),
                request.email().trim().toLowerCase(),
                passwordEncoder.encode(request.senha()),
                whatsapp.isBlank() ? null : whatsapp,
                request.cidade(),
                request.chavePix());
        return tokenResponse(oficina);
    }

    @Transactional
    public AuthDtos.AuthResponse criarContaPorWhatsapp(String nome, String whatsapp, String cidade) {
        String canonico = WhatsAppUtil.canonicoNacional(whatsapp);
        if (oficinaRepository.existsByTelefoneWhatsappIn(WhatsAppUtil.variantesParaBusca(canonico))) {
            throw new AppException(HttpStatus.CONFLICT, "Este WhatsApp já tem conta.");
        }
        String email = canonico + "@whatsapp.oficinafacil.local";
        Oficina oficina = novaOficina(
                nome,
                email,
                passwordEncoder.encode(UUID.randomUUID().toString()),
                canonico,
                cidade,
                null);
        return tokenResponse(oficina);
    }

    public AuthDtos.AuthResponse tokenDaOficina(Oficina oficina) {
        return tokenResponse(planoLimiteService.sincronizar(oficina.getId()));
    }

    public java.util.Optional<Oficina> localizarPorWhatsapp(String whatsapp) {
        var variantes = WhatsAppUtil.variantesParaBusca(whatsapp);
        if (variantes.isEmpty()) {
            return java.util.Optional.empty();
        }
        return oficinaRepository.findFirstByTelefoneWhatsappIn(variantes);
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String email = request.email().trim();
        var dono = oficinaRepository.findByEmailIgnoreCase(email);
        if (dono.isPresent()) {
            Oficina oficina = dono.get();
            if (oficina.getSenhaHash() == null
                    || !passwordEncoder.matches(request.senha(), oficina.getSenhaHash())) {
                throw new AppException(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos.");
            }
            return tokenResponse(planoLimiteService.sincronizar(oficina.getId()));
        }
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new AppException(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos."));
        if (!usuario.isAtivo() || !passwordEncoder.matches(request.senha(), usuario.getSenhaHash())) {
            throw new AppException(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos.");
        }
        Oficina oficina = planoLimiteService.sincronizar(usuario.getOficinaId());
        if (usuario.getPapel() == Papel.MEMBRO && oficina.getPlano() != PlanoOficina.EQUIPE) {
            throw new AppException(HttpStatus.FORBIDDEN, "PLANO_SEM_EQUIPE",
                    "O plano desta oficina não inclui usuários extras.");
        }
        return tokenResponse(oficina);
    }

    public AuthDtos.OficinaResponse perfil(UUID oficinaId) {
        return toResponse(planoLimiteService.sincronizar(oficinaId));
    }

    @Transactional
    public AuthDtos.OficinaResponse atualizarPerfil(UUID oficinaId, AuthDtos.AtualizarPerfilRequest request) {
        Oficina oficina = oficinaRepository.findById(oficinaId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Oficina não encontrada."));
        String chave = request.chavePix() == null ? "" : request.chavePix().trim();
        oficina.setChavePix(chave.isBlank() ? null : chave);
        oficinaRepository.save(oficina);
        return toResponse(oficina);
    }

    @Transactional
    public AuthDtos.OficinaResponse atualizarLogo(UUID oficinaId, MultipartFile file) {
        planoLimiteService.exigirLogoNoPdf(oficinaId);
        Oficina oficina = oficinaRepository.findById(oficinaId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Oficina não encontrada."));
        oficina.setLogoUrl(mediaStore.saveOsFoto(file));
        oficinaRepository.save(oficina);
        return toResponse(oficina);
    }

    private Oficina novaOficina(
            String nome,
            String email,
            String senhaHash,
            String whatsapp,
            String cidade,
            String chavePix) {
        Oficina oficina = new Oficina();
        oficina.setId(UUID.randomUUID());
        oficina.setNome(nome);
        oficina.setEmail(email);
        oficina.setSenhaHash(senhaHash);
        oficina.setTelefoneWhatsapp(whatsapp);
        oficina.setCidade(cidade);
        oficina.setChavePix(chavePix);
        oficina.setPlano(PlanoOficina.GRATIS);
        RegrasPlano.aplicarLimites(oficina);
        return oficinaRepository.save(oficina);
    }

    private AuthDtos.AuthResponse tokenResponse(Oficina oficina) {
        String token = jwtService.issue(oficina.getId(), oficina.getEmail(), oficina.getNome());
        return new AuthDtos.AuthResponse(token, toResponse(oficina));
    }

    public static AuthDtos.OficinaResponse toResponse(Oficina oficina) {
        return new AuthDtos.OficinaResponse(
                oficina.getId().toString(),
                oficina.getNome(),
                oficina.getEmail(),
                oficina.getTelefoneWhatsapp(),
                oficina.getCidade(),
                oficina.getChavePix(),
                oficina.getLogoUrl(),
                oficina.getPlano().name(),
                oficina.getPlanoExpiraEm(),
                oficina.getLimiteUsuarios(),
                oficina.getLimiteFotosPorOs(),
                RegrasPlano.retornosLiberados(oficina.getPlano()),
                RegrasPlano.retornosLiberados(oficina.getPlano()));
    }
}