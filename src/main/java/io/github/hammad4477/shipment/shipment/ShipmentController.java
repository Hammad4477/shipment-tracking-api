package io.github.hammad4477.shipment.shipment;

import io.github.hammad4477.shipment.auth.CurrentUser;
import io.github.hammad4477.shipment.shipment.ShipmentDtos.CreateShipmentRequest;
import io.github.hammad4477.shipment.shipment.ShipmentDtos.PublicTrackingResponse;
import io.github.hammad4477.shipment.shipment.ShipmentDtos.ShipmentResponse;
import io.github.hammad4477.shipment.shipment.ShipmentDtos.StatusUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@Tag(name = "Shipments")
public class ShipmentController {

    private final ShipmentService shipments;

    public ShipmentController(ShipmentService shipments) {
        this.shipments = shipments;
    }

    @PostMapping("/api/shipments")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    @Operation(summary = "Book a shipment")
    public ResponseEntity<ShipmentResponse> create(@Valid @RequestBody CreateShipmentRequest request, Authentication auth) {
        ShipmentResponse created = shipments.create(request, CurrentUser.from(auth));
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{trackingNumber}").buildAndExpand(created.trackingNumber()).toUri()).body(created);
    }

    @GetMapping("/api/shipments")
    @Operation(summary = "Search shipments (customers see only their own)")
    public Page<ShipmentResponse> search(@RequestParam(required = false) ShipmentStatus status,
                                         @RequestParam(required = false) String destinationCity,
                                         @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
                                         Authentication auth) {
        return shipments.search(CurrentUser.from(auth), status, destinationCity, pageable);
    }

    @GetMapping("/api/shipments/{trackingNumber}")
    @Operation(summary = "Shipment details with full history")
    public ShipmentResponse get(@PathVariable String trackingNumber, Authentication auth) {
        return shipments.get(trackingNumber, CurrentUser.from(auth));
    }

    @PostMapping("/api/shipments/{trackingNumber}/events")
    @PreAuthorize("hasAnyRole('AGENT', 'ADMIN')")
    @Operation(summary = "Record a scan or status change (agents and admins)")
    public ShipmentResponse addEvent(@PathVariable String trackingNumber,
                                     @Valid @RequestBody StatusUpdateRequest request, Authentication auth) {
        return shipments.updateStatus(trackingNumber, request, CurrentUser.from(auth));
    }

    @PostMapping("/api/shipments/{trackingNumber}/cancel")
    @Operation(summary = "Cancel a shipment that has not been picked up yet")
    public ShipmentResponse cancel(@PathVariable String trackingNumber, Authentication auth) {
        return shipments.cancel(trackingNumber, CurrentUser.from(auth));
    }

    @GetMapping("/api/track/{trackingNumber}")
    @SecurityRequirements
    @Operation(summary = "Public tracking page, no login needed")
    public PublicTrackingResponse track(@PathVariable String trackingNumber) {
        return shipments.track(trackingNumber);
    }
}
