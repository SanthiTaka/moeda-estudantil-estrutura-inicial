package br.edu.pucminas.moedaestudantil.model.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.edu.pucminas.moedaestudantil.model.entity.Conta;
import br.edu.pucminas.moedaestudantil.model.entity.Resgate;
import br.edu.pucminas.moedaestudantil.model.entity.Transacao;
import br.edu.pucminas.moedaestudantil.model.enums.TipoNotificacao;
import br.edu.pucminas.moedaestudantil.model.enums.TipoTransacao;
import br.edu.pucminas.moedaestudantil.model.repository.ContaRepository;
import br.edu.pucminas.moedaestudantil.model.repository.TransacaoRepository;
import br.edu.pucminas.moedaestudantil.model.state.AcoesResgate;

/**
 * Implementacao das acoes executadas nas transicoes do resgate (GRASP Pure
 * Fabrication): concentra o acesso a contas, transacoes e notificacoes para que
 * os estados fiquem livres de dependencias de infraestrutura.
 */
@Component
public class AcoesResgateServico implements AcoesResgate {

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");

    private final ContaService contaService;
    private final ContaRepository contas;
    private final TransacaoRepository transacoes;
    private final NotificacaoService notificacoes;

    public AcoesResgateServico(
            ContaService contaService,
            ContaRepository contas,
            TransacaoRepository transacoes,
            NotificacaoService notificacoes) {

        this.contaService = contaService;
        this.contas = contas;
        this.transacoes = transacoes;
        this.notificacoes = notificacoes;
    }

    @Override
    public LocalDateTime agora() {
        return LocalDateTime.now(ZONA);
    }

    @Override
    public String gerarCodigoCupom() {
        return "MDE-" + UUID.randomUUID().toString()
            .replace("-", "")
            .toUpperCase(Locale.ROOT);
    }

    @Override
    public void enviarCupom(Resgate resgate) {
        notificacoes.registrarResgate(
            resgate.getAluno(),
            resgate.getVantagem(),
            resgate,
            resgate.getCustoMoedasPago()
        );
    }

    @Override
    public void estornarMoedas(Resgate resgate, int quantidade) {
        if (quantidade <= 0) {
            return;
        }

        Conta conta = contaService.obterOuCriar(resgate.getAluno());

        Conta bloqueada = contas.bloquearPorId(conta.getId())
            .orElseThrow(() -> new NoSuchElementException("Conta nao encontrada."));

        try {
            bloqueada.setSaldo(Math.addExact(bloqueada.getSaldo(), quantidade));
        } catch (ArithmeticException e) {
            throw new IllegalStateException("Saldo excederia o limite permitido.");
        }

        Transacao transacao = new Transacao();
        transacao.setConta(bloqueada);
        transacao.setValor(quantidade);
        transacao.setTipo(TipoTransacao.ESTORNO_RESGATE.name());
        transacao.setMotivo(
            "Estorno do resgate: " + resgate.getVantagem().getDescricao()
        );
        transacao.setData(agora());
        transacao.setOperacaoId(UUID.randomUUID().toString());

        transacoes.save(transacao);
    }

    @Override
    public void notificarConfirmacao(Resgate resgate) {
        notificacoes.registrarMudancaResgate(
            resgate,
            TipoNotificacao.RESGATE_CONFIRMADO,
            "Utilizacao confirmada: " + resgate.getVantagem().getDescricao() +
                ". Cupom: " + resgate.getCodigoCupom(),
            "Voce confirmou a utilizacao do cupom " + resgate.getCodigoCupom() + "."
        );
    }

    @Override
    public void notificarCancelamento(Resgate resgate) {
        int estorno = resgate.getMoedasEstornadas() == null ? 0 : resgate.getMoedasEstornadas();

        notificacoes.registrarMudancaResgate(
            resgate,
            TipoNotificacao.RESGATE_CANCELADO,
            "Resgate cancelado: " + resgate.getVantagem().getDescricao() +
                ". Moedas estornadas: " + estorno + ".",
            "Resgate cancelado: " + resgate.getVantagem().getDescricao() +
                (resgate.getCodigoCupom() == null ? "." : ". Cupom: " + resgate.getCodigoCupom())
        );
    }

    @Override
    public void notificarExpiracao(Resgate resgate) {
        notificacoes.registrarMudancaResgate(
            resgate,
            TipoNotificacao.RESGATE_EXPIRADO,
            "Seu cupom expirou: " + resgate.getVantagem().getDescricao() +
                ". Cupom: " + resgate.getCodigoCupom(),
            "Cupom expirado sem utilizacao: " + resgate.getCodigoCupom() + "."
        );
    }
}
