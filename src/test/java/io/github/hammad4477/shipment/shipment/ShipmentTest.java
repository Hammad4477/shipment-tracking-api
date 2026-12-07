package io.github.hammad4477.shipment.shipment;

import io.github.hammad4477.shipment.common.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ShipmentTest {

    private Shipment newShipment() {
        return new Shipment("SHP-TEST0001", 1L, "Ayesha Khan", "+92 300 1234567",
                "Karachi", "Lahore", new BigDecimal("2.5"), "ali@example.com");
    }

    @Test
    void newShipmentStartsCreatedWithBookingEvent() {
        Shipment shipment = newShipment();

        assertThat(shipment.getStatus()).isEqualTo(ShipmentStatus.CREATED);
        assertThat(shipment.getEvents()).singleElement()
                .satisfies(e -> assertThat(e.getLocation()).isEqualTo("Karachi"));
    }

    @Test
    void happyPathToDelivered() {
        Shipment shipment = newShipment();
        shipment.moveTo(ShipmentStatus.PICKED_UP, "Karachi", null, "agent");
        shipment.moveTo(ShipmentStatus.IN_TRANSIT, "Karachi hub", null, "agent");
        shipment.moveTo(ShipmentStatus.IN_TRANSIT, "Multan hub", null, "agent");
        shipment.moveTo(ShipmentStatus.OUT_FOR_DELIVERY, "Lahore", null, "agent");
        shipment.moveTo(ShipmentStatus.DELIVERED, "Lahore", "Signed by recipient", "agent");

        assertThat(shipment.getStatus()).isEqualTo(ShipmentStatus.DELIVERED);
        assertThat(shipment.getEvents()).hasSize(6);
    }

    @Test
    void cannotSkipSteps() {
        Shipment shipment = newShipment();

        assertThatThrownBy(() -> shipment.moveTo(ShipmentStatus.DELIVERED, "Lahore", null, "agent"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("from CREATED to DELIVERED");
        assertThat(shipment.getEvents()).hasSize(1);
    }

    @Test
    void failedDeliveryCanBeRetriedOrReturned() {
        assertThat(ShipmentStatus.DELIVERY_FAILED.allowedNext())
                .containsExactlyInAnyOrder(ShipmentStatus.OUT_FOR_DELIVERY, ShipmentStatus.RETURNED);
    }

    @ParameterizedTest
    @EnumSource(value = ShipmentStatus.class, names = {"DELIVERED", "RETURNED", "CANCELLED"})
    void finalStatusesAllowNoFurtherChanges(ShipmentStatus status) {
        assertThat(status.isFinal()).isTrue();
    }

    @Test
    void onlyCreatedShipmentsCanBeCancelled() {
        for (ShipmentStatus status : ShipmentStatus.values()) {
            assertThat(status.canMoveTo(ShipmentStatus.CANCELLED)).isEqualTo(status == ShipmentStatus.CREATED);
        }
    }
}
