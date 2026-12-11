package br.edu.pucminas.moedaestudantil.model.service;

import br.edu.pucminas.moedaestudantil.infrastructure.email.*;
import br.edu.pucminas.moedaestudantil.model.entity.*;
import br.edu.pucminas.moedaestudantil.model.enums.TipoNotificacao;
import br.edu.pucminas.moedaestudantil.model.repository.NotificacaoRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class NotificacaoService {

    private final NotificacaoRepository notificacoes;
    private final ApplicationEventPublisher eventos;

    public NotificacaoService(
            NotificacaoRepository notificacoes,
            ApplicationEventPublisher eventos) {

        this.notificacoes = notificacoes;
        this.eventos = eventos;
    }

    public void registrarRecebimento(
            Aluno aluno,
            int quantidade,
            String motivo,
            String nomeProfessor) {

        registrar(
            aluno,
            TipoNotificacao.RECEBIMENTO_MOEDAS.name(),
            "Voce recebeu " + quantidade +
            " moedas em sua conta."
        );

        eventos.publishEvent(
            new MoedasRecebidasEvent(
                aluno.getEmail(),
                aluno.getNome(),
                nomeProfessor,
                quantidade,
                motivo
            )
        );
    }

    public void registrarResgate(
            Aluno aluno,
            Vantagem vantagem,
            Resgate resgate,
            int custo) {

        EmpresaParceira empresa = vantagem.getEmpresa();

        registrar(
            aluno,
            TipoNotificacao.CUPOM_RESGATE.name(),
            "Resgate realizado: " +
            vantagem.getDescricao() +
            ". Cupom: " + resgate.getCodigoCupom()
        );

        registrar(
            empresa,
            TipoNotificacao.CONFERENCIA_EMPRESA.name(),
            "Novo resgate de " +
            vantagem.getDescricao() +
            ". Cupom: " + resgate.getCodigoCupom()
        );

        eventos.publishEvent(
            new CupomResgatadoEvent(
                aluno.getEmail(),
                aluno.getNome(),
                empresa.getEmail(),
                empresa.getNome(),
                vantagem.getDescricao(),
                resgate.getCodigoCupom(),
                custo
            )
        );
    }

    /**
     * Registra para o aluno e para a empresa uma mudanca de estado do resgate
     * (Release 03 - confirmacao, cancelamento ou expiracao).
     */
    public void registrarMudancaResgate(
            Resgate resgate,
            TipoNotificacao tipo,
            String mensagemAluno,
            String mensagemEmpresa) {

        registrar(resgate.getAluno(), tipo.name(), limitar(mensagemAluno));
        registrar(resgate.getVantagem().getEmpresa(), tipo.name(), limitar(mensagemEmpresa));
    }

    private static String limitar(String mensagem) {
        return mensagem.length() <= 250 ? mensagem : mensagem.substring(0, 250);
    }

    private void registrar(
            Usuario usuario,
            String tipo,
            String mensagem) {

        Notificacao notificacao = new Notificacao();

        notificacao.setUsuario(usuario);
        notificacao.setTipo(tipo);
        notificacao.setMensagem(mensagem);

        notificacoes.save(notificacao);
    }
}
