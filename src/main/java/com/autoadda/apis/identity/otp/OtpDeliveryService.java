package com.autoadda.apis.identity.otp;

import com.autoadda.apis.identity.adopter.NotificationAdaptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Generates an OTP and delivers it through the channels in {@code otp.channels}, in order,
 * stopping at the first one that succeeds. A failing channel never throws out of here.
 */
@Slf4j
@Service
public class OtpDeliveryService {

    private final NotificationAdaptor notificationAdaptor;
    private final List<OtpSender> senders;

    public OtpDeliveryService(NotificationAdaptor notificationAdaptor,
                              List<OtpSender> availableSenders,
                              OtpProperties properties) {
        this.notificationAdaptor = notificationAdaptor;
        Map<String, OtpSender> byChannel = availableSenders.stream()
                .collect(Collectors.toMap(OtpSender::channel, Function.identity()));
        List<OtpSender> ordered = new ArrayList<>();
        for (String channel : properties.getChannels()) {
            OtpSender sender = byChannel.get(channel.trim());
            if (sender == null) {
                throw new IllegalStateException("Unknown OTP channel '" + channel + "' in otp.channels. Available: "
                        + byChannel.keySet());
            }
            ordered.add(sender);
        }
        if (ordered.isEmpty()) {
            throw new IllegalStateException("otp.channels must list at least one channel. Available: "
                    + byChannel.keySet());
        }
        this.senders = List.copyOf(ordered);
        log.info("OTP channels in order: {}", senders.stream().map(OtpSender::channel).toList());
    }

    public OtpDeliveryResult deliver(OtpRecipient recipient) {
        String otp = notificationAdaptor.generateAndStoreOtp(recipient.mobileNumber(), recipient.email());
        for (OtpSender sender : senders) {
            if (!sender.canSend(recipient)) {
                continue;
            }
            try {
                sender.send(recipient, otp);
                log.info("OTP delivered via {} for mobile {}", sender.channel(), recipient.mobileNumber());
                return new OtpDeliveryResult(sender.label());
            } catch (Exception e) {
                log.warn("OTP delivery via {} failed for mobile {}: {}",
                        sender.channel(), recipient.mobileNumber(), e.getMessage());
            }
        }
        log.error("OTP delivery failed on every channel for mobile {}", recipient.mobileNumber());
        return OtpDeliveryResult.failed();
    }
}
