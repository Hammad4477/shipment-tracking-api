package io.github.hammad4477.shipment.audit;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Logs a warning for any REST call slower than the configured threshold. */
@Aspect
@Component
public class PerformanceLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(PerformanceLoggingAspect.class);

    private final long thresholdMs;

    public PerformanceLoggingAspect(@Value("${app.slow-request-threshold-ms:500}") long thresholdMs) {
        this.thresholdMs = thresholdMs;
    }

    @Around("within(@org.springframework.web.bind.annotation.RestController *)")
    public Object time(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.nanoTime();
        try {
            return joinPoint.proceed();
        } finally {
            long tookMs = (System.nanoTime() - start) / 1_000_000;
            if (tookMs > thresholdMs) {
                log.warn("Slow request: {} took {} ms", joinPoint.getSignature().toShortString(), tookMs);
            }
        }
    }
}
