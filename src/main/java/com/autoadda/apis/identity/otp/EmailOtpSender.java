package com.autoadda.apis.identity.otp;

import com.autoadda.apis.identity.exception.OtpNotSentException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/** Sends the OTP by email. One attempt, so a failing mail server falls through to the next channel. */
@Component
public class EmailOtpSender implements OtpSender {

    public static final String CHANNEL = "email";

    private final JavaMailSender mailSender;
    private final String senderEmail;

    public EmailOtpSender(JavaMailSender mailSender, @Value("${spring.mail.username}") String senderEmail) {
        this.mailSender = mailSender;
        this.senderEmail = senderEmail;
    }

    @Override
    public String channel() {
        return CHANNEL;
    }

    @Override
    public String label() {
        return "Email";
    }

    @Override
    public boolean canSend(OtpRecipient recipient) {
        return recipient.hasEmail();
    }

    @Override
    public void send(OtpRecipient recipient, String otp) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(senderEmail);
            helper.setTo(recipient.email());
            helper.setSubject("Your AutoAdda OTP");
            helper.setText(String.format(
                    "Your OTP is: %s. It will expire in 5 minutes. Do not share this with anyone.", otp), true);
            mailSender.send(message);
        } catch (Exception e) {
            // The exception message is from the mail stack and never contains the OTP.
            throw new OtpNotSentException("Email delivery failed: " + e.getMessage());
        }
    }
}
