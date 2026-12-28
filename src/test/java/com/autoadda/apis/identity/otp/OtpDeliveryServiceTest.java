package com.autoadda.apis.identity.otp;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.autoadda.apis.identity.adopter.NotificationAdaptor;
import com.autoadda.apis.identity.exception.OtpNotSentException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class OtpDeliveryServiceTest {

    private static final String OTP = "482915";
    private static final OtpRecipient BOTH = new OtpRecipient("+971500000000", "user@example.com");

    private NotificationAdaptor notificationAdaptor;
    private FakeSender email;
    private FakeSender sms;
    private ListAppender<ILoggingEvent> logs;
    private Logger logger;

    @BeforeEach
    void setUp() {
        notificationAdaptor = mock(NotificationAdaptor.class);
        when(notificationAdaptor.generateAndStoreOtp(any(), any())).thenReturn(OTP);
        email = new FakeSender(EmailOtpSender.CHANNEL, "Email", OtpRecipient::hasEmail);
        sms = new FakeSender(SmartVisionSmsOtpSender.CHANNEL, "SMS", OtpRecipient::hasMobileNumber);
        logger = (Logger) LoggerFactory.getLogger(OtpDeliveryService.class);
        logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(logs);
    }

    private OtpDeliveryService service(String... channels) {
        OtpProperties properties = new OtpProperties();
        properties.setChannels(List.of(channels));
        return new OtpDeliveryService(notificationAdaptor, List.of(sms, email), properties);
    }

    @Test
    void emailSucceeds_smsNeverCalled() {
        OtpDeliveryResult result = service("email", "smartvision-sms").deliver(BOTH);

        assertThat(result.deliveredVia()).isEqualTo("Email");
        assertThat(email.sentOtps).containsExactly(OTP);
        assertThat(sms.sentOtps).isEmpty();
        verify(notificationAdaptor).generateAndStoreOtp("+971500000000", "user@example.com");
    }

    @Test
    void emailFails_fallsBackToSms() {
        email.fail = true;

        OtpDeliveryResult result = service("email", "smartvision-sms").deliver(BOTH);

        assertThat(result.deliveredVia()).isEqualTo("SMS");
        assertThat(sms.sentOtps).containsExactly(OTP);
    }

    @Test
    void noEmailAddress_goesStraightToSms() {
        OtpDeliveryResult result = service("email", "smartvision-sms")
                .deliver(new OtpRecipient("+971500000000", " "));

        assertThat(result.deliveredVia()).isEqualTo("SMS");
        assertThat(email.sentOtps).isEmpty();
    }

    @Test
    void everyChannelFails_returnsFailedWithoutThrowing() {
        email.fail = true;
        sms.fail = true;

        OtpDeliveryResult result = service("email", "smartvision-sms").deliver(BOTH);

        assertThat(result.delivered()).isFalse();
    }

    @Test
    void channelOrderComesFromConfig() {
        OtpDeliveryResult result = service("smartvision-sms", "email").deliver(BOTH);

        assertThat(result.deliveredVia()).isEqualTo("SMS");
        assertThat(email.sentOtps).isEmpty();
    }

    @Test
    void unknownChannel_failsAtStartup() {
        assertThatThrownBy(() -> service("email", "carrier-pigeon"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("carrier-pigeon");
    }

    @Test
    void otpNeverLogged() {
        email.fail = true;
        sms.fail = true;
        service("email", "smartvision-sms").deliver(BOTH);
        email.fail = false;
        service("email", "smartvision-sms").deliver(BOTH);

        assertThat(logs.list).isNotEmpty();
        assertThat(logs.list).allSatisfy(event ->
                assertThat(event.getFormattedMessage()).doesNotContain(OTP));
    }

    /** Records what it was asked to send; can be told to fail. */
    private static final class FakeSender implements OtpSender {
        private final String channel;
        private final String label;
        private final java.util.function.Predicate<OtpRecipient> can;
        private final List<String> sentOtps = new ArrayList<>();
        private boolean fail;

        FakeSender(String channel, String label, java.util.function.Predicate<OtpRecipient> can) {
            this.channel = channel;
            this.label = label;
            this.can = can;
        }

        @Override public String channel() { return channel; }
        @Override public String label() { return label; }
        @Override public boolean canSend(OtpRecipient recipient) { return can.test(recipient); }

        @Override
        public void send(OtpRecipient recipient, String otp) {
            if (fail) {
                throw new OtpNotSentException(label + " provider down");
            }
            sentOtps.add(otp);
        }
    }
}
