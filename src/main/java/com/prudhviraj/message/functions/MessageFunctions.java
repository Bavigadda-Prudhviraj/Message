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
