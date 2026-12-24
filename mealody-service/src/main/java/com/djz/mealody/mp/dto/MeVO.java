package com.djz.mealody.mp.dto;

/** GET /api/mp/me 返回（09 §6.2）：prefs + onboardingDone，新用户 prefs 为 null */
public record MeVO(boolean onboardingDone, PrefsVO prefs) {
}
