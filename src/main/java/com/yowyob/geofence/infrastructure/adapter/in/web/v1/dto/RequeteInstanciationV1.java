package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;

public record RequeteInstanciationV1(
        String typeObjetId,
        String nom,
        String identifiantUtilisateur,
        List<ParametreInstanciationV1> parametres
) {
}
