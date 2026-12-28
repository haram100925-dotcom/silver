package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R
import java.util.Calendar
import kotlin.random.Random

enum class GreetingTimeSlot {
    ANY,
    MORNING,
    AFTERNOON,
    EVENING
}

data class HomeGreeting(
    val id: String,
    val title: String,
    val prefix: String,
    val highlight: String,
    val suffix: String,
    val timeSlot: GreetingTimeSlot = GreetingTimeSlot.ANY,
    @DrawableRes val heroResId: Int = R.drawable.img_family_support_hero
)

object HomeGreetingCatalog {

    val allGreetings: List<HomeGreeting> = listOf(
        // 건강 · 안부 (상시)
        HomeGreeting(
            id = "health_1",
            title = "건강하세요",
            prefix = "오늘도 ",
            highlight = "편안하고 건강한",
            suffix = " 하루 보내세요!",
            heroResId = R.drawable.hero_walk_health
        ),
        HomeGreeting(
            id = "health_2",
            title = "평안하세요",
            prefix = "몸도 마음도 ",
            highlight = "든든하고 편안한",
            suffix = " 날 되세요!",
            heroResId = R.drawable.hero_hobby_mind
        ),
        HomeGreeting(
            id = "health_3",
            title = "웃는 하루",
            prefix = "오늘도 ",
            highlight = "환한 미소가 가득한",
            suffix = " 하루예요!",
            heroResId = R.drawable.hero_family_grandchild
        ),
        HomeGreeting(
            id = "health_4",
            title = "잘 지내시죠",
            prefix = "물 한 잔 드시고 ",
            highlight = "건강을 챙기는",
            suffix = " 하루 보내요!",
            heroResId = R.drawable.hero_tea_meal
        ),
        HomeGreeting(
            id = "health_5",
            title = "기분 좋은 날",
            prefix = "가볍게 기지개 펴고 ",
            highlight = "활기찬 하루",
            suffix = " 보내세요!",
            heroResId = R.drawable.hero_walk_health
        ),
        // 사랑 · 응원 (상시)
        HomeGreeting(
            id = "love_1",
            title = "사랑합니다",
            prefix = "언제나 어르신의 ",
            highlight = "따뜻한 일상",
            suffix = "을 응원해요!",
            heroResId = R.drawable.img_family_support_hero
        ),
        HomeGreeting(
            id = "love_2",
            title = "감사합니다",
            prefix = "늘 곁에 계셔서 ",
            highlight = "더없이 든든하고",
            suffix = " 소중합니다!",
            heroResId = R.drawable.img_family_support_hero
        ),
        HomeGreeting(
            id = "love_3",
            title = "행복하세요",
            prefix = "오늘 하루도 ",
            highlight = "좋은 일만 가득한",
            suffix = " 날이길 바라요!",
            heroResId = R.drawable.hero_family_grandchild
        ),
        HomeGreeting(
            id = "love_4",
            title = "응원합니다",
            prefix = "어르신의 멋진 ",
            highlight = "모든 걸음과 순간",
            suffix = "을 응원할게요!",
            heroResId = R.drawable.hero_walk_health
        ),
        HomeGreeting(
            id = "love_5",
            title = "최고예요",
            prefix = "오늘도 참 멋지게 ",
            highlight = "빛나는 하루",
            suffix = "를 보내고 계세요!",
            heroResId = R.drawable.hero_season_window
        ),
        // 시간대 맞춤 (아침)
        HomeGreeting(
            id = "morning_1",
            title = "좋은 아침",
            prefix = "상쾌한 공기와 함께 ",
            highlight = "기분 좋은 하루",
            suffix = " 시작하세요!",
            timeSlot = GreetingTimeSlot.MORNING,
            heroResId = R.drawable.hero_season_window
        ),
        HomeGreeting(
            id = "morning_2",
            title = "상쾌한 하루",
            prefix = "따뜻한 차 한 잔과 ",
            highlight = "건강한 아침",
            suffix = " 맞이하셨나요?",
            timeSlot = GreetingTimeSlot.MORNING,
            heroResId = R.drawable.hero_tea_meal
        ),
        // 시간대 맞춤 (낮)
        HomeGreeting(
            id = "afternoon_1",
            title = "맛점 하세요",
            prefix = "든든한 식사로 ",
            highlight = "건강과 기력",
            suffix = " 꼭 챙기세요!",
            timeSlot = GreetingTimeSlot.AFTERNOON,
            heroResId = R.drawable.hero_tea_meal
        ),
        HomeGreeting(
            id = "afternoon_2",
            title = "즐거운 오후",
            prefix = "잠깐 쉬어가며 ",
            highlight = "여유롭고 편안한",
            suffix = " 오후 보내세요!",
            timeSlot = GreetingTimeSlot.AFTERNOON,
            heroResId = R.drawable.hero_hobby_mind
        ),
        // 시간대 맞춤 (저녁 · 밤)
        HomeGreeting(
            id = "evening_1",
            title = "편안한 저녁",
            prefix = "오늘 하루 수고한 ",
            highlight = "따뜻하고 아늑한",
            suffix = " 밤 되세요!",
            timeSlot = GreetingTimeSlot.EVENING,
            heroResId = R.drawable.hero_season_window
        ),
        HomeGreeting(
            id = "evening_2",
            title = "포근한 밤",
            prefix = "걱정은 내려놓고 ",
            highlight = "깊고 편안한 쉼",
            suffix = " 누리세요!",
            timeSlot = GreetingTimeSlot.EVENING,
            heroResId = R.drawable.hero_hobby_mind
        )
    )

    fun slotForHour(hourOfDay: Int): GreetingTimeSlot = when (hourOfDay) {
        in 5..10 -> GreetingTimeSlot.MORNING
        in 11..17 -> GreetingTimeSlot.AFTERNOON
        else -> GreetingTimeSlot.EVENING
    }

    fun candidatesForHour(hourOfDay: Int): List<HomeGreeting> {
        val currentSlot = slotForHour(hourOfDay)
        return allGreetings.filter { it.timeSlot == GreetingTimeSlot.ANY || it.timeSlot == currentSlot }
    }

    fun currentHourOfDay(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    fun nextRandomGreeting(
        hourOfDay: Int = currentHourOfDay(),
        previousId: String? = null,
        random: Random = Random.Default
    ): HomeGreeting {
        val candidates = candidatesForHour(hourOfDay)
        if (candidates.size <= 1) return candidates.firstOrNull() ?: allGreetings.first()
        val filtered = if (previousId != null) {
            candidates.filterNot { it.id == previousId }
        } else {
            candidates
        }
        val pool = filtered.ifEmpty { candidates }
        return pool[random.nextInt(pool.size)]
    }
}
