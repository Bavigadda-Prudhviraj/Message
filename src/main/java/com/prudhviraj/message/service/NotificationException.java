package com.prudhviraj.message.service;

/**
 * Thrown when an email or SMS could not be sent.
 */
public class NotificationException extends RuntimeException {

    public NotificationException(String message, Throwable cause) {
        super(message, cause);
    }
}
