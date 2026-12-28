package com.autoadda.apis.identity.otp;

/**
 * One way of delivering an OTP (email, an SMS provider, WhatsApp...). Implementations are
 * Spring beans; which ones are used, and in what order, comes from {@code otp.channels}.
 * To add a provider, implement this interface and add its {@link #channel()} id to that list.
 */
public interface OtpSender {

    /** Id used in {@code otp.channels}, e.g. {@code email} or {@code smartvision-sms}. */
    String channel();

    /** Name shown to the user, e.g. "Email" or "SMS". */
    String label();

    /** Whether this sender has what it needs (an email address, a mobile number...) for the recipient. */
    boolean canSend(OtpRecipient recipient);

    /**
     * Delivers the OTP or throws. Implementations must never log the OTP or provider credentials.
     *
     * @throws com.autoadda.apis.identity.exception.OtpNotSentException when delivery fails
     */
    void send(OtpRecipient recipient, String otp);
}
