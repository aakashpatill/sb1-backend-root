package io.skilled.skilledit;

import org.springframework.boot.SpringApplication;

public class TestSkilleditApplication {

	public static void main(String[] args) {
		SpringApplication.from(SkilleditApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
