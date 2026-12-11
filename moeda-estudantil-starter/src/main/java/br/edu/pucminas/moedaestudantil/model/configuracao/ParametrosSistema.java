package br.edu.pucminas.moedaestudantil.model.configuracao;

import java.util.EnumMap;
import java.util.Map;

/**
 * Conjunto imutavel e sempre valido de parametros globais do sistema.
 *
 * <p>Por ser imutavel, o {@link ConfiguracaoSistema} pode trocar o conjunto
 * inteiro de uma so vez: nenhum modulo enxerga uma mistura de valores antigos
 * e novos durante uma atualizacao.</p>
 */
public record ParametrosSistema(
        int moedasPorSemestre,
        int validadeCupomDias,
        int custoMaximoVantagem,
        int limiteEnvioPorTransacao,
        int percentualEstornoCancelamento) {

    /** Valores padrao, equivalentes as regras das Releases 01 e 02. */
    public static final ParametrosSistema PADRAO =
        new ParametrosSistema(1000, 30, 10000, 1000, 100);

    public ParametrosSistema {
        exigirFaixa(moedasPorSemestre, 1, 100_000,
            "A cota semestral deve estar entre 1 e 100000 moedas.");
        exigirFaixa(validadeCupomDias, 1, 365,
            "A validade do cupom deve estar entre 1 e 365 dias.");
        exigirFaixa(custoMaximoVantagem, 1, 1_000_000,
            "O custo maximo de vantagem deve estar entre 1 e 1000000 moedas.");
        exigirFaixa(limiteEnvioPorTransacao, 1, 100_000,
            "O limite por envio deve estar entre 1 e 100000 moedas.");
        exigirFaixa(percentualEstornoCancelamento, 0, 100,
            "O percentual de estorno deve estar entre 0 e 100.");
    }

    /**
     * Monta os parametros a partir de valores persistidos. Chaves ausentes
     * assumem o valor padrao.
     */
    public static ParametrosSistema de(Map<ChaveConfiguracao, Integer> valores) {
        Map<ChaveConfiguracao, Integer> completo = PADRAO.comoMapa();
        completo.putAll(valores);

        return new ParametrosSistema(
            completo.get(ChaveConfiguracao.MOEDAS_POR_SEMESTRE),
            completo.get(ChaveConfiguracao.VALIDADE_CUPOM_DIAS),
            completo.get(ChaveConfiguracao.CUSTO_MAXIMO_VANTAGEM),
            completo.get(ChaveConfiguracao.LIMITE_ENVIO_POR_TRANSACAO),
            completo.get(ChaveConfiguracao.PERCENTUAL_ESTORNO_CANCELAMENTO)
        );
    }

    public Map<ChaveConfiguracao, Integer> comoMapa() {
        Map<ChaveConfiguracao, Integer> mapa =
            new EnumMap<>(ChaveConfiguracao.class);

        mapa.put(ChaveConfiguracao.MOEDAS_POR_SEMESTRE, moedasPorSemestre);
        mapa.put(ChaveConfiguracao.VALIDADE_CUPOM_DIAS, validadeCupomDias);
        mapa.put(ChaveConfiguracao.CUSTO_MAXIMO_VANTAGEM, custoMaximoVantagem);
        mapa.put(ChaveConfiguracao.LIMITE_ENVIO_POR_TRANSACAO, limiteEnvioPorTransacao);
        mapa.put(ChaveConfiguracao.PERCENTUAL_ESTORNO_CANCELAMENTO, percentualEstornoCancelamento);

        return mapa;
    }

    /** Moedas devolvidas ao aluno ao cancelar um resgate do valor informado. */
    public int calcularEstorno(int custo) {
        return custo * percentualEstornoCancelamento / 100;
    }

    private static void exigirFaixa(int valor, int minimo, int maximo, String mensagem) {
        if (valor < minimo || valor > maximo) {
            throw new IllegalArgumentException(mensagem);
        }
    }
}
