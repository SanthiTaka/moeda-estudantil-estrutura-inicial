# 🪙 Sistema de Moeda Estudantil — Módulo Maven (`moeda-estudantil-starter`)

Este diretório contém o projeto **Java 21 + Spring Boot 4.1.2** completo do **Sistema de Moeda Estudantil** (arquitetura MVC, persistência JPA/Hibernate, autenticação Spring Security, agendamento semestral, notificações pós-commit e interface web SPA).

Consulte o [README.md principal na raiz do repositório](../README.md) para a documentação completa, rotas da API, arquitetura, diagramas UML (Release 01 e Release 02) e instruções de implantação na nuvem (**Vercel** e **Render**).

## Execução rápida local

```bash
mvn clean test
mvn spring-boot:run
```

Acesse em seguida: **http://localhost:8080**

- **Professor pré-cadastrado (padrão):**
  - **Login:** `professordemo`
  - **Senha:** `MinhaSenha123!` (configurável via variável de ambiente `APP_PROFESSOR_DEMO_SENHA`)
