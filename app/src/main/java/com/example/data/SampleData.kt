package com.example.data

object SampleData {
    val initialTransactions = listOf(
        LoanTransaction(
            id = 1,
            date = "30 Jun 2026",
            type = TransactionType.INTEREST_CHARGED,
            amount = 9604.0,
            resultingBalance = 1592956.0,
            note = "June Interest charged (Closing balance: 1,592,956)"
        ),
        LoanTransaction(
            id = 2,
            date = "31 Jul 2026",
            type = TransactionType.PAYMENT,
            amount = 295000.0,
            resultingBalance = 1297956.0,
            note = "Monthly Repayment (Balance drops to 1,297,956)"
        ),
        LoanTransaction(
            id = 3,
            date = "31 Jul 2026",
            type = TransactionType.INTEREST_CHARGED,
            amount = 9884.0,
            resultingBalance = 1307840.0,
            note = "July Interest charged (Balance: 1,307,840)"
        ),
        LoanTransaction(
            id = 4,
            date = "09 Aug 2026",
            type = TransactionType.PAYMENT,
            amount = 97000.0,
            resultingBalance = 1210840.0,
            note = "Part Payment (Resulting balance: 1,210,840)"
        ),
        LoanTransaction(
            id = 5,
            date = "26 Aug 2026",
            type = TransactionType.PAYMENT,
            amount = 43000.0,
            resultingBalance = 1167840.0,
            note = "Part Payment (21,500 + 21,500 = 43,000)"
        ),
        LoanTransaction(
            id = 6,
            date = "31 Aug 2026",
            type = TransactionType.INTEREST_CHARGED,
            amount = 7663.0,
            resultingBalance = 1175503.0,
            note = "August Month-End Interest charged"
        ),
        LoanTransaction(
            id = 7,
            date = "10 Sep 2026",
            type = TransactionType.PAYMENT,
            amount = 21500.0,
            resultingBalance = 1154003.0,
            note = "Payment Made (10th-day payoff of 21,500, balance drops to 1,154,003)"
        ),
        LoanTransaction(
            id = 8,
            date = "27 Sep 2026",
            type = TransactionType.PAYMENT,
            amount = 100000.0,
            resultingBalance = 1054003.0,
            note = "Part Payment / Payoff (1 Lakh paid on 27 Sep, balance drops to 1,054,003)"
        ),
        LoanTransaction(
            id = 9,
            date = "30 Sep 2026",
            type = TransactionType.INTEREST_CHARGED,
            amount = 6930.0,
            resultingBalance = 1060933.0,
            note = "September Month-End Interest charged (Balance: 1,060,933)"
        ),
        LoanTransaction(
            id = 10,
            date = "10 Oct 2026",
            type = TransactionType.PAYMENT,
            amount = 21500.0,
            resultingBalance = 1039433.0,
            note = "Scheduled Monthly EMI Payment (October 2026)"
        ),
        LoanTransaction(
            id = 11,
            date = "31 Oct 2026",
            type = TransactionType.INTEREST_CHARGED,
            amount = 6649.0,
            resultingBalance = 1046082.0,
            note = "October Month-End Interest charged (7.35% 1-14 Oct, 7.6% 15-31 Oct)"
        ),
        LoanTransaction(
            id = 12,
            date = "10 Nov 2026",
            type = TransactionType.PAYMENT,
            amount = 21500.0,
            resultingBalance = 1024582.0,
            note = "Scheduled Monthly EMI Payment (November 2026)"
        ),
        LoanTransaction(
            id = 13,
            date = "17 Nov 2026",
            type = TransactionType.BANK_TRANSFER,
            amount = 1028048.0,
            resultingBalance = 2052630.0,
            note = "Bank Transfer (+₹10,28,048)"
        ),
        LoanTransaction(
            id = 14,
            date = "21 Nov 2026",
            type = TransactionType.BANK_DEDUCTION,
            amount = 1028048.0,
            resultingBalance = 1024582.0,
            note = "Bank Deduction (-₹10,28,048)"
        ),
        LoanTransaction(
            id = 15,
            date = "30 Nov 2026",
            type = TransactionType.INTEREST_CHARGED,
            amount = 7297.0,
            resultingBalance = 1031879.0,
            note = "November Month-End Interest charged (7.6% p.a., incl. 4 days at ₹20,52,630)"
        ),
        LoanTransaction(
            id = 16,
            date = "10 Dec 2026",
            type = TransactionType.PAYMENT,
            amount = 21500.0,
            resultingBalance = 1010379.0,
            note = "Scheduled Monthly EMI Payment (December 2026)"
        )
    )
}
