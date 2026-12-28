package com.autoadda.apis.identity.adopter;

import com.autoadda.apis.identity.dao.UserRepository;
import com.autoadda.apis.identity.entity.User;
import com.autoadda.apis.identity.exception.EmailSendingException;
import com.autoadda.apis.identity.exception.OtpNotSentException;
import com.autoadda.apis.identity.exception.OtpExpiredException;
import com.autoadda.apis.identity.exception.ResourceNotFoundException;
import com.autoadda.apis.identity.request.EmailRequest;
import com.autoadda.apis.identity.request.SmsRequest;
import com.autoadda.apis.identity.request.VerifyOtpRequest;
import com.autoadda.apis.identity.response.GenericResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;

import jakarta.mail.internet.MimeMessage;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class NotificationAdaptor {
    public static final String SUCCESS = "success";
    private final UserRepository userRepository;
    private final JavaMailSender mailSender;
    private final SmartVisionSmsClient smsClient;

    @Value("${spring.mail.username}")
    private String senderEmail;

    private final Map<String, Map.Entry<String, LocalDateTime>> otpStorage = new ConcurrentHashMap<>();

    public NotificationAdaptor(UserRepository userRepository, JavaMailSender mailSender,
                               SmartVisionSmsClient smsClient) {
        this.userRepository = userRepository;
        this.mailSender = mailSender;
        this.smsClient = smsClient;
    }

    private String generateSecureOtp() {
        SecureRandom random = new SecureRandom();

        return String.valueOf(random.nextInt(900000) + 100000);
    }

    /**
     * Generates a single OTP and stores it under the mobile number key and,
     * when present, the email key too, so either identifier resolves the same OTP.
     */
    public String generateAndStoreOtp(String mobileNumber, String email) {
        String otp = generateSecureOtp();
        LocalDateTime expiry = LocalDateTime.now().plusMinutes(5);
        otpStorage.put(mobileNumber, Map.entry(otp, expiry));
        if (email != null && !email.isBlank()) {
            otpStorage.put(email, Map.entry(otp, expiry));
        }
        return otp;
    }

    public boolean verifyOtp(VerifyOtpRequest request) {
        String mobileNumber = request.getMobileNumber();
        String otp = request.getOtp();
        Map.Entry<String, LocalDateTime> entry = otpStorage.get(mobileNumber);
        if (entry == null) {
            return false;
        }
        String storedOtp = entry.getKey();
        LocalDateTime expiryTime = entry.getValue();
        if (otp.equals(storedOtp)) {
            if (LocalDateTime.now().isBefore(expiryTime)) {
                otpStorage.remove(mobileNumber);
                return true;
            } else {
                throw new OtpExpiredException("OTP has expired");
            }
        }
        return false;
    }

    /** Sends a free-text SMS. Throws {@link OtpNotSentException} if SmartVision does not accept it. */
    public GenericResponse sendSms(SmsRequest request) {
        smsClient.send(request.getPhoneNumber(), request.getMessage());
        return messageSent();
    }

    public GenericResponse sendSms(Integer userId, SmsRequest request) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        smsClient.send(user.getMobileNumber(), request.getMessage());
        return messageSent();
    }

    private static GenericResponse messageSent() {
        return GenericResponse.builder()
                .status(SUCCESS)
                .code("200")
                .message("message  sent successfully")
                .build();
    }

    @Retryable(
            value = {Exception.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 2000, multiplier = 2, maxDelay = 10000)
    )
    public GenericResponse sendEmail(Integer userId, EmailRequest request) {
        User user = userRepository.findById(userId).orElseThrow(()-> new ResourceNotFoundException("user with this id not found"));
        validateUserEmail(user);
        request.setTo(user.getEmail());
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(senderEmail);
            helper.setTo(request.getTo());
            helper.setSubject(request.getSubject());
            helper.setText(request.getBody(), true);
            mailSender.send(message);
            log.info("Email sent successfully to: {}", request.getTo());
            return GenericResponse.builder()
                    .status(SUCCESS)
                    .code("200")
                    .message("Email sent successfully")
                    .build();
        } catch (Exception e) {
            log.error("Failed to send email to: {}", request.getTo(), e);
            throw new EmailSendingException("Failed to send email", e);
        }
    }

    @Recover
    public GenericResponse recoverFromEmailSendFailure(Exception e, Integer userId, EmailRequest request) {
        log.error("Failed to send email after retries to user: {}", userId, e);
        throw new EmailSendingException("Email service temporarily unavailable. Please try again later.", e);
    }

    private void validateUserEmail(User user) {
        if(user.getEmail() == null || user.getEmail().isBlank()) {
            throw new IllegalArgumentException("User email is required");
        }
    }

}
