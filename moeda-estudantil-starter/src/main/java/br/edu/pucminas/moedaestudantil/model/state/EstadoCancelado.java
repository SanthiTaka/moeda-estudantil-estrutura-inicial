package br.edu.pucminas.moedaestudantil.model.state;

import br.edu.pucminas.moedaestudantil.exception.TransicaoResgateInvalidaException;
import br.edu.pucminas.moedaestudantil.model.entity.Resgate;
import br.edu.pucminas.moedaestudantil.model.enums.StatusResgate;

/** Estado final: o resgate foi cancelado e as moedas estornadas. */
public class EstadoCancelado extends EstadoResgateBase {

    @Override
    public StatusResgate status() {
        return StatusResgate.CANCELADO;
    }

    @Override
    public void confirmarUtilizacao(Resgate resgate, AcoesResgate acoes) {
        throw new TransicaoResgateInvalidaException(
            "Este cupom foi cancelado e nao pode ser utilizado."
        );
    }

    @Override
    public void cancelar(Resgate resgate, String motivo, AcoesResgate acoes) {
        throw new TransicaoResgateInvalidaException(
            "Este resgate ja esta cancelado."
        );
    }

    @Override
    public boolean finalizado() {
        return true;
    }
}
