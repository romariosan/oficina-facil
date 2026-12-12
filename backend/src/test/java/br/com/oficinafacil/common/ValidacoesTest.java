package br.com.oficinafacil.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ValidacoesTest {

    @Test
    void nomeAceitaAlfanumericoComAcento() {
        assertThat(Validacoes.nome("Oficina Fácil 24h")).isTrue();
        assertThat(Validacoes.nome("A")).isFalse();
        assertThat(Validacoes.nome("@@@")).isFalse();
        assertThat(Validacoes.nome("x".repeat(161))).isFalse();
    }

    @Test
    void cidadeSoLetras() {
        assertThat(Validacoes.cidade("Goiânia")).isTrue();
        assertThat(Validacoes.cidade("")).isTrue();
        assertThat(Validacoes.cidade("Goiânia 12")).isFalse();
        assertThat(Validacoes.cidade("###")).isFalse();
    }

    @Test
    void codigoOtpSoSeisNumeros() {
        assertThat(Validacoes.codigoOtp("123456")).isTrue();
        assertThat(Validacoes.codigoOtp("12a456")).isFalse();
        assertThat(Validacoes.codigoOtp("12345")).isFalse();
    }

    @Test
    void pixFormatos() {
        assertThat(Validacoes.chavePix("")).isTrue();
        assertThat(Validacoes.chavePix("52998224725")).isTrue();
        assertThat(Validacoes.chavePix("oficina@email.com")).isTrue();
        assertThat(Validacoes.chavePix("62999991234")).isTrue();
        assertThat(Validacoes.chavePix("nao-e-pix")).isFalse();
    }

    @Test
    void emailESenha() {
        assertThat(Validacoes.email("a@b.com")).isTrue();
        assertThat(Validacoes.email("abc")).isFalse();
        assertThat(Validacoes.senha("123456")).isTrue();
        assertThat(Validacoes.senha("123")).isFalse();
    }
}
