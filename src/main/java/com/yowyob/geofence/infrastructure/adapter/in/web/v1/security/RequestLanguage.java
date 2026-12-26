package com.yowyob.geofence.infrastructure.adapter.in.web.v1.security;

import com.yowyob.geofence.application.i18n.Messages;
import org.springframework.http.HttpHeaders;
import org.springframework.web.server.ServerWebExchange;

/** Traduit un texte dans la langue demandée par la requête ({@code Accept-Language}). */
public final class RequestLanguage {

    private RequestLanguage() {
    }

    public static Messages.Lang of(ServerWebExchange exchange) {
        return Messages.fromTag(exchange.getRequest().getHeaders().getFirst(HttpHeaders.ACCEPT_LANGUAGE));
    }

    public static String translate(ServerWebExchange exchange, String text) {
        return Messages.translate(text, of(exchange));
    }
}
