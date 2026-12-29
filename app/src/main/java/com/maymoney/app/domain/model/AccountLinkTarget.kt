package com.maymoney.app.domain.model

/**
 * سرفصلی که سند می‌تواند با شناسه به آن پیوند بخورد (B155): [id] متن شناسهٔ پایدار JS سرفصل (`id` در `hesabno:accounts_v5`)،
 * [name] نام فعلی و [group] گروه (`expense`، `income`، `bank`، …). سرفصل بی‌شناسه یا با شناسهٔ تکراری پیوندپذیر نیست.
 */
data class AccountLinkTarget(val id: String?, val name: String?, val group: String?)
