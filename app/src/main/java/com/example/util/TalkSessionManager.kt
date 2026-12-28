package com.example.util

import android.content.Context
import android.os.SystemClock

/**
 * "이야기하기" (Gemini Live) 한 번의 외출을 기록해, 어르신이 실제로 1분 이상 대화하고
 * 앱으로 돌아왔을 때만 전면광고를 한 번 띄울 수 있게 판단한다.
 *
 * - 시작 시각은 이야기하기가 성공적으로 열린 직후 기록한다.
 * - 앱이 실제로 백그라운드로 내려간(onStop) 뒤에 돌아온(onResume) 경우에만 한 번 판정한다.
 *   (광고가 뜬 뒤 닫혀서 다시 onResume이 불려도 같은 대화로 두 번 판정하지 않는다.)
 * - 프로세스가 제미나이 화면에서 종료됐다 돌아오는 경우까지 유지되도록 SharedPreferences에 저장한다.
 */
object TalkSessionManager {
    const val MIN_TALK_DURATION_MS = 60_000L

    private const val PREFS_NAME = "talk_ad_session"
    private const val KEY_STARTED_AT_ELAPSED_MS = "started_at_elapsed_ms"
    private const val KEY_LEFT_APP = "left_app"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun onTalkLaunched(context: Context) {
        prefs(context).edit()
            .putLong(KEY_STARTED_AT_ELAPSED_MS, SystemClock.elapsedRealtime())
            .putBoolean(KEY_LEFT_APP, false)
            .apply()
    }

    fun onHostStopped(context: Context) {
        val p = prefs(context)
        val startedAt = p.getLong(KEY_STARTED_AT_ELAPSED_MS, 0L)
        if (startedAt > 0L && !p.getBoolean(KEY_LEFT_APP, false)) {
            p.edit().putBoolean(KEY_LEFT_APP, true).apply()
        }
    }

    /**
     * Activity.onResume에서 호출한다.
     * 1분 이상 머물다 돌아온 대화일 때만 true를 반환하고, 그 세션은 즉시 지운다.
     */
    fun consumeReturnedTalk(context: Context): Boolean {
        val p = prefs(context)
        val startedAt = p.getLong(KEY_STARTED_AT_ELAPSED_MS, 0L)
        val leftApp = p.getBoolean(KEY_LEFT_APP, false)
        if (startedAt <= 0L || !leftApp) return false
        p.edit().clear().apply()
        val elapsed = SystemClock.elapsedRealtime() - startedAt
        return elapsed >= MIN_TALK_DURATION_MS
    }
}
