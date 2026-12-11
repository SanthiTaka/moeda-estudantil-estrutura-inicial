package br.edu.pucminas.moedaestudantil.model.configuracao;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Testes unitarios do Singleton de configuracoes (Release 03). */
class ConfiguracaoSistemaTest {

    @AfterEach
    void restaurar() {
        ConfiguracaoSistema.getInstancia().restaurarPadroes();
    }

    @Test
    void deveRetornarSempreAMesmaInstancia() {
        assertSame(
            ConfiguracaoSistema.getInstancia(),
            ConfiguracaoSistema.getInstancia()
        );
    }

    @Test
    void deveRetornarAMesmaInstanciaEntreThreads() throws Exception {
        Set<ConfiguracaoSistema> instancias = ConcurrentHashMap.newKeySet();
        ExecutorService executor = Executors.newFixedThreadPool(8);

        for (int i = 0; i < 100; i++) {
            executor.submit(() -> instancias.add(ConfiguracaoSistema.getInstancia()));
        }

        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(1, instancias.size());
    }

    @Test
    void naoDevePermitirNovaInstanciaPorReflexao() throws Exception {
        Constructor<ConfiguracaoSistema> construtor =
            ConfiguracaoSistema.class.getDeclaredConstructor();
        construtor.setAccessible(true);

        InvocationTargetException erro = assertThrows(
            InvocationTargetException.class, construtor::newInstance
        );
        assertInstanceOf(IllegalStateException.class, erro.getCause());
    }

    @Test
    void deveIniciarComValoresPadrao() {
        ConfiguracaoSistema configuracao = ConfiguracaoSistema.getInstancia();

        assertEquals(ParametrosSistema.PADRAO, configuracao.getParametros());
        assertEquals(1000, configuracao.getMoedasPorSemestre());
        assertEquals(30, configuracao.getValidadeCupomDias());
        assertEquals(100, configuracao.getPercentualEstornoCancelamento());
    }

    @Test
    void deveAtualizarTodosOsValoresDeUmaVez() {
        ParametrosSistema novos = new ParametrosSistema(1500, 10, 2000, 300, 50);
        LocalDateTime quando = LocalDateTime.of(2026, 12, 1, 10, 0);

        ConfiguracaoSistema.getInstancia().definir(novos, "admindemo", quando);

        ConfiguracaoSistema.Snapshot snapshot =
            ConfiguracaoSistema.getInstancia().getSnapshot();

        assertEquals(novos, snapshot.parametros());
        assertEquals("admindemo", snapshot.atualizadoPor());
        assertEquals(quando, snapshot.atualizadoEm());
        assertEquals(1500, ConfiguracaoSistema.getInstancia().getMoedasPorSemestre());
        assertEquals(300, ConfiguracaoSistema.getInstancia().getLimiteEnvioPorTransacao());
    }

    @Test
    void valoresInvalidosNaoAlteramAConfiguracaoVigente() {
        assertThrows(IllegalArgumentException.class,
            () -> new ParametrosSistema(1000, 30, 10000, 1000, 150));
        assertThrows(IllegalArgumentException.class,
            () -> new ParametrosSistema(0, 30, 10000, 1000, 100));
        assertThrows(IllegalArgumentException.class,
            () -> ConfiguracaoSistema.getInstancia().definir(null, "x", null));

        assertEquals(ParametrosSistema.PADRAO,
            ConfiguracaoSistema.getInstancia().getParametros());
    }

    @Test
    void deveMontarParametrosComPadraoParaChavesAusentes() {
        ParametrosSistema parametros = ParametrosSistema.de(
            Map.of(ChaveConfiguracao.VALIDADE_CUPOM_DIAS, 7)
        );

        assertEquals(7, parametros.validadeCupomDias());
        assertEquals(1000, parametros.moedasPorSemestre());
    }

    @Test
    void deveCalcularEstornoPeloPercentual() {
        assertEquals(100, ParametrosSistema.PADRAO.calcularEstorno(100));
        assertEquals(37, new ParametrosSistema(1000, 30, 10000, 1000, 50).calcularEstorno(75));
        assertEquals(0, new ParametrosSistema(1000, 30, 10000, 1000, 0).calcularEstorno(75));
    }
}
