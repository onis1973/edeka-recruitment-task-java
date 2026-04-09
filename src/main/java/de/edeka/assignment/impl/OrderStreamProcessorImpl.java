package de.edeka.assignment.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.edeka.assignment.api.OrderStreamProcessor;
import de.edeka.assignment.impl.model.Order;
import de.edeka.assignment.impl.model.ShipmentSummary;

import java.io.*;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

public class OrderStreamProcessorImpl implements OrderStreamProcessor {
    private final int maxOrders;
    private final Duration maxTime;
    private final ObjectMapper objectMapper = ObjectMapperFactory.createObjectMapper();

    public OrderStreamProcessorImpl(int maxOrders, Duration maxTime) {
        this.maxOrders = maxOrders;
        this.maxTime = maxTime;
    }

    @Override
    public void process(InputStream source, OutputStream sink) throws IOException {
        Instant deadline = Instant.now().plus(maxTime);
        List<Order> collectedOrders = new ArrayList<>();
        BufferedReader reader = new BufferedReader(new InputStreamReader(source));
        int count = 0;

        while (count < maxOrders && Instant.now().isBefore(deadline)) {
            // Verhindert Blockieren, falls der Stream langsam ist
            if (!reader.ready()) {
                try { Thread.sleep(50); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
                continue;
            }

            String line = reader.readLine();
            if (line == null) break;
            if (line.trim().isEmpty()) continue; // Keep-alive

            count++;
            try {
                Order order = objectMapper.readValue(line, Order.class);
                if ("shipped".equals(order.orderStatus()) || "cancelled".equals(order.orderStatus())) {
                    collectedOrders.add(order);
                }
            } catch (Exception e) {
                // Fehlerhaftes JSON überspringen oder bei Timeout abbrechen
            }
        }

        // Gruppierung & Sortierung
        List<ShipmentSummary> result = collectedOrders.stream()
                .collect(Collectors.groupingBy(o -> o.shipment().shipmentId()))
                .values().stream()
                .map(this::mapToSummary)
                .sorted(Comparator.comparing(ShipmentSummary::shipmentDate)
                        .thenComparing(ShipmentSummary::shipmentId))
                .toList();

        objectMapper.writeValue(sink, result);
    }

    private ShipmentSummary mapToSummary(List<Order> orders) {
        Order first = orders.get(0);
        boolean anyShipped = orders.stream().anyMatch(o -> "shipped".equals(o.orderStatus()));

        Long totalValue = anyShipped ? orders.stream()
                .filter(o -> "shipped".equals(o.orderStatus()))
                .mapToLong(o -> o.value() != null ? o.value() : 0L).sum() : null;

        List<ShipmentSummary.OrderSummary> orderSummaries = orders.stream()
                .map(o -> new ShipmentSummary.OrderSummary(o.orderId(), o.value()))
                .sorted(Comparator.comparing(ShipmentSummary.OrderSummary::orderId).reversed())
                .toList();

        return new ShipmentSummary(
                first.shipment().shipmentId(), first.shipment().shipmentDate(),
                anyShipped ? "shipped" : "cancelled", orderSummaries, totalValue
        );
    }
}