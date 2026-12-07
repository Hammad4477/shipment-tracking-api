package io.github.hammad4477.shipment.shipment;

import org.junit.jupiter.api.RepeatedTest;

import static org.assertj.core.api.Assertions.assertThat;

class TrackingNumberGeneratorTest {

    private final TrackingNumberGenerator generator = new TrackingNumberGenerator();

    @RepeatedTest(20)
    void formatIsPrefixPlusEightUnambiguousCharacters() {
        assertThat(generator.next()).matches("SHP-[2-9A-HJ-NP-Z]{8}");
    }
}
