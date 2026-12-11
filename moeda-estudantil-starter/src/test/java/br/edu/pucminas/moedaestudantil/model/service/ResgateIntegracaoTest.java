
package br.edu.pucminas.moedaestudantil.model.service;

import br.edu.pucminas.moedaestudantil.model.entity.*;
import br.edu.pucminas.moedaestudantil.model.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import com.jayway.jsonpath.JsonPath;

import br.edu.pucminas.moedaestudantil.model.configuracao.ConfiguracaoTestSupport;
import br.edu.pucminas.moedaestudantil.model.enums.StatusResgate;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:teste_resgates;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "APP_PROFESSOR_DEMO_ENABLED=false",
    "app.email.enabled=false"
})
@AutoConfigureMockMvc
@Transactional
class ResgateIntegracaoTest {

    @Autowired private MockMvc mvc;

    @Autowired private InstituicaoRepository instituicoes;
    @Autowired private AlunoRepository alunos;
    @Autowired private EmpresaParceiraRepository empresas;
    @Autowired private ContaRepository contas;
    @Autowired private VantagemRepository vantagens;
    @Autowired private ResgateRepository resgates;
    @Autowired private TransacaoRepository transacoes;
    @Autowired private NotificacaoRepository notificacoes;
    @Autowired private ResgateService resgateService;

    private Aluno aluno;
    private Conta conta;
    private Vantagem vantagem;

    @AfterEach
    void restaurarConfiguracao() {
        ConfiguracaoTestSupport.restaurar();
    }

    @BeforeEach
    void preparar() {

        ConfiguracaoTestSupport.restaurar();

        Instituicao instituicao = new Instituicao();
        instituicao.setNome("Instituicao Resgates");

        instituicao = instituicoes.saveAndFlush(instituicao);

        aluno = new Aluno();
        aluno.setNome("Aluno Resgate");
        aluno.setEmail("alunoresgate@example.com");
        aluno.setLogin("alunoresgate");
        aluno.setSenhaHash("hash-teste");
        aluno.setCpf("52998224725");
        aluno.setRg("RGRESGATE001");
        aluno.setEndereco("Rua Teste");
        aluno.setCurso("Engenharia de Software");
        aluno.setInstituicao(instituicao);

        aluno = alunos.saveAndFlush(aluno);

        EmpresaParceira empresa = new EmpresaParceira();
        empresa.setNome("Cafeteria Teste");
        empresa.setEmail("cafeteria@example.com");
        empresa.setLogin("cafeteriateste");
        empresa.setSenhaHash("hash-teste");
        empresa.setCnpj("11222333000181");

        empresa = empresas.saveAndFlush(empresa);

        conta = new Conta();
        conta.setUsuario(aluno);
        conta.setSaldo(150);

        conta = contas.saveAndFlush(conta);

        vantagem = new Vantagem();
        vantagem.setEmpresa(empresa);
        vantagem.setDescricao("Combo Cafe e Pao de Queijo");
        vantagem.setFoto("https://example.com/foto.jpg");
        vantagem.setCustoMoedas(100);

        vantagem = vantagens.saveAndFlush(vantagem);
    }

    private String requisicao() {
        return """
            {"vantagemId": %d}
            """.formatted(vantagem.getId());
    }

    @Test
    @WithMockUser(
        username = "alunoresgate",
        roles = "ALUNO"
    )
    void deveResgatarEDescontarMoedas() throws Exception {

        mvc.perform(
            post("/api/resgates")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requisicao())
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.codigoCupom").isNotEmpty())
        .andExpect(jsonPath("$.custoMoedas").value(100))
        .andExpect(jsonPath("$.status").value("AGUARDANDO_UTILIZACAO"))
        .andExpect(jsonPath("$.dataExpiracao").isNotEmpty())
        .andExpect(jsonPath("$.podeConfirmar").value(true))
        .andExpect(jsonPath("$.podeCancelar").value(true));

        Conta atualizada = contas.findById(
            conta.getId()
        ).orElseThrow();

        assertEquals(50, atualizada.getSaldo());
        assertEquals(1, resgates.count());

        var movimentacoes = transacoes
            .findByConta_IdOrderByDataDescIdDesc(
                conta.getId()
            );

        assertEquals(1, movimentacoes.size());
        assertEquals(-100, movimentacoes.get(0).getValor());
        assertEquals("RESGATE", movimentacoes.get(0).getTipo());

        // Aluno e empresa receberam notificacoes
        assertEquals(2, notificacoes.count());
    }

