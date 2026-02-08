
/** Clasa principală care inițiază și configurează aplicația Spring Boot TaskMaster.
 * @author Corbeanu Tudor-Nicolae
 * @version 16 Decembrie 2025
 */

package com.proiect.awj_app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AwjApplication {

	public static void main(String[] args) {
		SpringApplication.run(AwjApplication.class, args);
	}

}
