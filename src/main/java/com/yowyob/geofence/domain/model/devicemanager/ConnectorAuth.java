package com.yowyob.geofence.domain.model.devicemanager;

/**
 * Credentials used to call a manufacturer's API.
 *
 * @param name             header or query parameter name, user name or OAuth2 client id
 * @param secret           API key, token, password or OAuth2 client secret
 * @param loginPath        path (or absolute URL) returning a session token
 * @param loginUserField   JSON field carrying the user name in the login request
 * @param loginSecretField JSON field carrying the password in the login request
 * @param tokenPath        where the token is in the login response
 * @param tokenHeader      header carrying the token afterwards ({@code Authorization} by default)
 */
public record ConnectorAuth(
        Type type,
        String name,
        String secret,
        String loginPath,
        String loginUserField,
        String loginSecretField,
        String tokenPath,
        String tokenHeader
) {
    public enum Type { NONE, HEADER_KEY, QUERY_KEY, BEARER, BASIC, LOGIN, OAUTH2 }

    public static ConnectorAuth none() {
        return new ConnectorAuth(Type.NONE, null, null, null, null, null, null, null);
    }

    public ConnectorAuth withSecret(String value) {
        return new ConnectorAuth(type, name, value, loginPath, loginUserField, loginSecretField, tokenPath, tokenHeader);
    }

    /** The secret must never reach a log line. */
    @Override
    public String toString() {
        return "ConnectorAuth[type=" + type + "]";
    }
}
