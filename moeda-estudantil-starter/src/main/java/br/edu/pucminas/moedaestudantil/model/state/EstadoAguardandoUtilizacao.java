package br.edu.pucminas.moedaestudantil.model.state;

import java.time.LocalDateTime;

import br.edu.pucminas.moedaestudantil.exception.TransicaoResgateInvalidaException;
import br.edu.pucminas.moedaestudantil.model.configuracao.ConfiguracaoSistema;
import br.edu.pucminas.moedaestudantil.model.entity.Resgate;
import br.edu.pucminas.moedaestudantil.model.enums.StatusResgate;

/** O cupom foi gerado, enviado ao aluno e ainda pode ser utilizado. */
public class EstadoAguardandoUtilizacao extends EstadoResgateBase {

    @Override
    public StatusResgate status() {
        return StatusResgate.AGUARDANDO_UTILIZACAO;
    }

    @Override
    public void confirmarUtilizacao(Resgate resgate, AcoesResgate acoes) {
        LocalDateTime agora = acoes.agora();

        if (resgate.prazoVencido(agora)) {
            // Guarda: o prazo terminou -> expira e delega ao novo estado,
            // que recusa a confirmacao.
            expirar(resgate, acoes);
            resgate.confirmarUtilizacao(acoes);
            return;
        }

        resgate.setDataFinalizacao(agora);
        resgate.transitarPara(StatusResgate.CONFIRMADO);

        acoes.notificarConfirmacao(resgate);
    }

    @Override
    public void cancelar(Resgate resgate, String motivo, AcoesResgate acoes) {
        LocalDateTime agora = acoes.agora();

        if (resgate.prazoVencido(agora)) {
            expirar(resgate, acoes);
            resgate.cancelar(motivo, acoes);
            return;
        }

        // Percentual de estorno vem do Singleton de configuracoes.
        int estorno = ConfiguracaoSistema.getInstancia()
            .getParametros()
            .calcularEstorno(resgate.getCustoMoedasPago());

        if (estorno > 0) {
            acoes.estornarMoedas(resgate, estorno);
        }

        resgate.registrarCancelamento(motivo, estorno, agora);
        resgate.transitarPara(StatusResgate.CANCELADO);

        acoes.notificarCancelamento(resgate);
    }

    @Override
    public void expirar(Resgate resgate, AcoesResgate acoes) {
        LocalDateTime agora = acoes.agora();

        if (!resgate.prazoVencido(agora)) {
            throw new TransicaoResgateInvalidaException(
                "O cupom ainda esta dentro do prazo de validade."
            );
        }

        resgate.setDataFinalizacao(agora);
        resgate.transitarPara(StatusResgate.EXPIRADO);

        acoes.notificarExpiracao(resgate);
    }

    @Override
    public boolean permiteConfirmacao() {
        return true;
    }

    @Override
    public boolean permiteCancelamento() {
        return true;
    }
}
