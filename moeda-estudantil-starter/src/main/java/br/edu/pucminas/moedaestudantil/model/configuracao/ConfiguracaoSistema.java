package br.edu.pucminas.moedaestudantil.model.configuracao;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Padrao GoF <b>Singleton</b>: ponto unico e global de acesso as configuracoes
 * do Sistema de Moeda Estudantil.
 *
 * <ul>
 *   <li>Construtor privado: nenhum modulo consegue criar outra instancia.</li>
 *   <li>Inicializacao sob demanda e thread-safe pelo idioma
 *       <i>Initialization-on-demand holder</i> (a JVM garante uma unica
 *       inicializacao da classe {@code Holder}).</li>
 *   <li>Os parametros ficam num objeto imutavel trocado atomicamente, entao
 *       todas as leituras enxergam um conjunto consistente de valores.</li>
 * </ul>
 *
 * <p>Qualquer objeto pode consultar ({@code getInstancia().getParametros()}),
 * inclusive objetos que nao sao gerenciados pelo Spring, como os estados do
 * resgate. A alteracao e restrita ao pacote: apenas o
 * {@link ConfiguracaoService}, que verifica as permissoes e persiste os
 * valores, pode chamar {@link #definir}.</p>
 */
public final class ConfiguracaoSistema {

    /** Valores vigentes e dados de auditoria, trocados juntos. */
    public record Snapshot(
            ParametrosSistema parametros,
            String atualizadoPor,
            LocalDateTime atualizadoEm) {}

    private final AtomicReference<Snapshot> atual =
        new AtomicReference<>(
            new Snapshot(ParametrosSistema.PADRAO, null, null)
        );

    private ConfiguracaoSistema() {
        // Impede uma segunda instancia criada por reflexao.
        if (Holder.INSTANCIA != null) {
            throw new IllegalStateException(
                "ConfiguracaoSistema e um Singleton: use getInstancia()."
            );
        }
    }

    private static final class Holder {
        private static final ConfiguracaoSistema INSTANCIA =
            new ConfiguracaoSistema();
    }

    /** Unica forma de obter o componente de configuracoes. */
    public static ConfiguracaoSistema getInstancia() {
        return Holder.INSTANCIA;
    }

    // ------------------------------------------------------------
    // Consulta (qualquer modulo)
    // ------------------------------------------------------------

    public Snapshot getSnapshot() {
        return atual.get();
    }

    public ParametrosSistema getParametros() {
        return atual.get().parametros();
    }

    public int getMoedasPorSemestre() {
        return getParametros().moedasPorSemestre();
    }

    public int getValidadeCupomDias() {
        return getParametros().validadeCupomDias();
    }

    public int getCustoMaximoVantagem() {
        return getParametros().custoMaximoVantagem();
    }

    public int getLimiteEnvioPorTransacao() {
        return getParametros().limiteEnvioPorTransacao();
    }

    public int getPercentualEstornoCancelamento() {
        return getParametros().percentualEstornoCancelamento();
    }

    // ------------------------------------------------------------
    // Atualizacao (somente ConfiguracaoService, mesmo pacote)
    // ------------------------------------------------------------

    void definir(ParametrosSistema parametros,
                 String atualizadoPor,
                 LocalDateTime atualizadoEm) {

        if (parametros == null) {
            throw new IllegalArgumentException(
                "Parametros de configuracao obrigatorios."
            );
        }

        atual.set(new Snapshot(parametros, atualizadoPor, atualizadoEm));
    }

    /** Volta aos valores padrao (usado na carga inicial e nos testes). */
    void restaurarPadroes() {
        atual.set(new Snapshot(ParametrosSistema.PADRAO, null, null));
    }
}
