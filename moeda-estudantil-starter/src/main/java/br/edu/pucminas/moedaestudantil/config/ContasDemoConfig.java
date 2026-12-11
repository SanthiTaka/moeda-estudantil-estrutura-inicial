package br.edu.pucminas.moedaestudantil.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.edu.pucminas.moedaestudantil.dto.request.AlunoRequest;
import br.edu.pucminas.moedaestudantil.dto.request.EmpresaParceiraRequest;
import br.edu.pucminas.moedaestudantil.model.entity.Administrador;
import br.edu.pucminas.moedaestudantil.model.repository.AdministradorRepository;
import br.edu.pucminas.moedaestudantil.model.repository.InstituicaoRepository;
import br.edu.pucminas.moedaestudantil.model.repository.UsuarioRepository;
import br.edu.pucminas.moedaestudantil.model.service.AlunoService;
import br.edu.pucminas.moedaestudantil.model.service.EmpresaParceiraService;

/**
 * Cadastra um aluno, uma empresa parceira e um administrador de demonstracao na inicializacao,
 * para que avaliadores possam testar todos os perfis sem precisar se cadastrar.
 * Usa a mesma chave do professor demo (APP_PROFESSOR_DEMO_ENABLED).
 */
@Configuration
public class ContasDemoConfig {

    private static final Logger log = LoggerFactory.getLogger(ContasDemoConfig.class);

    @Bean
    @Order(3)
    @ConditionalOnProperty(
            name = "APP_PROFESSOR_DEMO_ENABLED",
            havingValue = "true"
    )
    CommandLineRunner cadastrarContasDemo(
            AlunoService alunoService,
            EmpresaParceiraService empresaService,
            UsuarioRepository usuarios,
            InstituicaoRepository instituicoes,
            AdministradorRepository administradores,
            PasswordEncoder encoder,
            @Value("${APP_ALUNO_DEMO_SENHA:}") String senhaAluno,
            @Value("${APP_EMPRESA_DEMO_SENHA:}") String senhaEmpresa,
            @Value("${APP_ADMIN_DEMO_SENHA:}") String senhaAdmin) {

        return args -> {
            if (usuarios.findByLoginIgnoreCase("alunodemo").isEmpty()) {
                try {
                    Long instituicaoId = instituicoes.findAll().stream()
                            .filter(i -> i.getNome().equalsIgnoreCase("PUC Minas"))
                            .findFirst()
                            .orElseThrow(() -> new IllegalStateException("Instituicao PUC Minas nao encontrada."))
                            .getId();

                    alunoService.criar(new AlunoRequest(
                            "Aluno Demonstracao",
                            "aluno.demo@example.com",
                            "alunodemo",
                            senhaAluno,
                            "52998224725",
                            "MG1234567",
                            "Av. Dom Jose Gaspar, 500 - Belo Horizonte/MG",
                            "Engenharia de Software",
                            instituicaoId
                    ));
                    log.info("Aluno de demonstracao cadastrado (login: alunodemo).");
                } catch (RuntimeException e) {
                    log.warn("Nao foi possivel cadastrar o aluno de demonstracao: {}", e.getMessage());
                }
            }

            if (usuarios.findByLoginIgnoreCase("empresademo").isEmpty()) {
                try {
                    empresaService.criar(new EmpresaParceiraRequest(
                            "Empresa Demonstracao",
                            "empresa.demo@example.com",
                            "empresademo",
                            senhaEmpresa,
                            "11222333000181"
                    ));
                    log.info("Empresa de demonstracao cadastrada (login: empresademo).");
                } catch (RuntimeException e) {
                    log.warn("Nao foi possivel cadastrar a empresa de demonstracao: {}", e.getMessage());
                }
            }

            if (usuarios.findByLoginIgnoreCase("admindemo").isEmpty()) {
                if (senhaAdmin == null || senhaAdmin.length() < 8) {
                    log.warn("APP_ADMIN_DEMO_SENHA ausente ou curta: administrador demo nao criado.");
                } else {
                    Administrador admin = new Administrador();
                    admin.setNome("Administrador Demonstracao");
                    admin.setEmail("admin.demo@example.com");
                    admin.setLogin("admindemo");
                    admin.setSenhaHash(encoder.encode(senhaAdmin));
                    administradores.save(admin);
                    log.info("Administrador de demonstracao cadastrado (login: admindemo).");
                }
            }
        };
    }
}
