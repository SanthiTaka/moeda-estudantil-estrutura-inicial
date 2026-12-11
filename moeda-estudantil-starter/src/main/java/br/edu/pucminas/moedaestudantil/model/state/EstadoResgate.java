package br.edu.pucminas.moedaestudantil.model.state;

import br.edu.pucminas.moedaestudantil.model.entity.Resgate;
import br.edu.pucminas.moedaestudantil.model.enums.StatusResgate;

/**
 * Padrao GoF <b>State</b>: interface comum dos estados do resgate. Cada estado
 * concreto decide quais operacoes aceita, para qual estado vai e quais acoes
 * executa, eliminando condicionais extensas sobre o status.
 */
public interface EstadoResgate {

    StatusResgate status();

    /** Solicitado -> Aguardando utilizacao (gera e envia o cupom). */
    void emitirCupom(Resgate resgate, AcoesResgate acoes);

    /** Aguardando utilizacao -> Confirmado (empresa confirma o uso). */
    void confirmarUtilizacao(Resgate resgate, AcoesResgate acoes);

    /** Solicitado / Aguardando utilizacao -> Cancelado (com estorno). */
    void cancelar(Resgate resgate, String motivo, AcoesResgate acoes);

    /** Aguardando utilizacao -> Expirado (prazo do cupom terminou). */
    void expirar(Resgate resgate, AcoesResgate acoes);

    boolean permiteConfirmacao();

    boolean permiteCancelamento();

    /** Estados finais nao aceitam mais transicoes. */
    boolean finalizado();
}
