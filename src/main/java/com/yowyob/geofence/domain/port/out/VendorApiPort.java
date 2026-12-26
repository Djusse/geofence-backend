package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.devicemanager.DeviceConnector;
import com.yowyob.geofence.domain.model.devicemanager.VendorResponse;

import java.time.Instant;

/** Calls a manufacturer's API described by a connector. */
public interface VendorApiPort {

    /**
     * @param path       endpoint, with optional {@code {id}}, {@code {depuis}}, {@code {depuis_ms}}
     * @param externalId sensor identifier at the manufacturer, may be {@code null}
     * @param since      last known measurement, may be {@code null}
     * @throws com.yowyob.geofence.domain.exception.VendorApiException when no usable answer was obtained
     */
    VendorResponse get(DeviceConnector connector, String path, String externalId, Instant since);
}
