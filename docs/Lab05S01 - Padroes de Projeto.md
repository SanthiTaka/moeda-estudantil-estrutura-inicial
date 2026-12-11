# Lab05S01 — Release 03: Padrões de Projeto

**Sistema de Moeda Estudantil · Laboratório de Desenvolvimento de Software · PUC Minas · 2026/2**
**Equipe:** Pedro Augusto Periceles e Santhiago Takaesu · **Professora:** Milena Menezes Adão

---

## 1. Funcionalidades escolhidas

Entre as seis opções do enunciado, o grupo escolheu duas que se complementam:

| # | Funcionalidade | Padrão GoF | Principais princípios GRASP |
|---|---|---|---|
| **2.1** | Gerenciamento centralizado das configurações do sistema | **Singleton** | Pure Fabrication, Information Expert, Controller, Low Coupling, Protected Variations |
| **2.3** | Controle do ciclo de vida dos resgates | **State** | Polymorphism, Information Expert, Controller, Pure Fabrication, Indirection / Protected Variations |

**Por que estas duas:** o ciclo de vida do resgate precisa de regras configuráveis, como o prazo de validade do cupom e o percentual devolvido ao cancelar. Essas regras são exatamente o que o componente de configurações centraliza. Os estados do resgate não são gerenciados pelo Spring, e mesmo assim leem esses valores pela instância única do Singleton. Assim, a Release 03 mostra os dois padrões trabalhando juntos, e não como exemplos isolados.

> O enunciado pede um padrão **GoF** para cada funcionalidade (seção 2) e a justificativa dos padrões **GRASP** (seção 3.1). Por isso, cada funcionalidade abaixo apresenta o padrão GoF escolhido e os princípios GRASP que orientaram a distribuição de responsabilidades.

---

## 2. Funcionalidade 2.1 — Configurações centralizadas (Singleton)

### 2.1 Problema identificado

Até a Release 02, as regras globais estavam espalhadas pelo código:

- a cota de **1.000 moedas** era uma constante privada (`COTA`) dentro de `CreditoSemestralService`;
- não havia prazo de validade de cupom, limite geral de custo das vantagens nem limite por envio de moedas;
- para mudar qualquer valor era preciso alterar o código e fazer um novo deploy.

Se cada módulo guardasse sua própria cópia desses valores (constantes, campos `@Value` ou objetos de configuração criados com `new`), uma alteração poderia chegar a um módulo e não chegar a outro. Por exemplo, o crédito semestral poderia usar um valor novo enquanto outra parte do sistema continuasse com o antigo. Esse é o **desafio de projeto** do enunciado: garantir que todos os módulos compartilhem **uma única instância** com os mesmos valores.

### 2.2 Configurações administradas

| Parâmetro (`ChaveConfiguracao`) | Padrão | Faixa | Quem usa |
|---|---|---|---|
| `MOEDAS_POR_SEMESTRE` | 1000 | 1 a 100000 | `CreditoSemestralService` |
| `VALIDADE_CUPOM_DIAS` | 30 | 1 a 365 | `EstadoSolicitado` (emissão do cupom) |
| `CUSTO_MAXIMO_VANTAGEM` (limite geral de benefícios) | 10000 | 1 a 1000000 | `VantagemService` |
| `LIMITE_ENVIO_POR_TRANSACAO` (regra de utilização das moedas) | 1000 | 1 a 100000 | `MoedaService` |
| `PERCENTUAL_ESTORNO_CANCELAMENTO` (regra de utilização das moedas) | 100 | 0 a 100 | `EstadoAguardandoUtilizacao` (cancelamento) |

Os valores padrão reproduzem exatamente o comportamento das Releases 01 e 02, então nenhuma regra antiga muda sem uma decisão do administrador.

### 2.3 Responsabilidades envolvidas

