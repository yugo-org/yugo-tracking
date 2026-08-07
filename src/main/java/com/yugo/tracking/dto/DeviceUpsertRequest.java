package com.yugo.tracking.dto;

import java.util.UUID;

/** Register or update a GPS device. On update, null fields are left unchanged. */
public record DeviceUpsertRequest(
        String busId,        // required on register (the id the tracker posts)
        String deviceName,
        UUID routeId,
        UUID vehicleId,
        Boolean active
) {}
