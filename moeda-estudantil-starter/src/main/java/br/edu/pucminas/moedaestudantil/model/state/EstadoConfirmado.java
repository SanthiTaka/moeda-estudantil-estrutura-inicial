package br.edu.pucminas.moedaestudantil.model.state;

import br.edu.pucminas.moedaestudantil.exception.TransicaoResgateInvalidaException;
import br.edu.pucminas.moedaestudantil.model.entity.Resgate;
import br.edu.pucminas.moedaestudantil.model.enums.StatusResgate;

/** Estado final: a empresa confirmou a utilizacao do cupom. */
public class EstadoConfirmado extends EstadoResgateBase {

    @Override
    public StatusResgate status() {
        return StatusResgate.CONFIRMADO;
    }

    @Override
    public void confirmarUtilizacao(Resgate resgate, AcoesResgate acoes) {
        throw new TransicaoResgateInvalidaException(
            "Este cupom ja foi utilizado."
        );
    }

    @Override
    public void cancelar(Resgate resgate, String motivo, AcoesResgate acoes) {
        throw new TransicaoResgateInvalidaException(
            "Um resgate confirmado nao pode ser cancelado."
        );
    }

    @Override
    public boolean finalizado() {
        return true;
    }
}
