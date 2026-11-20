package br.edu.pucminas.moedaestudantil.model.service;

import java.util.List;
import java.util.NoSuchElementException;

import br.edu.pucminas.moedaestudantil.dto.request.AlunoRequest;
import br.edu.pucminas.moedaestudantil.dto.response.AlunoResponse;
import br.edu.pucminas.moedaestudantil.exception.ConflitoCadastroException;
import br.edu.pucminas.moedaestudantil.model.entity.Aluno;
import br.edu.pucminas.moedaestudantil.model.entity.Conta;
import br.edu.pucminas.moedaestudantil.model.entity.Instituicao;
import br.edu.pucminas.moedaestudantil.model.repository.AlunoRepository;
import br.edu.pucminas.moedaestudantil.model.repository.ContaRepository;
import br.edu.pucminas.moedaestudantil.model.repository.InstituicaoRepository;
import br.edu.pucminas.moedaestudantil.model.repository.NotificacaoRepository;
import br.edu.pucminas.moedaestudantil.model.repository.ResgateRepository;
import br.edu.pucminas.moedaestudantil.model.repository.TransacaoRepository;
import br.edu.pucminas.moedaestudantil.model.validation.DocumentoValidator;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlunoService {

    private final AlunoRepository alunos;
    private final InstituicaoRepository instituicoes;
    private final ContaRepository contas;
    private final TransacaoRepository transacoes;
    private final ResgateRepository resgates;
    private final NotificacaoRepository notificacoes;
    private final ValidacaoCadastro validacao;

    public AlunoService(
            AlunoRepository alunos,
            InstituicaoRepository instituicoes,
            ContaRepository contas,
            TransacaoRepository transacoes,
            ResgateRepository resgates,
            NotificacaoRepository notificacoes,
            ValidacaoCadastro validacao) {

        this.alunos = alunos;
        this.instituicoes = instituicoes;
        this.contas = contas;
        this.transacoes = transacoes;
        this.resgates = resgates;
        this.notificacoes = notificacoes;
        this.validacao = validacao;
    }

    @Transactional(readOnly = true)
    public List<AlunoResponse> listar() {
        return alunos.findAll(Sort.by("nome").ascending())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AlunoResponse> listarPorLogin(String login) {
        return alunos.findByLoginIgnoreCase(login)
                .map(a -> List.of(toResponse(a)))
                .orElseGet(List::of);
    }

    @Transactional(readOnly = true)
    public AlunoResponse buscar(Long id) {
        return toResponse(achar(id));
    }

    @Transactional(readOnly = true)
    public AlunoResponse buscarDoUsuario(Long id, String loginAutenticado) {
        Aluno aluno = achar(id);
        verificarDono(aluno, loginAutenticado);
        return toResponse(aluno);
    }

    @Transactional
    public AlunoResponse criar(AlunoRequest dados) {
        Aluno aluno = new Aluno();
        aplicar(aluno, dados, true);
        return toResponse(alunos.save(aluno));
    }

    @Transactional
    public AlunoResponse atualizar(Long id, AlunoRequest dados) {
        Aluno aluno = achar(id);
        aplicar(aluno, dados, false);
        return toResponse(alunos.save(aluno));
    }

    @Transactional
    public AlunoResponse atualizarDoUsuario(
            Long id,
            AlunoRequest dados,
            String loginAutenticado) {

        Aluno aluno = achar(id);
        verificarDono(aluno, loginAutenticado);

        if (!dados.login().trim().equalsIgnoreCase(loginAutenticado)) {
            throw new IllegalArgumentException(
                "O login nao pode ser alterado nesta etapa."
            );
        }

        aplicar(aluno, dados, false);
        return toResponse(alunos.save(aluno));
    }

    @Transactional
    public void excluir(Long id) {
        Aluno aluno = achar(id);

        if (resgates.existsByAluno_Id(id)) {
            throw new ConflitoCadastroException(
                "Nao e possivel excluir o cadastro pois existem resgates vinculados."
            );
        }

        Conta conta = contas.findByUsuario_Id(id).orElse(null);
        if (conta != null) {
            if (conta.getSaldo() > 0 || transacoes.existsByConta_Id(conta.getId())) {
                throw new ConflitoCadastroException(
                    "Nao e possivel excluir o cadastro pois existem movimentacoes ou saldo na conta."
                );
            }
            contas.delete(conta);
            contas.flush();
        }

        notificacoes.deleteByUsuario_Id(id);
        alunos.delete(aluno);
    }

    @Transactional
    public void excluirDoUsuario(Long id, String loginAutenticado) {
        Aluno aluno = achar(id);
        verificarDono(aluno, loginAutenticado);
        excluir(id);
    }

    private void verificarDono(Aluno aluno, String loginAutenticado) {
        if (!aluno.getLogin().equalsIgnoreCase(loginAutenticado)) {
            throw new AccessDeniedException(
                "Voce nao pode acessar outro cadastro."
            );
        }
    }

    private Aluno achar(Long id) {
        return alunos.findById(id)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Aluno nao encontrado."));
    }

    private void aplicar(
            Aluno aluno, AlunoRequest d, boolean novo) {

        String email = d.email().trim().toLowerCase();
        String login = d.login().trim().toLowerCase();
        String cpf = d.cpf().trim();
        if (!DocumentoValidator.cpfValido(cpf)) {
            throw new IllegalArgumentException(
                "CPF invalido. Verifique os digitos informados."
            );
        }
        String rg = d.rg().trim();

        validacao.conferirUnicidade(
                email, login, novo ? null : aluno);

        if ((novo || !aluno.getCpf().equals(cpf))
                && alunos.existsByCpf(cpf)) {
            throw new ConflitoCadastroException(
                    "Este CPF ja esta cadastrado.");
        }

        if ((novo || !aluno.getRg().equalsIgnoreCase(rg))
                && alunos.existsByRg(rg)) {
            throw new ConflitoCadastroException(
                    "Este RG ja esta cadastrado.");
        }

        Instituicao instituicao = instituicoes
                .findById(d.instituicaoId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Instituicao nao encontrada."));

        aluno.setNome(d.nome().trim());
        aluno.setEmail(email);
        aluno.setLogin(login);
        aluno.setCpf(cpf);
        aluno.setRg(rg);
        aluno.setEndereco(d.endereco().trim());
        aluno.setCurso(d.curso().trim());
        aluno.setInstituicao(instituicao);

        validacao.atualizarSenha(
                aluno, d.senha(), novo);
    }

    private AlunoResponse toResponse(Aluno a) {
        return new AlunoResponse(
                a.getId(),
                a.getNome(),
                a.getEmail(),
                a.getLogin(),
                a.getCpf(),
                a.getRg(),
                a.getEndereco(),
                a.getCurso(),
                a.getInstituicao().getId(),
                a.getInstituicao().getNome()
        );
    }
}
