package com.maymoney.app.nativepreview

import android.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.maymoney.app.ui.feature.onboarding.OnboardingViewModel

/**
 * N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱): پنجرهٔ گذرواژهٔ پشتیبان ابری (روشن کردن رمزگذاری یا باز کردن پشتیبان رمزدار ابر) — پنجرهٔ سیستم مثل بقیهٔ
 * پرسش‌های پشتیبان‌گیری. گذرواژه فقط به ViewModel می‌رود (ذخیره در `device_preferences` همین دستگاه)؛ هرگز در لاگ.
 */
internal object CloudPassphraseDialog {
    const val TITLE_ENCRYPT = "رمزگذاری پشتیبان ابری"
    const val TITLE_RESTORE = "گذرواژهٔ پشتیبان ابری"
    const val TEXT_ENCRYPT =
        "گذرواژه‌ای با حداقل ۱۲ نویسه وارد کنید. پشتیبان‌های ابری بعدی با همین گذرواژه رمز می‌شوند؛ بی آن (مثلاً روی گوشی تازه) بازیابی ممکن نیست."
    const val TEXT_RESTORE = "آخرین پشتیبان ابری رمزگذاری شده است؛ گذرواژهٔ آن را وارد کنید."
    const val TEXT_WRONG = "گذرواژه درست نیست؛ دوباره وارد کنید."

    fun show(context: Context, forRestore: Boolean, wrong: Boolean, onResult: (String?) -> Unit) {
        val input = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            gravity = Gravity.CENTER
            isSingleLine = true
        }
        val box = FrameLayout(context).apply {
            val pad = (20 * context.resources.displayMetrics.density).toInt()
            setPadding(pad, pad / 2, pad, 0)
            addView(input)
        }
        AlertDialog.Builder(context)
            .setTitle(if (forRestore) TITLE_RESTORE else TITLE_ENCRYPT)
            .setMessage(if (wrong) TEXT_WRONG else if (forRestore) TEXT_RESTORE else TEXT_ENCRYPT)
            .setView(box)
            .setPositiveButton("تأیید") { _, _ -> onResult(input.text?.toString().orEmpty()) }
            .setNegativeButton("انصراف") { _, _ -> onResult(null) }
            .setCancelable(false)
            .show()
    }
}

/** N20: پرسش گذرواژهٔ پشتیبان رمزدار ابر در گام بازیابی اجرای اول. */
@Composable
internal fun OnboardingCloudEffects(vm: OnboardingViewModel) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()
    LaunchedEffect(state.cloudPassphrase) {
        val wrong = state.cloudPassphrase ?: return@LaunchedEffect
        CloudPassphraseDialog.show(context, forRestore = true, wrong = wrong) { vm.cloudPassphraseEntered(it) }
    }
}
