package com.maymoney.app.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.maymoney.app.domain.model.DeviceSms
import com.maymoney.app.domain.repository.DeviceSmsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * صندوق پیامک گوشی با همان پرس‌وجوی `MainActivity.queryBankSmsFromDevice`: `content://sms/inbox`، ستون‌های `_id`، `address`،
 * `body`، `date`، از تازه به کهنه؛ فقط پیامک‌هایی که صافی می‌پذیرد شمرده می‌شوند. شناسه `native-sms-<_id یا date>`.
 */
class DeviceSmsRepositoryImpl(context: Context) : DeviceSmsRepository {
    private val appContext: Context = context.applicationContext

    private fun has(permission: String): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            appContext.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    override fun canRead(): Boolean = has(Manifest.permission.READ_SMS)

    override fun canReceive(): Boolean = has(Manifest.permission.RECEIVE_SMS)

    override suspend fun inbox(limit: Int, accept: (String?) -> Boolean): List<DeviceSms> = withContext(Dispatchers.IO) {
        if (!canRead()) return@withContext emptyList()
        val out = mutableListOf<DeviceSms>()
        runCatching {
            appContext.contentResolver.query(
                Uri.parse("content://sms/inbox"), arrayOf("_id", "address", "body", "date"), null, null, "date DESC",
            )?.use { c ->
                while (out.size < limit && c.moveToNext()) {
                    val id = c.getString(0)
                    val address = c.getString(1)
                    val body = c.getString(2)
                    val date = c.getLong(3)
                    if (accept(body)) out += DeviceSms("native-sms-" + (id ?: date.toString()), address.orEmpty(), body.orEmpty(), date)
                }
            }
        }
        out
    }
}
