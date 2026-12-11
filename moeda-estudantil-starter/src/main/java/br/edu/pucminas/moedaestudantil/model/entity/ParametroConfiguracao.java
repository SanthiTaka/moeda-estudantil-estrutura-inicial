package br.edu.pucminas.moedaestudantil.model.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

/**
 * Valor persistido de um parametro global. Os valores sao carregados no
 * Singleton {@code ConfiguracaoSistema} quando a aplicacao inicia.
 */
@Entity
@Table(name = "parametros_configuracao")
public class ParametroConfiguracao {

    @Id
    @Column(length = 60)
    private String chave;

    @Column(nullable = false)
    private Integer valor;

    @Column(name = "atualizado_por", length = 100)
    private String atualizadoPor;

    @Column(name = "atualizado_em")
    private LocalDateTime atualizadoEm;

    public ParametroConfiguracao() {}

    public ParametroConfiguracao(String chave, Integer valor,
                                 String atualizadoPor,
                                 LocalDateTime atualizadoEm) {
        this.chave = chave;
        this.valor = valor;
        this.atualizadoPor = atualizadoPor;
        this.atualizadoEm = atualizadoEm;
    }

    public String getChave() { return chave; }
    public void setChave(String chave) { this.chave = chave; }

    public Integer getValor() { return valor; }
    public void setValor(Integer valor) { this.valor = valor; }

    public String getAtualizadoPor() { return atualizadoPor; }
    public void setAtualizadoPor(String atualizadoPor) { this.atualizadoPor = atualizadoPor; }

    public LocalDateTime getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(LocalDateTime atualizadoEm) { this.atualizadoEm = atualizadoEm; }
}
