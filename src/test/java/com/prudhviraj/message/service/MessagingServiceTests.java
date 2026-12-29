package com.prudhviraj.message.service;

import com.prudhviraj.message.config.TwilioProperties;
import com.prudhviraj.message.enums.TemplateType;
import com.prudhviraj.message.util.TemplateProcessor;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MessagingServiceTests {

    private final TemplateProcessor templates = mock(TemplateProcessor.class);
    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final MessagingService service = new MessagingService(templates, mailSender, new TwilioProperties());

    @Test
    void reportsFailedEmail() {
        when(templates.loadAndFillTemplate(any(), any(), any())).thenReturn("body");
        when(mailSender.createMimeMessage()).thenThrow(new MailSendException("mail server down"));

        assertThatThrownBy(() -> service.sendEmail("test@example.com", "Hi", TemplateType.ACCOUNT_CREATED, Map.of()))
                .isInstanceOf(NotificationException.class).hasMessageContaining("mail server down");
    }

    @Test
    void reportsFailedSms() {
        when(templates.loadAndFillTemplate(any(), any(), any())).thenThrow(new RuntimeException("template missing"));

        assertThatThrownBy(() -> service.sendSms("+910000000000", TemplateType.ACCOUNT_CREATED, Map.of()))
                .isInstanceOf(NotificationException.class).hasMessageContaining("template missing");
    }
}
