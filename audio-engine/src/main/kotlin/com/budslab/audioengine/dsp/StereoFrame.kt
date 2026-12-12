package com.budslab.audioengine.dsp

/**
 * Reusable mutable stereo sample frame to avoid per-frame Pair<Float, Float> allocations
 * in the real-time audio processing callback.
 */
class StereoFrame(
    var left: Float = 0f,
    var right: Float = 0f
)
