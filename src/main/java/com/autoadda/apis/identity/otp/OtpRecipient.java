package com.autoadda.apis.identity.otp;

/** Where an OTP can be sent. Either field may be null or blank. */
public record OtpRecipient(String mobileNumber, String email) {

    public boolean hasEmail() {
        return email != null && !email.isBlank();
    }

    public boolean hasMobileNumber() {
        return mobileNumber != null && !mobileNumber.isBlank();
    }
}
