package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.i18n.Messages;

/** Libellés lisibles des codes de rapport (portée, fréquence) dans les e-mails. */
final class ReportLabels {

    private ReportLabels() {
    }

    static String of(String code, Messages.Lang lang) {
        if (lang != Messages.Lang.EN || code == null) {
            return code;
        }
        return switch (code.toLowerCase(java.util.Locale.ROOT)) {
            case "plateforme" -> "platform";
            case "objet" -> "object";
            case "parametre" -> "parameter";
            case "journalier", "quotidien" -> "daily";
            case "hebdomadaire" -> "weekly";
            case "mensuel" -> "monthly";
            default -> code;
        };
    }
}
