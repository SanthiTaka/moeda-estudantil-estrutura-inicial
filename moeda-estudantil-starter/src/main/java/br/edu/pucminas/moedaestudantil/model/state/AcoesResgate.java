package br.edu.pucminas.moedaestudantil.model.state;

import java.time.LocalDateTime;

import br.edu.pucminas.moedaestudantil.model.entity.Resgate;

/**
 * Acoes de infraestrutura executadas pelos estados durante as transicoes
 * (gerar codigo, estornar moedas, notificar). Os estados dependem apenas desta
 * abstracao (GRASP Indirection / Protected Variations), o que permite testa-los
 * sem banco de dados e trocar a forma de notificar sem altera-los.
 */
public interface AcoesResgate {

    LocalDateTime agora();

    String gerarCodigoCupom();

    /** Notifica aluno e empresa e envia o cupom por e-mail. */
    void enviarCupom(Resgate resgate);

    /** Devolve moedas ao aluno registrando uma transacao de estorno. */
    void estornarMoedas(Resgate resgate, int quantidade);

    void notificarConfirmacao(Resgate resgate);

    void notificarCancelamento(Resgate resgate);

    void notificarExpiracao(Resgate resgate);
}
