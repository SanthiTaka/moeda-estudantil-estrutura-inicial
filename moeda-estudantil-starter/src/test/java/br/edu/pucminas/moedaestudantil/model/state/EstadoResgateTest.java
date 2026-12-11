package br.edu.pucminas.moedaestudantil.model.state;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.edu.pucminas.moedaestudantil.exception.TransicaoResgateInvalidaException;
import br.edu.pucminas.moedaestudantil.model.configuracao.ConfiguracaoTestSupport;
import br.edu.pucminas.moedaestudantil.model.configuracao.ParametrosSistema;
import br.edu.pucminas.moedaestudantil.model.entity.Resgate;
import br.edu.pucminas.moedaestudantil.model.enums.StatusResgate;

/** Testes unitarios do padrao State no ciclo de vida do resgate. */
class EstadoResgateTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 10, 12, 0);

    private AcoesFalsas acoes;
    private Resgate resgate;

    @BeforeEach
    void preparar() {
        ConfiguracaoTestSupport.restaurar();

        acoes = new AcoesFalsas();

        resgate = new Resgate();
        resgate.setCustoMoedas(100);
        resgate.setData(AGORA);
        resgate.setStatus(StatusResgate.SOLICITADO);
    }

    @AfterEach
    void restaurarConfiguracao() {
        ConfiguracaoTestSupport.restaurar();
    }

    @Test
    void solicitadoDeveEmitirCupomComValidadeDaConfiguracao() {
        resgate.emitirCupom(acoes);

        assertEquals(StatusResgate.AGUARDANDO_UTILIZACAO, resgate.getStatus());
        assertEquals("MDE-TESTE", resgate.getCodigoCupom());
        assertEquals(AGORA.plusDays(30), resgate.getDataExpiracao());
        assertEquals(List.of("enviarCupom"), acoes.chamadas);
    }

    @Test
    void validadeDoCupomDeveVirDoSingleton() {
        ConfiguracaoTestSupport.definir(new ParametrosSistema(1000, 7, 10000, 1000, 100));

        resgate.emitirCupom(acoes);

        assertEquals(AGORA.plusDays(7), resgate.getDataExpiracao());
    }

    @Test
    void aguardandoDeveSerConfirmadoPelaEmpresa() {
        resgate.emitirCupom(acoes);

        resgate.confirmarUtilizacao(acoes);

        assertEquals(StatusResgate.CONFIRMADO, resgate.getStatus());
        assertEquals(AGORA, resgate.getDataFinalizacao());
        assertTrue(acoes.chamadas.contains("notificarConfirmacao"));
        assertTrue(resgate.getEstado().finalizado());
    }

    @Test
    void cancelarAguardandoDeveEstornarPercentualConfigurado() {
        ConfiguracaoTestSupport.definir(new ParametrosSistema(1000, 30, 10000, 1000, 50));
        resgate.emitirCupom(acoes);

        resgate.cancelar("Desisti", acoes);

        assertEquals(StatusResgate.CANCELADO, resgate.getStatus());
        assertEquals(50, acoes.estornado);
        assertEquals(50, resgate.getMoedasEstornadas());
        assertEquals("Desisti", resgate.getMotivoCancelamento());
        assertTrue(acoes.chamadas.contains("notificarCancelamento"));
    }

    @Test
    void cancelarSolicitadoDeveEstornarValorIntegral() {
        ConfiguracaoTestSupport.definir(new ParametrosSistema(1000, 30, 10000, 1000, 50));

        resgate.cancelar(null, acoes);

        assertEquals(StatusResgate.CANCELADO, resgate.getStatus());
        assertEquals(100, acoes.estornado);
        assertNull(resgate.getMotivoCancelamento());
    }

    @Test
    void confirmadoNaoPodeSerCanceladoNemVoltarASolicitado() {
        resgate.emitirCupom(acoes);
        resgate.confirmarUtilizacao(acoes);

        assertThrows(TransicaoResgateInvalidaException.class,
            () -> resgate.cancelar("x", acoes));
        assertThrows(TransicaoResgateInvalidaException.class,
            () -> resgate.emitirCupom(acoes));
        assertThrows(TransicaoResgateInvalidaException.class,
            () -> resgate.confirmarUtilizacao(acoes));

        assertEquals(StatusResgate.CONFIRMADO, resgate.getStatus());
        assertEquals(0, acoes.estornado);
    }

    @Test
    void canceladoNaoPodeSerConfirmado() {
        resgate.cancelar(null, acoes);

        assertThrows(TransicaoResgateInvalidaException.class,
            () -> resgate.confirmarUtilizacao(acoes));
        assertEquals(StatusResgate.CANCELADO, resgate.getStatus());
    }

    @Test
    void confirmarCupomVencidoDeveExpirarERecusar() {
        resgate.emitirCupom(acoes);
        acoes.agora = AGORA.plusDays(31);

        assertThrows(TransicaoResgateInvalidaException.class,
            () -> resgate.confirmarUtilizacao(acoes));

        assertEquals(StatusResgate.EXPIRADO, resgate.getStatus());
        assertTrue(acoes.chamadas.contains("notificarExpiracao"));
        assertFalse(acoes.chamadas.contains("notificarConfirmacao"));
    }

    @Test
    void cancelarCupomVencidoDeveExpirarSemEstorno() {
        resgate.emitirCupom(acoes);
        acoes.agora = AGORA.plusDays(31);

        assertThrows(TransicaoResgateInvalidaException.class,
            () -> resgate.cancelar("x", acoes));

        assertEquals(StatusResgate.EXPIRADO, resgate.getStatus());
        assertEquals(0, acoes.estornado);
    }

    @Test
    void naoDeveExpirarDentroDoPrazo() {
        resgate.emitirCupom(acoes);

        assertThrows(TransicaoResgateInvalidaException.class,
            () -> resgate.expirar(acoes));
        assertEquals(StatusResgate.AGUARDANDO_UTILIZACAO, resgate.getStatus());
    }

    @Test
    void solicitadoNaoPodeSerConfirmadoNemExpirado() {
        assertThrows(TransicaoResgateInvalidaException.class,
            () -> resgate.confirmarUtilizacao(acoes));
        assertThrows(TransicaoResgateInvalidaException.class,
            () -> resgate.expirar(acoes));
    }

    @Test
    void resgateSemStatusGravadoDeveSerTratadoComoAguardando() {
        Resgate antigo = new Resgate();

        assertEquals(StatusResgate.AGUARDANDO_UTILIZACAO, antigo.getStatus());
        assertTrue(antigo.getEstado().permiteConfirmacao());
    }

    @Test
    void cadaEstadoInformaAsAcoesPermitidas() {
        assertTrue(EstadosResgate.de(StatusResgate.SOLICITADO).permiteCancelamento());
        assertFalse(EstadosResgate.de(StatusResgate.SOLICITADO).permiteConfirmacao());

        assertTrue(EstadosResgate.de(StatusResgate.AGUARDANDO_UTILIZACAO).permiteConfirmacao());
        assertTrue(EstadosResgate.de(StatusResgate.AGUARDANDO_UTILIZACAO).permiteCancelamento());

        for (StatusResgate finalizado : List.of(
                StatusResgate.CONFIRMADO, StatusResgate.CANCELADO, StatusResgate.EXPIRADO)) {
            EstadoResgate estado = EstadosResgate.de(finalizado);
            assertTrue(estado.finalizado());
            assertFalse(estado.permiteConfirmacao());
            assertFalse(estado.permiteCancelamento());
        }
    }

    /** Implementacao falsa das acoes, sem banco de dados. */
    private static class AcoesFalsas implements AcoesResgate {
        LocalDateTime agora = AGORA;
        int estornado;
        final List<String> chamadas = new ArrayList<>();

        @Override public LocalDateTime agora() { return agora; }
        @Override public String gerarCodigoCupom() { return "MDE-TESTE"; }
        @Override public void enviarCupom(Resgate r) { chamadas.add("enviarCupom"); }
        @Override public void estornarMoedas(Resgate r, int q) { estornado += q; chamadas.add("estornarMoedas"); }
        @Override public void notificarConfirmacao(Resgate r) { chamadas.add("notificarConfirmacao"); }
        @Override public void notificarCancelamento(Resgate r) { chamadas.add("notificarCancelamento"); }
        @Override public void notificarExpiracao(Resgate r) { chamadas.add("notificarExpiracao"); }
    }
}
