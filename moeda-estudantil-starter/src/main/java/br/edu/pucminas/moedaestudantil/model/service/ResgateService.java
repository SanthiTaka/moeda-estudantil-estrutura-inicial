package br.edu.pucminas.moedaestudantil.model.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import br.edu.pucminas.moedaestudantil.dto.request.ResgateRequest;
import br.edu.pucminas.moedaestudantil.dto.response.ResgateResponse;
import br.edu.pucminas.moedaestudantil.exception.TransicaoResgateInvalidaException;
import br.edu.pucminas.moedaestudantil.model.entity.*;
import br.edu.pucminas.moedaestudantil.model.enums.StatusResgate;
import br.edu.pucminas.moedaestudantil.model.enums.TipoTransacao;
import br.edu.pucminas.moedaestudantil.model.repository.*;
import br.edu.pucminas.moedaestudantil.model.state.AcoesResgate;
import br.edu.pucminas.moedaestudantil.model.state.EstadoResgate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Controlador dos casos de uso de resgate (GRASP Controller). As regras de
 * transicao ficam nos estados (padrao State); este servico apenas localiza o
 * resgate, verifica quem pode agir sobre ele e dispara a operacao.
 */
@Service
public class ResgateService {

    private static final Logger log = LoggerFactory.getLogger(ResgateService.class);

    private final UsuarioRepository usuarios;
    private final VantagemRepository vantagens;
    private final ResgateRepository resgates;
    private final ContaRepository contas;
    private final TransacaoRepository transacoes;
    private final ContaService contaService;
    private final AcoesResgate acoes;

    public ResgateService(
            UsuarioRepository usuarios,
            VantagemRepository vantagens,
            ResgateRepository resgates,
            ContaRepository contas,
            TransacaoRepository transacoes,
            ContaService contaService,
            AcoesResgate acoes) {

        this.usuarios = usuarios;
        this.vantagens = vantagens;
        this.resgates = resgates;
        this.contas = contas;
        this.transacoes = transacoes;
        this.contaService = contaService;
        this.acoes = acoes;
    }

    /** Aluno solicita a vantagem: debita as moedas e emite o cupom. */
    @Transactional
    public ResgateResponse resgatar(
            String login,
            ResgateRequest dados) {

        Aluno aluno = localizarAluno(login);

        Vantagem vantagem = vantagens
            .findById(dados.vantagemId())
            .orElseThrow(() ->
                new NoSuchElementException(
                    "Vantagem nao encontrada."
                )
            );

        int custo = vantagem.getCustoMoedas();

        if (custo <= 0) {
            throw new IllegalStateException(
                "Esta vantagem possui custo invalido."
            );
        }

        // Localiza ou cria a carteira do aluno
        Conta conta = contaService.obterOuCriar(aluno);

        // Bloqueia a conta durante o resgate
        Conta bloqueada = contas
            .bloquearPorId(conta.getId())
            .orElseThrow(() ->
                new NoSuchElementException(
                    "Conta nao encontrada."
                )
            );

        if (bloqueada.getSaldo() < custo) {
            throw new IllegalArgumentException(
                "Saldo insuficiente para resgatar esta vantagem."
            );
        }

        // Desconta as moedas
        bloqueada.setSaldo(
            bloqueada.getSaldo() - custo
        );

        LocalDateTime agora = acoes.agora();

        // 1) Estado inicial: SOLICITADO
        Resgate resgate = new Resgate();

        resgate.setAluno(aluno);
        resgate.setVantagem(vantagem);
        resgate.setCustoMoedas(custo);
        resgate.setData(agora);
        resgate.setStatus(StatusResgate.SOLICITADO);

        resgate = resgates.saveAndFlush(resgate);

        // Registra a saida no extrato
        Transacao transacao = new Transacao();

        transacao.setConta(bloqueada);
        transacao.setValor(-custo);
        transacao.setTipo(TipoTransacao.RESGATE.name());
        transacao.setMotivo(
            "Resgate: " + vantagem.getDescricao()
        );
        transacao.setData(agora);
        transacao.setOperacaoId(
            UUID.randomUUID().toString()
        );

        transacoes.save(transacao);

        // 2) SOLICITADO -> AGUARDANDO_UTILIZACAO: o estado gera o codigo,
        //    define a validade (Singleton) e envia o cupom.
        resgate.emitirCupom(acoes);

        return converter(resgates.saveAndFlush(resgate));
    }

