package com.clinicaestoque;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sobe o contexto Spring completo (com H2 em memoria, ver
 * src/test/resources/application.properties -- nunca encosta no MySQL).
 * Cobre o fluxo real de autenticacao ponta a ponta: login, geracao de
 * JWT, e como os endpoints protegidos reagem a token ausente/invalido/valido.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthenticationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String EMAIL_ADMIN = "admin@clinica.com";
    private static final String SENHA_ADMIN = "Admin@123"; // seedada automaticamente pelo DataSeeder no primeiro start

    @Test
    void loginComCredenciaisValidasDeveRetornarTokenERole() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", EMAIL_ADMIN, "senha", SENHA_ADMIN))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.email").value(EMAIL_ADMIN));
    }

    @Test
    void loginComSenhaIncorretaDeveRetornar401() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", EMAIL_ADMIN, "senha", "SenhaErrada123"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginComUsuarioInexistenteDeveRetornar401() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "naoexiste@clinica.com", "senha", "QualquerSenha1"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acessarEndpointProtegidoSemTokenDeveRetornar401() throws Exception {
        mockMvc.perform(get("/produtos")).andExpect(status().isUnauthorized());
    }

    @Test
    void acessarEndpointProtegidoComTokenInvalidoDeveRetornar401() throws Exception {
        mockMvc.perform(get("/produtos").header("Authorization", "Bearer isso-nao-e-um-jwt-valido"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acessarProdutosComTokenValidoDeveRetornar200() throws Exception {
        String token = obterTokenAdmin();

        mockMvc.perform(get("/produtos").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void acessarDashboardComTokenValidoDeveRetornarIndicadoresSemQuebrar() throws Exception {
        String token = obterTokenAdmin();

        mockMvc.perform(get("/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProdutos").exists())
                .andExpect(jsonPath("$.totalPacientes").exists())
                .andExpect(jsonPath("$.consultasHoje").exists());
    }

    @Test
    void acessarGraficoDeFluxoSemanalComTokenValidoDeveRetornar200() throws Exception {
        String token = obterTokenAdmin();

        mockMvc.perform(get("/dashboard/graficos/fluxo-semanal").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private String obterTokenAdmin() throws Exception {
        String respostaLogin = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", EMAIL_ADMIN, "senha", SENHA_ADMIN))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(respostaLogin).get("token").asText();
    }
}
