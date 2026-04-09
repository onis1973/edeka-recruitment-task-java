package de.edeka.assignment.impl.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record Order(
        @JsonProperty("order_id") String orderId,
        @JsonProperty("order_status") String orderStatus,
        @JsonProperty("shipment") Shipment shipment,
        @JsonProperty("value") Long value
) {
    public record Shipment(
            @JsonProperty("shipment_id") String shipmentId,
            @JsonProperty("shipment_date") Instant shipmentDate
    ) {}
}