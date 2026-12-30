package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.DeviceSms

/** صندوق پیامک گوشی (`content://sms/inbox`) و مجوزهای اندروید پیامک؛ فقط خواندن. */
interface DeviceSmsRepository {
    /** `READ_SMS` داده شده (اندروید پایین‌تر از ۶ همیشه). */
    fun canRead(): Boolean

    /** `RECEIVE_SMS` داده شده. */
    fun canReceive(): Boolean

    /**
     * `queryBankSmsFromDevice(limit)`: پیامک‌های صندوق از تازه به کهنه، فقط آن‌ها که [accept] می‌پذیرد، حداکثر [limit] تا. بی مجوز
     * یا با خطا فهرست خالی.
     */
    suspend fun inbox(limit: Int, accept: (String?) -> Boolean): List<DeviceSms>
}
