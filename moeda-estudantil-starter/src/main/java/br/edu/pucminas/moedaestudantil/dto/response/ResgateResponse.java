package br.edu.pucminas.moedaestudantil.dto.response;

import java.time.LocalDateTime;

public record ResgateResponse(
    Long id,
    Long vantagemId,
    String descricao,
    String empresaNome,
    Integer custoMoedas,
    String codigoCupom,
    LocalDateTime data,
    // Release 03 - ciclo de vida (State)
    String alunoNome,
    String status,
    String statusDescricao,
    LocalDateTime dataExpiracao,
    LocalDateTime dataFinalizacao,
    String motivoCancelamento,
    Integer moedasEstornadas,
    boolean podeConfirmar,
    boolean podeCancelar
) {}