| Classe | Camada | Responsabilidade |
|---|---|---|
| `ConfiguracaoSistema` | Model | **Singleton.** Guarda os parâmetros vigentes e é o único ponto de acesso a eles (`getInstancia()`). |
| `ParametrosSistema` (record) | Model | Conjunto **imutável** de parâmetros. Valida as faixas no construtor e calcula o estorno (`calcularEstorno`). |
| `ChaveConfiguracao` | Model | Identifica cada parâmetro e serve de chave na persistência. |
| `ConfiguracaoService` | Model (serviço) | Caso de uso: carrega os valores na inicialização, verifica se o usuário é administrador, persiste e publica os novos valores no Singleton. |
| `ConfiguracaoController` | Controller | `GET /api/configuracoes` (qualquer usuário autenticado) e `PUT /api/configuracoes` (somente ADMIN). |
| `ParametroConfiguracao` + repositório | Model (persistência) | Tabela `parametros_configuracao`, com valor, autor e data da última alteração. |
| `Administrador` | Model (entidade) | Novo perfil `ADMIN`, o único autorizado a alterar as configurações. |
| `ConfiguracaoInicialConfig` | Config | Carrega as configurações persistidas antes de qualquer outra carga (`@Order(0)`). |

### 2.4 Padrão GoF escolhido: Singleton

**Implementação** (`model/configuracao/ConfiguracaoSistema.java`):

```java
public final class ConfiguracaoSistema {
    private final AtomicReference<Snapshot> atual = ...;      // valores vigentes

    private ConfiguracaoSistema() {                           // ninguém mais instancia
        if (Holder.INSTANCIA != null) throw new IllegalStateException(...); // bloqueia reflexão
    }
    private static final class Holder {                       // initialization-on-demand holder
        private static final ConfiguracaoSistema INSTANCIA = new ConfiguracaoSistema();
    }
    public static ConfiguracaoSistema getInstancia() { return Holder.INSTANCIA; }

    public ParametrosSistema getParametros() { ... }           // leitura: qualquer módulo
    void definir(ParametrosSistema p, String autor, LocalDateTime em) { ... } // escrita: só o pacote
}
```

**Justificativa técnica:**

1. **Uma única instância garantida pela linguagem.** O construtor privado impede `new`. O idioma *Initialization-on-demand holder* faz a JVM criar a instância uma única vez, de forma *lazy* e *thread-safe*, sem `synchronized` em cada leitura. Uma tentativa de criar outra instância por reflexão lança exceção, e isso está coberto por teste.
2. **Consistência entre módulos.** Como só existe um objeto, uma alteração feita pelo administrador é vista imediatamente por `CreditoSemestralService`, `MoedaService`, `VantagemService` e pelos estados do resgate.
3. **Consistência durante a atualização.** Os valores ficam num `record` imutável (`ParametrosSistema`) trocado de uma só vez com `AtomicReference`. Nenhum módulo lê uma mistura de valores antigos e novos.
4. **Acesso a partir de objetos fora do Spring.** Os estados do padrão State são objetos Java comuns, compartilhados por todos os resgates. Eles leem a validade do cupom e o percentual de estorno com `ConfiguracaoSistema.getInstancia()`, sem precisar de injeção de dependência.
5. **Permissões respeitadas.** A leitura é pública. A escrita (`definir`) é visível apenas no pacote `model.configuracao`, ou seja, só o `ConfiguracaoService` altera os valores, depois de verificar o perfil ADMIN, validar e persistir.

**Alternativas consideradas:**

- *Apenas um bean `@Service` do Spring (escopo singleton).* Também teria uma instância por contexto, mas não é acessível a objetos que o Spring não gerencia (os estados), e a unicidade dependeria do container, não do projeto da classe.
- *Constantes ou `@Value` em cada serviço.* Exigem redeploy para mudar e espalham cópias dos valores, que é justamente o problema a resolver.

### 2.5 Princípios GRASP aplicados

