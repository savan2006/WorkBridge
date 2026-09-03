package net.workBridge.WorkBridge.service.notification.mail;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class EmailServiceTests {

    @Autowired
    private EmailService emailService;

    @Test
    public void sendEmailTest()
    {
        emailService.sendEmail("zalavadiyasavan2005@gmail.com","Hi","Hello World");
    }
}
