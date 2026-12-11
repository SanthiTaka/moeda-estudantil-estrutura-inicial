package br.edu.pucminas.moedaestudantil.dto.request;

import jakarta.validation.constraints.*;

public record ConfiguracaoRequest(

    @NotNull(message = "Informe a cota semestral.")
    @Min(value = 1, message = "Minimo de 1 moeda.")
    @Max(value = 100000, message = "Maximo de 100000 moedas.")
    Integer moedasPorSemestre,

    @NotNull(message = "Informe a validade do cupom.")
    @Min(value = 1, message = "Minimo de 1 dia.")
    @Max(value = 365, message = "Maximo de 365 dias.")
    Integer validadeCupomDias,

    @NotNull(message = "Informe o custo maximo de vantagem.")
    @Min(value = 1, message = "Minimo de 1 moeda.")
    @Max(value = 1000000, message = "Maximo de 1000000 moedas.")
    Integer custoMaximoVantagem,

    @NotNull(message = "Informe o limite por envio.")
    @Min(value = 1, message = "Minimo de 1 moeda.")
    @Max(value = 100000, message = "Maximo de 100000 moedas.")
    Integer limiteEnvioPorTransacao,

    @NotNull(message = "Informe o percentual de estorno.")
    @Min(value = 0, message = "Minimo de 0%.")
    @Max(value = 100, message = "Maximo de 100%.")
    Integer percentualEstornoCancelamento

) {}
