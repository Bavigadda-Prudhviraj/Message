package com.prudhviraj.message.enums;

public enum TemplateType {
    ACCOUNT_CREATED("account-created"),
    PASSWORD_RESET("password-reset"),
    TRANSACTION_ALERT("transaction-alert");

    private final String fileName;

    TemplateType(String fileName) {
        this.fileName = fileName;
    }

    public String getFileName() {
        return fileName;
    }
}
