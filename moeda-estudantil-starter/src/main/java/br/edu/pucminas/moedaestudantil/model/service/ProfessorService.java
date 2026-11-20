package br.edu.pucminas.moedaestudantil.model.service;

import br.edu.pucminas.moedaestudantil.model.entity.Instituicao;
import br.edu.pucminas.moedaestudantil.model.entity.Professor;
import br.edu.pucminas.moedaestudantil.model.repository.InstituicaoRepository;
import br.edu.pucminas.moedaestudantil.model.repository.ProfessorRepository;
import br.edu.pucminas.moedaestudantil.model.repository.UsuarioRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfessorService {

    private final ProfessorRepository professores;
    private final UsuarioRepository usuarios;
    private final InstituicaoRepository instituicoes;
    private final PasswordEncoder encoder;

    public ProfessorService(
            ProfessorRepository professores,
            UsuarioRepository usuarios,
            InstituicaoRepository instituicoes,
            PasswordEncoder encoder) {

        this.professores = professores;
        this.usuarios = usuarios;
        this.instituicoes = instituicoes;
        this.encoder = encoder;
    }

    @Transactional
    public void garantirProfessorDemo(String senha) {
        if (senha == null || senha.length() < 8) {
            throw new IllegalStateException(
                    "Configure APP_PROFESSOR_DEMO_SENHA com pelo menos 8 caracteres."
            );
        }

        String login = "professordemo";
        var existente = usuarios.findByLoginIgnoreCase(login);

        if (existente.isPresent()) {
            if (existente.get() instanceof Professor) {
                return;
            }
            throw new IllegalStateException(
                    "Login de demonstracao ja pertence a outro tipo de usuario."
            );
        }

        String cpf = "11144477735";
        if (professores.existsByCpf(cpf)) {
            return;
        }

        Instituicao instituicao = instituicoes.findAll()
                .stream()
                .filter(i -> i.getNome().equalsIgnoreCase("PUC Minas"))
                .findFirst()
                .orElseGet(() -> {
                    Instituicao nova = new Instituicao();
                    nova.setNome("PUC Minas");
                    return instituicoes.save(nova);
                });

        Professor professor = new Professor();
        professor.setNome("Professor Demonstracao");
        professor.setEmail("professor.demo@example.com");
        professor.setLogin(login);
        professor.setSenhaHash(encoder.encode(senha));
        professor.setCpf(cpf);
        professor.setDepartamento("Engenharia de Software");
        professor.setInstituicao(instituicao);

        professores.save(professor);
    }
}
