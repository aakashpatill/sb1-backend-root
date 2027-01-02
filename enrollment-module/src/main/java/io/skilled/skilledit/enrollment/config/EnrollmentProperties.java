package io.skilled.skilledit.enrollment.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** {@code skilledit.enrollment.*} */
@Data
@Configuration
@ConfigurationProperties(prefix = "skilledit.enrollment")
public class EnrollmentProperties {

    /**
     * When true, a course's own instructor may review its enrollments, besides admins. Off by default:
     * admins review everything. The endpoints stay the same either way.
     */
    private boolean allowInstructorApproval = false;
}
