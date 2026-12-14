package com.viatech.showTalk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // schedule expired polls close
public class ShowTalkApplication {

	public static void main(String[] args) {
		SpringApplication.run(ShowTalkApplication.class, args);
	}
}
