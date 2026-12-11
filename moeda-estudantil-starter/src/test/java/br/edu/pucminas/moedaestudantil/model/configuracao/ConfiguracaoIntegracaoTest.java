package br.edu.pucminas.moedaestudantil.model.configuracao;

import br.edu.pucminas.moedaestudantil.model.entity.*;
import br.edu.pucminas.moedaestudantil.model.repository.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:teste_configuracoes;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "APP_PROFESSOR_DEMO_ENABLED=false",
    "app.email.enabled=false"
})
@AutoConfigureMockMvc
@Transactional
class ConfiguracaoIntegracaoTest {

    @Autowired private MockMvc mvc;
    @Autowired private AdministradorRepository administradores;
    @Autowired private EmpresaParceiraRepository empresas;
    @Autowired private ParametroConfiguracaoRepository parametros;
    @Autowired private ConfiguracaoService service;

    @BeforeEach
    void preparar() {
        ConfiguracaoSistema.getInstancia().restaurarPadroes();

        Administrador admin = new Administrador();
        admin.setNome("Admin Teste");
        admin.setEmail("admin.teste@example.com");
        admin.setLogin("adminteste");
        admin.setSenhaHash("hash-teste");
        administradores.saveAndFlush(admin);

        EmpresaParceira empresa = new EmpresaParceira();
        empresa.setNome("Empresa Config");
        empresa.setEmail("empresa.config@example.com");
        empresa.setLogin("empresaconfig");
        empresa.setSenhaHash("hash-teste");
        empresa.setCnpj("11222333000181");
        empresas.saveAndFlush(empresa);
    }

    @AfterEach
    void restaurar() {
        ConfiguracaoSistema.getInstancia().restaurarPadroes();
    }

    private String configuracao(int moedas, int validade, int custoMaximo,
                                int limiteEnvio, int estorno) {
        return """
            {
              "moedasPorSemestre": %d,
              "validadeCupomDias": %d,
              "custoMaximoVantagem": %d,
              "limiteEnvioPorTransacao": %d,
              "percentualEstornoCancelamento": %d
            }
            """.formatted(moedas, validade, custoMaximo, limiteEnvio, estorno);
    }

    @Test
    void qualquerUsuarioAutenticadoConsultaAsConfiguracoes() throws Exception {
        mvc.perform(get("/api/configuracoes")
                .with(user("alunoqualquer").roles("ALUNO")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.moedasPorSemestre").value(1000))
            .andExpect(jsonPath("$.validadeCupomDias").value(30))
            .andExpect(jsonPath("$.percentualEstornoCancelamento").value(100));
    }

    @Test
    void visitanteNaoConsultaAsConfiguracoes() throws Exception {
        mvc.perform(get("/api/configuracoes"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void somenteAdministradorAlteraAsConfiguracoes() throws Exception {
        for (String perfil : new String[] {"ALUNO", "PROFESSOR", "EMPRESA"}) {
            mvc.perform(put("/api/configuracoes")
                    .with(user("usuario").roles(perfil))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(configuracao(2000, 15, 500, 200, 50)))
                .andExpect(status().isForbidden());
        }

        assertEquals(ParametrosSistema.PADRAO,
            ConfiguracaoSistema.getInstancia().getParametros());
    }

    @Test
    void administradorAtualizaEOsModulosPassamAUsarOsNovosValores() throws Exception {
        mvc.perform(put("/api/configuracoes")
                .with(user("adminteste").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(configuracao(2000, 15, 50, 200, 50)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.moedasPorSemestre").value(2000))
            .andExpect(jsonPath("$.custoMaximoVantagem").value(50))
            .andExpect(jsonPath("$.atualizadoPor").value("adminteste"));

        // Mesma instancia, novos valores, todos persistidos
        assertEquals(2000, ConfiguracaoSistema.getInstancia().getMoedasPorSemestre());
        assertEquals(15, ConfiguracaoSistema.getInstancia().getValidadeCupomDias());
        assertEquals(ChaveConfiguracao.values().length, parametros.count());

        // O modulo de vantagens respeita o novo limite geral de beneficios
        mvc.perform(post("/api/vantagens")
                .with(user("empresaconfig").roles("EMPRESA"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"descricao": "Vantagem cara demais",
                     "foto": "https://example.com/foto.jpg",
                     "custoMoedas": 100}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(
                "O custo maximo permitido para uma vantagem e de 50 moedas."));
    }

    @Test
    void valoresInvalidosSaoRecusados() throws Exception {
        mvc.perform(put("/api/configuracoes")
                .with(user("adminteste").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(configuracao(2000, 15, 500, 200, 150)))
            .andExpect(status().isBadRequest());

        assertEquals(ParametrosSistema.PADRAO,
            ConfiguracaoSistema.getInstancia().getParametros());
        assertEquals(0, parametros.count());
    }

    @Test
    void deveCarregarValoresPersistidosNaInicializacao() {
        parametros.saveAndFlush(new ParametroConfiguracao(
            ChaveConfiguracao.VALIDADE_CUPOM_DIAS.name(), 7,
            "adminteste", LocalDateTime.of(2026, 12, 1, 9, 0)));

        service.carregar();

        assertEquals(7, ConfiguracaoSistema.getInstancia().getValidadeCupomDias());
        assertEquals(1000, ConfiguracaoSistema.getInstancia().getMoedasPorSemestre());
        assertEquals("adminteste",
            ConfiguracaoSistema.getInstancia().getSnapshot().atualizadoPor());
    }
}
