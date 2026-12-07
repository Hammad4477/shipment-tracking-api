package io.github.hammad4477.shipment.shipment;

import io.github.hammad4477.shipment.audit.Audited;
import io.github.hammad4477.shipment.auth.CurrentUser;
import io.github.hammad4477.shipment.common.ConflictException;
import io.github.hammad4477.shipment.common.NotFoundException;
import io.github.hammad4477.shipment.shipment.ShipmentDtos.CreateShipmentRequest;
import io.github.hammad4477.shipment.shipment.ShipmentDtos.PublicTrackingResponse;
import io.github.hammad4477.shipment.shipment.ShipmentDtos.ShipmentResponse;
import io.github.hammad4477.shipment.shipment.ShipmentDtos.StatusUpdateRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShipmentService {

    private final ShipmentRepository shipments;
    private final TrackingNumberGenerator trackingNumbers;

    public ShipmentService(ShipmentRepository shipments, TrackingNumberGenerator trackingNumbers) {
        this.shipments = shipments;
        this.trackingNumbers = trackingNumbers;
    }

    @Transactional
    @Audited(action = "SHIPMENT_CREATED", target = "#result.trackingNumber()")
    public ShipmentResponse create(CreateShipmentRequest request, CurrentUser user) {
        Shipment shipment = new Shipment(uniqueTrackingNumber(), user.id(), request.recipientName(),
                request.recipientPhone(), request.originCity(), request.destinationCity(),
                request.weightKg(), user.email());
        return ShipmentResponse.from(shipments.save(shipment), true);
    }

    /** Customers only see their own shipments; staff can search all of them. */
    @Transactional(readOnly = true)
    public Page<ShipmentResponse> search(CurrentUser user, ShipmentStatus status, String destinationCity, Pageable pageable) {
        Specification<Shipment> spec = Specification.allOf(
                ShipmentSpecifications.ownedBy(user.isStaff() ? null : user.id()),
                ShipmentSpecifications.hasStatus(status),
                ShipmentSpecifications.destinationCity(destinationCity));
        return shipments.findAll(spec, pageable).map(s -> ShipmentResponse.from(s, false));
    }

    @Transactional(readOnly = true)
    public ShipmentResponse get(String trackingNumber, CurrentUser user) {
        return ShipmentResponse.from(loadVisible(trackingNumber, user), true);
    }

    @Transactional(readOnly = true)
    public PublicTrackingResponse track(String trackingNumber) {
        return PublicTrackingResponse.from(load(trackingNumber));
    }

    @Transactional
    @Audited(action = "SHIPMENT_STATUS_CHANGED", target = "#trackingNumber + ' -> ' + #request.status()")
    public ShipmentResponse updateStatus(String trackingNumber, StatusUpdateRequest request, CurrentUser user) {
        Shipment shipment = load(trackingNumber);
        if (request.status() == ShipmentStatus.CANCELLED) {
            throw new ConflictException("Use the cancel endpoint to cancel a shipment");
        }
        shipment.moveTo(request.status(), request.location(), request.note(), user.email());
        return ShipmentResponse.from(shipment, true);
    }

    @Transactional
    @Audited(action = "SHIPMENT_CANCELLED", target = "#trackingNumber")
    public ShipmentResponse cancel(String trackingNumber, CurrentUser user) {
        Shipment shipment = loadVisible(trackingNumber, user);
        shipment.moveTo(ShipmentStatus.CANCELLED, shipment.getOriginCity(), "Cancelled by " + user.email(), user.email());
        return ShipmentResponse.from(shipment, true);
    }

    private Shipment load(String trackingNumber) {
        return shipments.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new NotFoundException("Shipment " + trackingNumber + " was not found"));
    }

    private Shipment loadVisible(String trackingNumber, CurrentUser user) {
        Shipment shipment = load(trackingNumber);
        if (!user.isStaff() && !shipment.isOwnedBy(user.id())) {
            throw new AccessDeniedException("Not your shipment");
        }
        return shipment;
    }

    private String uniqueTrackingNumber() {
        String candidate;
        do {
            candidate = trackingNumbers.next();
        } while (shipments.existsByTrackingNumber(candidate));
        return candidate;
    }
}
