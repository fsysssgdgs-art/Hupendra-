package com.example.data.local

import androidx.room.TypeConverter

enum class PaymentStatus(val displayLabel: String) {
    PAID("PAID"),
    PARTIALLY_PAID("PARTIALLY PAID"),
    UNPAID("UNPAID")
}

enum class PaymentMethod(val displayLabel: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    OTHER("Other")
}

class GearUpConverters {
    @TypeConverter
    fun fromPaymentStatus(status: PaymentStatus): String = status.name

    @TypeConverter
    fun toPaymentStatus(value: String): PaymentStatus =
        runCatching { PaymentStatus.valueOf(value) }.getOrDefault(PaymentStatus.UNPAID)

    @TypeConverter
    fun fromPaymentMethod(method: PaymentMethod): String = method.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod =
        runCatching { PaymentMethod.valueOf(value) }.getOrDefault(PaymentMethod.CASH)
}