| Princípio | Onde aparece |
|---|---|
| **Pure Fabrication** | `ConfiguracaoSistema` não representa um conceito do domínio. É uma classe criada para concentrar uma responsabilidade técnica (fornecer configurações) e manter o domínio coeso. |
| **Information Expert** | `ParametrosSistema` tem os dados, então é ele que valida as faixas e calcula o estorno (`calcularEstorno`). |
| **Controller** | `ConfiguracaoController` recebe o evento do sistema e `ConfiguracaoService` coordena o caso de uso (permissão, validação, persistência e publicação). |
| **Low Coupling** | Os módulos dependem só de `getInstancia().getXxx()`. Não conhecem banco, repositório nem regras de permissão. |
| **High Cohesion** | Cada classe tem um papel: guardar (`ConfiguracaoSistema`), validar (`ParametrosSistema`), orquestrar (`ConfiguracaoService`) e persistir (`ParametroConfiguracao`). |
| **Protected Variations** | A origem dos valores (padrão, banco ou outra fonte no futuro) pode mudar sem afetar os módulos consumidores, que veem apenas a interface estável do Singleton. |

### 2.6 Integração com a arquitetura existente

- **Controller:** novo `ConfiguracaoController` (`/api/configuracoes`).
- **Model:** novo pacote `model.configuracao`. Na entidade, o perfil `Administrador` (herança `JOINED`, como os outros perfis) e a entidade `ParametroConfiguracao`.
- **Segurança (`SecurityConfig`):** `GET /api/configuracoes` exige autenticação e `PUT` exige `ROLE_ADMIN`. `AutenticacaoService` passou a reconhecer o perfil `ADMIN`.
- **Módulos alterados para ler do Singleton:** `CreditoSemestralService` (cota semestral), `MoedaService` (limite por envio), `VantagemService` (custo máximo) e os estados do resgate (validade e estorno).
- **View (SPA):** painel **Configurações do sistema**, editável pelo administrador e somente leitura para os outros perfis. O formulário de envio de moedas e o de vantagens mostram os limites vigentes.
- **Dados de demonstração:** `ContasDemoConfig` cria o administrador `admindemo` (senha em `APP_ADMIN_DEMO_SENHA`).

> Observação: o crédito semestral é idempotente por semestre. Uma nova cota vale para os créditos ainda não feitos (novos professores ou o próximo semestre).

### 2.7 Diagramas

- **Diagrama de Estados** da instância única de `ConfiguracaoSistema`: [`Lab05 - Diagrama de Estados - Configuracao.png`](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Estados%20-%20Configuracao.png) ([`.puml`](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Estados%20-%20Configuracao.puml))
- **Diagrama de Visão Geral de Interação:** [`Lab05 - Diagrama de Visao Geral - Configuracoes.png`](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Visao%20Geral%20-%20Configuracoes.png) ([`.puml`](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Visao%20Geral%20-%20Configuracoes.puml))

![Estados da configuração](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Estados%20-%20Configuracao.png)

---

## 3. Funcionalidade 2.3 — Ciclo de vida dos resgates (State)

### 3.1 Problema identificado

Na Release 02, um resgate era apenas um registro com código de cupom: ele não tinha situação. A empresa não conseguia confirmar que o cupom foi usado, o aluno não conseguia cancelar e o cupom nunca expirava.

Implementar essas regras com um campo `status` e `if/switch` em cada operação faria cada método (`confirmar`, `cancelar`, `expirar`, ...) repetir verificações como "se está confirmado não pode cancelar; se está expirado não pode confirmar; se o prazo venceu...". Cada novo estado obrigaria a mexer em todos esses blocos. Esse é o **desafio de projeto** do enunciado: organizar comportamentos e transições **sem condicionais extensas**.

### 3.2 Estados e transições

| Estado atual ↓ / Evento → | `emitirCupom()` | `confirmarUtilizacao()` | `cancelar()` | `expirar()` |
|---|---|---|---|---|
| **Solicitado** | → Aguardando utilização | ✗ 409 | → Cancelado (estorno integral) | ✗ 409 |
| **Aguardando utilização** | ✗ 409 | → Confirmado *(prazo válido)* / → Expirado + 409 *(prazo vencido)* | → Cancelado (estorno = custo × percentual) / → Expirado + 409 *(prazo vencido)* | → Expirado *(prazo vencido)* |
| **Confirmado** | ✗ 409 | ✗ 409 "Este cupom já foi utilizado." | ✗ 409 "Um resgate confirmado não pode ser cancelado." | ✗ 409 |
| **Cancelado** | ✗ 409 | ✗ 409 | ✗ 409 | ✗ 409 |
| **Expirado** | ✗ 409 | ✗ 409 "Este cupom expirou em …" | ✗ 409 | ✗ 409 |

