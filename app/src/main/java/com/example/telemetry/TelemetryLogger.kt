package com.egyphs.agalaqoddam.telemetry

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics

interface TelemetryLogger {
    fun logLevelStart(levelNumber: Int)
    fun logFirstActionSuccess(levelNumber: Int, secondsElapsed: Int)
    fun logUndoUsed(levelNumber: Int, moveCount: Int, isTactical: Boolean)
    fun logHintRequested(levelNumber: Int, tier: Int, source: String)
    fun logLevelComplete(levelNumber: Int, movesTaken: Int, parMoves: Int, stars: Int)
    fun logAdRewardEarned(placement: String)
}

class FirebaseTelemetryLogger(context: Context) : TelemetryLogger {
    private val appContext = context.applicationContext

    private fun analyticsOrNull(): FirebaseAnalytics? {
        return try {
            if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                FirebaseAnalytics.getInstance(appContext)
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    override fun logLevelStart(levelNumber: Int) {
        log("level_start", Bundle().apply {
            putString("game_id", "lane")
            putInt("level_number", levelNumber)
        })
    }

    override fun logFirstActionSuccess(levelNumber: Int, secondsElapsed: Int) {
        log("first_action_success", Bundle().apply {
            putString("game_id", "lane")
            putInt("level_number", levelNumber)
            putInt("seconds_elapsed", secondsElapsed)
        })
    }

    override fun logUndoUsed(levelNumber: Int, moveCount: Int, isTactical: Boolean) {
        log("undo_used", Bundle().apply {
            putString("game_id", "lane")
            putInt("level_number", levelNumber)
            putInt("move_count", moveCount)
            putBoolean("is_tactical", isTactical)
        })
    }

    override fun logHintRequested(levelNumber: Int, tier: Int, source: String) {
        log("hint_requested", Bundle().apply {
            putString("game_id", "lane")
            putInt("level_number", levelNumber)
            putInt("hint_tier", tier)
            putString("source", source)
        })
    }

    override fun logLevelComplete(levelNumber: Int, movesTaken: Int, parMoves: Int, stars: Int) {
        log("level_complete", Bundle().apply {
            putString("game_id", "lane")
            putInt("level_number", levelNumber)
            putInt("moves_taken", movesTaken)
            putInt("par_moves", parMoves)
            putInt("stars", stars)
        })
    }

    override fun logAdRewardEarned(placement: String) {
        log("ad_reward_earned", Bundle().apply {
            putString("game_id", "lane")
            putString("placement", placement)
        })
    }

    private fun log(event: String, params: Bundle) {
        try {
            analyticsOrNull()?.logEvent(event, params)
        } catch (_: Throwable) {
        }
    }
}
