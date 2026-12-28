package com.autoadda.apis.identity.otp;

import com.autoadda.apis.identity.adopter.NotificationAdaptor;
import com.autoadda.apis.identity.adopter.SmartVisionSmsClient;
import com.autoadda.apis.identity.dao.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Builds the real OTP and SMS beans in a Spring context, as production does, so constructor
 * wiring problems (e.g. a bean with two constructors and no @Autowired) fail here, not at deploy.
 */
class OtpBeanWiringTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesBinding.class, SmartVisionSmsClient.class, NotificationAdaptor.class,
                    EmailOtpSender.class, SmartVisionSmsOtpSender.class,
                    OtpProperties.class, OtpDeliveryService.class)
            .withBean(UserRepository.class, () -> mock(UserRepository.class))
            .withBean(JavaMailSender.class, () -> mock(JavaMailSender.class))
            .withPropertyValues(
                    "notification.service.sms.api.url=https://sms.example.test/smsapi",
                    "notification.service.sms.api.key=test-key",
                    "notification.service.sms.sender.id=TEST",
                    "spring.mail.username=noreply@example.test",
                    "otp.channels=email,smartvision-sms");

    @Test
    void otpBeansStart() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(SmartVisionSmsClient.class);
            assertThat(context).hasSingleBean(OtpDeliveryService.class);
        });
    }

    @Test
    void unknownChannelFailsStartup() {
        runner.withPropertyValues("otp.channels=email,carrier-pigeon")
                .run(context -> assertThat(context).hasFailed());
    }

    /** Turns on @ConfigurationProperties binding, as Spring Boot does in production. */
    @Configuration
    @EnableConfigurationProperties
    static class PropertiesBinding {
    }
}
