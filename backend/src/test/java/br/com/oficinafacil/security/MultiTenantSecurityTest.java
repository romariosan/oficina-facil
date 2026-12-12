package br.com.oficinafacil.security;

import br.com.oficinafacil.domain.Oficina;
import br.com.oficinafacil.domain.PlanoOficina;
import br.com.oficinafacil.repository.OficinaRepository;
import br.com.oficinafacil.web.dto.OsDtos;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MultiTenantSecurityTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    OficinaRepository oficinaRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    JwtService jwtService;

    UUID osOficinaA;

    String tokenB;

    @BeforeEach
    void seed() throws Exception {
        oficinaRepository.deleteAll();
        Oficina a = novaOficina("oficina-a@test.com", "Oficina A");
        Oficina b = novaOficina("oficina-b@test.com", "Oficina B");
        oficinaRepository.save(a);
        oficinaRepository.save(b);

        String tokenA = jwtService.issue(a.getId(), a.getEmail(), a.getNome());
        tokenB = jwtService.issue(b.getId(), b.getEmail(), b.getNome());

        OsDtos.CreateOsRequest body = new OsDtos.CreateOsRequest(
                "Cliente A",
                "62999990000",
                "ABC1D23",
                "Gol",
                50000L,
                "Barulho na suspensão",
                null,
                null,
                null,
                List.of(new OsDtos.ItemRequest(
                        br.com.oficinafacil.domain.TipoItemOs.SERVICO,
                        "Diagnóstico",
                        java.math.BigDecimal.ONE,
                        new java.math.BigDecimal("80"))));

        String json = mockMvc.perform(post("/api/os")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        osOficinaA = UUID.fromString(objectMapper.readTree(json).get("id").asText());
    }

    @Test
    void oficinaBNaoAcessaOsDaOficinaA() throws Exception {
        mockMvc.perform(get("/api/os/" + osOficinaA).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    private Oficina novaOficina(String email, String nome) {
        Oficina oficina = new Oficina();
        oficina.setId(UUID.randomUUID());
        oficina.setNome(nome);
        oficina.setEmail(email);
        oficina.setSenhaHash(passwordEncoder.encode("senha123"));
        oficina.setPlano(PlanoOficina.PRO);
        return oficina;
    }
}