Ações executadas em cada transição:

- **Solicitado → Aguardando utilização:** gera o código `MDE-*`, define `dataExpiracao = agora + validadeCupomDias` (lida do Singleton) e envia o cupom (notificações e e-mail).
- **→ Confirmado:** registra a data de utilização e notifica aluno e empresa.
- **→ Cancelado:** estorna as moedas com uma transação `ESTORNO_RESGATE` no extrato, registra motivo e valor estornado e notifica.
- **→ Expirado:** registra a expiração e notifica. Não há estorno.

Nenhuma transição volta para **Solicitado**, então um resgate confirmado "não poderá simplesmente retornar ao estado de solicitado", como exige o enunciado.

### 3.3 Responsabilidades envolvidas

| Classe | Papel no padrão | Responsabilidade |
|---|---|---|
| `Resgate` | **Context** | Guarda os dados (status, validade, estorno) e **delega** cada operação ao estado atual (`getEstado()`). |
| `EstadoResgate` | **State** (interface) | Define as operações do ciclo de vida e as consultas `permiteConfirmacao()` / `permiteCancelamento()`. |
| `EstadoResgateBase` | State abstrato | Comportamento padrão: toda transição é proibida (`TransicaoResgateInvalidaException`). |
| `EstadoSolicitado`, `EstadoAguardandoUtilizacao`, `EstadoConfirmado`, `EstadoCancelado`, `EstadoExpirado` | **ConcreteState** | Cada um sobrescreve só as transições que aceita e executa as ações correspondentes. |
| `EstadosResgate` | Registro | Associa cada `StatusResgate` à instância (única e sem estado próprio) do estado concreto. |
| `AcoesResgate` / `AcoesResgateServico` | Porta / implementação | Ações de infraestrutura usadas nas transições: gerar código, estornar moedas, notificar. |
| `ResgateService` | Controller (GRASP) | Localiza o resgate, verifica quem pode agir (aluno dono ou empresa dona) e dispara a operação. |
| `ExpiracaoResgatesJob` | Agendador | A cada 10 minutos (e na inicialização) expira os cupons vencidos. |
| `TransicaoResgateInvalidaException` | Exceção | Transformada em **HTTP 409 Conflict** pelo `GlobalExceptionHandler`. |

### 3.4 Padrão GoF escolhido: State

```java
// Context
public class Resgate {
    public void confirmarUtilizacao(AcoesResgate acoes) { getEstado().confirmarUtilizacao(this, acoes); }
    public void cancelar(String motivo, AcoesResgate acoes) { getEstado().cancelar(this, motivo, acoes); }
    ...
}

// ConcreteState
public class EstadoAguardandoUtilizacao extends EstadoResgateBase {
    public void confirmarUtilizacao(Resgate r, AcoesResgate acoes) {
        if (r.prazoVencido(acoes.agora())) { expirar(r, acoes); r.confirmarUtilizacao(acoes); return; }
        r.setDataFinalizacao(acoes.agora());
        r.transitarPara(StatusResgate.CONFIRMADO);
        acoes.notificarConfirmacao(r);
    }
}
```

**Justificativa técnica:**

1. **Fim das condicionais sobre o status.** O `ResgateService` não tem nenhum `if (status == ...)`. Cada classe de estado responde por si, e as transições proibidas caem no comportamento padrão de `EstadoResgateBase`.
2. **Regras perto do estado a que pertencem.** A regra "confirmar só dentro do prazo" está em `EstadoAguardandoUtilizacao`, e a mensagem "um resgate confirmado não pode ser cancelado" está em `EstadoConfirmado`. Isso facilita ler, testar e mudar.
3. **Extensível (aberto/fechado).** Um novo estado, como "Em análise", exige uma classe nova e o seu registro em `EstadosResgate`, sem reescrever os estados existentes.
4. **Ações de cada transição encapsuladas.** As ações ficam no próprio estado (gerar código, estornar, notificar), como pede o enunciado ("executar as ações correspondentes a cada transição").
5. **Persistência simples.** O banco guarda só o `status` (enum). Como os estados não têm dados próprios, uma única instância de cada um é compartilhada (abordagem *flyweight*), sem custo por resgate.
6. **Testável sem banco.** Os estados dependem da interface `AcoesResgate`. Os testes unitários usam uma implementação falsa e verificam todas as transições sem Spring nem banco de dados.

