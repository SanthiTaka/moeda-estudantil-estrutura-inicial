package br.edu.pucminas.moedaestudantil.model.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

import br.edu.pucminas.moedaestudantil.model.enums.StatusResgate;
import br.edu.pucminas.moedaestudantil.model.state.AcoesResgate;
import br.edu.pucminas.moedaestudantil.model.state.EstadoResgate;
import br.edu.pucminas.moedaestudantil.model.state.EstadosResgate;

/**
 * Resgate de uma vantagem. Na Release 03 passa a ser o <b>Contexto</b> do
 * padrao State: as operacoes do ciclo de vida sao delegadas ao objeto
 * {@link EstadoResgate} correspondente ao status atual.
 */
@Entity
@Table(name = "resgates")
public class Resgate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aluno_id", nullable = false)
    private Aluno aluno;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vantagem_id", nullable = false)
    private Vantagem vantagem;

    /** Gerado na transicao Solicitado -> Aguardando utilizacao. */
    @Column(name = "codigo_cupom", unique = true)
    private String codigoCupom;

    @Column(nullable = false)
    private LocalDateTime data;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private StatusResgate status;

    /** Moedas efetivamente pagas no momento do resgate. */
    @Column(name = "custo_moedas")
    private Integer custoMoedas;

    @Column(name = "data_expiracao")
    private LocalDateTime dataExpiracao;

    /** Data em que o resgate foi confirmado, cancelado ou expirado. */
    @Column(name = "data_finalizacao")
    private LocalDateTime dataFinalizacao;

    @Column(name = "motivo_cancelamento", length = 255)
    private String motivoCancelamento;

    @Column(name = "moedas_estornadas")
    private Integer moedasEstornadas;

    public Resgate() {}

    // ------------------------------------------------------------
    // Padrao State: operacoes delegadas ao estado atual
    // ------------------------------------------------------------

    public EstadoResgate getEstado() {
        return EstadosResgate.de(getStatus());
    }

    public void emitirCupom(AcoesResgate acoes) {
        getEstado().emitirCupom(this, acoes);
    }

    public void confirmarUtilizacao(AcoesResgate acoes) {
        getEstado().confirmarUtilizacao(this, acoes);
    }

    public void cancelar(String motivo, AcoesResgate acoes) {
        getEstado().cancelar(this, motivo, acoes);
    }

    public void expirar(AcoesResgate acoes) {
        getEstado().expirar(this, acoes);
    }

    /** Usado somente pelos estados concretos para efetivar a transicao. */
    public void transitarPara(StatusResgate novoStatus) {
        this.status = novoStatus;
    }

    public boolean prazoVencido(LocalDateTime agora) {
        return dataExpiracao != null && agora.isAfter(dataExpiracao);
    }

    public void registrarCancelamento(String motivo, int estorno, LocalDateTime quando) {
        this.motivoCancelamento = (motivo == null || motivo.isBlank())
            ? null
            : motivo.trim();
        this.moedasEstornadas = estorno;
        this.dataFinalizacao = quando;
    }

    /** Valor pago; registros anteriores a Release 03 usam o custo da vantagem. */
    public int getCustoMoedasPago() {
        if (custoMoedas != null) {
            return custoMoedas;
        }
        return vantagem == null || vantagem.getCustoMoedas() == null
            ? 0
            : vantagem.getCustoMoedas();
    }

    // ------------------------------------------------------------
    // Getters e setters
    // ------------------------------------------------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Aluno getAluno() { return aluno; }
    public void setAluno(Aluno aluno) { this.aluno = aluno; }

    public Vantagem getVantagem() { return vantagem; }
    public void setVantagem(Vantagem vantagem) { this.vantagem = vantagem; }

    public String getCodigoCupom() { return codigoCupom; }
    public void setCodigoCupom(String codigoCupom) { this.codigoCupom = codigoCupom; }

    public LocalDateTime getData() { return data; }
    public void setData(LocalDateTime data) { this.data = data; }

    /**
     * Resgates criados antes da Release 03 nao possuem status gravado: ja
     * tinham cupom emitido, portanto sao tratados como aguardando utilizacao.
     */
    public StatusResgate getStatus() {
        return status == null ? StatusResgate.AGUARDANDO_UTILIZACAO : status;
    }

    public void setStatus(StatusResgate status) { this.status = status; }

    public Integer getCustoMoedas() { return custoMoedas; }
    public void setCustoMoedas(Integer custoMoedas) { this.custoMoedas = custoMoedas; }

    public LocalDateTime getDataExpiracao() { return dataExpiracao; }
    public void setDataExpiracao(LocalDateTime dataExpiracao) { this.dataExpiracao = dataExpiracao; }

    public LocalDateTime getDataFinalizacao() { return dataFinalizacao; }
    public void setDataFinalizacao(LocalDateTime dataFinalizacao) { this.dataFinalizacao = dataFinalizacao; }

    public String getMotivoCancelamento() { return motivoCancelamento; }
    public void setMotivoCancelamento(String motivoCancelamento) { this.motivoCancelamento = motivoCancelamento; }

    public Integer getMoedasEstornadas() { return moedasEstornadas; }
    public void setMoedasEstornadas(Integer moedasEstornadas) { this.moedasEstornadas = moedasEstornadas; }
}
