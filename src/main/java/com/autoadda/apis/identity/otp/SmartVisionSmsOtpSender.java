package com.autoadda.apis.identity.otp;

import com.autoadda.apis.identity.adopter.SmartVisionSmsClient;
import org.springframework.stereotype.Component;

/** Sends the OTP by SMS through SmartVision. One attempt, no retry. */
@Component
public class SmartVisionSmsOtpSender implements OtpSender {

    public static final String CHANNEL = "smartvision-sms";

    private final SmartVisionSmsClient smsClient;

    public SmartVisionSmsOtpSender(SmartVisionSmsClient smsClient) {
        this.smsClient = smsClient;
    }

    @Override
    public String channel() {
        return CHANNEL;
    }

    @Override
    public String label() {
        return "SMS";
    }

    @Override
    public boolean canSend(OtpRecipient recipient) {
        return recipient.hasMobileNumber();
    }

    @Override
    public void send(OtpRecipient recipient, String otp) {
        smsClient.send(recipient.mobileNumber(),
                String.format("Your OTP is: %s. Do not share this with anyone.", otp));
    }
}
