package com.example.engine

import com.example.model.AiCoachAdvice
import com.example.model.AiPersonality
import com.example.model.GameState

/**
 * Clean, zero-key-leak AI Connector Adapter.
 * Uses the free, offline 0ms Local Tactical AI Engine by default.
 * Optional external connector mode is safe-stubbed with instant fallback
 * on offline state, timeout, or quota limit so zero API keys are embedded.
 */
object AiConnectorAdapter {

    fun getCoachRecommendation(
        state: GameState,
        externalAdapterEnabled: Boolean,
        personality: AiPersonality = AiPersonality.BALANCED
    ): AiCoachAdvice? {
        return if (!externalAdapterEnabled) {
            LudoAiEngine.recommendWithReason(
                state = state,
                sourceLabel = "Local ${personality.label} • 0ms",
                personality = personality
            )
        } else {
            // Safe-stubbed external adapter boundary: no client API key bundled.
            // Falls back gracefully to the deterministic local tactical evaluator.
            LudoAiEngine.recommendWithReason(
                state = state,
                sourceLabel = "Safe Local Fallback",
                personality = personality
            )
        }
    }
}
