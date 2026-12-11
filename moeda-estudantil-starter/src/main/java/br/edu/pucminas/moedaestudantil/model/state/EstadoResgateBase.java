package br.edu.pucminas.moedaestudantil.model.state;

import java.util.Locale;

import br.edu.pucminas.moedaestudantil.exception.TransicaoResgateInvalidaException;
import br.edu.pucminas.moedaestudantil.model.entity.Resgate;

/**
 * Comportamento padrao: toda transicao e proibida. Cada estado concreto
 * sobrescreve apenas as transicoes que aceita.
 */
public abstract class EstadoResgateBase implements EstadoResgate {

    @Override
    public void emitirCupom(Resgate resgate, AcoesResgate acoes) {
        throw transicaoInvalida("emitir o cupom");
    }

    @Override
    public void confirmarUtilizacao(Resgate resgate, AcoesResgate acoes) {
        throw transicaoInvalida("confirmar a utilizacao");
    }

    @Override
    public void cancelar(Resgate resgate, String motivo, AcoesResgate acoes) {
        throw transicaoInvalida("cancelar");
    }

    @Override
    public void expirar(Resgate resgate, AcoesResgate acoes) {
        throw transicaoInvalida("expirar");
    }

    @Override
    public boolean permiteConfirmacao() {
        return false;
    }

    @Override
    public boolean permiteCancelamento() {
        return false;
    }

    @Override
    public boolean finalizado() {
        return false;
    }

    protected TransicaoResgateInvalidaException transicaoInvalida(String acao) {
        return new TransicaoResgateInvalidaException(
            "Nao e possivel " + acao + " de um resgate com status " +
            status().getDescricao().toLowerCase(Locale.ROOT) + "."
        );
    }
}
