package com.prudhviraj.message.functions;

import com.prudhviraj.message.dto.AccountsMsgDto;
import com.prudhviraj.message.dto.EmailOutcome;
import com.prudhviraj.message.enums.TemplateType;
import com.prudhviraj.message.service.MessagingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.Map;
import java.util.function.Function;

/**
 * Configuration class defining Spring Cloud Function beans for sending email and SMS notifications.
 * This class uses MessagingService to handle the actual sending of emails and SMS messages.
 * Each function processes an AccountsMsgDto input, sends a notification, and returns the appropriate output.
 */
@Configuration
public class MessageFunctions {

    private static final Logger log = LoggerFactory.getLogger(MessageFunctions.class);

    private final MessagingService messagingService;

    /**
     * Constructor to inject MessagingService dependency.
     * @param messagingService Service responsible for sending emails and SMS messages.
     */
    public MessageFunctions(MessagingService messagingService) {
        this.messagingService = messagingService;
    }

    /**
     * Function bean to send an email notification for account creation.
     * Uses MessagingService to send an email with a template (email/account-created.html).
     * The template is populated with name, accountNumber, and mobileNumber from AccountsMsgDto.
     * A failed email does not stop the SMS step.
     * @return Function that takes AccountsMsgDto and returns it with whether the email was sent.
     */
    @Bean
    public Function<AccountsMsgDto, EmailOutcome> email() {
        return dto -> {
            // Log the start of the email process with account number and email
            log.info("📧 Starting email process for accountNumber={} email={}", dto.accountNumber(), dto.email());

            boolean emailSent = false;
            try {
                // Ensure the email template exists at src/main/resources/templates/email/account-created.html
                // If you get an error like "Failed to load template: email/account-created.html":
                // 1. Verify the file exists in src/main/resources/templates/email/
                // 2. Check that the file name is exactly "account-created.html"
                // 3. Ensure the file contains placeholders like ${name}, ${accountNumber}, ${mobileNumber}
                // Example template content:
                // <h1>Welcome ${name}!</h1>
                // <p>Your account number is ${accountNumber}.</p>
                // <p>Registered with phone ${mobileNumber}.</p>

                // Send email using MessagingService with the ACCOUNT_CREATED template
                messagingService.sendEmail(
                        dto.email(),
                        "Welcome, " + dto.name(),
                        TemplateType.ACCOUNT_CREATED,
                        Map.of(
                                "name", dto.name(),
                                "accountNumber", dto.accountNumber(),
                                "mobileNumber", dto.mobileNumber()
                        )
                );

                emailSent = true;
                // Log successful email sending
                log.info("✅ Email sent successfully for accountNumber={} email={}", dto.accountNumber(), dto.email());
            } catch (Exception e) {
                // Log any errors during email sending, including the stack trace for debugging
                log.error("❌ Failed to send email for accountNumber={} email={}. Error: {}",
                        dto.accountNumber(), dto.email(), e.getMessage(), e);
            }

            return new EmailOutcome(dto, emailSent);
        };
    }

