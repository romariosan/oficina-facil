package br.com.oficinafacil.web;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.storage.LocalMediaStore;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/media")
public class MediaController {

    private final LocalMediaStore mediaStore;

    public MediaController(LocalMediaStore mediaStore) {
        this.mediaStore = mediaStore;
    }

    @GetMapping("/{nome}")
    public ResponseEntity<Resource> arquivo(@PathVariable String nome) {
        Path path = mediaStore.resolve(nome);
        if (!Files.exists(path)) {
            throw new AppException(HttpStatus.NOT_FOUND, "Arquivo não encontrado.");
        }
        try {
            Resource resource = new UrlResource(path.toUri());
            String probe = Files.probeContentType(path);
            MediaType type = probe != null ? MediaType.parseMediaType(probe) : MediaType.IMAGE_JPEG;
            return ResponseEntity.ok().contentType(type).body(resource);
        } catch (Exception e) {
            throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "Falha ao ler arquivo.");
        }
    }
}