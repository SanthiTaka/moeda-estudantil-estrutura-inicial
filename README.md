# 🪙 Sistema de Moeda Estudantil

**Projeto acadêmico de Engenharia de Software — PUC Minas**  
**Disciplina:** Laboratório de Desenvolvimento de Software / Projeto de Software  
**Entregas contempladas:** Release 01 (`Lab03S01` a `Lab03S03`), Release 02 (`Lab04S01` e `Lab04S02`) e Release 03 (`Lab05S01`)

## Integrantes / Equipe

* **Aluno:** Pedro Augusto Periceles
* **Aluno:** Santhiago Takaesu
* **Orientadora / Professora:** Milena Menezes Adão

## 🌐 Acesse o sistema online

| | Link |
| --- | --- |
| **Aplicação (Front-end — Vercel)** | **https://moeda-estudantil-estrutura-inicial-pi.vercel.app/** |
| **API (Back-end — Render)** | https://moeda-estudantil-api-santhi.onrender.com |
| **Repositório** | https://github.com/SanthiTaka/moeda-estudantil-estrutura-inicial |

### 🔑 Contas de teste

| Perfil | Login | Senha |
| --- | --- | --- |
| Administrador | `admindemo` | `AdminDemo123!` |
| Professor | `professordemo` | `MinhaSenha123!` |
| Aluno | `alunodemo` | `AlunoDemo123!` |
| Empresa parceira | `empresademo` | `EmpresaDemo123!` |

Também é possível criar novos alunos e empresas pelos botões **Cadastrar Aluno** e **Cadastrar Empresa** na tela de login (é exigido CPF/CNPJ válido).

**Sugestão de roteiro de teste:**

1. Entre como **empresa** e cadastre uma vantagem.
2. Entre como **professor** e envie moedas para o `alunodemo`.
3. Entre como **aluno**, confira o extrato e resgate a vantagem para gerar o cupom.

> ⏳ **Atenção:** o back-end roda no plano gratuito do Render, que hiberna após ~15 minutos sem uso. O primeiro acesso pode levar até 1 minuto — se o login falhar logo de início, aguarde e tente novamente.
> O banco de dados (H2) é reiniciado a cada reinício do servidor: cadastros feitos durante os testes podem ser apagados, mas as três contas acima são recriadas automaticamente.

## 📖 Sobre o projeto

O **Sistema de Moeda Estudantil** é uma aplicação web desenvolvida em arquitetura **MVC** que estimula o reconhecimento do mérito estudantil por meio de uma moeda virtual. Professores recebem uma cota cumulativa de **1.000 moedas a cada semestre** e podem distribuí-las aos alunos mediante justificativa aberta obrigatória. Os alunos recebem notificações por e-mail, consultam seu extrato e trocam suas moedas por vantagens (descontos e produtos) cadastradas por empresas parceiras, gerando um cupom com código único enviado por e-mail tanto ao aluno quanto à empresa parceira para conferência.

O projeto foi desenvolvido em **Java 21 e Spring Boot 4.1.2**, com interface em **HTML5, CSS3 e JavaScript**, banco **H2** e persistência por **Spring Data JPA / Hibernate**, preparado para implantação em nuvem com **Vercel** (Front-end / Proxy) e **Render** (Back-end Docker / Spring Boot).

> **Escopo:** protótipo acadêmico. O envio de e-mails é **simulado no log por padrão** (`app.email.enabled=false`); o envio real via SMTP pode ser habilitado por variáveis de ambiente.

## 🧭 Sumário

