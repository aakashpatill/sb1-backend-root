package io.skilled.skilledit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;

@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class}, scanBasePackages = {"io.skilled"})
public class SkilleditApplication {

	public static void main(String[] args) {
		SpringApplication.run(SkilleditApplication.class, args);
	}

}
