package com.yowyob.geofence.domain.exception;

/** Refused operation on connectors, sensor models or sensors. */
public class DeviceManagerException extends RuntimeException {

    public enum Kind { NOT_FOUND, CONFLICT }

    private final Kind kind;
    private final String code;

    public DeviceManagerException(Kind kind, String code, String message) {
        super(message);
        this.kind = kind;
        this.code = code;
    }

    public static DeviceManagerException notFound(String code, String message) {
        return new DeviceManagerException(Kind.NOT_FOUND, code, message);
    }

    public static DeviceManagerException conflict(String code, String message) {
        return new DeviceManagerException(Kind.CONFLICT, code, message);
    }

    public Kind kind() {
        return kind;
    }

    public String code() {
        return code;
    }
}
