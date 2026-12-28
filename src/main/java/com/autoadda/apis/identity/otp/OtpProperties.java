package com.autoadda.apis.identity.otp;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code otp.channels}: OTP senders to try, in order. Delivery stops at the first that succeeds,
 * so later channels are fallbacks. Ids match {@link OtpSender#channel()}.
 */
@Configuration
@ConfigurationProperties(prefix = "otp")
@Getter
@Setter
public class OtpProperties {

    private List<String> channels = new ArrayList<>(List.of(EmailOtpSender.CHANNEL, SmartVisionSmsOtpSender.CHANNEL));
}
