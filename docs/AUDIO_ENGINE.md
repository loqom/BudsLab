# Audio Engine & DSP Pipeline

All audio inside the Buds Lab Music Player is routed through `BudsDspAudioProcessor` (a Media3 `BaseAudioProcessor`) into `DspPipeline`, operating internally in **32-bit floating-point** stereo.

## Processing Chain

1. **Preamp & Auto-Headroom**: Applies manual preamp plus automatic boost-proportional attenuation.
2. **8-Node Parametric EQ**: Double-precision Audio EQ Cookbook biquad filters (Peaking, Low Shelf, High Shelf, High-Pass, Low-Pass, Notch, Band-Pass) in Transposed Direct Form II with smooth coefficient slewing.
3. **20-Band Logarithmic Graphic EQ**: 20 Hz – 16 kHz, supporting independent Left/Right channel curves.
4. **Bass Laboratory**: Crossover split, sub-bass shelf, psychoacoustic harmonic bass synthesis, dynamic bass envelope, transient punch, warmth saturation, and 215 Hz mid-bass mud reduction.
5. **Vocal & Clarity Laboratory**: Male/female vocal presence, acoustic/dialogue clarity, harshness notch, treble/air shelves, and sidechain dynamic de-esser (6.8 kHz).
6. **Dynamics Processing**: Broadband compressor, optional 3-band multiband compressor, soft clipper, and peak safety limiter.
7. **Spatial Processing**: Mid-Side width & balance, headphone crossfeed, L/R balance, and optional early-reflection ambience.
8. **Analysis**: 1024-point Radix-2 Cooley-Tukey FFT, stereo correlation, peak/RMS meters, and clipping detection.
