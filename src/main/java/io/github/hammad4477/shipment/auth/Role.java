package io.github.hammad4477.shipment.auth;

public enum Role {
    /** Books shipments and sees only their own. */
    CUSTOMER,
    /** Courier or hub staff: records pickups, scans and deliveries. */
    AGENT,
    /** Full access, including the audit log. */
    ADMIN
}
