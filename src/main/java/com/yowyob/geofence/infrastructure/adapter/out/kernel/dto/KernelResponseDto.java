package com.yowyob.geofence.infrastructure.adapter.out.kernel.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * Generic container for response payloads returned by the Kernel API.
 *
 * @param <T> data payload type
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Data
public class KernelResponseDto<T> {

    @JsonProperty("success")
    private boolean success;

    @JsonProperty("data")
    private T data;

    @JsonProperty("message")
    private String message;

    @JsonProperty("errorCode")
    private String errorCode;

    @JsonProperty("timestamp")
    private String timestamp;
}
