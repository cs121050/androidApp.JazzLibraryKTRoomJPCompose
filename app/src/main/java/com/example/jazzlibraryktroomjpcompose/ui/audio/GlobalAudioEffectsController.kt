package com.example.jazzlibraryktroomjpcompose.ui.audio

import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

enum class GlobalAudioEffectStatus {
    DISABLED,
    ACTIVE,
    UNSUPPORTED
}

object GlobalAudioEffectsController {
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
        val sliderPercent = percent.coerceIn(50f, 100f)
        val fraction = (sliderPercent - 50f) / 50f
        val gainMillibels = (fraction * 800f).roundToInt()

        try {
            loudnessEnhancer
                ?.takeIf { it.enabled }
                ?.setTargetGain(gainMillibels)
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
        try {
            loudnessEnhancer?.setTargetGain(0)

            val effect = equalizer ?: return
            val bandCount = effect.numberOfBands.toInt()

            for (band in 0 until bandCount) {
                effect.setBandLevel(band.toShort(), 0.toShort())
            }
        } catch (_: Exception) {
            _status.value = GlobalAudioEffectStatus.UNSUPPORTED
        }
    }

    @Synchronized
    fun release() {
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

    private enum class FrequencyGroup {
        BASS,
        MID,
        TREBLE
    }
}