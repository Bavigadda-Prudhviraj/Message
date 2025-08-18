package com.prudhviraj.message.config;

import com.twilio.Twilio;
import org.springframework.context.annotation.Configuration;
import jakarta.annotation.PostConstruct;

@Configuration
public class TwilioConfig {

    private final TwilioProperties twilioProperties;

    public TwilioConfig(TwilioProperties twilioProperties) {
        this.twilioProperties = twilioProperties;
    }

    @PostConstruct
    public void init() {
        Twilio.init(twilioProperties.getAccountSid(), twilioProperties.getAuthToken());
        System.out.println("Twilio initialized with account: " + twilioProperties.getAccountSid());
    }
}
