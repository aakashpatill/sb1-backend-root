package io.skilled.skilledit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication()
//@EnableJpaRepositories(basePackages = "io.skilled.repository")
//@EntityScan(basePackages = "io.skilled.domain")
public class SkilleditApplication {

	public static void main(String[] args) {
		SpringApplication.run(SkilleditApplication.class, args);
	}

}
