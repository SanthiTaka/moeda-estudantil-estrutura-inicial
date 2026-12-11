package br.edu.pucminas.moedaestudantil.model.enums;

/** Situacoes possiveis de um resgate (Release 03 - padrao State). */
public enum StatusResgate {

    SOLICITADO("Solicitado"),
    AGUARDANDO_UTILIZACAO("Aguardando utilizacao"),
    CONFIRMADO("Confirmado"),
    CANCELADO("Cancelado"),
    EXPIRADO("Expirado");

    private final String descricao;

    StatusResgate(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
