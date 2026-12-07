# Studio 2.8.2 — monochrome optical lens

The main lens now converts its warped scene sample to luminance before compositing. No hue or saturation from the source world is restored by the lens. The V2.8.1 strong displacement, optical reveal, radius, temporal envelope and depth checks are unchanged. Existing terrain illumination, cool-white accents and normal post-strike recovery remain unchanged. Shader ABI 10 prevents old colour-restoring overrides from being loaded.

The synthetic regression uses complementary stripe patterns to detect shifted luminance without relying on restored hues, and checks RGB equality on lens-only pixels. V2.8.1 passed the previous Java and shader CI tests; the new regression and in-game appearance still require verification.
