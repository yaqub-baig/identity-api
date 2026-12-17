package com.autoadda.apis.identity.service;

import com.autoadda.apis.identity.entity.User;
import com.autoadda.apis.identity.request.*;
import com.autoadda.apis.identity.response.GenericResponse;
import com.autoadda.apis.identity.response.UserResponse;
import com.autoadda.apis.identity.util.ERole;

public interface IdentityService {

    GenericResponse registerUserDetails(UserRegisterRequest request);

    /**
     * Registers a user from the mobile app. Skips reCAPTCHA (a web site key cannot produce
     * tokens in a native app); the account stays unverified until the OTP is confirmed.
     */
    GenericResponse registerMobileUserDetails(UserRegisterRequest request);

    GenericResponse verifyOtp(VerifyOtpRequest request);

    GenericResponse signIn(SignInRequest loginRequest);

    GenericResponse getAccessTokenViaRefreshToken(String refreshToken);

    GenericResponse resendOtp(String request);

    GenericResponse forgotPassword(String request);

    GenericResponse logout(String autoAddaId);

    GenericResponse resetPassword(ResetPasswordRequest request);

    GenericResponse verifyResetPasswordOtp(VerifyOtpRequest request);

    UserResponse getUser(Integer id);

    User getCurrentUser();

    GenericResponse updateRole(Integer id, ERole role);

    GenericResponse removeRole(Integer id, ERole role);

    UserResponse getUserDetailByPhoneNumber(String phoneNumber);

    GenericResponse updateUserProfile(UserUpdateRequest request);

}
