package br.com.oficinafacil.service;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.domain.Oficina;
import br.com.oficinafacil.domain.Papel;
import br.com.oficinafacil.domain.PlanoOficina;
import br.com.oficinafacil.domain.Usuario;
import br.com.oficinafacil.repository.OficinaRepository;
import br.com.oficinafacil.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class EquipeService {

    private final PlanoLimiteService planoLimiteService;
    private final UsuarioRepository usuarioRepository;
    private final OficinaRepository oficinaRepository;
    private final PasswordEncoder passwordEncoder;

    public EquipeService(
            PlanoLimiteService planoLimiteService,
            UsuarioRepository usuarioRepository,
            OficinaRepository oficinaRepository,
            PasswordEncoder passwordEncoder) {
        this.planoLimiteService = planoLimiteService;
        this.usuarioRepository = usuarioRepository;
        this.oficinaRepository = oficinaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Membro> listar(UUID oficinaId) {
        return usuarioRepository.findByOficinaIdOrderByCriadoEmAsc(oficinaId).stream()
                .map(Membro::de)
                .toList();
    }

    @Transactional
    public Membro convidar(UUID oficinaId, String nome, String email, String senha) {
        Oficina oficina = planoLimiteService.sincronizar(oficinaId);
        if (oficina.getPlano() != PlanoOficina.EQUIPE) {
            throw new AppException(HttpStatus.PAYMENT_REQUIRED, "RECURSO_EQUIPE",
                    "Vários usuários entram no Plano Equipe.");
        }
        long ocupados = 1 + usuarioRepository.countByOficinaIdAndAtivoTrue(oficinaId);
        int limite = oficina.getLimiteUsuarios() == null ? 5 : oficina.getLimiteUsuarios();
        if (ocupados >= limite) {
            throw new AppException(HttpStatus.PAYMENT_REQUIRED, "LIMITE_USUARIOS",
                    "Este plano já está com o máximo de usuários.");
        }
        String normalizado = email.trim().toLowerCase();
        if (usuarioRepository.findByEmailIgnoreCase(normalizado).isPresent()
                || oficinaRepository.existsByEmailIgnoreCase(normalizado)) {
            throw new AppException(HttpStatus.CONFLICT, "EMAIL_JA_CADASTRADO", "Esse e-mail já está em uso.");
        }
        Usuario usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setOficinaId(oficinaId);
        usuario.setNome(nome.trim());
        usuario.setEmail(normalizado);
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        usuario.setPapel(Papel.MEMBRO);
        usuario.setAtivo(true);
        usuarioRepository.save(usuario);
        return Membro.de(usuario);
    }

    @Transactional
    public void remover(UUID oficinaId, UUID usuarioId) {
        Usuario usuario = usuarioRepository.findByIdAndOficinaId(usuarioId, oficinaId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
        if (usuario.getPapel() == Papel.DONO) {
            throw new AppException(HttpStatus.BAD_REQUEST, "DONO_PROTEGIDO", "O dono da oficina não pode ser removido.");
        }
        usuario.setAtivo(false);
        usuarioRepository.save(usuario);
    }

    public record Membro(String id, String nome, String email, String papel, boolean ativo) {
        static Membro de(Usuario usuario) {
            return new Membro(
                    usuario.getId().toString(),
                    usuario.getNome(),
                    usuario.getEmail(),
                    usuario.getPapel().name(),
                    usuario.isAtivo());
        }
    }
}
