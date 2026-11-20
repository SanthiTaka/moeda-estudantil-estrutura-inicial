package br.edu.pucminas.moedaestudantil.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import br.edu.pucminas.moedaestudantil.model.service.ProfessorService;

@Configuration
public class ProfessorDemoConfig {

    @Bean
    @Order(2)
    @ConditionalOnProperty(
            name = "APP_PROFESSOR_DEMO_ENABLED",
            havingValue = "true"
    )
    CommandLineRunner cadastrarProfessorDemo(
            ProfessorService professorService,
            @Value("${APP_PROFESSOR_DEMO_SENHA:}") String senha) {

        return args -> professorService.garantirProfessorDemo(senha);
    }
}
