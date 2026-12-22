package io.github.paulzzrx.libraryapi.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides the current date/time as a bean.
 * Services ask for a Clock instead of calling LocalDate.now() directly,
 * so tests can use a fixed date.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
