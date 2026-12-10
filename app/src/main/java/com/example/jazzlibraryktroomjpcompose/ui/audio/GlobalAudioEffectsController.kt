package com.example.jazzlibraryktroomjpcompose.ui.audio

import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class GlobalAudioEffectStatus {
    DISABLED,
    ACTIVE,
    UNSUPPORTED
}

object GlobalAudioEffectsController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var swellJob: Job? = null
    private var currentMasterMb: Int = 0

    private const val SWELL_FLOOR_MB     = -1000      // LoudnessEnhancer floor (~ -10 dB)
    private const val DIP_DURATION_MS    = 150L       // quick fade to silence
    private const val SWELL_DURATION_MS  = 1500L      // requested swell length
    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val _status = MutableStateFlow(GlobalAudioEffectStatus.DISABLED)
    val status: StateFlow<GlobalAudioEffectStatus> = _status.asStateFlow()

    @Synchronized
    fun enable(): Boolean {
        if (_status.value == GlobalAudioEffectStatus.ACTIVE) return true

        releaseEffects()

        try {
            // Priority 0; session 0 requests the global output mix.
            equalizer = Equalizer(0, 0)
            loudnessEnhancer = LoudnessEnhancer(0)

            equalizer?.enabled = false
            loudnessEnhancer?.apply {
                setTargetGain(0)
                enabled = false
            }

            equalizer?.enabled = true
            loudnessEnhancer?.enabled = true

            currentMasterMb = 0

            _status.value = GlobalAudioEffectStatus.ACTIVE
            return true
        } catch (_: Exception) {
            releaseEffects()
            _status.value = GlobalAudioEffectStatus.UNSUPPORTED
            return false
        }
    }

    @Synchronized
    fun disable() {
        swellJob?.cancel()
        swellJob = null

        try {
            equalizer?.enabled = false
            loudnessEnhancer?.apply {
                setTargetGain(0)
                enabled = false
            }
        } catch (_: Exception) {
            // Device or effect may already have released the effect.
        }

        _status.value = GlobalAudioEffectStatus.DISABLED
    }

    /**
     * Slider range is 50..100:
     * 50 = neutral (0 dB gain)
     * 100 = +6 dB nominal gain, approximately 2x signal amplitude.
     *
     * This is signal gain, not a safe-volume guarantee. It may clip.
     */
    @Synchronized
    fun setMasterPercent(percent: Float) {
        swellJob?.cancel()
        swellJob = null

        val sliderPercent = percent.coerceIn(50f, 100f)
        val fraction = (sliderPercent - 50f) / 50f
        val gainMillibels = (fraction * 800f).roundToInt()

        try {
            loudnessEnhancer
                ?.takeIf { it.enabled }
                ?.setTargetGain(gainMillibels)
            currentMasterMb = gainMillibels
        } catch (_: Exception) {
            _status.value = GlobalAudioEffectStatus.UNSUPPORTED
        }
    }

    @Synchronized
    fun setBassPercent(percent: Float) {
        setBandGroupPercent(percent, FrequencyGroup.BASS)
    }

    @Synchronized
    fun setMidPercent(percent: Float) {
        setBandGroupPercent(percent, FrequencyGroup.MID)
    }

    @Synchronized
    fun setTreblePercent(percent: Float) {
        setBandGroupPercent(percent, FrequencyGroup.TREBLE)
    }

    @Synchronized
    fun setNeutral() {
        swellJob?.cancel()
        swellJob = null

        try {
            loudnessEnhancer?.setTargetGain(0)

            currentMasterMb = 0

            val effect = equalizer ?: return
            val bandCount = effect.numberOfBands.toInt()

            for (band in 0 until bandCount) {
                effect.setBandLevel(band.toShort(), 0.toShort())
            }
        } catch (_: Exception) {
            _status.value = GlobalAudioEffectStatus.UNSUPPORTED
        }
    }

    /**
     * Toggling on/off runs a short dip-to-silence followed by a 1.5 s swell
     * up to the appropriate target level:
     *   ON  → 0 → boost (master percent)
     *   OFF → 0 → neutral (0 dB), then effects are disabled
     */
    @Synchronized
    fun applyEnabledWithSwell(wantEnabled: Boolean, masterPercent: Float) {
        swellJob?.cancel()
        swellJob = null

        if (wantEnabled) {
            if (_status.value != GlobalAudioEffectStatus.ACTIVE) {
                if (!enable()) return
            }
            resetEqToNeutral()                     // clean baseline for the swell
            val le = loudnessEnhancer ?: return
            val targetMb = masterToMb(masterPercent)

            swellJob = scope.launch {
                try {
                    // quick dip from current level to silence
                    rampGain(le, from = currentMasterMb, to = SWELL_FLOOR_MB, durationMs = DIP_DURATION_MS)
                    // 1.5 s swell from silence up to the target
                    rampGain(le, from = SWELL_FLOOR_MB, to = targetMb, durationMs = SWELL_DURATION_MS, easeOut = true)
                    le.setTargetGain(targetMb)
                    currentMasterMb = targetMb
                } catch (_: Exception) {
                    _status.value = GlobalAudioEffectStatus.UNSUPPORTED
                }
            }
        } else {
            resetEqToNeutral()                     // drop EQ boost before the dip
            val le = loudnessEnhancer
            if (le == null || !le.enabled || _status.value != GlobalAudioEffectStatus.ACTIVE) {
                disable()
                return
            }
            swellJob = scope.launch {
                try {
                    // quick dip from boosted level to silence
                    rampGain(le, from = currentMasterMb, to = SWELL_FLOOR_MB, durationMs = DIP_DURATION_MS)
                    // 1.5 s swell from silence up to the natural level (0 dB)
                    rampGain(le, from = SWELL_FLOOR_MB, to = 0, durationMs = SWELL_DURATION_MS, easeOut = true)
                    le.setTargetGain(0)
                    currentMasterMb = 0
                    // Effects off only after the swell finished — no jump at the end
                    le.enabled = false
                    equalizer?.enabled = false
                    _status.value = GlobalAudioEffectStatus.DISABLED
                } catch (_: Exception) {
                    _status.value = GlobalAudioEffectStatus.UNSUPPORTED
                }
            }
        }
    }

    @Synchronized
    fun release() {
        swellJob?.cancel()
        swellJob = null

        releaseEffects()
        _status.value = GlobalAudioEffectStatus.DISABLED
    }

    private fun setBandGroupPercent(percent: Float, group: FrequencyGroup) {
        val effect = equalizer ?: return
        if (!effect.enabled) return

        val sliderPercent = percent.coerceIn(50f, 100f)
        val fraction = (sliderPercent - 50f) / 50f
        val range = effect.bandLevelRange
        val minimumLevel = range[0].toInt()
        val maximumLevel = range[1].toInt()

        try {
            val bandCount = effect.numberOfBands.toInt()

            for (band in 0 until bandCount) {
                val centerFrequencyHz =
                    effect.getCenterFreq(band.toShort()).toFloat() / 1000f

                val belongsToGroup = when (group) {
                    FrequencyGroup.BASS -> centerFrequencyHz < 250f
                    FrequencyGroup.MID -> centerFrequencyHz in 250f..4000f
                    FrequencyGroup.TREBLE -> centerFrequencyHz > 4000f
                }

                if (belongsToGroup) {
                    val level = if (sliderPercent <= 50f) {
                        0
                    } else {
                        (maximumLevel.coerceAtLeast(0) * fraction).roundToInt()
                    }.coerceIn(minimumLevel, maximumLevel)

                    effect.setBandLevel(band.toShort(), level.toShort())
                }
            }
        } catch (_: Exception) {
            _status.value = GlobalAudioEffectStatus.UNSUPPORTED
        }
    }

    private fun releaseEffects() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
            // Ignore release errors.
        }

        try {
            loudnessEnhancer?.release()
        } catch (_: Exception) {
            // Ignore release errors.
        }

        equalizer = null
        loudnessEnhancer = null
    }

    private suspend fun rampGain(
        le: LoudnessEnhancer,
        from: Int,
        to: Int,
        durationMs: Long,
        easeOut: Boolean = false
    ) {
        val steps = 30
        val stepDelay = (durationMs / steps).coerceAtLeast(1L)
        for (i in 1..steps) {
            val t = i.toFloat() / steps
            val eased = if (easeOut) 1f - (1f - t) * (1f - t) else t
            val mb = (from + (to - from) * eased).roundToInt()
            try { le.setTargetGain(mb) } catch (_: Exception) { return }
            delay(stepDelay)
        }
    }

    private fun masterToMb(percent: Float): Int {
        val sliderPercent = percent.coerceIn(50f, 100f)
        val fraction = (sliderPercent - 50f) / 50f
        return (fraction * 800f).roundToInt()
    }

    private fun resetEqToNeutral() {
        try {
            val effect = equalizer ?: return
            val bandCount = effect.numberOfBands.toInt()
            for (band in 0 until bandCount) {
                effect.setBandLevel(band.toShort(), 0.toShort())
            }
        } catch (_: Exception) {
            // ignore
        }
    }

    private enum class FrequencyGroup {
        BASS,
        MID,
        TREBLE
    }
}

