package de.edeka.assignment.impl.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;

public record ShipmentSummary(
        @JsonProperty("shipment_id") String shipmentId,
        @JsonProperty("shipment_date") Instant shipmentDate,
        @JsonProperty("shipment_status") String shipmentStatus,
        @JsonProperty("orders") List<OrderSummary> orders,
        @JsonProperty("total_value") Long totalValue
) {
    public record OrderSummary(
            @JsonProperty("order_id") String orderId,
            @JsonProperty("value") Long value
    ) {}
}