package com.prudhviraj.message.dto;

/**
 * Passed from the email step to the SMS step, so the last step knows whether the email was sent.
 */
public record EmailOutcome(AccountsMsgDto account, boolean emailSent) {
}