    /**
     * Function bean to send an SMS notification for account creation.
     * Uses MessagingService to send an SMS with a template (sms/account-created.txt).
     * The template is populated with name, accountNumber, and mobileNumber from AccountsMsgDto.
     * @return Function that returns the accountNumber if the email or the SMS was sent, or null if both failed.
     *         Null publishes nothing, so the accounts service does not mark the customer as notified.
     */
    @Bean
    public Function<EmailOutcome, Long> sms() {
        return outcome -> {
            AccountsMsgDto dto = outcome.account();
            // Log the start of the SMS process with account number and mobile number
            log.info("📱 Starting SMS process for accountNumber={} mobileNumber={}", dto.accountNumber(), dto.mobileNumber());

            boolean smsSent = false;
            try {
                // Ensure the SMS template exists at src/main/resources/templates/sms/account-created.txt
                // If you get an error like "Failed to load template: sms/account-created.txt":
                // 1. Verify the file exists in src/main/resources/templates/sms/
                // 2. Check that the file name is exactly "account-created.txt"
                // 3. Ensure the file contains placeholders like ${name}, ${accountNumber}, ${mobileNumber}
                // Example template content:
                // Hey buddy ${name}! Your account number is ${accountNumber}. Registered with phone ${mobileNumber}. Welcome aboard!

                // To check the Twilio "From" number:
                // 1. Log in to your Twilio Console at https://www.twilio.com/console
                // 2. Go to Phone Numbers > Active Numbers (or visit https://www.twilio.com/console/phone-numbers/active)
                // 3. Verify that the number (e.g., +916302610681) is listed as an active Twilio-owned number with SMS capability
                // 4. If not listed, purchase a number: Go to Phone Numbers > Buy a Number, select a number with SMS capability for India
                // 5. Update twilio.phoneNumber in application.properties with the purchased number

                // If you get an error like "The number +919666789683 is unverified":
                // 1. Log in to your Twilio Console at https://www.twilio.com/console
                // 2. Go to Phone Numbers > Verified Caller IDs (or visit https://www.twilio.com/console/phone-numbers/verified)
                // 3. Click "Verify a Number" and add the recipient number (e.g., +919666789683)
                // 4. Follow the prompts to send a verification code to the number and enter it to verify
                // Note: Trial accounts can only send SMS to verified numbers. Upgrade to a paid account to send to unverified numbers.

                // Send SMS using MessagingService with the ACCOUNT_CREATED template
                messagingService.sendSms(
                        dto.mobileNumber(),
                        TemplateType.ACCOUNT_CREATED,
                        Map.of(
                                "name", dto.name(),
                                "accountNumber", dto.accountNumber(),
                                "mobileNumber", dto.mobileNumber()
                        )
                );

                smsSent = true;
                // Log successful SMS sending
                log.info("✅ SMS sent successfully for accountNumber={} mobileNumber={}", dto.accountNumber(), dto.mobileNumber());
            } catch (Exception e) {
                // Log any errors during SMS sending, including the stack trace for debugging
                log.error("❌ Failed to send SMS for accountNumber={} mobileNumber={}. Error: {}",
                        dto.accountNumber(), dto.mobileNumber(), e.getMessage(), e);
            }

            if (!outcome.emailSent() && !smsSent) {
                log.error("❌ Customer NOT notified: email and SMS both failed for accountNumber={}", dto.accountNumber());
                return null;
            }

            // Return the account number from the input DTO
            return dto.accountNumber();
        };
    }
}
/**
package com.prudhviraj.message.functions;

import com.prudhviraj.message.dto.AccountsMsgDto;
import com.prudhviraj.message.config.TwilioProperties;
import com.twilio.Twilio;
import com.twilio.exception.ApiException;
import com.twilio.rest.api.v2010.account.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;

@Configuration
public class MessageFunctions {

    private static final Logger log = LoggerFactory.getLogger(MessageFunctions.class);

    private final JavaMailSender mailSender;
    private final TwilioProperties twilioProperties;

    public MessageFunctions(JavaMailSender mailSender, TwilioProperties twilioProperties) {
        this.mailSender = mailSender;
        this.twilioProperties = twilioProperties;

        // Initialize Twilio with values from properties
        Twilio.init(twilioProperties.getAccountSid(), twilioProperties.getAuthToken());
    }

    @Bean
    public Function<AccountsMsgDto, AccountsMsgDto> email() {
        return accountsMsgDto -> {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(accountsMsgDto.email());
                message.setSubject("Welcome to Save Money Bank, " + accountsMsgDto.name());

                String emailBody = String.format(
                        "Dear %s,\n\n"
                                + "Thank you for joining Save Money Bank! We are excited to have you onboard.\n\n"
                                + "Here are your account details:\n"
                                + "   • Account Number: %d\n"
                                + "   • Registered Mobile: %s\n"
                                + "   • Registration Date: %s\n\n"
                                + "You can log in anytime to manage your account securely.\n\n"
                                + "If you have any questions, feel free to reach out to our 24x7 support team.\n\n"
                                + "Best regards,\n"
                                + "Save Money Bank Customer Care\n"
                                + "prudhvirajd852@gmail.com\n"
                                + "+916302610681\n",
                        accountsMsgDto.name(),
                        accountsMsgDto.accountNumber(),
                        accountsMsgDto.mobileNumber(),
                        LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"))
                );

                message.setText(emailBody);

                mailSender.send(message);

                log.info("✅ Email sent to {}", accountsMsgDto.email());
            } catch (Exception e) {
                log.error("❌ Email failed to {}: {}", accountsMsgDto.email(), e.getMessage());
            }
            return accountsMsgDto;
        };
    }

    @Bean
    public Function<AccountsMsgDto, Long> sms() {
        return accountsMsgDto -> {
            try {
                String fromNumber = twilioProperties.getPhoneNumber();
                String toNumber = accountsMsgDto.mobileNumber();

                // Validate phone numbers are in E.164 format (e.g., +919666789683)
                if (fromNumber == null || !fromNumber.startsWith("+")) {
                    throw new IllegalArgumentException("Invalid Twilio phone number: " + fromNumber);
                }
                if (toNumber == null || !toNumber.startsWith("+")) {
                    throw new IllegalArgumentException("Invalid recipient phone number: " + toNumber);
                }

                // To check the "From" number (Twilio phone number):
                // 1. Log in to your Twilio Console at https://www.twilio.com/console
                // 2. Go to Phone Numbers > Active Numbers
                // 3. Verify that the number (e.g., +916302610681) is listed as an active Twilio-owned number with SMS capability
                // 4. If not listed, purchase a number with SMS capability for India
                // 5. Update twilio.phoneNumber in application.properties with the purchased number

                // If you get an error like "The number +919666789683 is unverified":
                // 1. Log in to your Twilio Console
                // 2. Go to Phone Numbers > Verified Caller IDs
                // 3. Click "Verify a Number" and add the recipient number
                // 4. Follow the prompts to verify
                // Note: Trial accounts can only send SMS to verified numbers. Upgrade to paid to send to unverified numbers.

                String smsBody = String.format(
                        "Hello %s, welcome to Save Money Bank! \n"
                                + "Your Account Number: %d\n"
                                + "Registered Mobile: %s\n\n"
                                + "Thank you for choosing us.\n"
                                + "- Save Money Bank",
                        accountsMsgDto.name(),
                        accountsMsgDto.accountNumber(),
                        toNumber
                );

                log.info("Sending SMS from {} to {}", fromNumber, toNumber);
                Message.creator(
                        new com.twilio.type.PhoneNumber(toNumber),
                        new com.twilio.type.PhoneNumber(fromNumber),
                        smsBody
                ).create();

                log.info("✅ SMS sent to {}", toNumber);
            } catch (ApiException e) {
                log.error("❌ SMS failed to {}: {}", accountsMsgDto.mobileNumber(), e.getMessage(), e);
            } catch (Exception e) {
                log.error("❌ Unexpected error sending SMS to {}: {}", accountsMsgDto.mobileNumber(), e.getMessage(), e);
            }
            return accountsMsgDto.accountNumber();
        };
    }
}
*/