package br.edu.pucminas.moedaestudantil.model.state;

import java.time.format.DateTimeFormatter;

import br.edu.pucminas.moedaestudantil.exception.TransicaoResgateInvalidaException;
import br.edu.pucminas.moedaestudantil.model.entity.Resgate;
import br.edu.pucminas.moedaestudantil.model.enums.StatusResgate;

/** Estado final: o prazo do cupom terminou sem utilizacao (sem estorno). */
public class EstadoExpirado extends EstadoResgateBase {

    private static final DateTimeFormatter DATA =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Override
    public StatusResgate status() {
        return StatusResgate.EXPIRADO;
    }

    @Override
    public void confirmarUtilizacao(Resgate resgate, AcoesResgate acoes) {
        throw new TransicaoResgateInvalidaException(mensagemExpirado(resgate));
    }

    @Override
    public void cancelar(Resgate resgate, String motivo, AcoesResgate acoes) {
        throw new TransicaoResgateInvalidaException(mensagemExpirado(resgate));
    }

    @Override
    public boolean finalizado() {
        return true;
    }

    private String mensagemExpirado(Resgate resgate) {
        return resgate.getDataExpiracao() == null
            ? "Este cupom expirou."
            : "Este cupom expirou em " + resgate.getDataExpiracao().format(DATA) + ".";
    }
}
