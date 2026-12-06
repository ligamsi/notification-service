package com.example.notificationservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"MAIL_USERNAME=test@mail.ru",
		"MAIL_PASSWORD=test-password"
})
class NotificationServiceApplicationTests {

	@Test
	void contextLoads() {
	}
}
