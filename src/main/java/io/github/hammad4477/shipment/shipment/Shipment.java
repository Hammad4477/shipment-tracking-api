package io.github.hammad4477.shipment.shipment;

import io.github.hammad4477.shipment.common.ConflictException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "shipments")
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tracking_number", nullable = false, unique = true, updatable = false)
    private String trackingNumber;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private Long ownerId;

    @Column(name = "recipient_name", nullable = false)
    private String recipientName;

    @Column(name = "recipient_phone", nullable = false)
    private String recipientPhone;

    @Column(name = "origin_city", nullable = false)
    private String originCity;

    @Column(name = "destination_city", nullable = false)
    private String destinationCity;

    @Column(name = "weight_kg", nullable = false)
    private BigDecimal weightKg;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ShipmentStatus status = ShipmentStatus.CREATED;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    /** Optimistic locking: two agents updating the same parcel cannot overwrite each other. */
    @Version
    private long version;

    @OneToMany(mappedBy = "shipment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("occurredAt ASC, id ASC")
    private List<TrackingEvent> events = new ArrayList<>();

    protected Shipment() {
    }

    public Shipment(String trackingNumber, Long ownerId, String recipientName, String recipientPhone,
                    String originCity, String destinationCity, BigDecimal weightKg, String createdBy) {
        this.trackingNumber = trackingNumber;
        this.ownerId = ownerId;
        this.recipientName = recipientName;
        this.recipientPhone = recipientPhone;
        this.originCity = originCity;
        this.destinationCity = destinationCity;
        this.weightKg = weightKg;
        events.add(new TrackingEvent(this, ShipmentStatus.CREATED, originCity, "Shipment booked", createdBy));
    }

    /** Applies a status change if the state machine allows it, and records it in the history. */
    public TrackingEvent moveTo(ShipmentStatus next, String location, String note, String recordedBy) {
        if (!status.canMoveTo(next)) {
            throw new ConflictException("Cannot change shipment " + trackingNumber + " from " + status + " to " + next);
        }
        status = next;
        updatedAt = Instant.now();
        TrackingEvent event = new TrackingEvent(this, next, location, note, recordedBy);
        events.add(event);
        return event;
    }

    public boolean isOwnedBy(Long userId) {
        return ownerId.equals(userId);
    }

    public Long getId() {
        return id;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getRecipientPhone() {
        return recipientPhone;
    }

    public String getOriginCity() {
        return originCity;
    }

    public String getDestinationCity() {
        return destinationCity;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public ShipmentStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<TrackingEvent> getEvents() {
        return Collections.unmodifiableList(events);
    }
}
