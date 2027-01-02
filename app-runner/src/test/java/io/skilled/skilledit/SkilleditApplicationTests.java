package io.skilled.skilledit;

import static org.assertj.core.api.Assertions.assertThat;

import io.skilled.skilledit.access.EnrollmentChecker;
import io.skilled.skilledit.enrollment.access.JpaEnrollmentChecker;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
// No live Pub/Sub gRPC connection in tests
@SpringBootTest(properties = "transcoder.pubsub.enabled=false")
class SkilleditApplicationTests {

	@Autowired
	private EnrollmentChecker enrollmentChecker;

	@Test
	void contextLoads() {
	}

	@Test
	void enrollmentModuleReplacesThePlaceholderChecker() {
		assertThat(enrollmentChecker).isInstanceOf(JpaEnrollmentChecker.class);
	}

}
