package br.edu.pucminas.moedaestudantil.model.state;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import br.edu.pucminas.moedaestudantil.model.enums.StatusResgate;

/**
 * Registro dos estados concretos. Os estados nao guardam dados proprios (os
 * dados ficam no Resgate), entao uma unica instancia de cada um e compartilhada
 * por todos os resgates.
 */
public final class EstadosResgate {

    private static final Map<StatusResgate, EstadoResgate> ESTADOS;

    static {
        Map<StatusResgate, EstadoResgate> mapa = new EnumMap<>(StatusResgate.class);

        for (EstadoResgate estado : List.of(
                new EstadoSolicitado(),
                new EstadoAguardandoUtilizacao(),
                new EstadoConfirmado(),
                new EstadoCancelado(),
                new EstadoExpirado())) {
            mapa.put(estado.status(), estado);
        }

        ESTADOS = Collections.unmodifiableMap(mapa);
    }

    private EstadosResgate() {}

    public static EstadoResgate de(StatusResgate status) {
        EstadoResgate estado = ESTADOS.get(status);

        if (estado == null) {
            throw new IllegalArgumentException("Status de resgate desconhecido: " + status);
        }

        return estado;
    }
}
