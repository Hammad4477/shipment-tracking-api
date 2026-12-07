package io.github.hammad4477.shipment.shipment;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ShipmentDtos {

    private ShipmentDtos() {
    }

    public record CreateShipmentRequest(
            @NotBlank @Size(max = 100) String recipientName,
            @NotBlank @Pattern(regexp = "^\\+?[0-9 -]{7,20}$", message = "must be a valid phone number") String recipientPhone,
            @NotBlank @Size(max = 80) String originCity,
            @NotBlank @Size(max = 80) String destinationCity,
            @NotNull @DecimalMin("0.01") @DecimalMax("1000") BigDecimal weightKg) {
    }

    public record StatusUpdateRequest(
            @NotNull ShipmentStatus status,
            @NotBlank @Size(max = 120) String location,
            @Size(max = 500) String note) {
    }

    public record EventResponse(String status, String location, String note, Instant occurredAt) {

        static EventResponse from(TrackingEvent e) {
            return new EventResponse(e.getStatus().name(), e.getLocation(), e.getNote(), e.getOccurredAt());
        }
    }

    /** Full view for the owner and staff. */
    public record ShipmentResponse(
            String trackingNumber, String status, String recipientName, String recipientPhone,
            String originCity, String destinationCity, BigDecimal weightKg,
            Instant createdAt, Instant updatedAt, List<EventResponse> events) {

        static ShipmentResponse from(Shipment s, boolean withEvents) {
            List<EventResponse> events = withEvents ? s.getEvents().stream().map(EventResponse::from).toList() : List.of();
            return new ShipmentResponse(s.getTrackingNumber(), s.getStatus().name(), s.getRecipientName(),
                    s.getRecipientPhone(), s.getOriginCity(), s.getDestinationCity(), s.getWeightKg(),
                    s.getCreatedAt(), s.getUpdatedAt(), events);
        }
    }

    /** Public tracking page: no names or phone numbers. */
    public record PublicTrackingResponse(
            String trackingNumber, String status, String originCity, String destinationCity,
            List<EventResponse> events) {

        static PublicTrackingResponse from(Shipment s) {
            return new PublicTrackingResponse(s.getTrackingNumber(), s.getStatus().name(), s.getOriginCity(),
                    s.getDestinationCity(), s.getEvents().stream().map(EventResponse::from).toList());
        }
    }
}
