package io.github.hammad4477.shipment.audit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a service method whose successful calls are written to the audit log.
 * <p>
 * {@code target} is a SpEL expression that can read the method's parameters by
 * name (e.g. {@code #trackingNumber}) and the return value as {@code #result}.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Audited {

    String action();

    String target() default "";
}
