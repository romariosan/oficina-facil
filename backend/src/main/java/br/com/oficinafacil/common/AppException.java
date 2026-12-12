package br.com.oficinafacil.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class AppException extends RuntimeException {

    private final HttpStatus status;
    private final String codigo;

    public AppException(HttpStatus status, String message) {
        this(status, null, message);
    }

    public AppException(HttpStatus status, String codigo, String message) {
        super(message);
        this.status = status;
        this.codigo = codigo;
    }
}