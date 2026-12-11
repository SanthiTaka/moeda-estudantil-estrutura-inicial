package br.edu.pucminas.moedaestudantil.dto.response;

import java.time.LocalDateTime;

public record ConfiguracaoResponse(
    Integer moedasPorSemestre,
    Integer validadeCupomDias,
    Integer custoMaximoVantagem,
    Integer limiteEnvioPorTransacao,
    Integer percentualEstornoCancelamento,
    String atualizadoPor,
    LocalDateTime atualizadoEm
) {}
