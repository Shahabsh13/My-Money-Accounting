package com.maymoney.app.domain.model

/** یک اسلاید تور معرفی (`slides[i].t` / `.b` در `showIntro`)؛ [art] شمارهٔ تصویر SVG همان اسلاید (۰…۳). */
data class OnboardingSlide(val title: String, val body: String, val art: Int)