**Detalhe de consistência:** quando a empresa tenta confirmar um cupom vencido, o estado primeiro registra a expiração e depois delega ao novo estado, que recusa a operação. O serviço usa `@Transactional(noRollbackFor = TransicaoResgateInvalidaException.class)`, então a expiração fica gravada mesmo com a resposta 409.

### 3.5 Princípios GRASP aplicados

| Princípio | Onde aparece |
|---|---|
| **Polymorphism** | Princípio central: o comportamento que varia conforme o estado fica em subclasses polimórficas, e não em `if/switch`. |
| **Information Expert** | `Resgate` conhece suas datas (`prazoVencido`, `getCustoMoedasPago`), e cada estado conhece as regras da sua situação. |
| **Controller** | `ResgateController` recebe as requisições e `ResgateService` coordena o caso de uso (localizar, autorizar e disparar a transição). |
| **Creator** | `ResgateService` cria o `Resgate`, porque tem os dados de inicialização (aluno, vantagem e custo pago). |
| **Pure Fabrication** | `AcoesResgateServico` concentra o acesso a contas, transações e notificações, que não pertence a nenhuma classe do domínio. |
| **Indirection / Protected Variations** | Os estados dependem da interface `AcoesResgate`. Trocar o envio de e-mail ou a forma de estornar não afeta as classes de estado. |
| **Low Coupling / High Cohesion** | Cada estado é pequeno e trata apenas da sua situação. O serviço não conhece as regras de transição. |

### 3.6 Integração com a arquitetura existente

- **Model:** `Resgate` ganhou `status`, `custoMoedas` (valor pago), `dataExpiracao`, `dataFinalizacao`, `motivoCancelamento` e `moedasEstornadas`. Também foram criados o pacote `model.state`, o enum `StatusResgate` e os novos tipos `ESTORNO_RESGATE` (transação) e `RESGATE_CONFIRMADO/CANCELADO/EXPIRADO` (notificação).
- **Compatibilidade:** resgates gravados antes da Release 03 (sem status) são tratados como *Aguardando utilização* e sem data de expiração.
- **Controller:** `POST /api/resgates/{id}/confirmar` (EMPRESA) e `POST /api/resgates/{id}/cancelar` (ALUNO ou EMPRESA, com motivo opcional). `ResgateResponse` passou a informar `status`, `statusDescricao`, `dataExpiracao`, `dataFinalizacao`, `motivoCancelamento`, `moedasEstornadas`, `alunoNome`, `podeConfirmar` e `podeCancelar`.
- **Infraestrutura:** `ExpiracaoResgatesJob`, que reutiliza o `@EnableScheduling` já existente, e o handler HTTP 409 no `GlobalExceptionHandler`.
- **View (SPA):** os cupons mostram o status (com cor), a validade, a data de uso, de cancelamento ou de expiração e o motivo. A empresa ganhou os botões **Confirmar utilização** e **Cancelar resgate**, e o aluno ganhou **Cancelar meu resgate**. O extrato mostra o estorno.

### 3.7 Diagramas

- **Diagrama de Estados** do `Resgate`: [`Lab05 - Diagrama de Estados - Resgate.png`](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Estados%20-%20Resgate.png) ([`.puml`](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Estados%20-%20Resgate.puml))
- **Diagrama de Visão Geral de Interação:** [`Lab05 - Diagrama de Visao Geral - Resgate.png`](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Visao%20Geral%20-%20Resgate.png) ([`.puml`](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Visao%20Geral%20-%20Resgate.puml))

