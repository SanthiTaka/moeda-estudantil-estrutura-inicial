package br.edu.pucminas.moedaestudantil.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import br.edu.pucminas.moedaestudantil.model.configuracao.ConfiguracaoService;

/**
 * Carrega as configuracoes persistidas no Singleton ConfiguracaoSistema antes
 * das demais cargas iniciais e do credito semestral.
 */
@Configuration
public class ConfiguracaoInicialConfig {

    @Bean
    @Order(0)
    CommandLineRunner carregarConfiguracoes(ConfiguracaoService service) {
        return args -> service.carregar();
    }
}
