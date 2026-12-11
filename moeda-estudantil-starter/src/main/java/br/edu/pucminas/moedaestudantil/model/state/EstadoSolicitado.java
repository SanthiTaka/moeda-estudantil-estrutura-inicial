package br.edu.pucminas.moedaestudantil.model.state;

import java.time.LocalDateTime;

import br.edu.pucminas.moedaestudantil.model.configuracao.ConfiguracaoSistema;
import br.edu.pucminas.moedaestudantil.model.entity.Resgate;
import br.edu.pucminas.moedaestudantil.model.enums.StatusResgate;

/** O aluno solicitou a vantagem e as moedas ja foram debitadas. */
public class EstadoSolicitado extends EstadoResgateBase {

    @Override
    public StatusResgate status() {
        return StatusResgate.SOLICITADO;
    }

    @Override
    public void emitirCupom(Resgate resgate, AcoesResgate acoes) {
        LocalDateTime agora = acoes.agora();

        // Prazo de validade vem do Singleton de configuracoes.
        int validadeDias = ConfiguracaoSistema.getInstancia()
            .getValidadeCupomDias();

        resgate.setCodigoCupom(acoes.gerarCodigoCupom());
        resgate.setDataExpiracao(agora.plusDays(validadeDias));
        resgate.transitarPara(StatusResgate.AGUARDANDO_UTILIZACAO);

        acoes.enviarCupom(resgate);
    }

    @Override
    public void cancelar(Resgate resgate, String motivo, AcoesResgate acoes) {
        // O cupom ainda nao foi emitido: devolve o valor integral.
        int estorno = resgate.getCustoMoedasPago();

        if (estorno > 0) {
            acoes.estornarMoedas(resgate, estorno);
        }

        resgate.registrarCancelamento(motivo, estorno, acoes.agora());
        resgate.transitarPara(StatusResgate.CANCELADO);

        acoes.notificarCancelamento(resgate);
    }

    @Override
    public boolean permiteCancelamento() {
        return true;
    }
}
