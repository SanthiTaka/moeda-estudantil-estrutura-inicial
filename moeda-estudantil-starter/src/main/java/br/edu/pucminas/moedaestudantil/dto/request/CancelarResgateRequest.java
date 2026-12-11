package br.edu.pucminas.moedaestudantil.dto.request;

import jakarta.validation.constraints.Size;

public record CancelarResgateRequest(

    @Size(max = 255, message = "O motivo deve ter no maximo 255 caracteres.")
    String motivo

) {}
