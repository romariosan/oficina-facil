package br.com.oficinafacil.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WhatsAppUtilTest {

    @Test
    void canonicoAceitaMascaraEDdi() {
        assertThat(WhatsAppUtil.canonicoNacional("(62) 99999-1234")).isEqualTo("62999991234");
        assertThat(WhatsAppUtil.canonicoNacional("5562999991234")).isEqualTo("62999991234");
        assertThat(WhatsAppUtil.celularBrasileiro("62999991234")).isTrue();
        assertThat(WhatsAppUtil.celularBrasileiro("6233334444")).isFalse();
        assertThat(WhatsAppUtil.e164Brasil("62999991234")).isEqualTo("5562999991234");
    }
}
