package br.edu.pucminas.moedaestudantil.exception;

/**
 * Lancada quando uma operacao nao e permitida no estado atual do resgate
 * (por exemplo, cancelar um resgate ja confirmado).
 */
public class TransicaoResgateInvalidaException extends IllegalStateException {

    public TransicaoResgateInvalidaException(String mensagem) {
        super(mensagem);
    }
}
