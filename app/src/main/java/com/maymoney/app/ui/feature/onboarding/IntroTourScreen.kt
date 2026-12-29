package com.maymoney.app.ui.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.OnboardingSlide
import com.maymoney.app.ui.feature.fiscal.FT
import com.maymoney.app.ui.feature.fiscal.fiscalTap
import com.maymoney.app.ui.feature.onboarding.OnboardingDraw.cssOutline
import com.maymoney.app.ui.feature.onboarding.OnboardingDraw.cssShadow
import com.maymoney.app.ui.feature.onboarding.OnboardingDraw.radialGlow

/**
 * تور معرفی (`showIntro` در 217، `#hesabno-intro-tour` در 235): پس‌زمینهٔ #071115 با درخشش دایره‌ای ۱۵٪/۱۰٪، کارت ۴۲۰ حداکثر با
 * padding ۲۲، ردیف «MY MONEY»، قاب تصویر ۲۵۰ (padding ۸)، شمارهٔ «۱ از ۴»، عنوان ۲۲/۳۳، متن ۱۳/۲۴٫۷، نقطه‌ها (فعال ۱۸×۶) و دو دکمهٔ ۴۴
 * («رد کردن» راست، «بعدی ←» چپ با حلقهٔ فوکوس ۲px در فاصلهٔ ۲px — `next.focus()` در `render()`). جعبه‌های حاشیه‌دار: padding = CSS + ۱.
 */
@Composable
internal fun IntroTourScreen(
    slides: List<OnboardingSlide>,
    index: Int,
    kicker: String,
    brand: String,
    nextLabel: String,
    skipLabel: String,
    p: OnboardingPalette,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    val slide = slides[index]
    BoxWithConstraints(
        Modifier.fillMaxSize().background(p.IntroPage).drawBehind { radialGlow(0.15f, 0.10f, p.IntroGlow, 0.38f, circle = true) },
    ) {
    // وسط صفحه مثل `display:grid; place-items:center` لایه (کارت ۵۴۳ بلند در ۱۶۴٫۸)، با اسکرول وقتی بلندتر از صفحه است.
    val minHeight = maxHeight - 36.dp
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
    Box(Modifier.fillMaxWidth().heightIn(min = minHeight), contentAlignment = Alignment.Center) {
        val cardShape = RoundedCornerShape(26.dp)
        Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth()
                .cssShadow(p.IntroCardShadow, if (p.IntroCardBorder == LIGHT_BORDER) 8.dp else 24.dp, if (p.IntroCardBorder == LIGHT_BORDER) 24.dp else 70.dp, 26.dp)
                .clip(cardShape)
                .drawWithCache {
                    val brush = OnboardingDraw.linear(145f, size, 0f to p.IntroCardFrom, 1f to p.IntroCardTo)
                    onDrawBehind { drawRect(brush) }
                }
                .border(1.dp, p.IntroCardBorder, cardShape)
                .padding(23.dp),
        ) {
            FT(brand, 11f, p.IntroText, FontWeight.Bold, 16.5f, tracking = 0.08f)
            Spacer(Modifier.height(8.dp))
            val artShape = RoundedCornerShape(20.dp)
            Box(
                Modifier.fillMaxWidth().height(250.dp).clip(artShape)
                    .drawWithCache {
                        val brush = OnboardingDraw.linear(160f, size, 0f to p.ArtFrom, 1f to p.ArtTo)
                        onDrawBehind { drawRect(brush) }
                    }
                    .border(1.dp, p.ArtBorder, artShape)
                    .padding(9.dp),
            ) {
                OnboardingArt(slide.art, Modifier.fillMaxSize())
            }
            Spacer(Modifier.height(20.dp))
            FT(kicker, 11f, p.Kicker, FontWeight.Bold, 16.5f, mono = true)
            Spacer(Modifier.height(8.dp))
            FT(slide.title, 22f, p.IntroTitle, FontWeight.Normal, 33f)
            Spacer(Modifier.height(6.dp))
            FT(slide.body, 13f, p.IntroBody, FontWeight.Normal, 24.7f, maxLines = 4, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                slides.indices.forEach { i ->
                    Box(
                        Modifier.size(if (i == index) 18.dp else 6.dp, 6.dp).clip(RoundedCornerShape(9.dp))
                            .background(if (i == index) p.DotOn else p.DotOff),
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.height(44.dp).clip(RoundedCornerShape(13.dp)).background(p.SkipBg)
                        .semantics { role = Role.Button }.fiscalTap(onSkip).padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) { FT(skipLabel, 12f, p.SkipText, FontWeight.Bold, 18f) }
                Box(
                    Modifier.height(44.dp)
                        .cssOutline(p.NextRing, 2.dp, 2.dp, 13.dp)
                        .cssShadow(p.NextShadow, 8.dp, 20.dp, 13.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .drawWithCache {
                            val brush = OnboardingDraw.linear(110f, size, 0f to p.NextFrom, 1f to p.NextTo)
                            onDrawBehind { drawRect(brush) }
                        }
                        .semantics { role = Role.Button }.fiscalTap(onNext).padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) { FT(nextLabel, 12f, p.NextText, FontWeight.Bold, 18f) }
            }
        }
    }
    }
    }
}

private val LIGHT_BORDER = androidx.compose.ui.graphics.Color(0xFFE2E8F0)
