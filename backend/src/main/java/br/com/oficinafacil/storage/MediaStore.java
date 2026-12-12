package br.com.oficinafacil.storage;

import org.springframework.web.multipart.MultipartFile;

public interface MediaStore {

    String saveOsFoto(MultipartFile file);
}