![Estados do resgate](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Estados%20-%20Resgate.png)

---

## 4. Visão estrutural dos dois padrões

O diagrama de classes abaixo mostra as duas estruturas e os pontos de contato entre elas: os estados `EstadoSolicitado` e `EstadoAguardandoUtilizacao` consultam o Singleton.

[`Lab05 - Diagrama de Classes - Padroes.png`](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Classes%20-%20Padroes.png) ([`.puml`](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Classes%20-%20Padroes.puml))

![Classes dos padrões](../moeda-estudantil-starter/Diagramas/Lab05%20-%20Diagrama%20de%20Classes%20-%20Padroes.png)

---

## 5. Novas rotas da API

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| `GET` | `/api/configuracoes` | Autenticado | Consulta os parâmetros vigentes e a auditoria da última alteração |
| `PUT` | `/api/configuracoes` | `ADMIN` | Atualiza os cinco parâmetros (validação de faixas) |
| `POST` | `/api/resgates/{id}/confirmar` | `EMPRESA` (dona da vantagem) | Confirma a utilização do cupom |
| `POST` | `/api/resgates/{id}/cancelar` | `ALUNO` (dono) ou `EMPRESA` (dona) | Cancela o resgate com estorno; corpo opcional `{"motivo": "..."}` |

Respostas de erro: **400** para valores inválidos, **403** para perfil ou dono incorreto e **409** para transição não permitida no estado atual.

---

## 6. Testes automatizados

Todos os **61 testes** passam (`mvn clean test`). Eles rodam automaticamente a cada push pelo GitHub Actions (`.github/workflows/testes.yml`).

| Classe de teste | Tipo | O que verifica |
|---|---|---|
| `ConfiguracaoSistemaTest` | Unitário | Mesma instância (inclusive entre 8 threads), bloqueio por reflexão, valores padrão, troca atômica, rejeição de valores inválidos, cálculo do estorno |
| `ConfiguracaoIntegracaoTest` | Integração (MockMvc) | Consulta por qualquer perfil, 401 para visitante, 403 para não administradores, atualização pelo ADMIN refletida em `VantagemService`, 400 para valores inválidos, carga dos valores persistidos |
| `EstadoResgateTest` | Unitário | Todas as transições válidas e inválidas, validade e estorno lidos do Singleton, expiração ao confirmar ou cancelar após o prazo, compatibilidade com resgates antigos |
| `ResgateIntegracaoTest` (ampliado) | Integração (MockMvc) | Status após o resgate, confirmação pela empresa, cancelamento com estorno no extrato, estorno percentual, 403 para outra empresa e para aluno confirmando, 409 após confirmação, expiração pelo agendador |

---

## 7. Roteiro para testar no sistema publicado

Aplicação: **https://moeda-estudantil-estrutura-inicial-pi.vercel.app/**

| Perfil | Login | Senha |
|---|---|---|
| Administrador | `admindemo` | `AdminDemo123!` |
| Professor | `professordemo` | `MinhaSenha123!` |
| Aluno | `alunodemo` | `AlunoDemo123!` |
| Empresa parceira | `empresademo` | `EmpresaDemo123!` |

1. **Administrador:** abra *Configurações do sistema*, altere por exemplo a validade do cupom para 7 dias e o estorno para 50% e salve.
2. **Empresa:** veja que o formulário de vantagem mostra o custo máximo vigente e cadastre uma vantagem.
3. **Professor:** veja o limite por envio e envie moedas ao `alunodemo`.
4. **Aluno:** resgate a vantagem. O cupom aparece como **Aguardando utilização**, com a data de validade, que já reflete os 7 dias.
5. **Aluno:** cancele o resgate. O status vira **Cancelado** e o extrato mostra o **estorno de 50%**.
6. Resgate de novo e, como **Empresa**, clique em **Confirmar utilização**. O status vira **Confirmado** e o botão de cancelar desaparece.
7. Qualquer tentativa de ação inválida, como cancelar um cupom confirmado pela API, retorna **HTTP 409** com a mensagem do estado.
