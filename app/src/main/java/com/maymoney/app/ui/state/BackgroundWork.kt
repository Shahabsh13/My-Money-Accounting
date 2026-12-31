package com.maymoney.app.ui.state

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * N25 (کارایی، B204): رشتهٔ پس‌زمینهٔ کار سنگین ViewModelها (خواندن همهٔ اسناد، ساختن گزارش، قالب‌بندی ردیف‌ها).
 *
 * پیش‌تر همهٔ این کار در `viewModelScope` روی رشتهٔ اصلی اجرا می‌شد (Room فقط خود کوئری را به IO می‌برد) و با دادهٔ بزرگ هنگام
 * حرکت ورود صفحه قاب‌ها می‌افتاد. ViewModelها محاسبهٔ وضعیت تازه را در [run] می‌گذارند و نتیجه را روی رشتهٔ اصلی منتشر می‌کنند؛ اگر
 * کار در این میان لغو شده باشد (`job?.cancel()` با کنش تازه)، `withContext` هنگام بازگشت لغو را می‌اندازد و وضعیت کهنه منتشر نمی‌شود.
 *
 * - میزبان (`NativeMigrationPreviewActivity.onCreate`) [install] را صدا می‌زند: یک خط پس‌زمینهٔ **تک‌رشته‌ای** روی `Dispatchers.Default`
 *   تا دو محاسبه هرگز هم‌زمان اجرا نشوند (همان ترتیب رشتهٔ اصلی پیشین؛ کش‌های مشترک use caseها نیاز به قفل ندارند).
 * - بی [install] (آزمون‌های JVM با `UnconfinedTestDispatcher`) [run] همان‌جا اجرا می‌شود: رفتار و ترتیب پیشین، بی تغییر هیچ آزمون.
 */
object BackgroundWork {
    @Volatile
    var context: CoroutineContext = EmptyCoroutineContext
        private set

    @OptIn(ExperimentalCoroutinesApi::class)
    fun install(dispatcher: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1)) {
        context = dispatcher
    }

    fun reset() {
        context = EmptyCoroutineContext
    }

    suspend fun <T> run(block: suspend CoroutineScope.() -> T): T = withContext(context, block)
}
