package br.com.oficinafacil.service;

import br.com.oficinafacil.domain.Oficina;
import br.com.oficinafacil.repository.OficinaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OtpAuthIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    OficinaRepository oficinaRepository;

    @Test
    void cadastroELoginPeloCodigoDoWhatsapp() throws Exception {
        String whatsapp = "6299" + String.format("%07d", Math.abs(UUID.randomUUID().hashCode() % 10_000_000));

        MvcResult pedido = mockMvc.perform(post("/api/auth/cadastro/solicitar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Oficina OTP\",\"whatsapp\":\"" + whatsapp + "\",\"cidade\":\"Goiânia\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reenviarEmSegundos").value(60))
                .andReturn();
        String codigo = objectMapper.readTree(pedido.getResponse().getContentAsString())
                .get("codigoSimulado").asText();
        assertThat(codigo).hasSize(6);

        mockMvc.perform(post("/api/auth/cadastro/confirmar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"whatsapp\":\"" + whatsapp + "\",\"codigo\":\"000000\"}"))
                .andExpect(status().isBadRequest());

        MvcResult criado = mockMvc.perform(post("/api/auth/cadastro/confirmar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"whatsapp\":\"" + whatsapp + "\",\"codigo\":\"" + codigo + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.oficina.nome").value("Oficina OTP"))
                .andReturn();
        JsonNode oficinaJson = objectMapper.readTree(criado.getResponse().getContentAsString()).get("oficina");
        Oficina oficina = oficinaRepository.findById(UUID.fromString(oficinaJson.get("id").asText())).orElseThrow();
        assertThat(oficina.getTelefoneWhatsapp()).isEqualTo(whatsapp);

        mockMvc.perform(post("/api/auth/cadastro/solicitar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Outra\",\"whatsapp\":\"" + whatsapp + "\"}"))
                .andExpect(status().isConflict());

        MvcResult loginPedido = mockMvc.perform(post("/api/auth/otp/solicitar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"whatsapp\":\"55" + whatsapp + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String codigoLogin = objectMapper.readTree(loginPedido.getResponse().getContentAsString())
                .get("codigoSimulado").asText();

        mockMvc.perform(post("/api/auth/otp/verificar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"whatsapp\":\"" + whatsapp + "\",\"codigo\":\"" + codigoLogin + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void loginSemCadastroDevolve404() throws Exception {
        mockMvc.perform(post("/api/auth/otp/solicitar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"whatsapp\":\"61988887777\"}"))
                .andExpect(status().isNotFound());
    }
}
