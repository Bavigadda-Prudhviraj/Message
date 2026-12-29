package com.prudhviraj.message.service;

import com.prudhviraj.message.config.TwilioProperties;
import com.prudhviraj.message.enums.TemplateType;
import com.prudhviraj.message.util.TemplateProcessor;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;

import java.util.Map;

/**
 * Service class for sending notifications via Email and SMS.
 * Utilizes JavaMailSender for emails and Twilio API for SMS.
 */
@Service
public class MessagingService {

    // Logger for logging information and errors
    private static final Logger log = LoggerFactory.getLogger(MessagingService.class);

    // TemplateProcessor handles loading and filling templates with dynamic values
    private final TemplateProcessor templateProcessor;

    // JavaMailSender is Spring's email sending component
    private final JavaMailSender mailSender;

    // Twilio properties contain account info and sender phone number
    private final TwilioProperties twilioProperties;

    /**
     * Constructor-based dependency injection for required components.
     */
    public MessagingService(TemplateProcessor templateProcessor, JavaMailSender mailSender, TwilioProperties twilioProperties) {
        this.templateProcessor = templateProcessor;
        this.mailSender = mailSender;
        this.twilioProperties = twilioProperties;
    }

    public void sendEmail(String to, String subject, TemplateType templateType, Map<String, Object> values) {
        try {
            // Load the HTML template and replace placeholders with actual values
            String body = templateProcessor.loadAndFillTemplate("email", templateType.getFileName() + ".html", values);

            // Create a MIME email message
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true); // true indicates HTML content

            // Send the email
            mailSender.send(mimeMessage);

            log.info("✅ Email sent to {}", to);
        } catch (Exception e) {
            // Tell the caller, so a failed email is never treated as sent
            throw new NotificationException("Email failed to " + to + ": " + e.getMessage(), e);
        }
    }

    public void sendSms(String to, TemplateType templateType, Map<String, Object> values) {
        try {
            // Load the SMS template and replace placeholders with actual values
            String body = templateProcessor.loadAndFillTemplate("sms", templateType.getFileName() + ".txt", values);

            // Create and send the SMS via Twilio
            Message.creator(
                    new PhoneNumber(to),                          // Recipient number
                    new PhoneNumber(twilioProperties.getPhoneNumber()), // Sender number from Twilio config
                    body                                          // Message content
            ).create();

            log.info("✅ SMS sent to {}", to);
        } catch (Exception e) {
            // Tell the caller, so a failed SMS is never treated as sent
            throw new NotificationException("SMS failed to " + to + ": " + e.getMessage(), e);
        }
    }
}
