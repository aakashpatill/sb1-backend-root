package io.skilled.skilledit.access;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class EnrollmentCheckerConfig {

    /** Used only while no other module provides an {@link EnrollmentChecker}. */
    @Bean
    @ConditionalOnMissingBean(EnrollmentChecker.class)
    public EnrollmentChecker noEnrollmentChecker(
            @Value("${catalog.dev.allow-all-enrollments:false}") boolean allowAll) {
        if (allowAll) {
            log.warn("catalog.dev.allow-all-enrollments is on: every student can view every published course");
        }
        return new NoEnrollmentChecker(allowAll);
    }
}
