package io.github.hammad4477.shipment.shipment;

import org.springframework.data.jpa.domain.Specification;

/** Composable filters for the shipment search endpoint. A null argument means "no filter". */
final class ShipmentSpecifications {

    private ShipmentSpecifications() {
    }

    static Specification<Shipment> ownedBy(Long ownerId) {
        return (root, query, cb) -> ownerId == null ? null : cb.equal(root.get("ownerId"), ownerId);
    }

    static Specification<Shipment> hasStatus(ShipmentStatus status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    static Specification<Shipment> destinationCity(String city) {
        return (root, query, cb) -> city == null || city.isBlank()
                ? null
                : cb.equal(cb.lower(root.get("destinationCity")), city.trim().toLowerCase());
    }
}
