package com.autoadda.apis.identity.otp;

import java.util.Optional;

/** Outcome of an OTP delivery: the label of the channel that delivered it, if any did. */
public record OtpDeliveryResult(String deliveredVia) {

    public static OtpDeliveryResult failed() {
        return new OtpDeliveryResult(null);
    }

    public boolean delivered() {
        return deliveredVia != null;
    }

    public Optional<String> channelLabel() {
        return Optional.ofNullable(deliveredVia);
    }
}
