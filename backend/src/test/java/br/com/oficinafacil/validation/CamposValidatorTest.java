package br.com.oficinafacil.validation;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CamposValidatorTest {

    private static Validator validator;

    record Amostra(
            @Campos.Nome String nome,
            @Campos.Celular String whatsapp,
            @Campos.Codigo String codigo,
            @Campos.Placa String placa) {}

    @BeforeAll
    static void setup() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void rejeitaTipoErrado() {
        var erros = validator.validate(new Amostra("@@", "123", "12ab", "123"));
        assertThat(erros).hasSize(4);
    }

    @Test
    void aceitaValoresCorretos() {
        var erros = validator.validate(new Amostra("Oficina Fácil", "62999991234", "123456", "ABC1D23"));
        assertThat(erros).isEmpty();
    }
}
