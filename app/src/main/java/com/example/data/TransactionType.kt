package com.example.data

enum class TransactionType(val displayName: String) {
    OPENING_BALANCE("Opening Principal"),
    PAYMENT("Payment / Credit"),
    INTEREST_CHARGED("Interest Debit"),
    BALANCE_UPDATE("Balance Adjustment"),
    BANK_TRANSFER("Bank Transfer (+)"),
    BANK_DEDUCTION("Bank Deduction (-)");

    val isPayment: Boolean
        get() = this == PAYMENT

    val isInterest: Boolean
        get() = this == INTEREST_CHARGED

    val isBankTransfer: Boolean
        get() = this == BANK_TRANSFER

    val isBankDeduction: Boolean
        get() = this == BANK_DEDUCTION
}
