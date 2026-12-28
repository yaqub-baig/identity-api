package com.autoadda.apis.identity.adopter;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.autoadda.apis.identity.exception.OtpNotSentException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SmartVisionSmsClientTest {

    private static final String URL = "https://sms.example.test/smsapi";
    private static final String API_KEY = "secret-api-key-123";
    private static final String MESSAGE = "Your OTP is: 482915. Do not share this with anyone.";

    private MockRestServiceServer server;
    private SmartVisionSmsClient client;
    private ListAppender<ILoggingEvent> logs;
    private Logger logger;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        client = new SmartVisionSmsClient(restTemplate, URL, API_KEY, "SENDER");
        logger = (Logger) LoggerFactory.getLogger(SmartVisionSmsClient.class);
        logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(logs);
    }

    private void respond(String body) {
        server.expect(requestTo(URL)).andExpect(method(org.springframework.http.HttpMethod.POST))
                .andRespond(withSuccess(body, MediaType.TEXT_HTML));
    }

    @Test
    void errorCode1007WithHttp200_isFailure() {
        respond("1007");

        assertThatThrownBy(() -> client.send("+971500000000", MESSAGE))
                .isInstanceOf(OtpNotSentException.class)
                .hasMessageContaining("1007");
    }

    @Test
    void emptyBody_isFailure() {
        respond("");

        assertThatThrownBy(() -> client.send("+971500000000", MESSAGE))
                .isInstanceOf(OtpNotSentException.class);
    }

    @Test
    void non2xx_isFailure() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_GATEWAY));

        assertThatThrownBy(() -> client.send("+971500000000", MESSAGE))
                .isInstanceOf(OtpNotSentException.class);
    }

    @Test
    void successBody_isSuccess() {
        respond("SMS SUBMITTED: ID - 123abc");

        assertThatCode(() -> client.send("+971500000000", MESSAGE)).doesNotThrowAnyException();
        server.verify();
    }

    @Test
    void neverLogsKeyOrMessage() {
        respond("1007");
        assertThatThrownBy(() -> client.send("+971500000000", MESSAGE));
        server.reset();
        respond("SMS SUBMITTED: ID - 123abc");
        client.send("+971500000000", MESSAGE);

        assertThat(logs.list).isNotEmpty();
        assertThat(logs.list).allSatisfy(event -> {
            assertThat(event.getFormattedMessage()).doesNotContain(API_KEY);
            assertThat(event.getFormattedMessage()).doesNotContain("482915");
        });
    }
}
