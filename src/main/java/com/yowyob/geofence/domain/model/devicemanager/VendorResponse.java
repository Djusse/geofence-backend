package com.yowyob.geofence.domain.model.devicemanager;

/** Decoded JSON answer of a manufacturer's API (maps, lists and scalars). */
public record VendorResponse(int status, Object body, long durationMs) {
}
