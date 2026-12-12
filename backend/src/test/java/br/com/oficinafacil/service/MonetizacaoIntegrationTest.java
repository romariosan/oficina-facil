package br.com.oficinafacil.service;

import br.com.oficinafacil.domain.Ciclo;
import br.com.oficinafacil.domain.Oficina;
import br.com.oficinafacil.domain.PlanoOficina;
import br.com.oficinafacil.domain.TipoItemOs;
import br.com.oficinafacil.repository.AssinaturaRepository;
import br.com.oficinafacil.repository.OficinaRepository;
import br.com.oficinafacil.security.JwtService;
import br.com.oficinafacil.web.dto.OsDtos;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MonetizacaoIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    OficinaRepository oficinaRepository;

    @Autowired
    AssinaturaRepository assinaturaRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    JwtService jwtService;

    @Test
    void webhookRepetidoTresVezesSomaSoTrintaDias() throws Exception {
        Oficina oficina = salvar("idem-" + UUID.randomUUID() + "@test.com");
        String token = jwtService.issue(oficina.getId(), oficina.getEmail(), oficina.getNome());
        String tx = checkout(token);

        webhook(tx);
        LocalDateTime primeira = recarregar(oficina.getId()).getPlanoExpiraEm();
        webhook(tx);
        webhook(tx);
        LocalDateTime depois = recarregar(oficina.getId()).getPlanoExpiraEm();

        assertThat(depois).isEqualTo(primeira);
        assertThat(primeira).isAfter(RegrasPlano.agora().plusDays(29));
        assertThat(primeira).isBefore(RegrasPlano.agora().plusDays(31));
        assertThat(recarregar(oficina.getId()).getPlano()).isEqualTo(PlanoOficina.PRO);
    }

    @Test
    void oficinaNaoConsultaAssinaturaDeOutra() throws Exception {
        Oficina a = salvar("a-" + UUID.randomUUID() + "@test.com");
        Oficina b = salvar("b-" + UUID.randomUUID() + "@test.com");
        String tokenA = jwtService.issue(a.getId(), a.getEmail(), a.getNome());
        String tokenB = jwtService.issue(b.getId(), b.getEmail(), b.getNome());
        MvcResult criado = mockMvc.perform(post("/api/assinaturas/checkout-pix")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plano\":\"PRO\",\"ciclo\":\"MENSAL\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String id = objectMapper.readTree(criado.getResponse().getContentAsString()).get("assinaturaId").asText();

        mockMvc.perform(get("/api/assinaturas/" + id + "/status").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/assinaturas/" + id + "/status").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDENTE"));
    }

    @Test
    void carenciaDeTresDiasMantemProENoQuartoDiaRebaixaSemApagarOs() throws Exception {
        Oficina oficina = salvar("carencia-" + UUID.randomUUID() + "@test.com");
        oficina.setPlano(PlanoOficina.PRO);
        oficina.setPlanoExpiraEm(RegrasPlano.agora().minusDays(2));
        oficinaRepository.save(oficina);
        String token = jwtService.issue(oficina.getId(), oficina.getEmail(), oficina.getNome());
        String osId = criarOs(token);

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plano").value("PRO"));

        Oficina vencida = recarregar(oficina.getId());
        vencida.setPlano(PlanoOficina.PRO);
        vencida.setPlanoExpiraEm(RegrasPlano.agora().minusDays(4));
        oficinaRepository.save(vencida);

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plano").value("GRATIS"));
        mockMvc.perform(get("/api/os/" + osId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        assertThat(recarregar(oficina.getId()).getPlano()).isEqualTo(PlanoOficina.GRATIS);
    }

    @Test
    void renovacaoAntecipadaSomaTrintaDiasNaDataFutura() throws Exception {
        Oficina oficina = salvar("renova-" + UUID.randomUUID() + "@test.com");
        String token = jwtService.issue(oficina.getId(), oficina.getEmail(), oficina.getNome());
        String tx = checkout(token);
        LocalDateTime base = RegrasPlano.agora().plusDays(5).withNano(0);
        Oficina antes = recarregar(oficina.getId());
        antes.setPlanoExpiraEm(base);
        oficinaRepository.save(antes);

        webhook(tx);

        assertThat(recarregar(oficina.getId()).getPlanoExpiraEm()).isEqualTo(base.plusDays(30));
        assertThat(assinaturaRepository.findByGatewayTransactionId(tx).orElseThrow().getCiclo()).isEqualTo(Ciclo.MENSAL);
    }

    private Oficina salvar(String email) {
        Oficina oficina = new Oficina();
        oficina.setId(UUID.randomUUID());
        oficina.setNome("Oficina Teste");
        oficina.setEmail(email);
        oficina.setSenhaHash(passwordEncoder.encode("senha123"));
        oficina.setPlano(PlanoOficina.GRATIS);
        oficina.setLimiteUsuarios(1);
        oficina.setLimiteFotosPorOs(2);
        return oficinaRepository.save(oficina);
    }

    private Oficina recarregar(UUID id) {
        return oficinaRepository.findById(id).orElseThrow();
    }

    private String checkout(String token) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/assinaturas/checkout-pix")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plano\":\"PRO\",\"ciclo\":\"MENSAL\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(json.get("valor").decimalValue()).isEqualByComparingTo(new BigDecimal("49.90"));
        UUID id = UUID.fromString(json.get("assinaturaId").asText());
        return assinaturaRepository.findById(id).orElseThrow().getGatewayTransactionId();
    }

    private void webhook(String tx) throws Exception {
        mockMvc.perform(post("/api/webhooks/pix")
                        .header("X-Webhook-Token", "test-webhook-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gatewayTransactionId\":\"" + tx + "\",\"status\":\"PAGO\"}"))
                .andExpect(status().isOk());
    }

    private String criarOs(String token) throws Exception {
        OsDtos.CreateOsRequest body = new OsDtos.CreateOsRequest(
                "Ana",
                "62999990000",
                "ABC1D23",
                "Gol",
                1000L,
                "Revisão",
                null,
                null,
                null,
                List.of(new OsDtos.ItemRequest(TipoItemOs.SERVICO, "Revisão", BigDecimal.ONE, new BigDecimal("80"))));
        MvcResult result = mockMvc.perform(post("/api/os")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }
}
