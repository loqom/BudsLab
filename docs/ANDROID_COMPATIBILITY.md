# Android & Nothing OS Compatibility

## System-Wide Audio Limitation
On Android 9+ (including Nothing OS on Nothing Phone 3a), third-party applications **cannot** intercept and process arbitrary audio streams from external apps (such as Spotify or YouTube) without root or privileged system permissions. Attaching `AudioEffect` or `DynamicsProcessing` to audio session `0` (global output mix) is restricted on most modern OEM builds.

## Buds Lab Approach
1. **Honest Diagnostics**: The Audio Diagnostics screen inspects `AudioEffect.queryEffects()` and reports exact OS support without faking global processing.
2. **Session Attachment**: Where permitted, `SystemAudioController` attaches `DynamicsProcessing` (API 28+) or `Equalizer` to the active playback session.
3. **Guaranteed Full DSP**: The built-in Media3 Music Player always processes local audio through the complete 32-bit float `DspPipeline`.