    /**
     * Empresa confirma a utilizacao do cupom. Se o prazo ja terminou, o estado
     * registra a expiracao e recusa a confirmacao (a expiracao e mantida).
     */
    @Transactional(noRollbackFor = TransicaoResgateInvalidaException.class)
    public ResgateResponse confirmar(String loginEmpresa, Long resgateId) {

        EmpresaParceira empresa = localizarEmpresa(loginEmpresa);
        Resgate resgate = localizarResgate(resgateId);

        if (!resgate.getVantagem().getEmpresa().getId().equals(empresa.getId())) {
            throw new AccessDeniedException(
                "Este cupom pertence a outra empresa."
            );
        }

        try {
            resgate.confirmarUtilizacao(acoes);
        } finally {
            resgates.saveAndFlush(resgate);
        }

        return converter(resgate);
    }

    /** Aluno (dono) ou empresa (dona da vantagem) cancelam o resgate. */
    @Transactional(noRollbackFor = TransicaoResgateInvalidaException.class)
    public ResgateResponse cancelar(String login, Long resgateId, String motivo) {

        Usuario usuario = localizarUsuario(login);
        Resgate resgate = localizarResgate(resgateId);

        boolean alunoDono = usuario instanceof Aluno &&
            resgate.getAluno().getId().equals(usuario.getId());

        boolean empresaDona = usuario instanceof EmpresaParceira &&
            resgate.getVantagem().getEmpresa().getId().equals(usuario.getId());

        if (!alunoDono && !empresaDona) {
            throw new AccessDeniedException(
                "Voce nao pode cancelar este resgate."
            );
        }

        try {
            resgate.cancelar(motivo, acoes);
        } finally {
            resgates.saveAndFlush(resgate);
        }

        return converter(resgate);
    }

    /** Expira os cupons vencidos (executado pelo agendador). */
    @Transactional
    public int expirarVencidos() {

        List<Resgate> vencidos = resgates.findByStatusAndDataExpiracaoBefore(
            StatusResgate.AGUARDANDO_UTILIZACAO,
            acoes.agora()
        );

        for (Resgate resgate : vencidos) {
            resgate.expirar(acoes);
        }

        if (!vencidos.isEmpty()) {
            log.info("{} cupom(ns) expirado(s).", vencidos.size());
        }

        return vencidos.size();
    }

    @Transactional(readOnly = true)
    public List<ResgateResponse> meusResgates(String login) {

        Aluno aluno = localizarAluno(login);

        return resgates
            .findByAluno_IdOrderByDataDescIdDesc(
                aluno.getId()
            )
            .stream()
            .map(this::converter)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ResgateResponse> resgatesDaEmpresa(String login) {

        EmpresaParceira empresa = localizarEmpresa(login);

        return resgates
            .findByVantagem_Empresa_IdOrderByDataDescIdDesc(
                empresa.getId()
            )
            .stream()
            .map(this::converter)
            .toList();
    }

    private Resgate localizarResgate(Long id) {
        return resgates.findById(id)
            .orElseThrow(() ->
                new NoSuchElementException("Resgate nao encontrado.")
            );
    }

    private Usuario localizarUsuario(String login) {
        return usuarios
            .findByLoginIgnoreCase(login)
            .orElseThrow(() ->
                new NoSuchElementException(
                    "Usuario nao encontrado."
                )
            );
    }

    private Aluno localizarAluno(String login) {

        Usuario usuario = localizarUsuario(login);

        if (!(usuario instanceof Aluno aluno)) {
            throw new AccessDeniedException(
                "Somente alunos podem resgatar vantagens."
            );
        }

        return aluno;
    }

    private EmpresaParceira localizarEmpresa(String login) {

        Usuario usuario = localizarUsuario(login);

        if (!(usuario instanceof EmpresaParceira empresa)) {
            throw new AccessDeniedException(
                "Acesso permitido somente a empresas."
            );
        }

        return empresa;
    }

    private ResgateResponse converter(Resgate resgate) {

        Vantagem vantagem = resgate.getVantagem();
        EstadoResgate estado = resgate.getEstado();

        return new ResgateResponse(
            resgate.getId(),
            vantagem.getId(),
            vantagem.getDescricao(),
            vantagem.getEmpresa().getNome(),
            resgate.getCustoMoedasPago(),
            resgate.getCodigoCupom(),
            resgate.getData(),
            resgate.getAluno().getNome(),
            estado.status().name(),
            estado.status().getDescricao(),
            resgate.getDataExpiracao(),
            resgate.getDataFinalizacao(),
            resgate.getMotivoCancelamento(),
            resgate.getMoedasEstornadas(),
            estado.permiteConfirmacao(),
            estado.permiteCancelamento()
        );
    }
}