- [Acesse o sistema online](#-acesse-o-sistema-online)
- [Objetivos](#-objetivos)
- [Perfis de acesso](#-perfis-de-acesso)
- [Funcionalidades](#-funcionalidades)
- [Tecnologias](#-tecnologias)
- [Arquitetura MVC](#-arquitetura-mvc)
- [Modelo de dados e persistência](#-modelo-de-dados-e-persistência)
- [Release 03 — Padrões de Projeto (Lab05S01)](#-release-03--padrões-de-projeto-lab05s01)
- [Diagramas UML (Release 01 e Release 02)](#-diagramas-uml-release-01-e-release-02)
- [Como executar localmente](#-como-executar-localmente)
- [Implantação na Nuvem (Vercel e Render — Lab04S02)](#-implantação-na-nuvem-vercel-e-render--lab04s02)
- [Configuração de e-mail](#-configuração-de-e-mail)
- [Rotas da API](#-rotas-da-api)
- [Testes](#-testes)
- [Demonstração do fluxo](#-demonstração-do-fluxo)
- [Estrutura do projeto](#-estrutura-do-projeto)
- [Regras de negócio e segurança](#-regras-de-negócio-e-segurança)
- [Entregas acadêmicas](#-entregas-acadêmicas)

## 🎯 Objetivos

- Incentivar o reconhecimento do mérito estudantil por professores.
- Controlar a concessão semestral, a transferência e o uso de moedas estudantis.
- Disponibilizar saldo e extrato detalhado das movimentações para professores e alunos.
- Permitir que empresas parceiras publiquem e gerenciem vantagens com descrição, foto e custo em moedas.
- Permitir resgates com desconto automático de saldo e emissão de cupons com código único de conferência.
- Notificar alunos e empresas parceiras por e-mail a cada operação relevante.
- Demonstrar o alinhamento completo entre a modelagem UML (Casos de Uso, Classes, Componentes, ER, Sequência, Visão Geral de Interação e Implantação) e a implementação em arquitetura MVC.

## 👥 Perfis de acesso

| Perfil | Responsabilidades |
| --- | --- |
| **Aluno** | Criar e gerenciar conta, consultar saldo e extrato, receber moedas, consultar catálogo de vantagens, resgatar benefícios e visualizar seus cupons. |
| **Professor** | Acessar conta pré-cadastrada vinculada a uma instituição e departamento, receber cota semestral cumulativa de 1.000 moedas, consultar saldo/extrato e enviar moedas a alunos com motivo obrigatório. |
| **Empresa parceira** | Criar e gerenciar conta, administrar suas vantagens (descrição, foto e custo) e conferir os cupons de resgate gerados para suas vantagens. |

## ✅ Funcionalidades

### Cadastros e autenticação

- CRUD completo de alunos e empresas parceiras, com autorização por perfil e verificação de propriedade na camada de serviço (`AlunoService` e `EmpresaParceiraService`).
- Instituições participantes e professor de demonstração pré-cadastrados automaticamente na inicialização (`DadosIniciaisConfig` e `ProfessorDemoConfig` / `ProfessorService`).
- Validação dos dígitos verificadores de CPF e CNPJ (numérico e alfanumérico).
- Verificação de unicidade de CPF, RG, CNPJ, e-mail e login.
- Senhas armazenadas com **hash BCrypt**.
- Autenticação real por login e senha com **sessão HTTP**, proteção **CSRF** e suporte a **CORS**.

### Moedas e extratos

- Conta individual de moedas para alunos e professores (`Conta` vinculada a `Usuario` com controle de concorrência otimista `@Version` e bloqueio pessimista `PESSIMISTIC_WRITE`).
- Crédito automático de **1.000 moedas por professor a cada semestre**, acumulável ao saldo corrente e com controle por `periodoSemestre` para impedir duplicidade no mesmo semestre.
- Transferência de moedas de professor para aluno com saldo suficiente, valor positivo, motivo obrigatório e identificador único de operação (`operacaoId`).
- Consulta de saldo e extrato de transações (`CREDITO_SEMESTRAL`, `ENVIO`, `RECEBIMENTO`, `RESGATE`).

### Vantagens e resgates

- CRUD de vantagens pela empresa parceira proprietária (descrição, URL HTTPS da foto do produto e custo em moedas).
- Catálogo de vantagens disponível para consulta pelos alunos.
- Proteção contra alteração ou exclusão de vantagens que já possuem resgates vinculados.
- Resgate de vantagem com desconto imediato do saldo do aluno, geração de cupom único (`MDE-<UUID>`) e registro no extrato.
- Consulta de cupons resgatados pelo aluno (`GET /api/resgates/me`) e conferência de cupons pela empresa parceira (`GET /api/resgates/empresa`).

### Notificações

- Persistência de notificações tipadas (`TipoNotificacao`: `RECEBIMENTO_MOEDAS`, `CUPOM_RESGATE`, `CONFERENCIA_EMPRESA`).
- Disparo de e-mails **após o commit** da transação (`@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`):
  - E-mail ao aluno ao receber moedas de um professor.
  - E-mail ao aluno com o cupom gerado no resgate de vantagem.
  - E-mail à empresa parceira com o mesmo código de cupom para conferência presencial.

## 🧰 Tecnologias

| Camada / finalidade | Tecnologia |
| --- | --- |
| Linguagem | Java 21 |
| Framework backend | Spring Boot 4.1.2 |
| API REST e MVC | Spring Web MVC |
| Autenticação e autorização | Spring Security (Sessão HTTP, BCrypt, CSRF, CORS) |
| Validação de entrada | Jakarta Bean Validation |
| Persistência e ORM | Spring Data JPA e Hibernate |
| Banco de dados | H2 Database (arquivo local / container e em memória nos testes) |
| Interface gráfica (View) | HTML5, CSS3 e JavaScript (Fetch API) |
| Agendamento | Spring Scheduling (`@Scheduled` + `ApplicationReadyEvent`) |
| Notificações por e-mail | Spring Mail / `JavaMailSender` (com modo simulado padrão) |
| Implantação na nuvem | Docker, Render (Back-end) e Vercel (Front-end / Edge Proxy) |
| Testes automatizados | JUnit 5, Spring Boot Test, MockMvc e Mockito |

## 🏗️ Arquitetura MVC

A aplicação segue o padrão **MVC** aliado à organização em camadas:

- **View (`src/main/resources/static`):** interface web SPA (`index.html`, `css/style.css`, `js/app.js`) que consome a API REST.
- **Controller (`controller/`):** endpoints REST (`AutenticacaoController`, `AlunoController`, `EmpresaParceiraController`, `InstituicaoController`, `MoedaController`, `ExtratoController`, `VantagemController`, `ResgateController`).
- **Model — Service (`model/service/`):** regras de negócio, validações de domínio e controle transacional (`AlunoService`, `EmpresaParceiraService`, `ProfessorService`, `InstituicaoService`, `AutenticacaoService`, `MoedaService`, `ContaService`, `CreditoSemestralService`, `ExtratoService`, `VantagemService`, `ResgateService`, `NotificacaoService`).
- **Model — Repository (`model/repository/`):** interfaces Spring Data JPA para acesso ao banco de dados.
- **Model — Entity (`model/entity/`):** entidades JPA (`Usuario`, `Aluno`, `Professor`, `EmpresaParceira`, `Instituicao`, `Conta`, `Transacao`, `Vantagem`, `Resgate`, `Notificacao`).
- **Infraestrutura (`infrastructure/` e `config/`):** segurança (`SecurityConfig`), carga inicial (`DadosIniciaisConfig`, `ProfessorDemoConfig`), agendamento semestral (`CreditoSemestralJob`) e envio de e-mails (`EmailGatewayPadrao`, `NotificacaoEmailListener`, `CupomResgatadoEmailListener`).

```mermaid
flowchart TD
    U["Usuário no Navegador"] --> V["View: HTML5, CSS3 e JavaScript (Vercel / Static)"]
    V -->|"HTTPS / JSON (Sessão + CSRF)"| C["Controllers REST (Render / Spring Boot)"]
    C --> S["Services / Regras de Negócio"]
    S --> R["Repositories Spring Data JPA"]
    R --> H[("Banco de Dados H2")]
    S --> E["Eventos Transacionais (AFTER_COMMIT)"]
    E --> M["EmailGateway / SMTP ou Simulação"]
```

## 🗃️ Modelo de dados e persistência

| Entidade | Tabela | Papel e atributos principais |
| --- | --- | --- |
| `Usuario` | `usuarios` | Classe base abstrata (`JOINED`): `id`, `nome`, `email`, `login`, `senhaHash`. |
| `Aluno` | `alunos` | Subclasse de `Usuario`: `cpf`, `rg`, `endereco`, `curso`, `instituicao`. |
| `Professor` | `professores` | Subclasse de `Usuario`: `cpf`, `departamento`, `instituicao`. |
| `EmpresaParceira` | `empresas` | Subclasse de `Usuario`: `cnpj`. |
| `Instituicao` | `instituicoes` | Instituição de ensino pré-cadastrada: `id`, `nome`. |
| `Conta` | `contas` | Carteira de moedas de aluno ou professor: `id`, `usuario`, `saldo`, `versao` (`@Version`). |
| `Transacao` | `transacoes` | Histórico financeiro: `id`, `conta`, `valor`, `tipo`, `motivo`, `data`, `periodoSemestre`, `operacaoId`. |
| `Vantagem` | `vantagens` | Benefício oferecido por empresa: `id`, `empresa`, `descricao`, `foto`, `custoMoedas`. |
| `Resgate` | `resgates` | Cupom emitido ao aluno: `id`, `aluno`, `vantagem`, `codigoCupom`, `data`. |
| `Notificacao` | `notificacoes` | Registro de notificação enviada ao usuário: `id`, `usuario`, `mensagem`, `tipo`. |

## 🧩 Release 03 — Padrões de Projeto (Lab05S01)

O grupo implementou duas das funcionalidades propostas, cada uma com um padrão GoF e os princípios GRASP que orientaram as responsabilidades. A documentação completa (problema, responsabilidades, justificativas e integração com a arquitetura) está em **[`docs/Lab05S01 - Padroes de Projeto.md`](docs/Lab05S01%20-%20Padroes%20de%20Projeto.md)**.

| Funcionalidade | Padrão GoF | O que mudou no sistema |
| --- | --- | --- |
| **2.1 Gerenciamento centralizado das configurações** | **Singleton** (`ConfiguracaoSistema`) | Cota semestral, validade do cupom, custo máximo de vantagem, limite por envio e percentual de estorno passam a ser lidos de uma instância única. Novo perfil **ADMIN** (`admindemo`) altera os valores pela tela *Configurações do sistema*. |
| **2.3 Controle do ciclo de vida dos resgates** | **State** (`EstadoResgate` + 5 estados) | O resgate passa por **Solicitado → Aguardando utilização → Confirmado / Cancelado / Expirado**. A empresa confirma o uso, aluno ou empresa cancelam com estorno, e o cupom expira automaticamente. Transições inválidas retornam HTTP 409. |

**Diagramas do Lab05S01** (pasta [`moeda-estudantil-starter/Diagramas/`](moeda-estudantil-starter/Diagramas/)):

1. **Diagrama de Estados — Resgate (State):** [`.png`](moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Estados%20-%20Resgate.png) | [`.puml`](moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Estados%20-%20Resgate.puml)
2. **Diagrama de Estados — Configuração (Singleton):** [`.png`](moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Estados%20-%20Configuracao.png) | [`.puml`](moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Estados%20-%20Configuracao.puml)
3. **Diagrama de Visão Geral — Ciclo de vida do resgate:** [`.png`](moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Visao%20Geral%20-%20Resgate.png) | [`.puml`](moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Visao%20Geral%20-%20Resgate.puml)
4. **Diagrama de Visão Geral — Configurações:** [`.png`](moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Visao%20Geral%20-%20Configuracoes.png) | [`.puml`](moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Visao%20Geral%20-%20Configuracoes.puml)
5. **Diagrama de Classes dos padrões (apoio):** [`.png`](moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Classes%20-%20Padroes.png) | [`.puml`](moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Classes%20-%20Padroes.puml)

![Diagrama de Estados do Resgate](moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Estados%20-%20Resgate.png)

**Apresentação final** (pasta [`docs/Apresentacao/`](docs/Apresentacao/)):

- **Slides (PDF):** [`Apresentacao - Sistema de Moeda Estudantil.pdf`](docs/Apresentacao/Apresentacao%20-%20Sistema%20de%20Moeda%20Estudantil.pdf)
- **Guia prático da demonstração ao vivo (PDF):** [`Guia pratico - Demonstracao ao vivo.pdf`](docs/Apresentacao/Guia%20pratico%20-%20Demonstracao%20ao%20vivo.pdf) — contas de teste, roteiro passo a passo (o que clicar, o que deve aparecer) e plano B.
- **Vídeo de demonstração (3 min 33 s, sem áudio):** [`Moeda-Estudantil-Demonstracao.mp4`](docs/Apresentacao/Moeda-Estudantil-Demonstracao.mp4) — administrador altera as configurações (Singleton), empresa cadastra vantagem, professor envia moedas, aluno resgata e cancela com estorno, empresa confirma o cupom (State).

## 📊 Diagramas UML (Release 01 e Release 02)

Todos os diagramas (imagens `.png` e fontes `.puml`) estão atualizados e alinhados com o código-fonte em [`moeda-estudantil-starter/Diagramas/`](moeda-estudantil-starter/Diagramas/):

1. **Diagrama de Casos de Uso (`Lab03S01`):** [`Diagrama Caso de Uso.png`](moeda-estudantil-starter/Diagramas/Diagrama%20Caso%20de%20Uso.png) | [`.puml`](moeda-estudantil-starter/Diagramas/Diagrama%20Caso%20de%20Uso.puml)
2. **Diagrama de Classes (`Lab03S01` / atualizado na Release 02):** [`Diagrama de Classes.png`](moeda-estudantil-starter/Diagramas/Diagrama%20de%20Classes.png) | [`.puml`](moeda-estudantil-starter/Diagramas/Diagrama%20de%20Classes.puml)
3. **Diagrama de Componentes MVC (`Lab03S01`):** [`Diagrama de componentes.png`](moeda-estudantil-starter/Diagramas/Diagrama%20de%20componentes.png) | [`.puml`](moeda-estudantil-starter/Diagramas/Diagrama%20de%20componentes.puml)
4. **Modelo Entidade-Relacionamento — ER (`Lab03S02`):** [`Diagrama ER.png`](moeda-estudantil-starter/Diagramas/Diagrama%20ER.png) | [`.puml`](moeda-estudantil-starter/Diagramas/Diagrama%20ER.puml)
5. **Diagramas de Sequência MVC (`Lab04S01`):** [`Diagrama de sequencia.png`](moeda-estudantil-starter/Diagramas/Diagrama%20de%20sequencia.png) | [`.puml`](moeda-estudantil-starter/Diagramas/Diagrama%20de%20sequencia.puml)
6. **Diagrama de Visão Geral de Interação UML (`Lab04S01`):** [`Diagrama de visao geral.png`](moeda-estudantil-starter/Diagramas/Diagrama%20de%20visao%20geral.png) | [`.puml`](moeda-estudantil-starter/Diagramas/Diagrama%20de%20visao%20geral.puml)
7. **Diagrama de Implantação (`Lab04S02`):** [`Diagrama de Implantacao.png`](moeda-estudantil-starter/Diagramas/Diagrama%20de%20Implantacao.png) | [`.puml`](moeda-estudantil-starter/Diagramas/Diagrama%20de%20Implantacao.puml)

## 🚀 Como executar localmente

### Pré-requisitos

- **JDK 21** instalado.
- **Maven 3.9+** (ou extensão Java/Maven do VS Code / IntelliJ).

### Passo a passo pelo terminal

```bash
cd moeda-estudantil-starter
mvn clean test
mvn spring-boot:run
```

Acesse no navegador: **http://localhost:8080**

### Professor pré-cadastrado (habilitado por padrão)

Ao iniciar a aplicação, a instituição **PUC Minas** e o professor de demonstração são pré-cadastrados automaticamente (de forma idempotente) e recebem o crédito semestral de **1.000 moedas**:

- **Login:** `professordemo`
- **Senha padrão:** `MinhaSenha123!` (pode ser alterada antes da primeira criação via variável de ambiente `APP_PROFESSOR_DEMO_SENHA`).

### Contas de demonstração para testes

Junto com o professor, um aluno e uma empresa parceira de demonstração também são criados automaticamente (`ContasDemoConfig`), para que qualquer pessoa possa testar os três perfis sem se cadastrar:

| Perfil | Login | Senha |
| --- | --- | --- |
| Administrador | `admindemo` | `AdminDemo123!` |
| Professor | `professordemo` | `MinhaSenha123!` |
| Aluno | `alunodemo` | `AlunoDemo123!` |
| Empresa parceira | `empresademo` | `EmpresaDemo123!` |

As senhas podem ser alteradas pelas variáveis `APP_ADMIN_DEMO_SENHA`, `APP_PROFESSOR_DEMO_SENHA`, `APP_ALUNO_DEMO_SENHA` e `APP_EMPRESA_DEMO_SENHA`.

> Se você já rodou uma versão anterior localmente e a aplicação falhar ao iniciar por causa do banco, apague a pasta `moeda-estudantil-starter/data/` para o H2 recriar as tabelas da Release 03.

## ☁️ Implantação na Nuvem (Vercel e Render — Lab04S02)

O repositório já inclui todos os arquivos necessários para implantar o back-end no **Render** e o front-end na **Vercel**:

- [`Dockerfile`](Dockerfile) e [`moeda-estudantil-starter/Dockerfile`](moeda-estudantil-starter/Dockerfile): build multi-stage Maven + Eclipse Temurin JRE 21.
- [`render.yaml`](render.yaml): Blueprint do Render configurando o serviço web Docker, porta `8080` e variáveis do professor pré-cadastrado.
- [`vercel.json`](vercel.json): configuração da Vercel para servir os arquivos estáticos do front-end (`index.html`, `style.css`, `app.js`) e redirecionar chamadas `/api/*` via proxy (`rewrites`) para o back-end no Render, preservando cookies de sessão e CSRF no mesmo domínio.

### 1. Implantando o Back-end (e interface integrada) no Render

1. Crie um novo **Web Service** no [Render](https://render.com) conectado a este repositório GitHub (ou utilize **New $\rightarrow$ Blueprint** para ler o [`render.yaml`](render.yaml)).
2. Se configurar manualmente:
   - **Runtime:** `Docker`
   - **Root Directory:** `moeda-estudantil-starter` (ou vazio, pois há `Dockerfile` também na raiz)
   - **Environment Variables:**
     - `PORT` = `8080`
     - `APP_PROFESSOR_DEMO_ENABLED` = `true`
     - `APP_PROFESSOR_DEMO_SENHA` = `MinhaSenha123!`
3. Após o deploy, o Render disponibilizará uma URL como `https://moeda-estudantil-api-santhi.onrender.com`.

### 2. Implantando o Front-end na Vercel

1. No arquivo [`vercel.json`](vercel.json), confirme se a URL em `destination` (`https://moeda-estudantil-api-santhi.onrender.com/api/:path*`) corresponde à URL gerada para o seu serviço no Render.
2. Importe o repositório na [Vercel](https://vercel.com) com **Framework Preset: Other** e clique em **Deploy**.
3. A Vercel servirá a interface gráfica globalmente via CDN e encaminhará todas as requisições `/api/*` ao back-end no Render.

## ✉️ Configuração de e-mail

Por padrão, o envio de e-mail roda em modo **simulado** (`app.email.enabled=false`), registrando no console todas as mensagens com o prefixo `[EMAIL SIMULADO]`.

Para habilitar SMTP real, configure as variáveis de ambiente:

```properties
APP_EMAIL_ENABLED=true
MAIL_FROM=seu-email@dominio.com
SPRING_MAIL_HOST=smtp.seuprovedor.com
SPRING_MAIL_PORT=587
SPRING_MAIL_USERNAME=usuario
SPRING_MAIL_PASSWORD=senha
```

## 🌐 Rotas da API

### Autenticação e cadastros

| Método | Rota | Perfil / Descrição |
| --- | --- | --- |
| `GET` | `/api/auth/csrf` | Público: gera cookie `XSRF-TOKEN`. |
| `POST` | `/api/auth/login` | Público: autentica usuário (`login` e `senha`). |
| `POST` | `/api/auth/logout` | Autenticado: encerra a sessão HTTP. |
| `GET` | `/api/auth/me` | Autenticado: retorna ID, nome, login e perfil (`ALUNO`, `PROFESSOR`, `EMPRESA`). |
| `GET` | `/api/instituicoes` | Público: lista instituições pré-cadastradas. |
| `POST` | `/api/alunos` | Público: cadastro de aluno. |
| `GET` / `PUT` / `DELETE` | `/api/alunos/{id}` | `ALUNO`: consulta, atualiza ou exclui o próprio cadastro. |
| `POST` | `/api/empresas` | Público: cadastro de empresa parceira. |
| `GET` / `PUT` / `DELETE` | `/api/empresas/{id}` | `EMPRESA`: consulta, atualiza ou exclui o próprio cadastro. |

### Moedas e extratos

| Método | Rota | Perfil / Descrição |
| --- | --- | --- |
| `GET` | `/api/extratos/me` | `ALUNO` ou `PROFESSOR`: consulta saldo atual e lista de transações. |
| `GET` | `/api/moedas/alunos` | `PROFESSOR`: lista alunos para envio de moedas. |
| `POST` | `/api/moedas/enviar` | `PROFESSOR`: envia moedas a um aluno com motivo obrigatório. |

### Vantagens e resgates

| Método | Rota | Perfil / Descrição |
| --- | --- | --- |
| `GET` | `/api/vantagens` | `ALUNO` ou `EMPRESA`: lista catálogo de vantagens disponíveis. |
| `GET` | `/api/vantagens/minhas` | `EMPRESA`: lista vantagens da própria empresa. |
| `POST` / `PUT` / `DELETE` | `/api/vantagens` e `/api/vantagens/{id}` | `EMPRESA`: cadastra, edita ou exclui vantagem própria (sem resgates). |
| `POST` | `/api/resgates` | `ALUNO`: resgata uma vantagem, desconta saldo e gera código de cupom. |
| `GET` | `/api/resgates/me` | `ALUNO`: lista os cupons resgatados pelo aluno. |
| `GET` | `/api/resgates/empresa` | `EMPRESA`: lista os cupons resgatados nas vantagens da empresa para conferência. |
| `POST` | `/api/resgates/{id}/confirmar` | `EMPRESA` (dona da vantagem): confirma a utilização do cupom (Release 03 — State). |
| `POST` | `/api/resgates/{id}/cancelar` | `ALUNO` (dono) ou `EMPRESA` (dona): cancela o resgate com estorno; motivo opcional (Release 03 — State). |

### Configurações do sistema (Release 03 — Singleton)

| Método | Rota | Perfil / Descrição |
| --- | --- | --- |
| `GET` | `/api/configuracoes` | Autenticado: consulta os parâmetros vigentes e quem os alterou por último. |
| `PUT` | `/api/configuracoes` | `ADMIN`: atualiza cota semestral, validade do cupom, custo máximo de vantagem, limite por envio e percentual de estorno. |

## 🧪 Testes

A suíte automatizada utiliza **JUnit 5**, **MockMvc**, **Mockito** e banco **H2 em memória** (`src/test/resources/application.properties`):

| Classe de teste | Escopo verificado |
| --- | --- |
| `DocumentoValidatorTest` | Validação de CPF numérico e CNPJ numérico/alfanumérico. |
| `MoedaEstudantilApplicationTests` | Inicialização do contexto Spring Boot. |
| `CadastroIntegracaoTest` | CRUDs de aluno e empresa, login dos 3 perfis, bloqueio sem login, CSRF e isolamento entre usuários. |
| `MoedaServiceTest` | Crédito semestral de 1.000 moedas, bloqueio de duplicidade no semestre, envio de moedas e extrato. |
| `NotificacaoServiceTest` | Persistência de notificação com `TipoNotificacao` e publicação de evento. |
| `VantagemIntegracaoTest` | CRUD de vantagens, validação de proprietário, bloqueio para alunos e validação de custo. |
| `ResgateIntegracaoTest` | Resgate com desconto de moedas, falha por saldo insuficiente, consulta de cupons pelo aluno e conferência pela empresa. |

## 🎬 Demonstração do fluxo

1. **Empresa parceira:** criar conta (ou fazer login) e cadastrar uma vantagem de **100 moedas** com descrição e URL HTTPS de imagem.
2. **Professor (`professordemo` / `MinhaSenha123!`):** fazer login, conferir o saldo inicial de **1.000 moedas** do crédito semestral e transferir **150 moedas** para o aluno com um motivo de reconhecimento.
3. **Aluno:** fazer login, visualizar o saldo de **150 moedas** no extrato e resgatar a vantagem de **100 moedas**.
4. **Aluno:** verificar o saldo atualizado (**50 moedas**), o débito no extrato e o código do cupom (`MDE-...`) em **Meus cupons**.
5. **Empresa parceira:** acessar a seção **Cupons para conferência** (e o log de e-mail) para conferir o código do cupom emitido ao aluno.

## 📁 Estrutura do projeto

```text
moeda-estudantil-estrutura-inicial/
├── Dockerfile                        # Build Docker multi-stage na raiz
├── render.yaml                       # Blueprint de implantação no Render
├── vercel.json                       # Configuração de implantação e proxy na Vercel
├── README.md                         # Documentação completa do projeto
└── moeda-estudantil-starter/
    ├── Dockerfile                    # Build Docker multi-stage do módulo Maven
    ├── pom.xml
    ├── Diagramas/                    # Diagramas UML (.png e .puml) da Release 01 e 02
    └── src/
        ├── main/
        │   ├── java/br/edu/pucminas/moedaestudantil/
        │   │   ├── config/           # SecurityConfig, DadosIniciaisConfig, ProfessorDemoConfig
        │   │   ├── controller/       # Endpoints REST (MVC Controller)
        │   │   ├── dto/              # Records de Request e Response
        │   │   ├── exception/        # GlobalExceptionHandler e exceções de domínio
        │   │   ├── infrastructure/   # EmailGateway, EventListeners e CreditoSemestralJob
        │   │   └── model/            # Entidades JPA, Enums, Repositories, Services e Validação
        │   └── resources/
        │       ├── application.properties
        │       └── static/           # Interface gráfica MVC View (index.html, style.css, app.js)
        └── test/
            ├── java/br/edu/pucminas/moedaestudantil/
            └── resources/application.properties
```

## 🔒 Regras de negócio e segurança

- Autorização estrita por perfil (`ROLE_ALUNO`, `ROLE_PROFESSOR`, `ROLE_EMPRESA`, `ROLE_ADMIN`) e verificação de titularidade na camada `Service`.
- Regras globais (cota, validade do cupom, limites e estorno) lidas de uma instância única (`ConfiguracaoSistema`), alterável somente pelo perfil `ADMIN`.
- Ciclo de vida do resgate controlado pelo padrão State: transições não permitidas são recusadas com HTTP 409, e o estorno gera uma transação `ESTORNO_RESGATE` sem apagar o resgate original.
- Contas bloqueadas com `PESSIMISTIC_WRITE` em ordem determinística de IDs durante transferências para evitar *deadlocks* e condições de corrida.
- E-mails disparados exclusivamente na fase `AFTER_COMMIT`, garantindo que falhas externas de SMTP não desfaçam transações financeiras já confirmadas.

## 🎓 Entregas acadêmicas

| Release / Etapa | Entregas realizadas |
| --- | --- |
| **Release 01 — Lab03S01** | Histórias de usuário, Diagrama de Casos de Uso, Diagrama de Classes e Diagrama de Componentes. |
| **Release 01 — Lab03S02** | Modelo ER, persistência JPA/Hibernate e versão inicial dos CRUDs de aluno e empresa parceira. |
| **Release 01 — Lab03S03** | Versão final dos CRUDs, arquitetura MVC e apresentação da camada de persistência. |
| **Release 02 — Lab04S01** | Diagramas de Sequência MVC, Diagrama de Visão Geral de Interação UML e implementação dos casos de uso restantes (moedas, crédito semestral, extrato, vantagens, resgates, cupons e notificações por e-mail). |
| **Release 02 — Lab04S02** | Diagrama de Implantação UML, interface gráfica completa e configuração de implantação na nuvem (Vercel e Render). |
| **Release 03 — Lab05S01** | Seleção das funcionalidades 2.1 (Singleton) e 2.3 (State), justificativa dos padrões GoF e GRASP, Diagramas de Estados e de Visão Geral, implementação completa e testes automatizados. |

---

**Projeto acadêmico desenvolvido para o curso de Engenharia de Software — PUC Minas.**
