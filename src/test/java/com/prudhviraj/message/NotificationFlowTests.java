package com.prudhviraj.message;

import com.prudhviraj.message.service.MessagingService;
import com.prudhviraj.message.service.NotificationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.stream.binder.test.InputDestination;
import org.springframework.cloud.stream.binder.test.OutputDestination;
import org.springframework.cloud.stream.binder.test.TestChannelBinderConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

/** Runs the real email|sms pipeline in memory. No broker, email or SMS is used. */
@SpringBootTest
@Import(TestChannelBinderConfiguration.class)
class NotificationFlowTests {

    private static final String REQUEST = """
            {"accountNumber":1234567890,"name":"Test","email":"test@example.com","mobileNumber":"+910000000000"}""";

    @Autowired
    private InputDestination input;

    @Autowired
    private OutputDestination output;

    @MockitoBean
    private MessagingService messagingService;

    @BeforeEach
    void clearOutput() {
        output.clear();
    }

    @Test
    void confirmsWhenBothAreSent() {
        assertConfirmed(send());
    }

    @Test
    void confirmsAndStillSendsSmsWhenOnlyEmailFails() {
        failEmail();
        assertConfirmed(send());
        verify(messagingService).sendSms(any(), any(), any());
    }

    @Test
    void confirmsWhenOnlySmsFails() {
        failSms();
        assertConfirmed(send());
    }

    @Test
    void doesNotConfirmWhenBothFail() {
        failEmail();
        failSms();
        assertThat(send()).isNull();
    }

    private Message<byte[]> send() {
        input.send(MessageBuilder.withPayload(REQUEST.getBytes(StandardCharsets.UTF_8)).build(), "send-communication");
        return output.receive(500, "communication-sent");
    }

    private void assertConfirmed(Message<byte[]> message) {
        assertThat(message).isNotNull();
        assertThat(new String(message.getPayload(), StandardCharsets.UTF_8)).isEqualTo("1234567890");
    }

    private void failEmail() {
        doThrow(new NotificationException("email down", null)).when(messagingService).sendEmail(any(), any(), any(), any());
    }

    private void failSms() {
        doThrow(new NotificationException("sms down", null)).when(messagingService).sendSms(any(), any(), any());
    }
}
