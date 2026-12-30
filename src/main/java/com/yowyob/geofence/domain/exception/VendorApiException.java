package com.yowyob.geofence.domain.exception;

/** The manufacturer's API could not be used; the message is shown to the superAdmin. */
public class VendorApiException extends RuntimeException {

    /** NOT_FOUND concerns a single sensor, every other kind concerns the whole account. */
    public enum Kind { NETWORK, AUTH, RATE_LIMIT, NOT_FOUND, HTTP, FORMAT, CONFIGURATION }

    private final Kind kind;

    public VendorApiException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
