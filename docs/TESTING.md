# Testing Guide & Hardware Checklist

## Automated Tests (Run in GitHub Actions)
- `:audio-engine:test`: Biquad accuracy, notch attenuation, limiter ceiling, spatial mono collapse, DSP bypass, NaN/Inf/clipping checks on synthetic signals.
- `:domain:test`: Subjective calibration EQ curve generation.
- `testDebugUnitTest` & `:app:lintDebug`: Android unit tests and lint checks.

## Manual Hardware Checklist (Nothing Phone 3a + Galaxy Buds Core SM-R410)
- [ ] Install `BudsLab-debug.apk` on Nothing Phone 3a
- [ ] Grant `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN`, `READ_MEDIA_AUDIO`, `POST_NOTIFICATIONS`
- [ ] Pair & connect Galaxy Buds Core; verify A2DP status & overall battery readout
- [ ] Play local FLAC/MP3 in Music Player; verify real-time FFT spectrum & DSP bypass A/B
- [ ] Test 20-band EQ, Parametric EQ, Bass Lab, Vocal Lab, Dynamics, and Spatial Lab
- [ ] Verify Audio Lab test signals start at safe volume and stop immediately on tap
- [ ] Run Audio Diagnostics to inspect Nothing OS `DynamicsProcessing` / `AudioEffect` availability