    @Test
    @WithMockUser(
        username = "alunoresgate",
        roles = "ALUNO"
    )
    void naoDeveResgatarSemSaldo() throws Exception {

        conta.setSaldo(50);
        contas.saveAndFlush(conta);

        mvc.perform(
            post("/api/resgates")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requisicao())
        )
        .andExpect(status().isBadRequest());

        assertEquals(
            50,
            contas.findById(conta.getId())
                .orElseThrow().getSaldo()
        );

        assertEquals(0, resgates.count());
        assertEquals(0, transacoes.count());
        assertEquals(0, notificacoes.count());
    }

    @Test
    @WithMockUser(
        username = "cafeteriateste",
        roles = "EMPRESA"
    )
    void empresaNaoPodeResgatar() throws Exception {

        mvc.perform(
            post("/api/resgates")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requisicao())
        )
        .andExpect(status().isForbidden());

        assertEquals(0, resgates.count());
    }

    @Test
    @WithMockUser(
        username = "alunoresgate",
        roles = "ALUNO"
    )
    void deveConsultarOsPropriosCupons() throws Exception {

        mvc.perform(
            post("/api/resgates")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requisicao())
        )
        .andExpect(status().isCreated());

        mvc.perform(
            get("/api/resgates/me")
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].descricao")
            .value("Combo Cafe e Pao de Queijo"))
        .andExpect(jsonPath("$[0].codigoCupom")
            .isNotEmpty());
    }

    @Test
    @WithMockUser(
        username = "cafeteriateste",
        roles = "EMPRESA"
    )
    void empresaDeveConsultarCuponsParaConferencia() throws Exception {

        Resgate resgate = new Resgate();
        resgate.setAluno(aluno);
        resgate.setVantagem(vantagem);
        resgate.setCodigoCupom("MDE-CUPOMCONFERENCIA123");
        resgate.setData(java.time.LocalDateTime.now());
        resgates.saveAndFlush(resgate);

        mvc.perform(
            get("/api/resgates/empresa")
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].codigoCupom")
            .value("MDE-CUPOMCONFERENCIA123"));
    }

    // ============================================================
    // Release 03 - ciclo de vida do resgate (padrao State)
    // ============================================================

    private long resgatarComoAluno() throws Exception {
        String json = mvc.perform(
            post("/api/resgates")
                .with(user("alunoresgate").roles("ALUNO"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requisicao())
        )
        .andExpect(status().isCreated())
        .andReturn().getResponse().getContentAsString();

        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private EmpresaParceira outraEmpresa() {
        EmpresaParceira outra = new EmpresaParceira();
        outra.setNome("Outra Empresa");
        outra.setEmail("outra@example.com");
        outra.setLogin("outraempresa");
        outra.setSenhaHash("hash-teste");
        outra.setCnpj("11444777000161");
        return empresas.saveAndFlush(outra);
    }

    private Resgate resgateVencido() {
        Resgate resgate = new Resgate();
        resgate.setAluno(aluno);
        resgate.setVantagem(vantagem);
        resgate.setCustoMoedas(100);
        resgate.setCodigoCupom("MDE-CUPOMVENCIDO");
        resgate.setData(LocalDateTime.now().minusDays(40));
        resgate.setDataExpiracao(LocalDateTime.now().minusDays(10));
        resgate.setStatus(StatusResgate.AGUARDANDO_UTILIZACAO);
        return resgates.saveAndFlush(resgate);
    }

    @Test
    void empresaConfirmaUtilizacaoEDepoisNaoPodeCancelar() throws Exception {
        long id = resgatarComoAluno();

        mvc.perform(
            post("/api/resgates/" + id + "/confirmar")
                .with(user("cafeteriateste").roles("EMPRESA"))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CONFIRMADO"))
        .andExpect(jsonPath("$.podeCancelar").value(false));

        mvc.perform(
            post("/api/resgates/" + id + "/cancelar")
                .with(user("alunoresgate").roles("ALUNO"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"motivo\": \"Tentativa\"}")
        )
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.mensagem")
            .value("Um resgate confirmado nao pode ser cancelado."));

        assertEquals(50, contas.findById(conta.getId()).orElseThrow().getSaldo());
        assertEquals(StatusResgate.CONFIRMADO,
            resgates.findById(id).orElseThrow().getStatus());
    }

    @Test
    void alunoCancelaEMoedasSaoEstornadas() throws Exception {
        long id = resgatarComoAluno();

        mvc.perform(
            post("/api/resgates/" + id + "/cancelar")
                .with(user("alunoresgate").roles("ALUNO"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"motivo\": \"Mudei de ideia\"}")
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CANCELADO"))
        .andExpect(jsonPath("$.moedasEstornadas").value(100))
        .andExpect(jsonPath("$.motivoCancelamento").value("Mudei de ideia"));

        assertEquals(150, contas.findById(conta.getId()).orElseThrow().getSaldo());

        var movimentacoes = transacoes.findByConta_IdOrderByDataDescIdDesc(conta.getId());
        assertEquals(2, movimentacoes.size());
        assertTrue(movimentacoes.stream().anyMatch(t ->
            t.getTipo().equals("ESTORNO_RESGATE") && t.getValor() == 100));

        // Confirmar depois de cancelado e proibido
        mvc.perform(
            post("/api/resgates/" + id + "/confirmar")
                .with(user("cafeteriateste").roles("EMPRESA"))
                .with(csrf())
        )
        .andExpect(status().isConflict());
    }

    @Test
    void estornoRespeitaOPercentualConfigurado() throws Exception {
        ConfiguracaoTestSupport.definir(
            new br.edu.pucminas.moedaestudantil.model.configuracao.ParametrosSistema(
                1000, 30, 10000, 1000, 50));

        long id = resgatarComoAluno();

        mvc.perform(
            post("/api/resgates/" + id + "/cancelar")
                .with(user("alunoresgate").roles("ALUNO"))
                .with(csrf())
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.moedasEstornadas").value(50));

        assertEquals(100, contas.findById(conta.getId()).orElseThrow().getSaldo());
    }

    @Test
    void outraEmpresaNaoPodeConfirmarNemCancelar() throws Exception {
        outraEmpresa();
        long id = resgatarComoAluno();

        mvc.perform(
            post("/api/resgates/" + id + "/confirmar")
                .with(user("outraempresa").roles("EMPRESA"))
                .with(csrf())
        )
        .andExpect(status().isForbidden());

        mvc.perform(
            post("/api/resgates/" + id + "/cancelar")
                .with(user("outraempresa").roles("EMPRESA"))
                .with(csrf())
        )
        .andExpect(status().isForbidden());

        assertEquals(StatusResgate.AGUARDANDO_UTILIZACAO,
            resgates.findById(id).orElseThrow().getStatus());
    }

    @Test
    void alunoNaoPodeConfirmarUtilizacao() throws Exception {
        long id = resgatarComoAluno();

        mvc.perform(
            post("/api/resgates/" + id + "/confirmar")
                .with(user("alunoresgate").roles("ALUNO"))
                .with(csrf())
        )
        .andExpect(status().isForbidden());
    }

    @Test
    void confirmarCupomVencidoRegistraExpiracao() throws Exception {
        Resgate vencido = resgateVencido();

        mvc.perform(
            post("/api/resgates/" + vencido.getId() + "/confirmar")
                .with(user("cafeteriateste").roles("EMPRESA"))
                .with(csrf())
        )
        .andExpect(status().isConflict());

        assertEquals(StatusResgate.EXPIRADO,
            resgates.findById(vencido.getId()).orElseThrow().getStatus());
    }

    @Test
    void agendadorExpiraCuponsVencidos() {
        Resgate vencido = resgateVencido();

        assertEquals(1, resgateService.expirarVencidos());

        Resgate atualizado = resgates.findById(vencido.getId()).orElseThrow();
        assertEquals(StatusResgate.EXPIRADO, atualizado.getStatus());
        assertNotNull(atualizado.getDataFinalizacao());

        // Expirado nao gera estorno
        assertEquals(150, contas.findById(conta.getId()).orElseThrow().getSaldo());
    }
}
