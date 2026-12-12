package br.com.oficinafacil.storage;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.config.AppProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

@Service
public class LocalMediaStore implements MediaStore {

    private final Path root;

    public LocalMediaStore(AppProperties properties) {
        this.root = Path.of(properties.upload().dir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível criar pasta de uploads.", e);
        }
    }

    @Override
    public String saveOsFoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Envie uma foto.");
        }
        String contentType = file.getContentType() != null ? file.getContentType() : "";
        if (!contentType.startsWith("image/")) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Somente imagens são permitidas.");
        }
        String ext = extensao(contentType);
        String nome = UUID.randomUUID() + ext;
        Path destino = root.resolve(nome);
        try {
            file.transferTo(destino);
        } catch (IOException e) {
            throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "Falha ao salvar imagem.");
        }
        return "/api/media/" + nome;
    }

    public Path resolve(String nomeArquivo) {
        Path resolved = root.resolve(nomeArquivo).normalize();
        if (!resolved.startsWith(root)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Arquivo inválido.");
        }
        return resolved;
    }

    private static String extensao(String contentType) {
        return switch (contentType.toLowerCase(Locale.ROOT)) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> ".jpg";
        };
    }
}