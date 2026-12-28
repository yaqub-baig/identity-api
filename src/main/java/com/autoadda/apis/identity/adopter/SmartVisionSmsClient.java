package com.autoadda.apis.identity.adopter;

import com.autoadda.apis.identity.exception.OtpNotSentException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.regex.Pattern;

/**
 * The only caller of the SmartVision SMS API. SmartVision answers HTTP 200 even when it rejects a
 * message, with a bare error code such as {@code 1007} as the body, so the body is checked too.
 * Never logs the API key or the message text.
 */
@Slf4j
@Component
public class SmartVisionSmsClient {

    /** SmartVision error responses are a bare 4-digit code starting with 1, e.g. 1007. */
    private static final Pattern ERROR_CODE = Pattern.compile("^1\\d{3}$");

    private final RestTemplate restTemplate;
    private final String apiUrl;
    private final String apiKey;
    private final String senderId;

    @Autowired
    public SmartVisionSmsClient(@Value("${notification.service.sms.api.url}") String apiUrl,
                                @Value("${notification.service.sms.api.key}") String apiKey,
                                @Value("${notification.service.sms.sender.id}") String senderId,
                                @Value("${notification.service.sms.connect-timeout-ms:5000}") int connectTimeoutMs,
                                @Value("${notification.service.sms.read-timeout-ms:10000}") int readTimeoutMs) {
        this(buildRestTemplate(connectTimeoutMs, readTimeoutMs), apiUrl, apiKey, senderId);
    }

    /** For tests only; Spring uses the {@link Autowired} constructor. */
    SmartVisionSmsClient(RestTemplate restTemplate, String apiUrl, String apiKey, String senderId) {
        this.restTemplate = restTemplate;
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
        this.senderId = senderId;
    }

    private static RestTemplate buildRestTemplate(int connectTimeoutMs, int readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        return new RestTemplate(factory);
    }

    /**
     * Sends one SMS.
     *
     * @throws OtpNotSentException if the call fails, returns non-2xx, or SmartVision returns an error code
     */
    public void send(String contact, String message) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("api_key", apiKey);
        params.add("type", "text");
        params.add("contacts", contact);
        params.add("senderid", senderId);
        params.add("msg", message);

        ResponseEntity<String> response;
        try {
            response = restTemplate.exchange(apiUrl, HttpMethod.POST, new HttpEntity<>(params, headers), String.class);
        } catch (RestClientException e) {
            log.warn("SmartVision SMS call failed for {}: {}", contact, e.getClass().getSimpleName());
            throw new OtpNotSentException("SMS provider unreachable");
        }

        int status = response.getStatusCode().value();
        String body = response.getBody() == null ? "" : response.getBody().trim();
        if (!response.getStatusCode().is2xxSuccessful()) {
            log.warn("SmartVision SMS rejected for {}: HTTP {}", contact, status);
            throw new OtpNotSentException("SMS provider returned HTTP " + status);
        }
        if (body.isEmpty()) {
            log.warn("SmartVision SMS for {}: HTTP {} with an empty body, treating as failed", contact, status);
            throw new OtpNotSentException("SMS provider returned an empty response");
        }
        if (ERROR_CODE.matcher(body).matches()) {
            log.warn("SmartVision SMS rejected for {}: error code {}", contact, body);
            throw new OtpNotSentException("SMS provider rejected the message (code " + body + ")");
        }
        // The success body is not logged: its format is undocumented and could echo the message.
        log.info("SmartVision SMS accepted for {} (HTTP {})", contact, status);
    }
}
