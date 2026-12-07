package io.github.hammad4477.shipment.shipment;

import java.util.EnumSet;
import java.util.Set;

/**
 * The shipment lifecycle as a small state machine. Each status lists the
 * statuses it may move to; anything else is rejected with HTTP 409.
 */
public enum ShipmentStatus {
    CREATED,
    PICKED_UP,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERY_FAILED,
    DELIVERED,
    RETURNED,
    CANCELLED;

    public Set<ShipmentStatus> allowedNext() {
        return switch (this) {
            case CREATED -> EnumSet.of(PICKED_UP, CANCELLED);
            case PICKED_UP -> EnumSet.of(IN_TRANSIT);
            // IN_TRANSIT -> IN_TRANSIT records each hub scan on the way
            case IN_TRANSIT -> EnumSet.of(IN_TRANSIT, OUT_FOR_DELIVERY);
            case OUT_FOR_DELIVERY -> EnumSet.of(DELIVERED, DELIVERY_FAILED);
            case DELIVERY_FAILED -> EnumSet.of(OUT_FOR_DELIVERY, RETURNED);
            case DELIVERED, RETURNED, CANCELLED -> EnumSet.noneOf(ShipmentStatus.class);
        };
    }

    public boolean canMoveTo(ShipmentStatus next) {
        return allowedNext().contains(next);
    }

    public boolean isFinal() {
        return allowedNext().isEmpty();
    }
}
