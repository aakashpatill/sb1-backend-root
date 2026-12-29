package io.skilled.skilledit;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
// No live Pub/Sub gRPC connection in tests
@SpringBootTest(properties = "transcoder.pubsub.enabled=false")
class SkilleditApplicationTests {

	@Test
	void contextLoads() {
	}

}
