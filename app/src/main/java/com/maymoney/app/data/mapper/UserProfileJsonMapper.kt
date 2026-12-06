package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.UserProfile
import kotlinx.serialization.json.JsonObject

/**
 * نگاشت بی‌اتلاف شیء JSON نسخهٔ WebView (`hesabno:user_profile`) ⇄ [UserProfile].
 * `toJson(fromJson(o))` از نظر محتوا برابر `o` است؛ هیچ قاعدهٔ حسابداری تفسیر نمی‌شود.
 */
object UserProfileJsonMapper {
    /** خواندن یک قلم از آرایهٔ JS. */
    fun fromJson(o: JsonObject): UserProfile {
        val r = JsObjectReader(o)
        return UserProfile(
            fullName = r.string("fullName"),
            firstName = r.string("firstName"),
            lastName = r.string("lastName"),
            mobile = r.string("mobile"),
            email = r.string("email"),
            accountType = r.string("accountType"),
            businessName = r.string("businessName"),
            nationalId = r.string("nationalId"),
            businessPhone = r.string("businessPhone"),
            jobTitle = r.string("jobTitle"),
            avatarColor = r.string("avatarColor"),
            avatarEmoji = r.string("avatarEmoji"),
            joinDate = r.string("joinDate"),
            userCode = r.string("userCode"),
            plan = r.string("plan"),
            bio = r.string("bio"),
            syncStatus = r.string("syncStatus"),
            lastBackupDate = r.string("lastBackupDate"),
            extraJson = r.remainingJson(),
        )
    }

    /** بازسازی شیء JSON همان‌طور که JS ذخیره می‌کند. */
    fun toJson(item: UserProfile): JsonObject = JsObjectWriter()
        .string("fullName", item.fullName)
        .string("firstName", item.firstName)
        .string("lastName", item.lastName)
        .string("mobile", item.mobile)
        .string("email", item.email)
        .string("accountType", item.accountType)
        .string("businessName", item.businessName)
        .string("nationalId", item.nationalId)
        .string("businessPhone", item.businessPhone)
        .string("jobTitle", item.jobTitle)
        .string("avatarColor", item.avatarColor)
        .string("avatarEmoji", item.avatarEmoji)
        .string("joinDate", item.joinDate)
        .string("userCode", item.userCode)
        .string("plan", item.plan)
        .string("bio", item.bio)
        .string("syncStatus", item.syncStatus)
        .string("lastBackupDate", item.lastBackupDate)
        .extra(item.extraJson)
        .build()
}
