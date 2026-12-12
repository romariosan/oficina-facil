package br.com.oficinafacil.service;

import br.com.oficinafacil.domain.Oficina;
import br.com.oficinafacil.domain.PlanoOficina;
import br.com.oficinafacil.repository.OficinaRepository;
import br.com.oficinafacil.web.dto.OsDtos;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VeiculoBuscaPlacaIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    OficinaRepository oficinaRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    br.com.oficinafacil.security.JwtService jwtService;

    @Test
    void buscaPorPlacaRetornaClienteEHistorico() throws Exception {
        Oficina oficina = new Oficina();
        oficina.setId(UUID.randomUUID());
        oficina.setNome("Teste");
        oficina.setEmail("busca@test.com");
        oficina.setSenhaHash(passwordEncoder.encode("senha123"));
        oficina.setPlano(PlanoOficina.PRO);
        oficinaRepository.save(oficina);

        String token = jwtService.issue(oficina.getId(), oficina.getEmail(), oficina.getNome());
        OsDtos.CreateOsRequest body = new OsDtos.CreateOsRequest(
                "João",
                "62988887777",
                "XYZ9A87",
                "Onix",
                12000L,
                "Revisão",
                null,
                null,
                null,
                List.of(new OsDtos.ItemRequest(
                        br.com.oficinafacil.domain.TipoItemOs.SERVICO,
                        "Revisão básica",
                        BigDecimal.ONE,
                        new BigDecimal("150"))));

        mockMvc.perform(post("/api/os")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk());

        String json = mockMvc.perform(get("/api/veiculos/por-placa/XYZ-9A87")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(objectMapper.readTree(json).get("modelo").asText()).isEqualTo("Onix");
        assertThat(objectMapper.readTree(json).get("clienteNome").asText()).isEqualTo("João");
        assertThat(objectMapper.readTree(json).get("historico")).hasSize(1);
    }
}