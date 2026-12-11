package br.edu.pucminas.moedaestudantil.model.configuracao;

/**
 * Identifica cada parametro global administrado pelo
 * {@link ConfiguracaoSistema}. A chave tambem e usada como
 * identificador do parametro persistido no banco.
 */
public enum ChaveConfiguracao {

    MOEDAS_POR_SEMESTRE(
        "Moedas creditadas a cada professor por semestre"),

    VALIDADE_CUPOM_DIAS(
        "Prazo de validade dos cupons, em dias"),

    CUSTO_MAXIMO_VANTAGEM(
        "Custo maximo, em moedas, permitido para uma vantagem"),

    LIMITE_ENVIO_POR_TRANSACAO(
        "Quantidade maxima de moedas por envio de professor"),

    PERCENTUAL_ESTORNO_CANCELAMENTO(
        "Percentual das moedas devolvido ao aluno quando um resgate e cancelado");

    private final String descricao;

    ChaveConfiguracao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
