package br.edu.pucminas.moedaestudantil.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.spa())

            .authorizeHttpRequests(auth -> auth

                // Interface web
                .requestMatchers(
                    "/",
                    "/index.html",
                    "/css/**",
                    "/js/**",
                    "/favicon.ico",
                    "/error"
                ).permitAll()

                // Recursos publicos
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/auth/csrf",
                    "/api/instituicoes"
                ).permitAll()

                // Cadastro publico de alunos e empresas
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/alunos",
                    "/api/empresas"
                ).permitAll()

                // Perfil do usuario autenticado
                .requestMatchers("/api/auth/me")
                    .authenticated()

                // Cadastros protegidos por perfil
                .requestMatchers("/api/alunos/**")
                    .hasRole("ALUNO")

                .requestMatchers(
                    HttpMethod.GET, "/api/alunos")
                    .hasRole("ALUNO")

                .requestMatchers("/api/empresas/**")
                    .hasRole("EMPRESA")

                .requestMatchers(
                    HttpMethod.GET, "/api/empresas")
                    .hasRole("EMPRESA")

                // Consulta dos proprios cupons (aluno) e conferencia de resgates (empresa)
                .requestMatchers(
                    HttpMethod.GET, "/api/resgates/me"
                ).hasRole("ALUNO")

                .requestMatchers(
                    HttpMethod.GET, "/api/resgates/empresa"
                ).hasRole("EMPRESA")

                // Criacao de um resgate
                .requestMatchers(
                    HttpMethod.POST, "/api/resgates"
                ).hasRole("ALUNO")

                .requestMatchers(
                    HttpMethod.GET, "/api/extratos/me"
                ).hasAnyRole("ALUNO", "PROFESSOR")

                .requestMatchers(
                    HttpMethod.GET, "/api/moedas/alunos"
                ).hasRole("PROFESSOR")

                // Empresa consulta somente suas vantagens
                .requestMatchers(
                    HttpMethod.GET, "/api/vantagens/minhas"
                ).hasRole("EMPRESA")

                // Alunos e empresas consultam o catalogo
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/vantagens",
                    "/api/vantagens/*"
                ).hasAnyRole("ALUNO", "EMPRESA")

                // Somente empresas gerenciam vantagens
                .requestMatchers(
                    HttpMethod.POST, "/api/vantagens"
                ).hasRole("EMPRESA")

                .requestMatchers(
                    HttpMethod.PUT, "/api/vantagens/*"
                ).hasRole("EMPRESA")

                .requestMatchers(
                    HttpMethod.DELETE, "/api/vantagens/*"
                ).hasRole("EMPRESA")

                .requestMatchers(
                    HttpMethod.POST, "/api/moedas/enviar"
                ).hasRole("PROFESSOR")

                // Release 03: configuracoes globais (Singleton)
                .requestMatchers(
                    HttpMethod.GET, "/api/configuracoes"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.PUT, "/api/configuracoes"
                ).hasRole("ADMIN")

                // Release 03: ciclo de vida do resgate (State)
                .requestMatchers(
                    HttpMethod.POST, "/api/resgates/*/confirmar"
                ).hasRole("EMPRESA")

                .requestMatchers(
                    HttpMethod.POST, "/api/resgates/*/cancelar"
                ).hasAnyRole("ALUNO", "EMPRESA")

                .anyRequest().denyAll()
            )

            .formLogin(form -> form
                .loginProcessingUrl("/api/auth/login")
                .usernameParameter("login")
                .passwordParameter("senha")
                .successHandler((req, res, auth) ->
                    res.setStatus(HttpStatus.NO_CONTENT.value())
                )
                .failureHandler((req, res, ex) ->
                    res.sendError(HttpStatus.UNAUTHORIZED.value())
                )
                .permitAll()
            )

            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .logoutSuccessHandler((req, res, auth) ->
                    res.setStatus(HttpStatus.NO_CONTENT.value())
                )
            )

            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(
                    new HttpStatusEntryPoint(
                        HttpStatus.UNAUTHORIZED
                    )
                )
            )

            .httpBasic(AbstractHttpConfigurer::disable);

        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:8080,http://localhost:3000,https://*.vercel.app}")
            String allowedOrigins) {

        CorsConfiguration configuration = new CorsConfiguration();
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        configuration.setAllowedOriginPatterns(origins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
