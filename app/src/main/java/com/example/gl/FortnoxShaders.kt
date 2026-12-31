package com.example.gl

/**
 * Hardware-accelerated shader pipeline for FortnoxLab.
 *
 * Implements:
 * - 8-axis isotropic multi-pass convolution for circular Halation & Bloom around light sources & boundaries
 * - Resolution-normalized spatial kernel steps (`normTexel`) so compressed interactive previews
 *   and high-resolution 4K exports match 1:1 in sharpness, starburst ray length, grain size, and glow
 * - Modular, predictable, composable Optical Effects engine:
 *   - Multi-Color Cinematic Halation (Edge-aware emulsion scatter)
 *   - 8-Mode Optical Bloom & Silhouette Boundary Diffusion
 *   - Multi-Mode Needle Starburst Diffraction (`uStarburst`, `uStarburstRays`, `uStarburstLength`, `uStarburstAngle`, `uStarburstThreshold`, `uStarburstColorMode`)
 *   - 10-Mode Cross-Processing & Spectral Channel Shift Engine (`uFilmChemistry`, `uChannelShiftIntensity`)
 *   - Directional Optical Motion Blur (`uShutterTrail`) & Radial Zoom Smear (`uLomoAstigmatism`)
 *   - Double-Prism Chromatic Contour Split (`uPrismRefraction`) & Edge Chromatic Dispersion (`uChromaticAberration`)
 *   - Multi-Coated Optical Lens Flare & Analog Film Light Leaks (`uLightLeak`)
 *   - 3-Zone Silver-Halide Film Grain (`uGrainAmount`, `uGrainSize`, `uGrainRoughness`)
 */
object FortnoxShaders {

    const val VERTEX_SHADER = """#version 300 es
        precision highp float;

        layout(location = 0) in vec2 aPosition;
        layout(location = 1) in vec2 aTexCoord;

        uniform vec2 uScale;
        uniform vec2 uTranslation;
        uniform float uFlipY;

        out vec2 vTexCoord;

        void main() {
            vec2 pos = aPosition * uScale + uTranslation;
            gl_Position = vec4(pos, 0.0, 1.0);
            float y = mix(aTexCoord.y, 1.0 - aTexCoord.y, uFlipY);
            vTexCoord = vec2(aTexCoord.x, y);
        }
    """

    /**
     * Pass 0: Guaranteed Clean Identity Passthrough Shader.
     * Renders the original photo directly 1:1 with perspective homography and crop viewport only,
     * ensuring pure unfiltered display on "Оригинал" and automatic safe fallback on shader errors.
     */
    const val PASSTHROUGH_FRAG = """#version 300 es
        precision highp float;

        in vec2 vTexCoord;

        uniform sampler2D uBaseTexture;
        uniform mat3 uHomographyMatrix;
        uniform vec4 uCropRect;
        uniform int uApplyCropViewport;

        out vec4 fragColor;

        vec2 applyHomography(vec2 uv) {
            vec2 centered = uv - vec2(0.5);
            vec3 p = uHomographyMatrix * vec3(centered, 1.0);
            float w = (abs(p.z) < 1e-4) ? 1e-4 : p.z;
            return (p.xy / w) + vec2(0.5);
        }

        void main() {
            vec2 frameUv = (uApplyCropViewport == 1)
                ? mix(uCropRect.xy, uCropRect.zw, vTexCoord)
                : vTexCoord;

            vec2 homographyUv = applyHomography(frameUv);

            if (homographyUv.x < 0.0 || homographyUv.x > 1.0 || homographyUv.y < 0.0 || homographyUv.y > 1.0) {
                fragColor = vec4(0.03, 0.03, 0.04, 1.0);
                return;
            }

            vec2 safeUv = clamp(homographyUv, vec2(0.0), vec2(1.0));
            vec3 originalRgb = texture(uBaseTexture, safeUv).rgb;
            fragColor = vec4(originalRgb, 1.0);
        }
    """

    /**
     * Pass 1: Edge-Aware Multi-Color Halation Highlight & Boundary Extraction.
     * Captures both intense light sources and high-contrast luminance boundaries
     * so anti-halation scatter wraps organically around lights and dark edges.
     */
    const val HALATION_EXTRACT_FRAG = """#version 300 es
        precision highp float;

        in vec2 vTexCoord;
        uniform sampler2D uSourceTex;
        uniform vec2 uTexelSize;
        uniform float uThreshold;
        uniform float uWarmth;
        uniform float uBackgroundGain;
        uniform float uSmoothness;
        uniform float uBlueCompensation;
        uniform vec3 uHalationColor;
        uniform bool uLinearScatter;

        out vec4 fragColor;

        float calcLuma(vec3 c) {
            return dot(c, vec3(0.2126, 0.7152, 0.0722));
        }

        void main() {
            vec3 c0 = texture(uSourceTex, vTexCoord).rgb;
            vec3 cN = texture(uSourceTex, vTexCoord + vec2(0.0, uTexelSize.y * 1.5)).rgb;
            vec3 cS = texture(uSourceTex, vTexCoord - vec2(0.0, uTexelSize.y * 1.5)).rgb;
            vec3 cE = texture(uSourceTex, vTexCoord + vec2(uTexelSize.x * 1.5, 0.0)).rgb;
            vec3 cW = texture(uSourceTex, vTexCoord - vec2(uTexelSize.x * 1.5, 0.0)).rgb;

            float lFarN  = calcLuma(texture(uSourceTex, vTexCoord + vec2(0.0, uTexelSize.y * 5.0)).rgb);
            float lFarS  = calcLuma(texture(uSourceTex, vTexCoord - vec2(0.0, uTexelSize.y * 5.0)).rgb);
            float lFarE  = calcLuma(texture(uSourceTex, vTexCoord + vec2(uTexelSize.x * 5.0, 0.0)).rgb);
            float lFarW  = calcLuma(texture(uSourceTex, vTexCoord - vec2(uTexelSize.x * 5.0, 0.0)).rgb);
            float lFarNE = calcLuma(texture(uSourceTex, vTexCoord + vec2(uTexelSize.x, uTexelSize.y) * 3.8).rgb);
            float lFarNW = calcLuma(texture(uSourceTex, vTexCoord + vec2(-uTexelSize.x, uTexelSize.y) * 3.8).rgb);
            float lFarSE = calcLuma(texture(uSourceTex, vTexCoord + vec2(uTexelSize.x, -uTexelSize.y) * 3.8).rgb);
            float lFarSW = calcLuma(texture(uSourceTex, vTexCoord + vec2(-uTexelSize.x, -uTexelSize.y) * 3.8).rgb);

            vec3 avgCol = c0 * 0.44 + (cN + cS + cE + cW) * 0.14;
            float lumaCenter = calcLuma(avgCol);
            float minSurrounding = min(min(min(lFarN, lFarS), min(lFarE, lFarW)), min(min(lFarNE, lFarNW), min(lFarSE, lFarSW)));
            float meanSurrounding = (lFarN + lFarS + lFarE + lFarW + lFarNE + lFarNW + lFarSE + lFarSW) * 0.125;

            float edgeDrop = max(lumaCenter - minSurrounding, (lumaCenter - meanSurrounding) * 1.65);
            float edgeFactor = clamp(edgeDrop * (2.05 + 2.00 * uBackgroundGain), 0.0, 1.0);

            // Blue Compensation: allows cool/cyan/blue light sources to penetrate to the red-sensitive base layer
            float blueEnergy = max(0.0, avgCol.b - avgCol.r * 0.42) * uBlueCompensation * 0.72;
            float maxCh = max(avgCol.r, max(avgCol.g, avgCol.b));
            float energy = mix(lumaCenter, maxCh, 0.66) + edgeFactor * (0.09 + 0.18 * uBackgroundGain) + blueEnergy;

            // Shadow anti-mud gate: prevent low-luma shadow areas from emitting muddy halation haze
            float shadowCleanGate = smoothstep(0.14, 0.42, max(lumaCenter, maxCh));

            float knee = mix(0.07, 0.26, uSmoothness);
            float softMask = smoothstep(uThreshold - knee, min(0.99, uThreshold + knee * 0.72), energy) * shadowCleanGate;
            float excess = max(0.0, energy - uThreshold * 0.72);
            float bgGainBoost = mix(0.58, 1.52, uBackgroundGain);
            float scatterPower = softMask * (0.30 + 1.05 * edgeFactor) * (0.76 + excess * 1.95) * bgGainBoost;

            // Authentic CineStill 800T / Kodachrome two-tone ruby-coral to warm-amber emulsion scatter
            vec3 warmShifted = clamp(
                vec3(
                    uHalationColor.r * (1.00 + 0.10 * uWarmth),
                    mix(uHalationColor.g * 0.62, min(1.0, uHalationColor.g + 0.44), uWarmth),
                    mix(uHalationColor.b * 0.88, uHalationColor.b * 0.34, uWarmth)
                ),
                vec3(0.0),
                vec3(1.0)
            );
            vec3 emulsionDye = mix(warmShifted, clamp(avgCol * 0.26 + warmShifted * 0.88, vec3(0.0), vec3(1.0)), 0.18);
            vec3 scatterRGB = emulsionDye * scatterPower;
            if (uLinearScatter) {
                // Preserve the artistic exposure mask separately from linear light.
                vec3 light = mix(emulsionDye / 12.92, pow((emulsionDye + .055) / 1.055, vec3(2.4)),
                                 step(vec3(.04045), emulsionDye));
                fragColor = vec4(light * scatterPower, scatterPower);
            } else {
                fragColor = vec4(scatterRGB, softMask);
            }
        }
    """

    /**
     * Pass 2: Pre-Filtered Highlight, Boundary & Spectral Luminescence Extraction for Optical Bloom.
     */
    const val BLOOM_EXTRACT_FRAG = """#version 300 es
        precision highp float;

        in vec2 vTexCoord;
        uniform sampler2D uSourceTex;
        uniform vec2 uTexelSize;
        uniform float uBloomThreshold;

        out vec4 fragColor;

        void main() {
            vec3 c0 = texture(uSourceTex, vTexCoord).rgb;
            vec3 cN = texture(uSourceTex, vTexCoord + vec2(0.0, uTexelSize.y * 1.5)).rgb;
            vec3 cS = texture(uSourceTex, vTexCoord - vec2(0.0, uTexelSize.y * 1.5)).rgb;
            vec3 cE = texture(uSourceTex, vTexCoord + vec2(uTexelSize.x * 1.5, 0.0)).rgb;
            vec3 cW = texture(uSourceTex, vTexCoord - vec2(uTexelSize.x * 1.5, 0.0)).rgb;
            vec3 cNE = texture(uSourceTex, vTexCoord + vec2(uTexelSize.x, uTexelSize.y) * 1.2).rgb;
            vec3 cNW = texture(uSourceTex, vTexCoord + vec2(-uTexelSize.x, uTexelSize.y) * 1.2).rgb;
            vec3 cSE = texture(uSourceTex, vTexCoord + vec2(uTexelSize.x, -uTexelSize.y) * 1.2).rgb;
            vec3 cSW = texture(uSourceTex, vTexCoord + vec2(-uTexelSize.x, -uTexelSize.y) * 1.2).rgb;

            vec3 col = c0 * 0.28 + (cN + cS + cE + cW) * 0.11 + (cNE + cNW + cSE + cSW) * 0.07;
            float luma = dot(col, vec3(0.2126, 0.7152, 0.0722));
            float peak = max(col.r, max(col.g, col.b));

            // Contrast boundary energy so bright windows, sky edges & backlit silhouettes wrap softly into dark edges
            float lumaMin = min(
                min(dot(cN, vec3(0.2126, 0.7152, 0.0722)), dot(cS, vec3(0.2126, 0.7152, 0.0722))),
                min(dot(cE, vec3(0.2126, 0.7152, 0.0722)), dot(cW, vec3(0.2126, 0.7152, 0.0722)))
            );
            float boundaryContrast = clamp((luma - lumaMin) * 2.15, 0.0, 0.34);

            // Combine luminance, peak channel, boundary wrap & warm highlight luminescence
            float warmPetalEnergy = clamp(min(col.r, col.g * 1.15) - col.b * 1.10, 0.0, 1.0) * 0.62;
            float signal = max(mix(luma, peak, 0.52) + boundaryContrast * 0.38, warmPetalEnergy + luma * 0.48);

            // Soft-knee Black Pro-Mist highlight extraction: smooth onset for daytime highlights while shadows stay clean
            float thresh = clamp(uBloomThreshold, 0.10, 0.95);
            float knee = 0.24;
            float kneeStart = max(0.05, thresh - knee);
            float softGate = smoothstep(kneeStart, min(1.0, thresh + knee * 0.75), signal);
            float excessStart = max(0.06, thresh - knee * 0.35);
            float excess = max(0.0, signal - excessStart);
            float excessNorm = clamp(excess / max(0.20, 1.0 - excessStart), 0.0, 1.5);
            float excessBoost = (excessNorm > 0.0001) ? pow(excessNorm, 1.25) : 0.0;

            // Black Pro-Mist shadow floor guard keeps dark tones crisp and un-muddied
            float shadowCleanMask = smoothstep(0.10, 0.30, max(luma, peak));
            float weight = clamp((softGate * 0.68 + excessBoost * 0.72) * shadowCleanMask, 0.0, 1.45);

            vec3 chromaPreserved = mix(vec3(luma), col, 0.92);
            fragColor = vec4(chromaPreserved * weight, clamp(weight, 0.0, 1.0));
        }
    """

    /**
     * Pass 3: 13-Tap Smooth Gaussian Convolution along arbitrary 2D unit direction `uDirection`.
     */
    const val SEPARABLE_BLUR_FRAG = """#version 300 es
        precision highp float;

        in vec2 vTexCoord;
        uniform highp sampler2D uInputTex;
        uniform vec2 uDirection;
        uniform vec2 uTexelSize;
        uniform float uRadius;
        uniform int uIsHalationPass;
        uniform float uWarmth;

        out vec4 fragColor;

        void main() {
            vec2 stepVec = uDirection * uTexelSize * max(0.35, uRadius * 0.68);

            const float w0 = 0.163053;
            const float w1 = 0.146781;
            const float w2 = 0.108850;
            const float w3 = 0.066541;
            const float w4 = 0.033532;
            const float w5 = 0.013928;
            const float w6 = 0.004765;

            vec2 ortho = vec2(-uDirection.y, uDirection.x) * uTexelSize * 0.35;

            vec4 acc = texture(uInputTex, vTexCoord) * w0;

            vec4 s1 = texture(uInputTex, vTexCoord + stepVec * 1.0 + ortho)
                    + texture(uInputTex, vTexCoord - stepVec * 1.0 - ortho);
            vec4 s2 = texture(uInputTex, vTexCoord + stepVec * 2.0 - ortho)
                    + texture(uInputTex, vTexCoord - stepVec * 2.0 + ortho);
            vec4 s3 = texture(uInputTex, vTexCoord + stepVec * 3.0)
                    + texture(uInputTex, vTexCoord - stepVec * 3.0);
            vec4 s4 = texture(uInputTex, vTexCoord + stepVec * 4.2 + ortho)
                    + texture(uInputTex, vTexCoord - stepVec * 4.2 - ortho);
            vec4 s5 = texture(uInputTex, vTexCoord + stepVec * 5.5 - ortho)
                    + texture(uInputTex, vTexCoord - stepVec * 5.5 + ortho);
            vec4 s6 = texture(uInputTex, vTexCoord + stepVec * 7.0)
                    + texture(uInputTex, vTexCoord - stepVec * 7.0);

            if (uIsHalationPass == 1) {
                // Multi-layer spectral falloff: hot golden-coral core -> deep ruby-red outer scatter
                vec3 coreTint = vec3(1.0, 0.94 + 0.05 * uWarmth, 0.88);
                vec3 midTint  = vec3(1.0, 0.80 + 0.10 * uWarmth, 0.70);
                vec3 tailTint = vec3(1.0, 0.62 + 0.14 * uWarmth, 0.50);

                acc.rgb += s1.rgb * w1 * coreTint;
                acc.rgb += s2.rgb * w2 * coreTint;
                acc.rgb += s3.rgb * w3 * midTint;
                acc.rgb += s4.rgb * w4 * midTint;
                acc.rgb += s5.rgb * w5 * tailTint;
                acc.rgb += s6.rgb * w6 * tailTint;
                acc.a += (s1.a * w1 + s2.a * w2 + s3.a * w3 + s4.a * w4 + s5.a * w5 + s6.a * w6);
            } else {
                acc += s1 * w1;
                acc += s2 * w2;
                acc += s3 * w3;
                acc += s4 * w4;
                acc += s5 * w5;
                acc += s6 * w6;
            }

            // Unity DC gain prevents cumulative dimming across the four blur passes.
            fragColor = acc / (w0 + 2.0*(w1+w2+w3+w4+w5+w6));
        }
    """

    /**
     * Pass 3b: Point-Light & Specular Glint Peak Extraction for Continuous Starburst Diffraction.
     * Isolates genuine high-luminance point sources (lamps, specular reflections, sun glints)
     * from flat bright surfaces (sky, clouds, walls, sunlit foliage) using multi-scale opposing-pair
     * local contrast checking, while preserving true source chromaticity for Auto color mode.
     */
    const val STARBURST_EXTRACT_FRAG = """#version 300 es
        precision highp float;

        in vec2 vTexCoord;
        uniform sampler2D uSourceTex;
        uniform vec2 uTexelSize;
        uniform float uThreshold;
        uniform int uColorMode;

        out vec4 fragColor;

        float starSignal(vec3 c) {
            float lum = dot(c, vec3(0.2126, 0.7152, 0.0722));
            float peak = max(c.r, max(c.g, c.b));
            return mix(lum, peak, 0.42);
        }

        void main() {
            vec3 c0 = texture(uSourceTex, vTexCoord).rgb;
            vec3 cN1 = texture(uSourceTex, vTexCoord + vec2(0.0, uTexelSize.y)).rgb;
            vec3 cS1 = texture(uSourceTex, vTexCoord - vec2(0.0, uTexelSize.y)).rgb;
            vec3 cE1 = texture(uSourceTex, vTexCoord + vec2(uTexelSize.x, 0.0)).rgb;
            vec3 cW1 = texture(uSourceTex, vTexCoord - vec2(uTexelSize.x, 0.0)).rgb;

            vec3 cAvg = c0 * 0.56 + (cN1 + cS1 + cE1 + cW1) * 0.11;
            float lum0 = dot(cAvg, vec3(0.2126, 0.7152, 0.0722));
            float max0 = max(cAvg.r, max(cAvg.g, cAvg.b));
            float sig0 = mix(lum0, max0, 0.42);

            // Multi-scale local peak isolation: check 8.5px ring and 16.5px ring with opposing pairs
            // so flat bright skies, walls, foliage, and straight horizon edges yield ~0 contrast.
            vec2 rMid = uTexelSize * 8.5;
            vec2 rMidDiag = rMid * 0.70710677;
            float mN  = starSignal(texture(uSourceTex, vTexCoord + vec2(0.0, rMid.y)).rgb);
            float mS  = starSignal(texture(uSourceTex, vTexCoord - vec2(0.0, rMid.y)).rgb);
            float mE  = starSignal(texture(uSourceTex, vTexCoord + vec2(rMid.x, 0.0)).rgb);
            float mW  = starSignal(texture(uSourceTex, vTexCoord - vec2(rMid.x, 0.0)).rgb);
            float mNE = starSignal(texture(uSourceTex, vTexCoord + vec2(rMidDiag.x, rMidDiag.y)).rgb);
            float mSW = starSignal(texture(uSourceTex, vTexCoord - vec2(rMidDiag.x, rMidDiag.y)).rgb);
            float mNW = starSignal(texture(uSourceTex, vTexCoord + vec2(-rMidDiag.x, rMidDiag.y)).rgb);
            float mSE = starSignal(texture(uSourceTex, vTexCoord + vec2(rMidDiag.x, -rMidDiag.y)).rgb);

            float pairMidNS = 0.5 * (mN + mS);
            float pairMidEW = 0.5 * (mE + mW);
            float pairMidD1 = 0.5 * (mNE + mSW);
            float pairMidD2 = 0.5 * (mNW + mSE);
            float avgMid = 0.25 * (pairMidNS + pairMidEW + pairMidD1 + pairMidD2);
            float maxPairMid = max(max(pairMidNS, pairMidEW), max(pairMidD1, pairMidD2));

            vec2 rFar = uTexelSize * 16.5;
            float fN = starSignal(texture(uSourceTex, vTexCoord + vec2(0.0, rFar.y)).rgb);
            float fS = starSignal(texture(uSourceTex, vTexCoord - vec2(0.0, rFar.y)).rgb);
            float fE = starSignal(texture(uSourceTex, vTexCoord + vec2(rFar.x, 0.0)).rgb);
            float fW = starSignal(texture(uSourceTex, vTexCoord - vec2(rFar.x, 0.0)).rgb);

            float pairFarNS = 0.5 * (fN + fS);
            float pairFarEW = 0.5 * (fE + fW);
            float avgFar = 0.5 * (pairFarNS + pairFarEW);
            float maxPairFar = max(pairFarNS, pairFarEW);

            float localRef = min(mix(avgMid, maxPairMid, 0.55), mix(avgFar, maxPairFar, 0.55));
            float peakDelta = max(0.0, sig0 - localRef * 0.94);
            float peakIsolation = smoothstep(0.025, 0.22, peakDelta);
            // Allow genuine blazing clipped sun/headlight cores (>0.95 luma) to still emit rays
            float clippedSunCore = smoothstep(0.945, 0.995, lum0) * 0.55;
            peakIsolation = max(peakIsolation, clippedSunCore);

            float thresh = clamp(uThreshold, 0.25, 0.985);
            float knee = 0.065;
            float threshGate = smoothstep(thresh - knee, min(0.995, thresh + knee), sig0);
            float excess = clamp((sig0 - thresh + knee * 0.5) / max(0.05, 1.0 - thresh + knee * 0.5), 0.0, 1.0);
            float energy = threshGate * peakIsolation * (0.26 + 0.74 * pow(excess, 1.85));

            vec3 pureHue = cAvg / max(max0, 1e-4);
            vec3 natColor;
            if (uColorMode == 0) {
                // Auto mode: faithfully inherit true light source color (golden lamp -> golden ray, white glint -> silver-white)
                natColor = mix(pureHue, vec3(1.0), 0.14);
            } else {
                natColor = mix(vec3(1.0), pureHue, 0.22);
            }

            fragColor = vec4(natColor * energy, energy);
        }
    """

    /**
     * Pass 3c: 5-Tap Exponential Kawase Directional Streak Pass (5^p = 125 consecutive steps in 3 passes).
     * Guarantees 100% continuous, needle-thin, dot-free diffraction spikes with smooth exponential falloff.
     */
    const val STARBURST_STREAK_FRAG = """#version 300 es
        precision highp float;

        in vec2 vTexCoord;
        uniform highp sampler2D uInputTex;
        uniform vec2 uStepUv;
        uniform float uPassPow;
        uniform float uDecayBase;
        uniform int uColorMode;
        uniform float uAxisPhase;

        out vec4 fragColor;

        void main() {
            vec3 decay = vec3(uDecayBase);
            if (uColorMode == 1) {
                // Warm Gold: blue decays faster -> bright cream core -> warm amber tips
                decay = vec3(min(0.976, uDecayBase + 0.011), uDecayBase - 0.006, max(0.86, uDecayBase - 0.044));
            } else if (uColorMode == 2) {
                // Crimson / Magenta: green decays faster -> bright core -> vivid rose-crimson tips
                decay = vec3(min(0.976, uDecayBase + 0.010), max(0.86, uDecayBase - 0.046), uDecayBase - 0.005);
            } else if (uColorMode == 3) {
                // Cyan / Electric Blue: red decays faster -> icy core -> cyan tips
                decay = vec3(max(0.86, uDecayBase - 0.044), uDecayBase + 0.002, min(0.976, uDecayBase + 0.012));
            }

            vec3 acc = vec3(0.0);
            vec3 wSum = vec3(0.0);

            for (int k = 0; k < 5; k++) {
                float fk = float(k);
                vec3 w = pow(decay, vec3(fk * uPassPow));
                wSum += w;

                vec2 uvBase = vTexCoord + uStepUv * fk;
                vec3 tap;
                if (uColorMode == 4 && uPassPow > 2.0 && k > 0) {
                    vec2 uvR = vTexCoord + uStepUv * (fk * 0.85);
                    vec2 uvG = uvBase;
                    vec2 uvB = vTexCoord + uStepUv * (fk * 1.15);
                    float inR = step(0.0, uvR.x) * step(uvR.x, 1.0) * step(0.0, uvR.y) * step(uvR.y, 1.0);
                    float inG = step(0.0, uvG.x) * step(uvG.x, 1.0) * step(0.0, uvG.y) * step(uvG.y, 1.0);
                    float inB = step(0.0, uvB.x) * step(uvB.x, 1.0) * step(0.0, uvB.y) * step(uvB.y, 1.0);
                    tap = vec3(
                        (inR > 0.5) ? texture(uInputTex, uvR).r : 0.0,
                        (inG > 0.5) ? texture(uInputTex, uvG).g : 0.0,
                        (inB > 0.5) ? texture(uInputTex, uvB).b : 0.0
                    );
                    vec3 prismCol = 0.76 + 0.34 * cos(6.28318 * (fk * 0.19 + uAxisPhase + vec3(0.00, 0.33, 0.67)));
                    tap *= prismCol;
                } else {
                    float inBounds = step(0.0, uvBase.x) * step(uvBase.x, 1.0) * step(0.0, uvBase.y) * step(uvBase.y, 1.0);
                    tap = (inBounds > 0.5) ? texture(uInputTex, uvBase).rgb : vec3(0.0);
                }

                acc += tap * w;
            }

            vec3 norm = 1.0 / pow(max(wSum, vec3(1e-4)), vec3(0.72));
            fragColor = vec4(acc * norm, 1.0);
        }
    """

    /**
     * Pass 4: Final Studio Composite Shader.
     */
    private const val COMPOSITE_GRAIN_FRAG_PART_1 = """#version 300 es
        #define LEGACY_DYES
        precision highp float;

        in vec2 vTexCoord;

        uniform sampler2D uBaseTexture;
        uniform highp sampler2D uHalationTexture;
        uniform bool uLinearScatter;
        uniform sampler2D uBloomHalfTexture;
        uniform sampler2D uBloomQuarterTexture;
        uniform sampler2D uBloomEighthTexture;
        uniform sampler2D uStarburstTexture;
        uniform highp sampler3D uCustomLut3D;
        uniform float uCustomLutIntensity;
        uniform float uCustomLutSize;
        uniform vec3 uCustomLutDomainMin;
        uniform vec3 uCustomLutDomainMax;

        // Perspective Homography & Crop Uniforms
        uniform mat3 uHomographyMatrix;
        uniform vec4 uCropRect; // (left, top, right, bottom) in [0..1]
        uniform int uApplyCropViewport;

        // Halation & Bloom Uniforms
        uniform float uHalationIntensity;
        uniform float uHalationSmoothness;
        uniform vec3 uHalationColor;
        uniform float uBloomIntensity;
        uniform float uBloomSoftness;
        uniform float uBloomDetails;
        uniform float uBloomSaveLights;
        uniform int uBloomMode;

        // Creative Photographer & Unique Optical / Chemical Uniforms
        uniform float uDreamMist;
        uniform float uGelFloodIntensity;
        uniform float uGelFloodAngle;
        uniform int uGelFloodPalette;
        uniform float uChromaticAberration;
        uniform float uAnamorphicStreak;
        uniform float uTelecineTexture;
        uniform float uBleachBypass;
        uniform float uAutochromeStarch;
        uniform float uCollodionPlate;
        uniform float uDyeTransfer;
        uniform vec4 uVhsSignal;            // (chromaSmear, lumaSharpen, lineJitter, reserved)
        uniform vec3 uVhsTape;              // (chromaNoise, tapeFloor, floorTint)
        uniform int uSpectralProfile;       // 0=Off; positive values select a calibrated spectral profile
        uniform vec4 uEditorialOptics;      // (offsetPrintScreen, edgeGlowIntensity, edgeGlowStyle, verticalPrismFlare)
        uniform vec4 uLabPrintExtra;        // (risographPrint, sabattierSolarize, platinumPrint, risographPalette)
        uniform vec4 uAnalogPrint;          // (zineCopyPrint, lithoCyanotypePrint, printScale, printShiftContrast)
        uniform vec2 uAnalogPrintModes;     // (zineColorMode 0..5, lithoToneMode 0..1)
        uniform vec4 uDreamOptics;          // (softFocusDiffusion, stepPrintGhost, verticalGlassStreak, causticGlint)
        uniform vec4 uDreamLensA;           // (frostedGlass, prismEdgeSmear, prismEdgeAngleRad, prismEdgeWidth)
        uniform vec4 uDreamLensB;           // (fractalEcho, fractalEchoSpread, icmShutterBlur, icmShutterAngleRad)
        uniform vec4 uDreamLensC;           // (splitPrism, splitPrismAngleRad, haloPrism, haloPrismCenter)
        uniform vec4 uDreamLensD;           // (spectralPrism, spectralPrismAngleRad, 0.0, 0.0)
        uniform vec4 uPorcelainGloss;       // (intensity, tint 0=silver..0.5=pink..1=iceBlue, 0.0, 0.0)
        uniform vec4 uStarDiffraction;      // (intensity, lengthEff, angleRad, thresholdEff)
        uniform float uStarDiffRays;        // 4.0 or 6.0 diffraction blades
        uniform vec4 uSpectralCross;        // (intensity, hiHueOffsetDeg, shHueOffsetDeg, 0.0)
        uniform vec4 uHologram;             // (intensity, spectrumShift 0..1, reachEff 0.15..0.95, paletteCode 0..8)
        uniform vec4 uSilkNet;              // (veilIntensity, netGridDiffraction, warmth -1..1, 0.0)
        uniform vec4 uCcdFlash;             // (flashIntensity, verticalCcdSmear, flashTone -1..1, 0.0)
        uniform vec4 uFilmLeak;             // (intensity, angleRad, softnessEff 0.05..1.0, paletteCode 0..4)
        uniform vec4 uDreamcoreOptics;      // (prismIntensity, prismAngleRad, auraIntensity, auraStyle 0..2)
        uniform vec4 uRainyGlass;           // (intensity, clearCenter 0..1, lightGlow 0..1, tone 0..2)
        uniform vec4 uLiquidChrome;         // (intensity, scale 0..1, metalness 0..1, style 0..3)
        uniform vec4 uAuraHalo;             // (intensity, radius 0..1, softness 0..1, paletteCode 0..5)
        uniform vec2 uGelFloodExtra;        // (softness 0..1 [default 0.50], balance -1..1 [default 0.0])
        uniform vec4 uEditorialFringe;      // (fringeIntensity, fringeAngleRad, fringeSpread 0..1, vaselineVeil 0..1)
        uniform vec4 uBatch11Optics;        // (grainChroma 0..1, ortonSpillIntensity 0..1, ortonSpillTone 0..1, risoMisregistration 0..1)
        uniform float uFlashFalloff;        // Direct nocturnal macro flash falloff & violet rim fringe (0.0 = Off)
        uniform vec4 uStarDiffExt;          // (shape 0=legacy4/6..1=2ray..2=8ray..3=AiryRing, dispersion 0..1 [0.72 def], softness 0..1, tone 0..3)
        uniform vec4 uFrostedGlassExt;      // (pattern 0=Sandblast..1=Fluted..2=GlassBlock..3=FrostCrystal, scale 0.05..1.05 [0.50 def], angleRad, 0.0)
        uniform vec4 uRetroPixel;           // (intensity 0..1, pixelScale 0..1 [0.50 def], dither 0..1 [0.55 def], palette 0..4)
        uniform vec4 uCrtMonitor;           // (intensity 0..1, grillePitch 0..1 [0.50 def], phosphorGlow 0..1 [0.50 def], style 0..2)
        uniform vec4 uY2kLcd;               // (intensity 0..1, subpixelScale 0..1 [0.50 def], backlightGlare 0..1 [0.45 def], style 0..2)
        uniform float uShutterTrail;
        uniform float uStarburst;
        uniform int uStarburstRays;
        uniform int uStarburstColorMode;
        uniform float uHeliosSwirl;
        uniform float uLomoAstigmatism;
        uniform float uPushProcess;
        uniform float uFilmRollOff;
        uniform float uFilmChemistry;
        uniform float uChannelShiftIntensity;
        uniform float uVignette;
        uniform float uVignetteSize;
        uniform float uVignetteAspectRatio;
        uniform float uVignetteFeather;

        // Dehancer Modular Analog Pipeline Uniforms
        uniform vec3 uDeveloperParams;      // (contrastBoost, gamma, colorSeparation)
        uniform vec3 uCompressionParams;    // (whitePoint, tonalRange, impact)
        uniform vec2 uExpandParams;         // (blackPoint, whitePoint)
        uniform int uPrintPaperProfile;     // 0=Clean, 1=Kodak Endura, 2=Fujifilm, 3=Ilford B&W
        uniform float uPrintTonalContrast;
        uniform vec3 uColorHeadYMC;         // (yellowBlue, magentaGreen, cyanRed)
        uniform vec3 uColorHeadTones;       // (shadowsWeight, midtonesWeight, highlightsWeight)
        uniform float uColorHeadPreserveExp;

        // Filter Intensity & Basic Light, Tone & Color Grading Uniforms
        uniform float uFilterIntensity;
        uniform float uExposure;
        uniform float uBrightness;
        uniform float uContrast;
        uniform float uClarity;
        uniform float uDehaze;
        uniform float uDenoise;
        uniform float uSharpness;
        uniform float uHighlights;
        uniform float uShadows;
        uniform float uWarmthShift;
        uniform float uTintShift;
        uniform float uSaturation;
        uniform float uColorDensity;
        uniform float uSubtractiveDepth;
        uniform float uFade;
        uniform vec3 uShadowTint;
        uniform vec3 uHighlightTint;

        // Radial Spotlight Uniforms
        uniform float uSpotlightIntensity;
        uniform float uSpotlightRadius;
        uniform vec2 uSpotlightCenter;

        // 6-Vector Selective Color Calibration (HSL Matrix)
        uniform int uHasHslAdjustments;
        uniform vec2 uToneAngles[6];
        uniform vec3 uHslRed;
        uniform vec3 uHslOrange;
        uniform vec3 uHslYellow;
        uniform vec3 uHslGreen;
        uniform vec3 uHslCyan;
        uniform vec3 uHslBlue;

        // 5-Point Catmull-Rom Spline Curve Uniforms
        uniform int uHasCustomCurve;
        uniform vec4 uCurveBlack;
        uniform vec4 uCurveShadows;
        uniform vec4 uCurveMidtones;
        uniform vec4 uCurveHighlights;
        uniform vec4 uCurveWhite;

        // 3-Zone Film Grain & Viewport Uniforms
        uniform float uGrainAmount;
        uniform float uGrainSize;
        uniform float uGrainResolution;
        uniform float uGrainShadows;
        uniform float uGrainMidtones;
        uniform float uGrainHighlights;
        uniform float uGrainRoughness;
        uniform vec4 uLab[24];
        uniform vec4 uPortraits[4];
        uniform vec4 uBandA, uBandB, uFluor, uBath;
        uniform vec4 uPrintOptics; // emulsion, gel displacement, scatter, point isolation
        uniform float uSeed;
        uniform vec2 uTileOrigin;
        uniform vec2 uResolution;
        uniform vec2 uFrameResolution;
        uniform int uSplitEnabled;
        uniform float uSplitPosition;
        uniform int uDiagnosticMode;

        out vec4 fragColor;

        float hash12(vec2 p) {
            vec3 p3 = fract(vec3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        // Jimenez Interleaved Gradient Noise — blue-noise-like screen-space dither to eliminate optical banding/stepping
        float ignNoise(vec2 fragPos) {
            return fract(52.9829189 * fract(dot(fragPos, vec2(0.06711056, 0.00583715))));
        }

        float organicGrainCluster(vec2 uv, float seedOffset) {
            vec2 i = floor(uv);
            vec2 f = fract(uv);
            vec2 u = f * f * (3.0 - 2.0 * f);

            float a = hash12(i + vec2(0.0, 0.0) + seedOffset);
            float b = hash12(i + vec2(1.0, 0.0) + seedOffset);
            float c = hash12(i + vec2(0.0, 1.0) + seedOffset);
            float d = hash12(i + vec2(1.0, 1.0) + seedOffset);

            return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
        }

        // Grain cell sampler with intra-cell edge steepness control (strictly preserves cell scale!)
        float grainCellField(vec2 uv, float seedOffset, float edgeSteepness) {
            vec2 i = floor(uv);
            vec2 f = fract(uv);
            float pad = clamp(edgeSteepness, 0.0, 1.0) * 0.34;
            vec2 u = smoothstep(vec2(pad), vec2(1.0 - pad), f);
            u = u * u * (3.0 - 2.0 * u);

            float a = hash12(i + vec2(0.0, 0.0) + seedOffset);
            float b = hash12(i + vec2(1.0, 0.0) + seedOffset);
            float c = hash12(i + vec2(0.0, 1.0) + seedOffset);
            float d = hash12(i + vec2(1.0, 1.0) + seedOffset);

            return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
        }

        vec2 applyHomography(vec2 uv) {
            vec2 centered = uv - vec2(0.5);
            vec3 p = uHomographyMatrix * vec3(centered, 1.0);
            float w = (abs(p.z) < 1e-4) ? 1e-4 : p.z;
            return (p.xy / w) + vec2(0.5);
        }

        // Maps an upright cropped-frame UV [0..1] back through crop & homography into source texture UV [0..1].
        // Identity-invariant: when geometry is identity and uncropped, uprightToSourceUv(u) == u.
        vec2 uprightToSourceUv(vec2 uPos) {
            vec2 fPos = (uApplyCropViewport == 1)
                ? mix(uCropRect.xy, uCropRect.zw, uPos)
                : uPos;
            return applyHomography(fPos);
        }

        vec2 uprightToSafeSourceUv(vec2 uPos) {
            return clamp(uprightToSourceUv(uPos), vec2(0.002), vec2(0.998));
        }

        vec2 uprightToTightSourceUv(vec2 uPos) {
            return clamp(uprightToSourceUv(uPos), vec2(0.001), vec2(0.999));
        }

        float clearBlueWeight(vec3 color, float luminance) {
            return smoothstep(0.045, 0.23, color.b - color.r)
                 * smoothstep(-0.02, 0.11, color.b - color.g)
                 * smoothstep(0.11, 0.43, luminance);
        }

        float evalSpline5(float x, float y0, float y1, float y2, float y3, float y4) {
            float s = clamp(x, 0.0, 1.0) * 4.0;
            float p0, p1, p2, p3, t;
            if (s < 1.0) {
                t = s;
                p0 = y0 + (y0 - y1);
                p1 = y0;
                p2 = y1;
                p3 = y2;
            } else if (s < 2.0) {
                t = s - 1.0;
                p0 = y0;
                p1 = y1;
                p2 = y2;
                p3 = y3;
            } else if (s < 3.0) {
                t = s - 2.0;
                p0 = y1;
                p1 = y2;
                p2 = y3;
                p3 = y4;
            } else {
                t = s - 3.0;
                p0 = y2;
                p1 = y3;
                p2 = y4;
                p3 = y4 + (y4 - y3);
            }
            float t2 = t * t;
            float t3 = t2 * t;
            float v = 0.5 * (
                (2.0 * p1) +
                (-p0 + p2) * t +
                (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2 +
                (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3
            );
            return clamp(v, 0.0, 1.0);
        }

        vec3 rgbToHsl(vec3 c) {
            float maxC = max(c.r, max(c.g, c.b));
            float minC = min(c.r, min(c.g, c.b));
            float l = (maxC + minC) * 0.5;
            if (maxC - minC < 1e-5) {
                return vec3(0.0, 0.0, l);
            }
            float d = maxC - minC;
            float s = (l > 0.5) ? d / max(1e-4, 2.0 - maxC - minC) : d / max(1e-4, maxC + minC);
            float h;
            if (maxC == c.r) {
                h = (c.g - c.b) / d + (c.g < c.b ? 6.0 : 0.0);
            } else if (maxC == c.g) {
                h = (c.b - c.r) / d + 2.0;
            } else {
                h = (c.r - c.g) / d + 4.0;
            }
            return vec3(h / 6.0, clamp(s, 0.0, 1.0), clamp(l, 0.0, 1.0));
        }

        float hueToRgb(float p, float q, float t) {
            float tt = fract(t);
            if (tt < 1.0 / 6.0) return p + (q - p) * 6.0 * tt;
            if (tt < 0.5) return q;
            if (tt < 2.0 / 3.0) return p + (q - p) * (2.0 / 3.0 - tt) * 6.0;
            return p;
        }

        vec3 hslToRgb(vec3 hsl) {
            float h = fract(hsl.x);
            float s = clamp(hsl.y, 0.0, 1.0);
            float l = clamp(hsl.z, 0.0, 1.0);
            if (s < 1e-5) return vec3(l);
            float q = (l < 0.5) ? l * (1.0 + s) : l + s - l * s;
            float p = 2.0 * l - q;
            return vec3(
                hueToRgb(p, q, h + 1.0 / 3.0),
                hueToRgb(p, q, h),
                hueToRgb(p, q, h - 1.0 / 3.0)
            );
        }

        float hueBellWeight(float hue, float centerHue, float halfWidth) {
            float diff = abs(fract(hue - centerHue + 0.5) - 0.5);
            float norm = clamp(1.0 - diff / max(0.01, halfWidth), 0.0, 1.0);
            return norm * norm * (3.0 - 2.0 * norm);
        }

        // ITU-R BT.601 Analog Video YUV Conversion (Exact round-trip inverse, zero cast)
        vec3 rgbToYuv(vec3 c) {
            return vec3(
                dot(c, vec3( 0.29900,  0.58700,  0.11400)),
                dot(c, vec3(-0.14713, -0.28886,  0.43600)),
                dot(c, vec3( 0.61500, -0.51499, -0.10001))
            );
        }

        vec3 yuvToRgb(vec3 yuv) {
            return vec3(
                yuv.x + 1.13983 * yuv.z,
                yuv.x - 0.39465 * yuv.y - 0.58060 * yuv.z,
                yuv.x + 2.03211 * yuv.y
            );
        }

        // Pure C-infinity analytical height & exact gradient field for Liquid Glass / Chrome Lens (4 distinct styles, zero noise)
        // Returns vec3(height in ~[0..1], dH/dx, dH/dy)
        vec3 evalLiquidChromeField(vec2 p, float scaleNorm, int style) {
            if (style == 2) {
                // Style 2: «Капли» — smooth organic Gaussian metaball droplets (exact analytical derivatives, zero hard edges)
                float cellFreq = mix(2.7, 7.2, scaleNorm);
                vec2 sp = p * cellFreq + vec2(3.7, 2.1);
                vec2 baseCell = floor(sp);
                float hSum = 0.0;
                vec2 gSum = vec2(0.0);
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        vec2 c = baseCell + vec2(float(dx), float(dy));
                        vec2 rnd = fract(sin(vec2(dot(c, vec2(127.1, 311.7)), dot(c, vec2(269.5, 183.3)))) * 43758.5453);
                        float keepSeed = fract(sin(dot(c, vec2(419.2, 371.9))) * 24634.6345);
                        if (keepSeed > 0.36) {
                            vec2 center = c + vec2(0.18) + rnd * 0.64;
                            float rad = mix(0.18, 0.40, fract(rnd.x * 3.7 + rnd.y * 2.1));
                            vec2 d = sp - center;
                            float invR2 = 1.0 / max(0.025, rad * rad);
                            float r2 = dot(d, d) * invR2;
                            if (r2 < 4.5) {
                                float g = exp(-r2 * 1.45);
                                float amp = mix(0.55, 1.05, keepSeed);
                                hSum += g * amp;
                                gSum += (-2.90 * invR2 * g * amp) * d;
                            }
                        }
                    }
                }
                // Soft smooth metaball dome compression (C-infinity everywhere)
                float hSoft = hSum / (1.0 + 0.52 * hSum);
                float dhScale = 1.0 / pow(1.0 + 0.52 * hSum, 2.0);
                return vec3(clamp(hSoft, 0.0, 1.0), gSum * dhScale * 0.34);
            } else if (style == 3) {
                // Style 3: «Волна» — sculptural diagonal fluid glass wave & optical water ripples
                float f = mix(5.2, 13.5, scaleNorm);
                float a1 = (p.x * 0.82 + p.y * 0.57) * f;
                float a2 = (p.x * 0.45 - p.y * 0.89) * (f * 0.62) + 1.3;
                float a3 = (p.x * 0.94 - p.y * 0.34) * (f * 1.38) - 0.7;
                float w1 = sin(a1 + 0.65 * sin(a2));
                float dw1 = cos(a1 + 0.65 * sin(a2));
                float dw2 = cos(a2);
                vec2 g1 = dw1 * (vec2(0.82, 0.57) * f + 0.65 * dw2 * vec2(0.45, -0.89) * (f * 0.62));
                float w3 = sin(a3) * 0.28;
                vec2 g3 = cos(a3) * 0.28 * vec2(0.94, -0.34) * (f * 1.38);
                float h = clamp(0.50 + 0.36 * w1 + 0.14 * w3, 0.0, 1.0);
                return vec3(h, (g1 * 0.36 + g3 * 0.50) * (1.0 / max(2.5, f * 0.42)));
            } else if (style == 1) {
                // Style 1: «Ртуть» — broad liquid-mercury Y2K sculptural contours
                float f = mix(2.4, 6.2, scaleNorm);
                float p1 = (p.x * 0.86 - p.y * 0.51) * f + 0.4;
                float p2 = (p.x * 0.42 + p.y * 0.91) * (f * 1.24) - 0.8;
                float p3 = length(p * vec2(1.05, 0.95)) * (f * 1.35);
                float s1 = sin(p1 + 0.55 * cos(p2));
                float c1 = cos(p1 + 0.55 * cos(p2));
                vec2 g1 = c1 * (vec2(0.86, -0.51) * f - 0.55 * sin(p2) * vec2(0.42, 0.91) * (f * 1.24));
                float s2 = cos(p2 - 0.45 * sin(p1));
                float c2 = -sin(p2 - 0.45 * sin(p1));
                vec2 g2 = c2 * (vec2(0.42, 0.91) * (f * 1.24) - 0.45 * cos(p1) * vec2(0.86, -0.51) * f);
                float s3 = cos(p3) * 0.30;
                vec2 dirR = p / max(0.04, length(p));
                vec2 g3 = -sin(p3) * 0.30 * dirR * (f * 1.35);
                float h = clamp(0.50 + 0.24 * s1 + 0.20 * s2 + 0.14 * s3, 0.0, 1.0);
                vec2 g = (g1 * 0.24 + g2 * 0.20 + g3 * 0.45) * (1.0 / max(2.2, f * 0.52));
                return vec3(h, g);
            } else {
                // Style 0: «Жидкое стекло» — crystal-clear organic molten glass cushions & fluid lens swells
                float f = mix(3.2, 8.2, scaleNorm);
                float a1 = (p.x * 0.92 + p.y * 0.39) * f + 0.2;
                float a2 = (-p.x * 0.36 + p.y * 0.93) * (f * 1.12) - 0.5;
                float a3 = (p.x * 0.64 - p.y * 0.77) * (f * 0.78) + 1.1;
                float h1 = sin(a1) * cos(a2);
                vec2 g1 = vec2(cos(a1) * cos(a2) * 0.92 * f + sin(a1) * sin(a2) * 0.36 * f * 1.12,
                               cos(a1) * cos(a2) * 0.39 * f - sin(a1) * sin(a2) * 0.93 * f * 1.12);
                float h2 = sin(a3) * 0.42;
                vec2 g2 = cos(a3) * 0.42 * vec2(0.64, -0.77) * (f * 0.78);
                float h = clamp(0.50 + 0.34 * h1 + 0.18 * h2, 0.0, 1.0);
                vec2 g = (g1 * 0.34 + g2 * 0.45) * (1.0 / max(2.4, f * 0.48));
                return vec3(h, g);
            }
        }

        // Project chroma toward the neutral axis at constant luminance. The last
        // 6% of the available gamut is a soft knee, shared by all three channels.
        vec3 fitChroma(vec3 rgb, float y) {
            vec3 d = rgb - y;
            float top = max(d.r, max(d.g,d.b)) / max(1e-6, 1.-y);
            float bottom = -min(d.r, min(d.g,d.b)) / max(1e-6, y);
            float used = max(top,bottom);
            if (used <= .94) return rgb;
            float excess = used-.94;
            float mapped = .94 + .06 * excess / (.06+excess);
            return clamp(y+d*(mapped/used),0.,1.);
        }

        // OKLab chroma scaling in linear sRGB. The inverse is only evaluated
        // for positive vibrance adjustments. Preserve the original neutral axis.
        vec3 perceptualVibrance(vec3 rgb, float gain) {
            vec3 linear = mix(rgb/12.92, pow((rgb+.055)/1.055,vec3(2.4)),step(.04045,rgb));
            vec3 lms = mat3(.41222147,.21190350,.08830246,
                            .53633254,.68069955,.28171884,
                            .05144599,.10739696,.62997870)*linear;
            vec3 root = pow(max(lms,vec3(0.)),vec3(1./3.));
            float L = dot(root,vec3(.21045426,.79361779,-.00407205));
            // At constant L, multiplying a and b by gain is equivalent to
            // scaling the three cube roots about L. Skip two matrix products.
            vec3 expanded = mix(vec3(L),root,gain);
            vec3 wide = mat3(4.07674166,-1.268438,-.00419609,
                             -3.30771159,2.6097574,-.70341861,
                             .23096993,-.3413194,1.70761470)*(expanded*expanded*expanded);
            // Intersect the ray from the input with the RGB cube. The same
            // compression factor applies to each channel, including near black.
            vec3 d = wide-linear;
            vec3 room = mix(linear,1.-linear,step(vec3(0.),d));
            vec3 useRatio = abs(d)/max(room,vec3(1e-6));
            float peak = max(useRatio.r,max(useRatio.g,useRatio.b));
            float limit = 1./sqrt(1.+peak*peak);
            vec3 safe = clamp(linear+d*limit,0.,1.);
            return mix(safe*12.92,1.055*pow(safe,vec3(1./2.4))-.055,step(.0031308,safe));
        }

        vec3 toneExposure(vec3 rgb, float ev, float brightness) {
            float y = clamp(dot(rgb,vec3(.2126,.7152,.0722)),0.,1.);
            float gain = exp2(ev*.68);
            float target = y*gain;
            if (gain > 1. && y > .38) {
                // Match both slope and value at the knee, reaching white only at y=1.
                float room = 1.-.38*gain;
                float dx = y-.38;
                target = .38*gain + gain*dx*room/(room+(gain-1.)*dx/.62);
            }
            target += brightness*1.2*target*(1.-target);
            vec3 scaled = rgb*(target/max(y,1e-6));
            return fitChroma(scaled,target);
        }

        vec3 toneContrast(vec3 rgb, float amount) {
            float y = clamp(dot(rgb,vec3(.2126,.7152,.0722)),0.,1.);
            // Monotone even at maximum contrast. Fix black, middle grey and white.
            float target = y + amount*1.48*y*(1.-y)*(2.*y-1.);
            return fitChroma(rgb*(target/max(y,1e-6)),target);
        }

        vec3 blendGrade(vec3 base, vec3 grade, float strength) {
            if (strength <= 1.) return clamp(mix(base, grade, strength),0.,1.);
            // Extend the grade along its original direction without reapplying the film curve.
            vec3 delta = (grade-base)*((strength-1.)*.45);
            vec3 room = max(vec3(0.),mix(grade,1.-grade,step(vec3(0.),delta)));
            return clamp(grade + delta*room/(max(room,vec3(.00001))+abs(delta)),0.,1.);
        }

        vec3 applySoftGamutProtection(vec3 c) {
            vec3 pos = max(vec3(0.0), c);
            // Smooth logarithmic shoulder starting at 0.95 so only extreme >0.95 values compress into [0.95..1.0]
            // Crucial: min(pos, knee) preserves all tones below knee 1:1 without any gray floor
            vec3 knee = vec3(0.95);
            vec3 hiExcess = max(vec3(0.0), pos - knee);
            vec3 compressedHi = min(pos, knee) + hiExcess / (vec3(1.0) + hiExcess / vec3(0.05));
            return clamp(compressedHi, vec3(0.0), vec3(1.0));
        }

        vec3 applyAnalogToneProtection(vec3 c, vec3 refBase, float rollOff, float activeStrength) {
            vec3 col = max(vec3(0.0), c);
            float effRoll = clamp(rollOff * activeStrength, 0.0, 1.0);
            if (effRoll > 0.005) {
                // 1. CinePrint / Filmbox Print Film Toe: deep, velvety ink-black D-max with soft entry (no gray floor lift)
                float colLumPre = dot(col, vec3(0.2126, 0.7152, 0.0722));
                float toeZone = 1.0 - smoothstep(0.0, 0.28, colLumPre);
                if (toeZone > 0.005) {
                    vec3 toeCurved = col * col * (vec3(3.0) - vec3(2.0) * col);
                    col = mix(col, toeCurved, toeZone * effRoll * 0.42);
                }
                // 2. Normalized Logarithmic Shoulder Roll-Off: organic highlight compression that preserves bright whites
                float kneeStart = mix(0.88, 0.70, effRoll);
                vec3 excessHi = max(vec3(0.0), col - vec3(kneeStart));
                float span = max(0.10, 1.0 - kneeStart);
                float kComp = 0.25 + effRoll * 0.45;
                float normWhite = (1.0 + kComp) / (1.0 + kComp * 0.08);
                vec3 rolled = min(col, vec3(kneeStart)) + ((excessHi * span) / (span + excessHi * kComp)) * normWhite;
                col = mix(col, clamp(rolled, vec3(0.0), vec3(1.0)), clamp(effRoll * 0.85, 0.0, 1.0));
            }
            return clamp(col, vec3(0.0), vec3(1.0));
        }

    """

    private const val COMPOSITE_GRAIN_FRAG_PART_1A = """
        vec3 curatedRamp(float value, float pivot, vec3 toe, vec3 mid, vec3 shoulder) {
            vec3 lower = mix(toe, mid, clamp(value / pivot, 0.0, 1.0));
            return mix(lower, shoulder, clamp((value - pivot) / (1.0 - pivot), 0.0, 1.0));
        }

        vec3 curatedColor(vec3 source, int profile) {
            const vec3 luma = vec3(0.2126, 0.7152, 0.0722);
            float y = dot(source, luma);
            float peak = max(source.r, max(source.g, source.b));
            float chroma = peak - min(source.r, min(source.g, source.b));
            float red = smoothstep(0.035, 0.27, source.r - source.g)
                      * smoothstep(0.025, 0.18, source.r - source.b * 0.92);
            float green = smoothstep(0.025, 0.18, source.g - source.r)
                        * smoothstep(0.02, 0.16, source.g - source.b);
            float gold = smoothstep(0.025, 0.26, min(source.r, source.g) - source.b)
                       * smoothstep(-0.045, 0.04, source.r - source.g);
            float blue = smoothstep(0.023, 0.19, max(source.g, source.b) - source.r)
                       * smoothstep(-0.042, 0.11, source.b - source.g);
            float pink = smoothstep(0.02, 0.24, min(source.b, source.r) - source.g);
            float shadows = smoothstep(0.02, 0.10, y) * (1.0 - smoothstep(0.36, 0.62, y));
            float bright = smoothstep(0.30, 0.88, y);
            float nearWhite = smoothstep(0.86, 1.0, y) * (1.0 - smoothstep(0.06, 0.22, chroma));
            vec3 colors = source - vec3(y);
            vec3 result = source;

            if (profile == 84) {
                // Gloss portrait: cold silver print base with a warm coral dye layer.
                result = curatedRamp(y, 0.41, vec3(.013,.018,.032), vec3(.35,.42,.57), vec3(.98,.99,1.0))
                       + colors * mix(.72, 1.12, bright);
                vec3 coral = curatedRamp(y, .44, vec3(.12,.026,.035), vec3(.86,.30,.31), vec3(1.0,.87,.76));
                result = mix(result, coral, red * (1.0 - bright * .48) * .78);
                result = mix(result, source + vec3(.085,.042,.022) * (1.0 - nearWhite),
                             gold * smoothstep(.33,.73,y) * .72);
            } else if (profile == 85) {
                // A blue room with violet transitions and a warm sunlit highlight shoulder.
                result = curatedRamp(y, .42, vec3(.013,.009,.037), vec3(.27,.24,.60), vec3(1.0,.91,.76))
                       + colors * .83;
                vec3 spectrum = source + vec3(y) * .12;
                result = mix(result, spectrum, max(gold, max(blue, pink)) * .52);
                result += vec3(.12,-.04,.19) * pink * (1.0 - nearWhite);
            } else if (profile == 86) {
                // Cobalt and violet in low-key areas, warm porcelain and separate acid accents.
                result = curatedRamp(y, .42, vec3(.035,.008,.07), vec3(.31,.27,.64), vec3(1.0,.96,.83))
                       + colors * .86;
                result = mix(result, source + vec3(.15,.15,-.065) * bright, gold * .82);
                result = mix(result, curatedRamp(y,.51,vec3(.04,.12,.01),vec3(.46,.76,.07),vec3(.93,1.0,.50)), green * .81);
                result = mix(result, curatedRamp(y,.43,vec3(.12,.02,.08),vec3(.85,.10,.20),vec3(1.0,.65,.34)), red * .64);
                result = mix(result, vec3(.09,.22,.88) * (.22 + 1.1 * y) + source * .30, blue * .66);
            } else if (profile == 87) {
                // Vermilion sky and yellow cloud shoulders with ink/cyan silhouette detail.
                float luminous = smoothstep(.09,.42,y);
                float sky = blue * luminous;
                float warmSky = red * smoothstep(.09,.33,y)
                              * (1.0 - smoothstep(.10,.31, source.g - source.b));
                float warmCloud = gold * smoothstep(.20,.63,y);
                float whiteCloud = (1.0 - smoothstep(.09,.30,chroma)) * smoothstep(.50,.85,y);
                vec3 ember = curatedRamp(y, .52, vec3(.46,.048,.056), vec3(.97,.20,.065), vec3(1.0,.89,.48));
                vec3 cloud = curatedRamp(y, .58, vec3(.36,.08,.045), vec3(.98,.64,.19), vec3(1.0,.96,.67));
                result = mix(source, source * vec3(.48,.98,1.12) + vec3(-.018,.035,.041) * shadows, shadows * .83);
                result = mix(result, ember, max(sky, warmSky * .80) * .96);
                result = mix(result, cloud, max(warmCloud * (1.0 - warmSky * .76) * .67, whiteCloud * .83));
            } else if (profile == 88) {
                // Flash macro: purple-black background, hot fuchsia and clean yellow-green margins.
                result = curatedRamp(y,.38,vec3(.013,.011,.026),vec3(.38,.27,.52),vec3(1.0,.91,.98))
                       + colors * .83;
                vec3 hot = curatedRamp(y,.46,vec3(.14,.008,.046),vec3(.94,.09,.46),vec3(1.0,.68,.82));
                vec3 rim = curatedRamp(y,.52,vec3(.16,.09,.015),vec3(.89,.70,.085),vec3(1.0,.98,.67));
                result = mix(result, hot, max(red,pink) * smoothstep(.08,.36,y) * .85);
                result = mix(result, rim, max(gold, green * .71) * smoothstep(.16,.41,y) * .89);
            } else if (profile == 89) {
                // Tungsten highlights against soft violet air. Keep the black point on unlit objects.
                result = curatedRamp(y,.42,vec3(.018,.012,.028),vec3(.39,.33,.59),vec3(.98,.94,1.0))
                       + colors * .73;
                vec3 tungsten = curatedRamp(y,.52,vec3(.12,.045,.033),vec3(.90,.44,.22),vec3(1.0,.93,.64));
                result = mix(result, tungsten, max(gold,red*.83) * smoothstep(.14,.60,y) * .91);
                result = mix(result, source * .79 + vec3(.11,.055,.18) * bright, blue * .49);
            } else if (profile == 90) {
                // Nightshade garden: garnet greens, lime-yellow petals and slate-blue neutrals.
                result = curatedRamp(y,.46,vec3(.018,.022,.044),vec3(.37,.44,.55),vec3(.95,.95,.92)) + colors * .82;
                vec3 garnet = curatedRamp(y,.48,vec3(.105,.022,.057),vec3(.63,.16,.30),vec3(1.0,.69,.80));
                float leaf = smoothstep(-.025,.075, source.g - source.r)
                           * smoothstep(.045,.19, source.g - source.b) * (1.0 - .68 * bright);
                result = mix(result, garnet, max(green, leaf) * .92);
                result += vec3(.11,.13,-.095) * gold * bright;
            } else if (profile == 91) {
                // Glacial silver: late-afternoon greens to turquoise, with blue-violet recesses.
                result = curatedRamp(y,.47,vec3(.014,.023,.061),vec3(.30,.52,.71),vec3(.90,.99,.98)) + colors * .72;
                vec3 frost = curatedRamp(y,.46,vec3(.012,.095,.10),vec3(.16,.66,.63),vec3(.78,1.0,.85));
                result = mix(result, frost, max(blue * .54,green * .90));
                result = mix(result, source, gold * bright * .74);
            } else if (profile == 92) {
                // Indigo ink on peach paper. Stretch the middle density without flattening texture.
                float ink = y * y * (3.0 - 2.0 * y);
                result = curatedRamp(ink,.54,vec3(.029,.021,.081),vec3(.40,.46,.71),vec3(1.0,.88,.71)) + colors * .23;
                result += vec3(.17,.022,-.085) * max(red,gold) * (1.0 - nearWhite);
            } else if (profile == 93) {
                // Graphite/green stage shadows and carmine accents with a silver shoulder.
                result = curatedRamp(y,.43,vec3(.012,.032,.03),vec3(.23,.49,.43),vec3(.95,1.0,.95)) + colors * .70;
                vec3 carmine = curatedRamp(y,.48,vec3(.13,.017,.043),vec3(.83,.13,.24),vec3(1.0,.81,.76));
                result = mix(result, carmine, max(red,.64*pink) * .83);
                result = mix(result, source, gold * bright * .70);
            } else if (profile == 94) {
                // Petrol midtones, copper highlights and dark blue-black edges.
                result = curatedRamp(y,.43,vec3(.009,.028,.040),vec3(.19,.49,.47),vec3(1.0,.90,.74)) + colors * .77;
                vec3 copper = curatedRamp(y,.47,vec3(.10,.035,.028),vec3(.77,.36,.18),vec3(1.0,.80,.48));
                result = mix(result, copper, max(red,gold) * .87);
                result += vec3(-.055,.045,.12) * blue * (1.0 - nearWhite);
            } else if (profile == 95) {
                // Blonde honey and chalk, lifted warm blacks and muted slate for blues.
                result = curatedRamp(y,.43,vec3(.051,.039,.047),vec3(.54,.44,.37),vec3(1.0,.96,.85)) + colors * .68;
                result = mix(result, source * .78 + vec3(.12,.11,.12), blue * .55);
                result += vec3(.10,.023,-.042) * gold * bright;
            } else {
                // Dried herbarium: sage leaves, plum shadows and ivory paper-like whites.
                result = curatedRamp(y,.44,vec3(.052,.032,.052),vec3(.47,.43,.44),vec3(1.0,.97,.82)) + colors * .61;
                vec3 sage = curatedRamp(y,.46,vec3(.052,.086,.064),vec3(.47,.54,.25),vec3(.92,.94,.64));
                result = mix(result, sage, max(green,gold * .39) * .84);
                result += vec3(.065,-.017,.039) * red * (1.0 - nearWhite);
            }
            // Keep specular whites on photographic looks. The two ink treatments use tinted paper.
            if (profile != 87 && profile != 92) result = mix(result, source, nearWhite * .68);
            return clamp(result, vec3(0.0), vec3(1.0));
        }
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_PRINT_DYES = """
        // Project onto the display gamut along a constant-luma line, keeping the dye hue intact.
        vec3 fitPrintDyes(vec3 rgb) {
            float y = clamp(dot(rgb, vec3(0.2126, 0.7152, 0.0722)), 0.0, 1.0);
            vec3 dye = rgb - vec3(y);
            float high = max(max(dye.r, dye.g), dye.b);
            float low = -min(min(dye.r, dye.g), dye.b);
            float room = min((1.0 - y) / max(high, 0.001), y / max(low, 0.001));
            return clamp(vec3(y) + dye * min(1.0, room), vec3(0.0), vec3(1.0));
        }

        vec3 vividPrintColor(vec3 src, int profile) {
            float y = dot(src, vec3(0.2126, 0.7152, 0.0722));
            float chroma = max(src.r, max(src.g, src.b)) - min(src.r, min(src.g, src.b));
            vec3 dye = src - vec3(y);
            float warm = smoothstep(0.022, 0.20, src.r - src.b);
            float red = smoothstep(0.020, 0.22, src.r - src.g) * warm;
            float amber = warm * smoothstep(0.014, 0.19, src.g - src.b);
            float leaf = smoothstep(-0.010, 0.125, src.g - src.r)
                       * smoothstep(0.025, 0.18, src.g - src.b);
            float cyan = smoothstep(0.016, 0.17, min(src.g, src.b) - src.r);
            float blue = smoothstep(0.025, 0.21, src.b - src.r)
                       * smoothstep(-0.033, 0.125, src.b - src.g);
            float violet = smoothstep(0.018, 0.19, min(src.r, src.b) - src.g);
            float toe = smoothstep(0.015, 0.14, y);
            float body = toe * (1.0 - smoothstep(0.57, 0.89, y));
            float paperWhite = smoothstep(0.82, 0.995, y) * (1.0 - smoothstep(0.035, 0.18, chroma));
            float ink = mix(y, smoothstep(0.02, 0.98, y), 0.59);
            vec3 look = src;

            if (profile == 97) {
                // Cold black velvet, blue steel and coral practical light; skin rolls into pearl.
                look = curatedRamp(ink, .40, vec3(.006,.009,.027), vec3(.25,.38,.63), vec3(.99,1.0,1.0)) + dye * 1.05;
                vec3 coral = curatedRamp(y, .40, vec3(.07,.014,.023), vec3(.90,.18,.24), vec3(1.0,.81,.71));
                look = mix(look, coral + dye * .18, red * toe * .88);
                float peach = smoothstep(0.014, 0.11, src.g - src.b)
                            * (1.0 - smoothstep(0.24, 0.42, src.r - src.g));
                float litSkin = max(amber, peach * .68) * smoothstep(.26,.58,y);
                look = mix(look, fitPrintDyes(src + vec3(.091,.012,.015) * (1.0-y)), litSkin * .74);
            } else if (profile == 98) {
                // Deep ultramarine interiors, magenta spill and saturated yellow where the light lands.
                look = curatedRamp(ink,.44,vec3(.011,.009,.042),vec3(.23,.18,.67),vec3(1.0,.94,.83)) + dye * .94;
                vec3 sun = curatedRamp(y,.53,vec3(.08,.024,.022),vec3(.96,.61,.15),vec3(1.0,.94,.65));
                look = mix(look, sun, amber * smoothstep(.23,.67,y) * .75);
                look = mix(look, fitPrintDyes(src + vec3(-.07,.04,.27) * body), max(cyan,blue) * .60);
                look += vec3(.20,-.035,.18) * violet * body;
            } else if (profile == 99) {
                // Acid stage portrait: electric blue, jam-red and acid lime.
                look = curatedRamp(ink,.43,vec3(.029,.008,.080),vec3(.36,.25,.72),vec3(1.0,.94,.86)) + dye * .90;
                vec3 acid = curatedRamp(y,.45,vec3(.024,.10,.007),vec3(.56,.82,.027),vec3(.97,1.0,.52));
                vec3 lacquer = curatedRamp(y,.41,vec3(.089,.007,.034),vec3(.96,.073,.20),vec3(1.0,.69,.42));
                vec3 cobalt = curatedRamp(y,.44,vec3(.015,.027,.15),vec3(.068,.29,.95),vec3(.73,.94,1.0));
                look = mix(look, cobalt + dye*.24, max(blue,cyan*.56) * .92);
                look = mix(look, lacquer, red * toe * .78);
                look = mix(look, acid, leaf * toe * .86);
                look += vec3(.11,.075,-.046) * amber * smoothstep(.28,.80,y);
            } else if (profile == 100) {
                // Vermilion, gold and petrol ink. Hue confidence leaves fine silhouette detail intact.
                float openBlue = blue * smoothstep(.14,.42,y);
                float highCyan = cyan * smoothstep(.37,.63,y);
                openBlue = max(openBlue, highCyan * .78);
                float hotRed = red * smoothstep(.13,.36,y) * (1.0 - .80 * amber);
                float lightCloud = (1.0 - smoothstep(.055,.29,chroma)) * smoothstep(.40,.87,y);
                float litGold = amber * smoothstep(.26,.67,y);
                vec3 flame = curatedRamp(y,.55,vec3(.35,.013,.028),vec3(.98,.19,.071),vec3(1.0,.81,.37));
                vec3 cloud = curatedRamp(y,.61,vec3(.28,.072,.014),vec3(1.0,.65,.16),vec3(1.0,.96,.65));
                vec3 petrol = fitPrintDyes(src * vec3(.45,.91,1.16) + vec3(-.022,.017,.042)*toe);
                look = mix(src, petrol, body * (1.0 - max(red,leaf) * .57) * .78);
                look = mix(look, flame, max(openBlue, hotRed * .89) * .99);
                look = mix(look, cloud, max(lightCloud * .94, litGold * .82));
            } else if (profile == 101) {
                // Xenon fluorescence on petals and web filaments, anchored in violet-black.
                look = curatedRamp(ink,.37,vec3(.012,.008,.024),vec3(.36,.21,.51),vec3(1.0,.93,.98)) + dye*.88;
                vec3 hot = curatedRamp(y,.39,vec3(.14,.005,.048),vec3(.97,.025,.50),vec3(1.0,.54,.78));
                vec3 yellow = curatedRamp(y,.49,vec3(.16,.09,.009),vec3(.99,.76,.045),vec3(1.0,.99,.68));
                look = mix(look, hot + dye*.20, max(red,violet)*toe*.96);
                look = mix(look, yellow + dye*.14, max(amber,leaf*.83)*smoothstep(.10,.39,y)*.91);
            } else if (profile == 102) {
                // Saturated warm lamps above chromatic violet dusk, with a readable black point.
                look = curatedRamp(y,.40,vec3(.020,.012,.035),vec3(.42,.31,.68),vec3(.99,.93,1.0)) + dye*.83;
                vec3 light = curatedRamp(y,.50,vec3(.075,.025,.021),vec3(.94,.42,.12),vec3(1.0,.94,.56));
                look = mix(look, light + dye*.19, max(red,amber) * smoothstep(.20,.61,y) * .97);
                look += vec3(.13,.022,.20) * max(blue,violet) * body;
            } else if (profile == 103) {
                // Ruby foliage with black-plum depth and sharp yellow and cyan counterpoints.
                look = curatedRamp(ink,.43,vec3(.016,.020,.034),vec3(.33,.46,.53),vec3(.98,.97,.88)) + dye*.94;
                vec3 rubyLeaf = curatedRamp(y,.46,vec3(.088,.015,.051),vec3(.82,.095,.30),vec3(1.0,.63,.69));
                look = mix(look, rubyLeaf + dye*.16, leaf * toe * .98);
                look += vec3(.23,.15,-.13) * amber * (1.0-leaf*.77)*body;
                look += vec3(-.055,.090,.19) * max(cyan,blue) * body;
            } else if (profile == 104) {
                // Cyan ice and cobalt shadows, with warm accents surviving as a separate layer.
                look = curatedRamp(ink,.42,vec3(.005,.020,.062),vec3(.18,.47,.74),vec3(.93,1.0,.99)) + dye*.90;
                vec3 ice = curatedRamp(y,.45,vec3(.009,.057,.094),vec3(.06,.71,.77),vec3(.70,1.0,.94));
                look = mix(look, ice + dye*.20, max(cyan,leaf) * toe * .92);
                float warmAccent = max(amber,red) * (1.0 - leaf * .93);
                look = mix(look, src + vec3(.055,.025,-.035) * body, warmAccent * .84);
            } else if (profile == 105) {
                // Dense blue-black ink and a second apricot-red print plate over ivory stock.
                float warmPlate = max(red,amber*.85);
                vec3 deepInk = curatedRamp(ink,.48,vec3(.014,.016,.092),vec3(.24,.35,.72),vec3(1.0,.90,.72));
                vec3 orangeInk = curatedRamp(y,.49,vec3(.11,.026,.070),vec3(.96,.37,.20),vec3(1.0,.83,.57));
                look = mix(deepInk,orangeInk,warmPlate*toe*.85) + dye*.15;
            } else if (profile == 106) {
                // Green footlights and red stage gels with pale neutral spotlights.
                look = curatedRamp(ink,.43,vec3(.010,.021,.020),vec3(.18,.53,.40),vec3(.95,1.0,.94)) + dye*.86;
                vec3 carmine = curatedRamp(y,.45,vec3(.086,.011,.034),vec3(.91,.10,.22),vec3(1.0,.74,.72));
                look = mix(look,carmine, max(red,violet*.72)*toe*.91);
                look = mix(look, src + vec3(.032,.022,-.019)*body, amber*smoothstep(.44,.84,y)*.62);
            } else if (profile == 107) {
                // Near-black asphalt, petrol reflections and dense red-orange copper.
                look = curatedRamp(ink,.44,vec3(.008,.018,.033),vec3(.16,.47,.53),vec3(1.0,.92,.69)) + dye*.94;
                vec3 copper = curatedRamp(y,.48,vec3(.083,.024,.023),vec3(.90,.38,.105),vec3(1.0,.84,.51));
                look = mix(look,copper + dye*.12, max(red,amber)*toe*.96);
                look += vec3(-.054,.045,.17) * max(blue,cyan) * body;
            } else if (profile == 108) {
                // Honey-orange and sage through warm silk, with lilac-blue in shaded contours.
                look = curatedRamp(ink,.45,vec3(.033,.022,.047),vec3(.65,.48,.29),vec3(1.0,.96,.82)) + dye*.90;
                vec3 slate = curatedRamp(y,.43,vec3(.037,.034,.084),vec3(.37,.46,.61),vec3(.90,.96,.99));
                look = mix(look, slate + dye*.60, max(blue,cyan)*.79);
                look += vec3(.12,.040,-.060) * amber * body;
            } else {
                // Antique botanical print: dense olive, plum shadows and bright ochre paper.
                look = curatedRamp(ink,.45,vec3(.044,.019,.052),vec3(.55,.42,.43),vec3(1.0,.98,.82)) + dye*.87;
                vec3 sage = curatedRamp(y,.46,vec3(.055,.069,.029),vec3(.53,.59,.16),vec3(.96,.95,.63));
                look = mix(look,sage + dye*.18,leaf*toe*.95);
                look += vec3(.14,-.032,.064)*max(red,violet)*body;
            }
            if (profile != 100 && profile != 105) look = mix(look, src, paperWhite * .72);
            return fitPrintDyes(look);
        }
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_REFERENCE_REGRADE = """
        // A three-stop print curve, plus separate dyes for blue, foliage and warm subjects.
        // Match on chroma rather than position, so reflections follow the same palette.
        vec3 printRamp(float y, vec3 low, vec3 mid, vec3 high) {
            return mix(mix(low, mid, min(1.0, y*2.0)), high, max(0.0, y*2.0-1.0));
        }

        vec3 cityDyes(vec3 c, int profile) {
            float y = dot(c, vec3(0.2126,0.7152,0.0722));
            float peak = max(c.r,max(c.g,c.b));
            float chroma = peak-min(c.r,min(c.g,c.b));
            float blue = smoothstep(0.012,0.18,c.b-c.r)*smoothstep(-0.09,0.035,c.b-c.g);
            float leaf = smoothstep(0.018,0.17,c.g-c.b)*smoothstep(-0.11,0.035,c.g-c.r);
            float heat = smoothstep(0.025,0.23,c.r-c.b)*smoothstep(-0.05,0.09,c.r-c.g)
                * (.28+.72*smoothstep(.22,.53,chroma));
            float red = smoothstep(0.07,0.36,c.r-max(c.g,c.b));
            float paper = smoothstep(0.78,1.0,y)*(1.0-smoothstep(0.04,0.23,chroma));
            float t = mix(y,peak,0.29);
            vec3 black = vec3(0.0);
            vec3 dye;
            if (profile == 156) {
                // Lilac arcade: leave tail lights red against the violet architecture.
                dye = printRamp(y, black, vec3(.51,.39,.78), vec3(1.,.86,.94));
                dye = mix(dye,vec3(.11,.49,1.33)*t,blue);
                dye = mix(dye,vec3(.10,1.13,1.06)*t,leaf);
                dye = mix(dye,vec3(1.46,.08,.23)*t,red);
            } else if (profile == 157) {
                dye = printRamp(y,black,vec3(.83,.22,.50),vec3(.92,1.04,1.0));
                dye = mix(dye,vec3(.56,.18,1.05)*t,blue);
                float glass = max(leaf,smoothstep(.48,.88,y)*(1.0-heat));
                dye = mix(dye,vec3(.73,1.14,1.07)*t,glass);
                dye = mix(dye,vec3(1.65,.12,.33)*t,heat);
            } else if (profile == 158) {
                dye = printRamp(y,black,vec3(.43,.51,.24),vec3(1.05,.88,1.));
                dye = mix(dye,vec3(.47,.56,.14)*t,leaf);
                dye = mix(dye,printRamp(t,black,vec3(.81,.008,.035),vec3(1.17,.23,.16)),blue);
            } else if (profile == 159) {
                dye = printRamp(y,black,vec3(.73,.32,.21),vec3(1.,.90,.73));
                dye = mix(dye,vec3(.02,.61,1.02)*t,blue);
                dye = mix(dye,vec3(.75,.99,.94)*t,leaf);
                dye = mix(dye,vec3(1.61,.12,.035)*t,heat);
                dye = mix(dye,vec3(.48,1.23,.14)*t,leaf*smoothstep(.55,.88,c.g)*smoothstep(.20,.53,chroma));
            } else if (profile == 160) {
                dye = printRamp(y,black,vec3(.55,.35,.48),vec3(1.,.85,1.));
                dye = mix(dye,printRamp(t,black,vec3(.39,.36,.78),vec3(.45,1.18,1.14)),blue);
                dye = mix(dye,vec3(.57,.68,.29)*t,leaf);
                dye = mix(dye,mix(vec3(1.55,1.04,.10),vec3(1.50,.08,.04),smoothstep(.22,.59,c.r-c.g))*t,heat);
            } else if (profile == 161) {
                dye = printRamp(y,black,vec3(.53,.32,.45),vec3(.90,1.,1.));
                dye = mix(dye,vec3(.54,1.23,1.38)*t,blue);
                dye = mix(dye,vec3(1.12,.025,.27)*t,leaf);
            } else if (profile == 162) {
                dye = printRamp(y,black,vec3(.68,.35,.19),vec3(1.08,.94,.71));
                dye = mix(dye,vec3(1.41,.84,.30)*t,blue);
                dye = mix(dye,vec3(.19,.28,1.39)*t,leaf);
            } else if (profile == 163) {
                dye = printRamp(y,black,vec3(.39,.32,.57),vec3(.76,1.,.94));
                dye = mix(dye,vec3(.78,.16,.82)*t,blue);
                dye = mix(dye,vec3(.20,1.26,.84)*t,leaf);
            } else if (profile == 164) {
                dye = printRamp(y,black,vec3(.17,.28,.66),vec3(.66,.93,1.));
                dye = mix(dye,vec3(.11,.36,1.44)*t,blue);
                dye = mix(dye,vec3(1.70,.045,.20)*t,heat);
            } else if (profile == 165) {
                dye = printRamp(y,black,vec3(.39,.55,.57),vec3(.97,.84,1.));
                dye = mix(dye,vec3(.99,.48,1.39)*t,blue);
                dye = mix(dye,vec3(.21,1.19,.99)*t,leaf);
            } else if (profile == 166) {
                dye = printRamp(y,black,vec3(.64,.31,.52),vec3(1.08,.83,.44));
                dye = mix(dye,vec3(.68,.16,1.26)*t,blue);
                dye = mix(dye,vec3(1.49,.62,.09)*t,heat);
            } else if (profile == 167) {
                dye = printRamp(y,black,vec3(.07,.59,.56),vec3(1.,.92,.81));
                dye = mix(dye,vec3(1.53,.09,.79)*t,max(heat,red));
            } else if (profile == 168) {
                dye = printRamp(y,black,vec3(.12,.38,.65),vec3(.92,.97,.99));
                dye = mix(dye,vec3(1.41,.63,.24)*t,heat);
            } else if (profile == 169) {
                dye = printRamp(y,black,vec3(.49,.54,.51),vec3(.93,1.,.91));
                dye = mix(dye,vec3(1.54,.34,.25)*t,blue);
                dye = mix(dye,vec3(.29,.83,.76)*t,leaf);
            } else if (profile == 170) {
                dye = printRamp(y,black,vec3(.59,.53,.61),vec3(1.06,.96,.89));
                dye = mix(dye,vec3(.59,.93,1.24)*t,blue);
                dye = mix(dye,vec3(1.52,.11,.14)*t,red);
            } else if (profile == 171) {
                dye = printRamp(y,black,vec3(.47,.24,.63),vec3(1.10,.85,.53));
                dye = mix(dye,vec3(1.22,.84,.14)*t,leaf);
                dye = mix(dye,vec3(.84,.15,1.37)*t,red);
            } else {
                dye = printRamp(y,black,vec3(.83,.39,.61),vec3(1.,.88,.96));
                dye = mix(dye,vec3(.11,1.13,1.29)*t,max(blue,leaf));
            }
            // Retain a little local colour variation within each dye and protect white glints.
            return mix(c,applySoftGamutProtection(dye),.86*(1.0-paper));
        }

        // Use colour and density to separate reflected light from saturated paint.
        // No spatial coordinates: the same response also works on the LUT lattice.
        vec3 districtDyes(vec3 c, int profile) {
            float y = dot(c, vec3(.2126,.7152,.0722));
            float peak = max(c.r,max(c.g,c.b));
            float chroma = peak-min(c.r,min(c.g,c.b));
            float t = mix(y,peak,.32);
            float cold = smoothstep(.008,.17,c.b-c.r)*smoothstep(-.10,.04,c.b-c.g);
            float green = smoothstep(.01,.16,c.g-c.b)*smoothstep(-.09,.04,c.g-c.r);
            float warm = smoothstep(.015,.19,c.r-c.b)*smoothstep(-.09,.05,c.r-c.g);
            float red = smoothstep(.055,.38,c.r-max(c.g,c.b));
            float aqua = smoothstep(.03,.24,min(c.g,c.b)-c.r)
                         * smoothstep(-.20,-.025,c.g-c.b);
            float white = smoothstep(.79,1.,y)*(1.-smoothstep(.05,.24,chroma));
            vec3 dye;
            if (profile == 173) {
                // Burgundy shadows split into petrol blue, ruby and yellow-green window light.
                dye = printRamp(y,vec3(0.),vec3(.46,.36,.47),vec3(.81,1.04,1.06));
                vec3 petrol = printRamp(t,vec3(0.),vec3(.005,.25,.33),vec3(.56,1.,1.12));
                dye = mix(dye,petrol,cold);
                dye = mix(dye,vec3(.09,1.14,.98)*t,aqua);
                dye = mix(dye,vec3(.87,1.05,.31)*t,green);
                vec3 lamp = mix(vec3(1.30,.89,.23),vec3(1.52,.035,.18),red);
                dye = mix(dye,t*lamp,warm*(.45+.55*smoothstep(.19,.51,chroma)));
                dye += vec3(.085,.0,.015)*smoothstep(.0,.12,y)*(1.-smoothstep(.13,.38,y));
            } else if (profile == 174) {
                // Pastel paper between dense primary inks. Pale blues turn lilac before white.
                dye = printRamp(y,vec3(0.),vec3(.66,.51,.76),vec3(.83,.91,1.06));
                vec3 pool = mix(vec3(.07,.54,1.23),vec3(.06,.84,1.12),smoothstep(.20,.74,t))*t;
                dye = mix(dye,pool,cold*mix(.34,1.,smoothstep(.14,.39,chroma)));
                dye = mix(dye,vec3(.015,1.04,.74)*t,green);
                dye = mix(dye,vec3(1.55,.38,.25)*t,warm*smoothstep(.13,.46,chroma));
            } else if (profile == 175) {
                // Dense blue goes violet. Thin washes and cyan lamps stay cool and luminous.
                dye = printRamp(y,vec3(0.),vec3(.42,.39,.49),vec3(.82,.94,1.08));
                vec3 dusk = mix(vec3(.58,.22,.92),vec3(.32,.69,1.35),smoothstep(.54,.88,t));
                dye = mix(dye,dusk*t,cold);
                dye = mix(dye,vec3(.23,1.18,.91)*t,max(aqua,green*smoothstep(.22,.73,t)));
                vec3 brick = mix(vec3(.85,.55,.42),vec3(1.23,.96,.58),smoothstep(.33,.77,t));
                dye = mix(dye,brick*t,warm*.78);
                dye = mix(dye,vec3(1.25,.11,.21)*t,red*red*.82);
                dye += vec3(.03,.012,.0)*(1.-smoothstep(.12,.36,y))*smoothstep(.0,.08,y);
            } else if (profile == 176) {
                // Bronze toe, cobalt concrete, then two separate responses for amber and red.
                vec3 bronze = vec3(1.19,.55,.24)*y;
                vec3 cobalt = printRamp(y,vec3(0.),vec3(.29,.43,.84),vec3(.93,.94,1.));
                dye = mix(bronze,cobalt,smoothstep(.10,.45,y));
                dye = mix(dye,vec3(.36,.72,1.24)*t,cold);
                dye = mix(dye,vec3(.67,.42,.19)*t,green);
                vec3 fire = mix(vec3(1.46,.94,.10),vec3(1.64,.075,.018),smoothstep(.15,.53,c.r-c.g));
                dye = mix(dye,fire*t,max(warm,red));
            } else {
                // Lavender towers, cyan sky and yellow sunlit tips above dark evergreen foliage.
                dye = printRamp(y,vec3(0.),vec3(.61,.48,.93),vec3(1.04,.88,1.08));
                vec3 sky = mix(vec3(.45,.38,1.45),vec3(.18,.94,1.34),smoothstep(.43,.91,t));
                dye = mix(dye,sky*t,cold);
                float tips = smoothstep(.25,.69,t+.60*(c.r-c.g));
                dye = mix(dye,t*mix(vec3(.04,.74,.53),vec3(1.34,1.25,.14),tips),green);
                dye = mix(dye,vec3(1.23,1.08,.33)*t,warm*(1.-red)*smoothstep(.12,.39,chroma));
            }
            return mix(c,applySoftGamutProtection(dye),.84*(1.-white));
        }

        // Separate dyes by input chroma and exposure. Neutral highlights return to paper white.
        vec3 nightDyes(vec3 c, int profile) {
            float y = dot(c, vec3(0.2126, 0.7152, 0.0722));
            float peak = max(c.r, max(c.g, c.b));
            float chroma = peak - min(c.r, min(c.g, c.b));
            float toe = smoothstep(0.015, 0.21, peak);
            float cool = smoothstep(0.0, 0.23, c.b - c.r);
            float leaf = smoothstep(0.0, 0.16, c.g - max(c.r, c.b));
            float warm = smoothstep(0.015, 0.25, c.r - c.b);
            float scarlet = smoothstep(0.08, 0.38, c.r - max(c.g,c.b));
            vec3 dye;
            if (profile >= 151 && profile <= 155) {
                // Soft colour separations also follow reflections, independent of frame position.
                float sky = smoothstep(0.01,0.125,c.b-c.r)*smoothstep(-0.06,0.035,c.b-c.g)*toe;
                float foliage = smoothstep(0.01,0.115,c.g-c.b)*smoothstep(-0.12,0.018,c.g-c.r)*toe;
                float neutral = 1.0-smoothstep(0.04,0.24,chroma);
                float white = smoothstep(0.87,1.0,y)*neutral;
                if (profile == 151) {
                    // Blue frost: lift green detail while keeping warm wood dark.
                    float density = y + foliage*0.33*(1.0-y);
                    vec3 bark = vec3(0.37,0.13,0.19)*sqrt(y);
                    vec3 ice = mix(vec3(0.075,0.31,0.85),vec3(0.88,1.0,1.0),density*density);
                    dye = mix(bark,ice*sqrt(density),smoothstep(0.04,0.42,density+sky*0.12-warm*0.19));
                    dye += vec3(0.04,0.10,0.08)*foliage;
                } else if (profile == 152) {
                    // Crossed solar print: dense blues print red, thin blues roll into cyan.
                    float t = clamp(y-0.12*chroma,0.0,1.0);
                    vec3 spectrum = mix(vec3(0.065,0.0,0.055),vec3(0.91,0.015,0.035),smoothstep(0.04,0.36,t));
                    spectrum = mix(spectrum,vec3(1.0,0.71,0.04),smoothstep(0.32,0.56,t));
                    spectrum = mix(spectrum,vec3(0.03,0.78,0.93),smoothstep(0.51,0.68,t));
                    spectrum = mix(spectrum,vec3(0.05,0.23,0.82),smoothstep(0.69,0.91,t));
                    vec3 rust = vec3(1.16*sqrt(y),0.82*y*y,0.085*y)*toe;
                    dye = mix(rust,spectrum,sky);
                } else if (profile == 153) {
                    // Lavender foliage, ochre sky and muted stone.
                    vec3 stone = vec3(1.0,0.73,0.79)*y + vec3(0.05,0.018,0.042)*toe;
                    vec3 iris = vec3(0.83,0.68,1.08)*sqrt(y) + vec3(0.12,0.11,0.21)*toe;
                    dye = mix(stone,iris,foliage);
                    dye = mix(dye,vec3(1.0,0.90,0.39)*(0.48+0.58*y),sky);
                } else if (profile == 154) {
                    vec3 palms = vec3(0.48,0.49,1.0)*sqrt(y) + vec3(0.08,0.015,0.23)*toe;
                    vec3 coral = vec3(0.96,0.025,0.065)+vec3(0.035,0.56,0.52)*y*y;
                    vec3 pavement = vec3(1.13,0.37+0.38*y,0.83)*y;
                    dye = mix(mix(pavement,palms,foliage),coral,sky);
                    dye *= 0.22+0.78*toe;
                } else {
                    // Keep blue shadows separate from peach clouds and mint haze.
                    vec3 dusk = vec3(0.52,0.53,0.92)*y + vec3(0.045,0.01,0.055)*toe;
                    vec3 haze = mix(vec3(0.29,0.35,0.69),vec3(0.64,0.85,0.65),smoothstep(0.31,0.81,y));
                    dye = mix(dusk,haze,sky*smoothstep(0.13,0.47,y));
                    float clouds = smoothstep(0.34,0.76,y+warm*0.20)*(1.0-sky);
                    dye = mix(dye,vec3(1.0,0.39+0.24*y,0.39+0.11*y)*sqrt(y),clouds);
                    dye += vec3(0.0,0.22,0.03)*foliage*y;
                }
                return mix(c,applySoftGamutProtection(dye),0.94*(1.0-white));
            }
            if (profile >= 135 && profile <= 144) {
                vec3 shadow=vec3(0.0), middle=vec3(0.5), light=vec3(1.0), accent=vec3(1.0);
                if (profile == 135) { shadow=vec3(0.010,0.050,0.130); middle=vec3(0.080,0.610,0.590); light=vec3(1.000,0.550,0.040); accent=vec3(0.900,0.040,0.200); }
                else if (profile == 136) { shadow=vec3(0.035,0.012,0.120); middle=vec3(0.220,0.260,0.920); light=vec3(1.000,0.460,0.380); accent=vec3(0.980,0.080,0.190); }
                else if (profile == 137) { shadow=vec3(0.035,0.014,0.100); middle=vec3(0.170,0.770,0.640); light=vec3(0.730,1.000,0.850); accent=vec3(0.960,0.140,0.530); }
                else if (profile == 138) { shadow=vec3(0.075,0.012,0.140); middle=vec3(0.430,0.240,0.640); light=vec3(0.800,0.900,0.990); accent=vec3(1.000,0.380,0.450); }
                else if (profile == 139) { shadow=vec3(0.020,0.018,0.130); middle=vec3(0.180,0.350,0.780); light=vec3(1.000,0.520,0.120); accent=vec3(1.000,0.025,0.050); }
                else if (profile == 140) { shadow=vec3(0.010,0.035,0.120); middle=vec3(0.020,0.710,0.690); light=vec3(0.480,0.960,0.850); accent=vec3(1.000,0.120,0.480); }
                else if (profile == 141) { shadow=vec3(0.060,0.008,0.100); middle=vec3(0.380,0.120,0.570); light=vec3(1.000,0.710,0.250); accent=vec3(1.000,0.170,0.390); }
                else if (profile == 142) { shadow=vec3(0.025,0.015,0.065); middle=vec3(0.190,0.490,0.650); light=vec3(0.780,0.950,0.970); accent=vec3(1.000,0.040,0.540); }
                else if (profile == 143) { shadow=vec3(0.020,0.070,0.062); middle=vec3(0.190,0.390,0.250); light=vec3(0.990,0.690,0.290); accent=vec3(0.830,0.100,0.080); }
                else if (profile == 144) { shadow=vec3(0.025,0.035,0.120); middle=vec3(0.260,0.270,0.760); light=vec3(0.800,0.690,0.960); accent=vec3(0.960,0.300,0.620); }
                float tonal = smoothstep(0.04,0.86,y);
                vec3 low = mix(shadow,middle,smoothstep(0.02,0.52,y));
                vec3 high = mix(middle,light,smoothstep(0.38,0.95,y));
                vec3 printColor = mix(low,high,tonal);
                printColor = mix(printColor,accent*sqrt(max(peak,0.0)),scarlet*toe*0.70);
                printColor += (c-vec3(y))*0.18;
                float paper = smoothstep(0.76,0.98,y)*(1.0-smoothstep(0.08,0.38,chroma));
                return mix(c,applySoftGamutProtection(printColor),0.89*(1.0-paper));
            }
            if (profile == 145) {
                // A narrow density reversal between the pink midtones and silver flash.
                float band = smoothstep(0.18,0.47,y)*(1.0-smoothstep(0.51,0.76,y));
                vec3 silver = vec3(0.86,0.97,1.0)*y;
                dye = mix(silver,vec3(0.97,0.045,0.44)*sqrt(peak),band*(1.0-0.70*cool));
                dye += vec3(0.13,0.03,0.25)*cool + (c-y)*0.21;
            } else if (profile == 146) {
                // Invert the red/IR relationship without a geometric sky mask.
                float plant = smoothstep(0.015,0.23,c.g-c.b)*(1.0-scarlet);
                vec3 mint = vec3(0.55,1.0,0.83)*sqrt(y);
                vec3 wine = vec3(0.95,0.095,0.32)*y + vec3(0.04,0.0,0.09);
                dye = mix(vec3(0.42,0.60,0.64)*y,wine,cool);
                dye = mix(dye,mint,plant*toe);
                dye += vec3(0.28,0.12,0.05)*warm*y;
            } else if (profile == 147) {
                // Two absorptive inks. Overlap produces navy shadows and leaves the paper exposed.
                float cobalt = 1.0-smoothstep(0.08,0.79,y+0.27*warm-0.19*cool);
                float vermilion = smoothstep(0.05,0.48,warm+0.25*leaf)*(1.0-smoothstep(0.58,0.94,y));
                dye = vec3(1.0,0.92,0.75)*mix(vec3(1.0),vec3(0.035,0.13,0.77),cobalt);
                dye *= mix(vec3(1.0),vec3(1.0,0.095,0.035),vermilion);
                dye *= 0.22+0.78*toe;
            } else if (profile == 148) {
                float silver = y*(0.65+0.35*smoothstep(0.1,0.64,y));
                dye = vec3(0.91,0.97,1.0)*silver;
                dye = mix(dye,vec3(peak,0.045+0.26*y*y,0.035),scarlet*toe);
            } else if (profile == 149) {
                float glow = smoothstep(0.1,0.76,peak)*(1.0-warm*0.86);
                vec3 deep = vec3(0.19,0.025,0.61)*sqrt(y);
                dye = mix(deep,vec3(0.01,0.94,1.0)*sqrt(y),glow);
                dye += vec3(0.92,0.11,0.28)*warm*y + vec3(0.08,0.14,0.0)*leaf;
            } else if (profile == 150) {
                float soft = 0.065 + 0.89*y;
                vec3 frost = vec3(0.74,0.96,1.0)*soft;
                vec3 peach = vec3(1.0,0.74,0.55)*sqrt(soft);
                dye = mix(frost,peach,smoothstep(0.16,0.77,y+0.36*warm-0.49*cool));
                dye += (c-y)*0.32;
            } else if (profile == 133) {
                // Flash-lit silver, cyan phosphors and a violet toe. Keep warm skin separable.
                vec3 violet = vec3(0.045,0.016,0.13) + y*vec3(0.78,0.42,1.16);
                vec3 ice = vec3(0.14,0.86,0.99) * sqrt(y);
                dye = mix(violet,ice,smoothstep(0.14,0.71,y+0.34*cool+0.19*leaf));
                dye = mix(dye,vec3(1.0,0.57,0.82)*sqrt(peak),warm*toe*0.71);
                dye = mix(dye,vec3(0.96,0.99,1.0),smoothstep(0.59,1.0,y));
                dye += (c-y)*0.23;
            } else if (profile == 134) {
                // Separate the two plates by source hue as well as density.
                vec3 ink = vec3(0.039,0.009,0.12) + vec3(0.18,0.34,0.87)*y;
                vec3 flamingo = vec3(0.81,0.008,0.24) + vec3(0.23,0.13,0.32)*y;
                float plate = smoothstep(0.13,0.63,y+0.29*warm-0.38*cool-0.20*leaf);
                dye = mix(ink,flamingo,plate*toe);
                dye = mix(dye,vec3(1.0,0.81,0.59),smoothstep(0.53,0.94,y));
            } else if (profile == 130) {
                // Near-IR print: chlorophyll goes luminous pink while blue light prints down.
                float foliage = smoothstep(0.0,0.22,c.g-c.b)*(1.0-scarlet);
                vec3 lake = mix(vec3(0.016,0.012,0.084),vec3(0.27,0.15,0.98),y);
                vec3 petals = mix(vec3(0.42,0.008,0.22),vec3(1.0,0.57,0.83),y);
                dye = mix(lake,petals,foliage*toe);
                dye = mix(dye,vec3(1.0,0.42,0.19)*peak,scarlet);
                dye += vec3(0.29,0.38,0.05)*y*y*(1.0-cool);
            } else if (profile == 131) {
                // Sulphur light on aubergine. Keep dark branches below the yellow crossover.
                float light = smoothstep(0.27,0.73,y+0.34*cool-0.26*leaf);
                vec3 plum = vec3(0.035,0.004,0.068)+vec3(0.87,0.09,0.73)*y;
                vec3 acid = mix(vec3(0.56,0.69,0.016),vec3(1.0,0.99,0.18),y);
                dye = mix(plum,acid,light) + vec3(0.22,0.0,0.04)*scarlet;
            } else if (profile == 132) {
                // Cobalt shadows, green-to-copper inversion and peach photographic paper.
                float mineral = smoothstep(0.04,0.29,c.g-c.b+0.08*(c.g-c.r));
                vec3 ink = vec3(0.015,0.036,0.12)+vec3(0.06,0.44,1.16)*y;
                vec3 clay = vec3(0.54,0.055,0.015)+vec3(0.50,0.47,0.23)*y;
                dye = mix(ink,clay,min(1.0,mineral+scarlet)*toe);
                dye = mix(dye,vec3(1.0,0.76,0.55)*sqrt(y),smoothstep(0.44,0.81,y+0.16*cool));
            } else if (profile == 125) {
                // Silver foliage, sand and a dense cyan sky with isolated vermilion.
                float density = y * (0.62 + 0.24*y);
                density += leaf*0.23*smoothstep(0.05,0.44,y);
                vec3 sand = vec3(1.05, 0.97, 0.90);
                vec3 sage = mix(vec3(0.81,1.04,1.04), vec3(0.19,1.02,1.08), cool);
                dye = density * mix(sage, sand, smoothstep(-0.04,0.12,c.r-c.b)*(1.0-leaf));
                dye += vec3(0.022,0.012,0.009) + 0.045*(c-y);
                dye = mix(dye, c*vec3(1.02,0.77,0.68), scarlet*toe);
            } else if (profile == 126) {
                // Print cool glass in indigo, cyan reflections separately from magenta concrete.
                float aqua = smoothstep(0.01,0.19,c.g-c.r)*smoothstep(-0.06,0.07,c.b-c.r);
                aqua = max(aqua, smoothstep(0.31,0.68,y)*(1.0-smoothstep(0.02,0.30,chroma)));
                vec3 base = mix(vec3(0.022,0.003,0.042),vec3(1.00,0.035,0.42),y*smoothstep(0.01,0.39,y));
                base = mix(base, vec3(0.23,0.14,0.76)*y, cool);
                base = mix(base, vec3(0.06,0.94,1.04)*y, aqua);
                dye = base + vec3(0.15,0.51,0.32)*y*y*(1.0-0.75*aqua) + 0.29*(c-y);
                dye = mix(dye,vec3(0.98,0.065,0.39)*peak,scarlet*0.68);
            } else if (profile == 127) {
                // Violet air, pink illumination and dark green transmission through leaves.
                float coral = smoothstep(-0.11,0.22,c.r-c.b+0.14*(c.r-c.g));
                vec3 violet = vec3(0.34,0.27,1.0)*sqrt(y);
                vec3 rose = vec3(1.0,0.38,0.53)*sqrt(peak);
                dye = mix(violet,rose,coral) + 0.27*(c-y);
                dye = mix(dye,vec3(0.025,0.58,0.46)*y+0.12*c,leaf);
                dye = mix(c*vec3(0.51,0.95,0.91),dye,smoothstep(0.035,0.38,y));
            } else if (profile == 128) {
                // Blue-hour concrete, copper blacks and luminous red rather than yellow signs.
                vec3 slate = y*vec3(0.45,0.70,1.28) + vec3(0.055,0.019,0.006)*(1.0-y);
                vec3 lamp = vec3(peak, y*(0.88-0.54*scarlet), 0.20*y);
                float greenBias = smoothstep(-0.06,0.09,c.g-c.r)*smoothstep(0.025,0.20,c.g-c.b);
                float fire = warm * (1.0-greenBias) * smoothstep(0.09,0.45,peak);
                dye = mix(slate, lamp, fire) + 0.24*(c-y);
                dye = mix(dye,c*vec3(1.04,0.91,0.84),fire*(1.0-scarlet)*0.38);
                dye.r = mix(dye.r,peak,scarlet);
            } else {
                // Convert coloured tissue to fluorescent dye, leave neutral filaments silver.
                float pigment = smoothstep(0.045,0.27,chroma)*toe;
                pigment *= 1.0 - 0.89*cool;
                float pink = smoothstep(-0.18,0.25,c.b-c.g+0.30*(c.r-c.g));
                vec3 stain = mix(vec3(1.0,0.055,0.12),vec3(1.0,0.025,0.74),pink);
                vec3 silver = vec3(0.014,0.009,0.031) + y*y*smoothstep(0.10,0.55,y)*vec3(0.94,0.84,1.0);
                dye = mix(silver,stain*peak+vec3(0.0,0.17,0.18)*y*y,pigment);
                dye += vec3(0.018,0.0,0.075)*cool*y;
            }
            float paper = smoothstep(0.68,0.99,y)*(1.0-smoothstep(0.06,0.48,chroma));
            return mix(c, applySoftGamutProtection(dye), (1.0-paper)*0.92);
        }

        // Use the existing bright-pass pyramid. White lamps and cool reflections cancel out.
        float emberEnergy(vec3 light) {
            return max(0.0,light.r-max(light.b,light.g*0.86))*smoothstep(0.015,0.18,light.r);
        }

        // Sample only the illuminated, coloured side of an edge, preserving fine neutral lines.
        vec3 giltBoundary(vec3 source, vec2 uv, vec2 stepUv, vec3 light) {
            float peak = max(source.r,max(source.g,source.b));
            float saturation = peak-min(source.r,min(source.g,source.b));
            float mask = smoothstep(0.06,0.27,saturation)*smoothstep(0.23,0.72,peak);
            if (mask < 0.001) return vec3(0.0);
            vec3 mean = 0.25*(
                texture(uBaseTexture,uprightToTightSourceUv(uv+vec2(stepUv.x,0.0))).rgb +
                texture(uBaseTexture,uprightToTightSourceUv(uv-vec2(stepUv.x,0.0))).rgb +
                texture(uBaseTexture,uprightToTightSourceUv(uv+vec2(0.0,stepUv.y))).rgb +
                texture(uBaseTexture,uprightToTightSourceUv(uv-vec2(0.0,stepUv.y))).rgb);
            vec3 delta = source-mean;
            float edge = smoothstep(0.028,0.25,max(delta.r,max(delta.g,delta.b)));
            float energy = smoothstep(0.002,0.12,max(light.r,max(light.g,light.b)));
            return vec3(1.35,0.93,0.055)*(mask*edge*energy);
        }

        // Dye density follows the incoming colour and exposure, never a horizon or face coordinate.
        vec3 lightPrint(vec3 c, int profile) {
            float y = clamp(dot(c, vec3(0.2126, 0.7152, 0.0722)), 0.0, 1.0);
            float red = smoothstep(0.015, 0.30, c.r - c.g);
            float blue = smoothstep(0.005, 0.18, c.b - c.r);
            float paper = smoothstep(0.78, 1.0, y);
            vec3 dye;
            if (profile == 120) {
                // Separate sky blues from leaf greens even when they have the same brightness.
                float leaf = smoothstep(0.0, 0.13, c.g - c.b) * (1.0 - red);
                float heat = smoothstep(0.32, 0.68, y + 0.39 * blue + 0.18 * red - 0.45 * leaf);
                vec3 cold = mix(vec3(0.027,0.022,0.104), vec3(0.015,0.91,0.84), y * (1.6 - 0.6*y));
                vec3 hot = mix(vec3(0.49,0.022,0.078), vec3(1.0,0.83,0.025), y*y);
                hot.r += 0.30 * y * (1.0-y);
                dye = mix(cold, hot, heat);
                dye = mix(dye, vec3(1.0,0.93,0.55), paper);
                return mix(c, dye, 0.94);
            } else if (profile == 121) {
                vec3 cloud = mix(vec3(0.19,0.085,0.31), vec3(0.65,0.88,1.0), y);
                vec3 coral = mix(vec3(0.83,0.075,0.045), vec3(1.0,0.83,0.33), y*y);
                dye = mix(cloud, coral, red);
                dye = mix(c, dye, 0.62 * smoothstep(0.01,0.28,y));
            } else if (profile == 122) {
                float frost = y + 0.92*y*(1.0-y);
                frost *= mix(0.22,1.0,smoothstep(0.04,0.35,y));
                vec3 ice = vec3(frost*0.84, frost*0.98, sqrt(frost)*1.01);
                vec3 ruby = vec3(sqrt(y), y*y*0.52, y*0.48);
                dye = mix(c, mix(ice, ruby, smoothstep(0.21,0.55,c.r-c.g)), 0.88*smoothstep(0.01,0.15,y));
            } else if (profile == 123) {
                vec3 pine = vec3(0.028,0.42,0.37)*y;
                vec3 ember = mix(vec3(0.46,0.078,0.009), vec3(1.0,0.55,0.14), y*y);
                dye = mix(c, mix(pine,ember,smoothstep(0.14,0.66,y+0.21*red-0.22*blue)),0.88);
            } else {
                float mid = smoothstep(0.11,0.52,y)*(1.0-smoothstep(0.70,0.97,y));
                c *= mix(0.48,1.0,smoothstep(0.04,0.39,y));
                vec3 gold = vec3(1.0,0.73,0.36);
                dye = mix(c, gold, mid * (0.23 + red * 0.36));
                dye += vec3(-0.048,0.044,0.028)*smoothstep(0.0,0.18,y)*(1.0-smoothstep(0.21,0.54,y));
                dye = mix(dye, vec3(y)*vec3(1.0,0.988,0.953), smoothstep(0.61,0.96,y)*0.68);
            }
            return mix(dye, c, paper);
        }

        // A sharp edge has at least one equally bright neighbour. Test both axes of the ray.
        float printSignal(vec2 uv) {
            vec3 c = texture(uBaseTexture, uprightToTightSourceUv(uv)).rgb;
            return mix(dot(c, vec3(0.2126,0.7152,0.0722)), max(c.r,max(c.g,c.b)), 0.46);
        }

        float pointGate(vec2 uv, vec2 flank, vec2 along, float signal) {
            float floorDelta = mix(0.005, 0.095, uPrintOptics.w);
            float surround = max(printSignal(uv + flank), printSignal(uv - flank));
            if (surround >= signal - floorDelta) return 0.0;
            surround = max(surround, max(printSignal(uv + along), printSignal(uv - along)));
            if (surround >= signal - floorDelta) return 0.0;
            // Reject narrow lines crossing the sample axes diagonally.
            vec2 diagonal = (flank + along) * 0.7071;
            vec2 other = (flank - along) * 0.7071;
            surround = max(surround, max(printSignal(uv + diagonal), printSignal(uv - diagonal)));
            surround = max(surround, max(printSignal(uv + other), printSignal(uv - other)));
            return smoothstep(floorDelta,floorDelta+0.15,signal-surround);
        }

        // Masks sample the same source hue, so changing A never moves the boundary of B.
        float spectralWeight(vec3 hsl, vec4 band) {
            float chroma = hsl.y * (1.0 - abs(2.0*hsl.z - 1.0));
            return band.w * hueBellWeight(hsl.x, band.x, band.z) * smoothstep(0.012, 0.115, chroma);
        }

        vec3 spectralTint(vec3 c, vec3 source) {
            vec3 hsl = rgbToHsl(source);
            float a = spectralWeight(hsl, uBandA);
            float b = spectralWeight(hsl, uBandB);
            vec3 ca = hslToRgb(vec3(uBandA.y, 0.88, 0.5));
            vec3 cb = hslToRgb(vec3(uBandB.y, 0.88, 0.5));
            vec3 ink = (ca*a + cb*b) / max(a+b, 0.00001);
            const vec3 luma = vec3(0.2126, 0.7152, 0.0722);
            float y = dot(c,luma);
            vec3 delta = ink - dot(ink,luma);
            float lo = max(0.001,-min(delta.r,min(delta.g,delta.b)));
            float hi = max(0.001,max(delta.r,max(delta.g,delta.b)));
            vec3 tone = y + delta * min(1.0,min(y/lo,(1.0-y)/hi));
            return mix(c,tone,clamp(a+b,0.0,1.0));
        }

        float excitation(vec3 c) {
            return spectralWeight(rgbToHsl(c),uFluor) * smoothstep(0.04,0.65,max(c.r,max(c.g,c.b)));
        }

        vec3 fluoresce(vec3 c, vec3 source, vec2 uv, vec2 pitch) {
            float core = excitation(source);
            float halo = 0.0;
            for (int i=0; i<8; ++i) {
                float angle = float(i)*2.399963;
                vec2 offset = vec2(cos(angle),sin(angle))*pitch*(1.2+float(i)*1.04);
                halo += excitation(texture(uBaseTexture,uprightToSafeSourceUv(uv+offset)).rgb);
                halo += excitation(texture(uBaseTexture,uprightToSafeSourceUv(uv-offset)).rgb);
            }
            vec3 light = hslToRgb(vec3(uFluor.y,1.0,0.545));
            vec3 emission = light*(core*1.35+halo*(0.65/16.0));
            return c+(1.0-c)*(1.0-exp(-emission));
        }

        // Accumulate optical density, with a fine core and a lighter rim per grain.
        float bathCrystal(vec2 grid, float footprint, float concentration) {
            vec2 cell = floor(grid);
            float seed = hash12(cell + 23.0);
            vec2 center = 0.26 + 0.48 * vec2(hash12(cell), hash12(cell + 45.0));
            vec2 d = fract(grid) - center;
            d.x += (seed - 0.5) * d.y * 0.52;
            float radius = mix(0.045, 0.174, seed * seed);
            float r = length(d);
            float aa = clamp(footprint * 0.54, 0.012, 0.16);
            float core = 1.0 - smoothstep(radius-aa, radius+aa, r);
            float rim = 1.0 - smoothstep(0.0, aa, abs(r - radius));
            float coverage = min(1.0, radius / aa);
            return (0.85*rim - 0.60*core) * coverage *
                smoothstep(0.83, 1.09, seed + 0.31*concentration);
        }

        vec3 chemicalBath(vec3 c, vec2 uv, vec2 resolution) {
            float span = max(1.0, max(resolution.x,resolution.y));
            float scale = mix(1.65,0.52,uBath.w);
            vec2 p = uv * resolution * (scale/span);
            float y = dot(c,vec3(0.2126,0.7152,0.0722));
            float guard = smoothstep(0.01,0.14,y)*(1.0-smoothstep(0.79,0.995,y));
            // A shared flow field bends the wash boundary and crystal deposits.
            vec2 flow = vec2(organicGrainCluster(p*5.1,31.7),organicGrainCluster(p*6.3,19.4)) - 0.5;
            vec2 q = p + flow*0.044;
            float wet = organicGrainCluster(q*9.4,41.0);
            float fine = organicGrainCluster(q*38.0,12.6);
            float density = 0.63*wet + 0.23*fine + 0.14*y;
            vec3 pigment = mix(vec3(0.94,0.34,-0.49),vec3(-0.42,0.48,0.86),
                               smoothstep(0.24,0.76,wet + flow.y*0.48));
            vec3 change = vec3(0.0);
            if (uBath.z > 0.0) {
                float wash = smoothstep(0.34,0.82,density);
                float edge = 1.0-smoothstep(0.0,0.092,abs(density-0.51));
                change += uBath.z * (wash*(0.44 + 0.38*pigment + 0.7*(y-c))
                                    - edge*(0.13 + 0.16*pigment));
            }
            if (uBath.x > 0.0) {
                vec2 grid = mat2(.8,.6,-.6,.8)*q*112.0;
                float px = 112.0*scale/span;
                float coarse = bathCrystal(grid,px,density);
                float dust = bathCrystal(mat2(1.48,1.17,-1.17,1.48)*grid+41.6,px*1.89,density);
                // Taper deposits smaller than one pixel and keep fine colour near neutral.
                float detail = 1.-smoothstep(.22,.72,px*1.89);
                vec3 deposit = coarse*(1.25+1.67*pigment) + detail*dust*(.89-1.22*pigment);
                change += uBath.x * (deposit-.32*dot(deposit,vec3(.2126,.7152,.0722))) * (.7+.6*density);
            }
            // Bounded channel response leaves blacks, whites and local detail intact.
            return c + guard*c*(1.0-c)*change/(1.0+abs(change));
        }

        vec3 wetEmulsion(vec3 c, vec2 uv, vec2 resolution, float amount) {
            vec2 p = uv * resolution / max(resolution.x,resolution.y);
            vec2 grid = p * 116.0;
            vec2 cell = floor(grid);
            float seed = hash12(cell + 28.3);
            vec2 offset = vec2(hash12(cell + 9.7), hash12(cell + 72.5));
            float r = length(fract(grid) - (0.18 + 0.64*offset));
            float dotMask = smoothstep(0.69,0.91,seed) * (1.0-smoothstep(0.025,0.155,r));
            vec3 pigment = mix(vec3(0.88,0.025,0.14),vec3(1.0,0.92,0.48),step(0.51,offset.x));
            float y = dot(c,vec3(0.2126,0.7152,0.0722));
            float weight = amount*smoothstep(0.035,0.21,y)*(1.0-smoothstep(0.78,0.97,y));
            return mix(c,pigment,dotMask*weight);
        }

        // Hue-selective dye response. Match the target's luminance to the source before mixing.
        vec3 referenceDye(vec3 color, vec3 target, float amount) {
            const vec3 luma = vec3(.2126, .7152, .0722);
            return mix(color, target + vec3(dot(color - target, luma)), amount);
        }

        vec3 referenceRegrade(vec3 src, int profile) {
            float y = dot(src, vec3(.2126, .7152, .0722));
            float chroma = max(src.r, max(src.g, src.b)) - min(src.r, min(src.g, src.b));
            float toe = smoothstep(.018, .15, y);
            float shadow = toe * (1.0 - smoothstep(.18, .49, y));
            float middle = toe * (1.0 - smoothstep(.57, .88, y));
            float light = smoothstep(.34, .82, y);
            float white = smoothstep(.72, .98, y) * (1.0 - smoothstep(.045, .22, chroma));
            float warm = smoothstep(.025, .21, src.r - src.b);
            float amber = warm * smoothstep(.025, .18, src.g - src.b);
            float red = smoothstep(.025, .22, src.r - src.g) * warm;
            float leaf = smoothstep(.006, .14, src.g - src.r) * smoothstep(.02, .16, src.g - src.b);
            float blue = smoothstep(.026, .22, src.b - src.r) * smoothstep(-.04, .12, src.b - src.g);
            float cyan = smoothstep(.02, .18, min(src.g, src.b) - src.r);
            float pink = smoothstep(.03, .19, min(src.r, src.b) - src.g);
            float neutral = 1.0 - smoothstep(.02, .19, chroma);
            vec3 color = src;

            if (profile == 110) {
                // Blue-grey water, rust on shore, almost neutral moss. Leave cloud whites quiet.
                color = mix(vec3(y), src, .72);
                color = referenceDye(color, vec3(.27,.39,.53), max(blue,cyan) * middle * .68);
                color = referenceDye(color, vec3(.57,.32,.23), amber * middle * .58);
                color = referenceDye(color, vec3(.29,.35,.22), leaf * middle * .58);
                color += vec3(.057,.006,.037) * neutral * light * (1.0 - white);
            } else if (profile == 111) {
                // Oxide-red body and yellow cores, separated from near-black evergreen.
                color = referenceDye(color, vec3(.055,.24,.15), shadow * (neutral*.68 + leaf*.60));
                float emberCore = smoothstep(.47, .83, y);
                vec3 oxide = mix(vec3(.76,.105,.072), vec3(.95,.62,.19), emberCore);
                float litBlue = blue * smoothstep(.24, .59, y) * .70;
                color = referenceDye(color, oxide, max(max(red, amber*.83), litBlue) * toe * .86);
                color -= vec3(.045) * shadow;
            } else if (profile == 112) {
                // Reflected primary colors on lacquer, with neutral black and silver speculars.
                color = referenceDye(color, vec3(.17,.24,.79), max(blue,cyan*.52) * middle * .88);
                color = referenceDye(color, vec3(.87,.065,.25), max(red,pink) * toe * .82);
                color = referenceDye(color, vec3(.56,.67,.09), leaf * toe * .71);
                color = mix(color, vec3(y * .90), neutral * shadow * .47);
            } else if (profile == 113) {
                // Translucent mint and turquoise with distinct strawberry and amber points.
                color = referenceDye(color, vec3(.43,.77,.45), leaf * toe * .72);
                color = referenceDye(color, vec3(.15,.65,.80), max(cyan,blue*.73) * middle * .71);
                color = referenceDye(color, vec3(.93,.31,.61), max(pink,red*.64) * toe * .76);
                color = referenceDye(color, vec3(.89,.71,.25), amber * toe * .50);
                color += vec3(.043,.060,.029) * neutral * middle;
            } else if (profile == 114) {
                // Steel-blue reflections, green tubes and peach ambient light on the same negative.
                color = referenceDye(color, vec3(.21,.40,.70), max(blue,cyan) * middle * .64);
                color = referenceDye(color, vec3(.45,.54,.18), leaf * middle * .63);
                color = referenceDye(color, vec3(.94,.62,.49), max(red,amber) * toe * .61);
                color += vec3(.004,.028,.052) * neutral * shadow;
            } else if (profile == 115) {
                // Sun-bleached yellow fibres with green still distinct and blue skies kept open.
                color = referenceDye(color, vec3(.85,.59,.13), amber * toe * .79);
                color = referenceDye(color, vec3(.31,.48,.12), leaf * middle * .62);
                color = referenceDye(color, vec3(.29,.50,.81), max(blue,cyan*.65) * toe * .72);
                color -= vec3(.028) * shadow;
            } else if (profile == 116) {
                // Cyan water next to saturated cherry and cream ceramics, with a soft white shoulder.
                color = referenceDye(color, vec3(.10,.57,.92), max(cyan,blue) * toe * .73);
                color = referenceDye(color, vec3(.85,.095,.19), red * toe * .81);
                color += vec3(.038,.017,-.036) * neutral * light;
                color = mix(color, vec3(.96,.945,.915), white * .24);
            } else if (profile == 117) {
                // Luminance-driven apricot sky against teal silhouettes and an olive transition.
                color = mix(vec3(y), src, .66);
                float sunset = smoothstep(.29,.66,y) * (1.0 - white*.82);
                vec3 apricot = mix(vec3(.83,.44,.40), vec3(1.0,.69,.40), smoothstep(.47, .81, y));
                color = referenceDye(color, apricot, sunset * (.63 + .26*warm));
                color = referenceDye(color, vec3(.070,.34,.29), shadow * .76);
                color = referenceDye(color, vec3(.46,.46,.18), leaf * middle * .52);
            } else if (profile == 118) {
                // Air in deep cobalt, amber lamp cores, black road with only a petrol trace.
                color = referenceDye(color, vec3(.08,.31,.79), max(blue,cyan*.70) * toe * .88);
                color = referenceDye(color, vec3(.99,.67,.20), max(amber,red*.66) * toe * .82);
                color += vec3(-.010,.025,.029) * neutral * shadow;
                color -= vec3(.036) * shadow;
            } else if (profile == 119) {
                // Vermilion enamel, biscuity leaves and cool pale neutrals under hard flash.
                color = referenceDye(color, vec3(.94,.11,.066), red * toe * .89);
                color = referenceDye(color, vec3(.72,.51,.35), amber * middle * .60);
                color = referenceDye(color, vec3(.43,.66,.85), max(cyan,blue) * toe * .64);
                color += vec3(-.014,.022,.024) * neutral * middle;
            }
            return fitPrintDyes(mix(color, src, white * .72));
        }
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_FABLES = """
        // Separate cool reflections, foliage and warm light by source chroma. Use a
        // continuous exposure coordinate so neighbouring leaves can print different inks.
        vec3 fableDyes(vec3 c, int profile) {
            float y = dot(c,vec3(.2126,.7152,.0722));
            float peak = max(c.r,max(c.g,c.b));
            float chroma = peak-min(c.r,min(c.g,c.b));
            float t = mix(y,peak,.28);
            float blue = smoothstep(.01,.18,c.b-c.r)*smoothstep(-.13,.04,c.b-c.g);
            float vivid = smoothstep(.13,.47,chroma);
            float leaf = smoothstep(.012,.16,c.g-c.b)*smoothstep(-.125,.045,c.g-c.r);
            float gold = smoothstep(.018,.24,min(c.r,c.g)-c.b)*smoothstep(-.16,.05,c.r-c.g);
            float red = smoothstep(.045,.34,c.r-max(c.g,c.b));
            float ruby = red*smoothstep(.16,.47,c.r-c.g);
            float warm = smoothstep(.01,.21,c.r-c.b)*smoothstep(-.09,.08,c.r-c.g);
            float white = smoothstep(.81,1.,y)*(1.-smoothstep(.025,.21,chroma));
            float toe = smoothstep(.0,.16,peak);
            vec3 dye;
            if (profile == 178) {
                // Peach fog above cold charcoal. Keep a little moss in the lawn.
                dye = printRamp(y,vec3(0.),vec3(.40,.35,.36),vec3(1.08,.80,.69));
                dye = mix(dye,vec3(.51,.69,.37)*t,leaf);
                vec3 fog = printRamp(t,vec3(0.),vec3(.86,.50,.39),vec3(1.10,.88,.76));
                dye = mix(dye,fog,max(blue,warm*.67)*smoothstep(.08,.46,t));
                dye = mix(dye,vec3(1.52,.43,.18)*t,ruby*.81);
                dye += vec3(.0,.018,.042)*toe*(1.-smoothstep(.10,.42,y));
            } else if (profile == 179) {
                // Split the canopy at the yellow-green boundary as well as by exposure.
                dye = printRamp(y,vec3(0.),vec3(.72,.56,.77),vec3(1.08,.96,.85));
                float sun = smoothstep(.18,.69,t+.44*(c.r-c.g));
                vec3 shade = vec3(.22,.56,1.46)*t;
                vec3 petals = mix(vec3(1.22,.78,1.04),vec3(1.39,1.04,.64),gold);
                dye = mix(dye,mix(shade,petals*sqrt(t),sun),max(leaf,gold));
                dye = mix(dye,vec3(.69,1.03,1.39)*t,blue);
                dye = mix(dye,vec3(1.23,.81,.92)*sqrt(t),warm*(1.-gold)*.76);
                dye += vec3(.04,.065,.14)*toe*(1.-smoothstep(.13,.60,t));
            } else if (profile == 180) {
                // Rose glass, petrol palms and gilded metal.
                dye = printRamp(y,vec3(0.),vec3(.76,.32,.59),vec3(1.06,.76,.81));
                dye = mix(dye,vec3(.75,.35,.93)*t,blue);
                vec3 palm = mix(vec3(.03,.56,.36),vec3(.00,1.06,1.28),smoothstep(.10,.55,t));
                dye = mix(dye,palm*t,leaf);
                dye = mix(dye,vec3(1.47,.83,.09)*t,max(gold,warm*.78)*(.20+.80*vivid));
                dye = mix(dye,vec3(1.48,.14,.55)*t,ruby);
            } else if (profile == 181) {
                // Let blue sky and bright haze burn orange while retaining olive siding.
                dye = printRamp(y,vec3(0.),vec3(.48,.31,.10),vec3(1.17,.58,.07));
                dye = mix(dye,vec3(.61,.57,.13)*t,leaf);
                dye = mix(dye,vec3(1.25,.25,.035)*t,warm);
                vec3 fire = printRamp(t,vec3(0.),vec3(1.02,.31,.005),vec3(1.23,.75,.075));
                dye = mix(dye,fire,max(blue,smoothstep(.50,.85,y))*(1.-leaf*.66));
                dye = mix(dye,vec3(1.39,.065,.015)*t,red);
            } else if (profile == 182) {
                // Cool slate below the garnet midtones, crimson clouds and fuchsia lights.
                dye = printRamp(y,vec3(0.),vec3(.69,.29,.42),vec3(1.04,.74,.76));
                float slate = 1.-smoothstep(.15,.45,t);
                dye = mix(dye,vec3(.64,.77,.86)*t,max(slate,leaf*.88));
                vec3 wine = printRamp(t,vec3(0.),vec3(.49,.075,.18),vec3(1.03,.69,.46));
                dye = mix(dye,wine,blue*(1.-slate));
                dye = mix(dye,vec3(1.04,.67,.48)*t,warm*(1.-vivid)*.71);
                dye = mix(dye,vec3(1.41,.045,.50)*t,max(ruby,warm*vivid*.60));
            } else if (profile == 183) {
                // Silver crests over deep blue water; muted peach remains in warm objects.
                dye = printRamp(y,vec3(0.),vec3(.22,.61,.63),vec3(.97,1.06,1.08));
                dye = mix(dye,vec3(.11,.42,.94)*t,blue);
                dye = mix(dye,vec3(.23,1.18,.81)*t,leaf);
                dye = mix(dye,vec3(1.15,.89,.80)*t,warm);
                dye = mix(dye,vec3(.92,1.,1.05)*y,smoothstep(.55,.93,y));
            } else if (profile == 184) {
                // A silver print with a narrow red pass. Lift foliage, not every neutral.
                dye = printRamp(y,vec3(0.),vec3(.46,.53,.60),vec3(1.,1.,1.06));
                dye = mix(dye,vec3(.36,.63,.83)*t,blue);
                dye = mix(dye,vec3(.99,1.08,1.12)*sqrt(t),leaf);
                dye = mix(dye,vec3(1.66,.035,.11)*t,ruby);
            } else if (profile == 185) {
                dye = printRamp(y,vec3(0.),vec3(.59,.34,.79),vec3(.88,1.03,.94));
                vec3 aurora = printRamp(t,vec3(0.),vec3(.075,.82,.57),vec3(.87,1.14,.71));
                dye = mix(dye,aurora,blue);
                dye = mix(dye,vec3(.57,.26,.92)*t,leaf);
                dye = mix(dye,vec3(1.30,.38,.75)*t,warm*(.33+.67*vivid));
            } else if (profile == 186) {
                dye = printRamp(y,vec3(0.),vec3(.33,.19,.61),vec3(1.14,.87,.49));
                dye = mix(dye,vec3(.19,.33,.87)*t,blue);
                dye = mix(dye,vec3(.15,.56,.48)*t,leaf);
                float lantern = max(gold,warm)*smoothstep(.14,.67,peak)*(.55+.45*vivid);
                dye = mix(dye,vec3(1.54,.97,.13)*t,lantern);
            } else {
                // Broad coral and ink regions retain fine variations from the original.
                dye = printRamp(y,vec3(0.),vec3(.97,.41,.33),vec3(1.07,.98,.78));
                vec3 ink = printRamp(t,vec3(0.),vec3(.08,.28,.72),vec3(.46,.81,1.02));
                dye = mix(dye,ink,max(leaf,blue));
                dye = mix(dye,vec3(1.45,.24,.17)*t,red);
                dye = mix(dye,vec3(1.11,1.01,.80)*y,smoothstep(.56,.96,y));
            }
            return mix(c,applySoftGamutProtection(dye),.88*(1.-white));
        }

    """

    private const val COMPOSITE_GRAIN_FRAG_PART_LOOKING_GLASS = """
        // RGB only: the same light in sky, water and glass should print the same way.
        // Keep the masks broad enough to survive a 33^3 LUT and noisy low-light input.
        vec3 lookingGlassDyes(vec3 c, int profile) {
            float y = dot(c, vec3(.2126,.7152,.0722));
            float peak = max(c.r,max(c.g,c.b));
            float chroma = peak - min(c.r,min(c.g,c.b));
            float t = mix(y,peak,.26);
            // A single opposing axis for the blue/cloud boundary avoids multiplying
            // two steep masks where highlights are already losing chroma.
            float cool = c.b - dot(c.rg,vec2(.65,.35));
            float blue = smoothstep(-.012,.195,cool) * smoothstep(-.16,.025,c.b-c.g);
            float leaf = smoothstep(.014,.175,c.g-c.b) * smoothstep(-.115,.025,c.g-c.r);
            float amber = smoothstep(.035,.27,c.r-c.b) * smoothstep(-.08,.12,c.r-c.g);
            float ember = smoothstep(.32,.68,chroma) * smoothstep(.08,.38,c.r-c.g);
            float sun = smoothstep(.18,.80,t + .54*(c.r-c.g));
            float white = smoothstep(.79,1.,y) * (1.-smoothstep(.02,.23,chroma));
            // Warm mid-chroma colours (including faces) get a continuous return to
            // the source. Strong reds and sodium lamps can still take the full dye.
            float portrait = amber * smoothstep(.0,.105,c.g-c.b) * (1.-smoothstep(.38,.62,chroma));
            vec3 black = vec3(0.);
            vec3 dye;
            float amount = .91;
            if (profile == 188) {
                // Dark wine -> sour cherry -> apricot in the thin parts of a blue sky.
                vec3 storm = printRamp(t,black,vec3(.62,.012,.19),vec3(1.19,.13,.06));
                storm += vec3(.07,.49,.21)*smoothstep(.65,.94,t);
                dye = printRamp(y,black,vec3(.34,.47,.47),vec3(1.04,.93,.79));
                dye = mix(dye,mix(vec3(.025,.69,.61),vec3(.45,1.15,.70),sun)*t,leaf);
                dye = mix(dye,storm,blue);
                dye = mix(dye,vec3(1.48,.57,.30)*t,amber);
                dye = mix(dye,vec3(1.64,.045,.19)*t,ember);
            } else if (profile == 189) {
                // Cross two reversals: blue density goes through peacock green to
                // citron, while shadowed foliage prints scarlet and tips go gold.
                float d = y - .17*chroma;
                vec3 sky = mix(vec3(.15,.025,.40),vec3(.035,.19,.91),smoothstep(.07,.46,d));
                sky = mix(sky,vec3(.0,.87,.70),smoothstep(.38,.69,d));
                sky = mix(sky,vec3(.96,1.01,.22),smoothstep(.64,.89,d));
                dye = printRamp(y,black,vec3(.47,.31,.60),vec3(.97,.84,1.04));
                dye = mix(dye,sky*smoothstep(0.,.32,t),blue);
                vec3 plume = mix(vec3(1.36,.018,.12),vec3(1.22,.84,.025),sun);
                dye = mix(dye,plume*sqrt(t),leaf);
                dye = mix(dye,vec3(1.42,.73,.30)*t,amber);
                dye = mix(dye,vec3(1.66,.08,.54)*t,ember);
            } else if (profile == 190) {
                // A gold sky above deep blue stone. Separate olive from emerald
                // by yellow content, even at the same brightness.
                dye = printRamp(y,black,vec3(.30,.39,.74),vec3(.94,.89,1.09));
                float yellow = smoothstep(-.21,.06,c.r-c.g);
                vec3 enamel = mix(vec3(.055,.81,1.09),vec3(.35,.22,1.42),yellow);
                dye = mix(dye,enamel*(.48*t+.52*sqrt(t)),leaf);
                vec3 brass = printRamp(t,black,vec3(.96,.46,.015),vec3(1.12,1.,.20));
                dye = mix(dye,brass,blue);
                dye = mix(dye,vec3(1.32,.81,.65)*t,amber);
                dye = mix(dye,vec3(1.56,.23,.033)*t,ember);
            } else if (profile == 191) {
                // Negative density only in cool colours. A bright blue sky darkens
                // into ink, but clouds and neutral snow still approach paper white.
                float d = t - .28*chroma;
                vec3 rim = mix(vec3(.02,.91,1.),vec3(.92,.045,.70),smoothstep(.14,.46,d));
                rim = mix(rim,vec3(.054,.028,.17),smoothstep(.39,.75,d));
                dye = printRamp(y,black,vec3(.57,.40,.32),vec3(1.13,.91,.72));
                // Open the shoulder before the sky meets the cloud highlights.
                rim = mix(rim,vec3(.84,.59,.78),smoothstep(.70,1.02,t));
                dye = mix(dye,rim*smoothstep(0.,.37,t),blue);
                vec3 bone = mix(vec3(.44,.21,.56),vec3(1.16,1.03,.82),sun);
                dye = mix(dye,bone*sqrt(t),leaf);
                dye = mix(dye,vec3(1.53,.14,.075)*t,ember);
            } else if (profile == 192) {
                // Illuminate chlorophyll from within, preserving deep teal below.
                dye = printRamp(y,black,vec3(.12,.45,.54),vec3(.72,1.05,.95));
                vec3 deep = printRamp(t,black,vec3(.025,.12,.34),vec3(.01,.85,.85));
                dye = mix(dye,deep,blue);
                vec3 frond = mix(vec3(.61,.02,.47),vec3(1.37,.39,.66),smoothstep(.03,.44,t));
                frond = mix(frond,vec3(1.16,.90,.63),smoothstep(.53,.91,t));
                dye = mix(dye,frond*sqrt(t),leaf);
                dye = mix(dye,vec3(1.35,.76,.53)*t,amber);
                dye = mix(dye,vec3(1.52,.40,.045)*t,ember);
            } else if (profile == 193) {
                // Plum in the toe, sage in chlorophyll and champagne on the shoulder.
                vec3 silk = printRamp(y,black,vec3(.58,.42,.56),vec3(1.09,.98,.85));
                silk += vec3(.07,.0,.08)*smoothstep(.0,.19,y)*(1.-smoothstep(.19,.58,y));
                dye = mix(silk,vec3(.69,.78,1.20)*t,blue);
                dye = mix(dye,mix(vec3(.31,.83,.76),vec3(.98,1.04,.78),sun)*t,leaf);
                dye = mix(dye,vec3(1.27,.83,.62)*t,amber);
                dye = mix(dye,vec3(1.35,.12,.35)*t,ember);
                amount = .72;
            } else if (profile == 194) {
                // Cool polished neutrals. Orange light gets a second, hotter red edge.
                dye = printRamp(y,black,vec3(.34,.52,.67),vec3(.98,1.02,1.04));
                vec3 ice = printRamp(t,black,vec3(.11,.34,.81),vec3(.66,1.10,1.18));
                dye = mix(dye,ice,blue);
                dye = mix(dye,mix(vec3(.06,.68,.60),vec3(.69,1.10,.62),sun)*t,leaf);
                vec3 peel = mix(vec3(1.58,.40,.12),vec3(1.29,.94,.46),sun);
                dye = mix(dye,peel*t,amber);
                dye = mix(dye,vec3(1.55,.33,.06)*t,ember);
                amount = .78;
            } else {
                // Rose on quiet blues; reserve dark jade and red lacquer for objects.
                dye = printRamp(y,black,vec3(.60,.44,.36),vec3(1.07,.98,.89));
                vec3 blush = printRamp(t,black,vec3(.69,.38,.54),vec3(1.16,.82,.77));
                dye = mix(dye,blush,blue);
                dye = mix(dye,mix(vec3(.05,.58,.52),vec3(.66,1.03,.79),sun)*t,leaf);
                dye = mix(dye,vec3(1.34,.73,.69)*t,amber);
                dye = mix(dye,vec3(1.39,.06,.24)*t,ember);
                amount = .76;
            }
            return mix(c,applySoftGamutProtection(dye),amount*(1.-white)*(1.-.66*portrait));
        }

    """

    private const val COMPOSITE_GRAIN_FRAG_PART_MYTH = """
        // sRGB ink stops at 0, 25, 55 and 100 percent exposure.
        vec3 mythInk(highp uint rgb) {
            return vec3((uvec3(rgb) >> uvec3(16,8,0)) & uvec3(255)) / 255.;
        }

        vec3 mythRamp(float x, highp uint a, highp uint b, highp uint c) {
            vec3 lo = mythInk(a), mid = mythInk(b), hi = mythInk(c);
            vec3 ink = mix(lo,mid,smoothstep(.18,.61,x));
            ink = mix(ink,hi,smoothstep(.49,1.,x));
            // A linear component keeps texture even near a reversal of density.
            return ink*smoothstep(0.,.26,x)*.82 + x*.18;
        }

        // Source-relative masks: avoid a hard hue boundary through skin or a sky gradient.
        vec3 prismPrint(vec3 c, int profile) {
            const vec3 L = vec3(.2126,.7152,.0722);
            float y = dot(c,L);
            float peak = max(max(c.r,c.g),c.b);
            float rangeRGB = peak-min(min(c.r,c.g),c.b);
            float t = mix(y,peak,.23);
            float light = smoothstep(.28,.84,t);
            float blue = smoothstep(.009,.14,c.b-dot(c.rg,vec2(.62,.38)));
            float leaf = smoothstep(.012,.15,c.g-c.b)*smoothstep(-.08,.045,c.g-c.r);
            float red = smoothstep(.05,.34,c.r-max(c.g,c.b));
            float warm = smoothstep(.015,.19,c.r-c.b);
            float vivid = smoothstep(.08,.48,rangeRGB);
            float ratio = (c.g-c.b)/max(.045,c.r-c.b);
            float skin = warm*smoothstep(-.23,.14,ratio)*(1.-smoothstep(.55,.85,ratio))
                       * (1.-smoothstep(.58,.89,(c.r-c.b)/max(.12,peak)));
            float envelope = smoothstep(.008,.16,peak)*(1.-smoothstep(.82,1.,y));
            float mid = 4.*y*(1.-y);
            vec3 d = c-y;
            vec3 ink;
            float density;
            if (profile <= 241) {
                float depth;
                if (profile == 238) {
                    // Green sky, a blue canopy and apricot light on warm objects.
                    ink = mix(mythInk(0x2e315cu),mythInk(0xf6cab2u),light);
                    ink = mix(ink,mix(mythInk(0x098846u),mythInk(0xb4ff72u),light),blue);
                    ink = mix(ink,mix(mythInk(0x2224bdu),mythInk(0x76bdffu),light),leaf);
                    ink = mix(ink,mythInk(0xff9055u),red);
                    depth = .065*blue-.05*leaf;
                } else if (profile == 239) {
                    // High reflectance of foliage against a terracotta sky.
                    float chalk = leaf*(1.-.42*light);
                    ink = mix(mythInk(0x552f25u),mythInk(0xffd8bbu),light);
                    ink = mix(ink,mythInk(0xc14a29u),blue);
                    ink = mix(ink,mix(mythInk(0xa99787u),mythInk(0xfff9f1u),light),leaf);
                    ink = mix(ink,mythInk(0x56312cu),red);
                    depth = .31*chalk-.17*blue-.095*red;
                } else if (profile == 240) {
                    // Lemon breaks through violet only in sunlit foliage and bright reds.
                    float pollen = max(leaf,red)*smoothstep(.27,.71,peak);
                    ink = mix(mythInk(0x5024c4u),mythInk(0xdcabffu),light);
                    ink = mix(ink,mix(mythInk(0x301368u),mythInk(0xb430ffu),light),blue);
                    ink = mix(ink,mythInk(0xfff631u),pollen);
                    depth = .13*pollen-.075*blue;
                } else {
                    // Saturated objects lose dye as they brighten. Neutrals carry the deepest blue.
                    float wash = smoothstep(.16,.72,t+.28*vivid);
                    ink = mix(mythInk(0x061df3u),mythInk(0x4cdcffu),wash);
                    ink = mix(ink,mythInk(0xe9f6ffu),vivid*wash);
                    depth = .19*vivid-.105*(1.-wash);
                }
                float amount = envelope*(1.-.84*skin);
                density = y + mid*depth*amount;
                d = mix(d,ink-dot(ink,L),amount*(profile == 239 ? .95 : .86));
            } else {
                // The three negatives separate skin, foliage and the paper shoulder.
                // The cinema prints distinguish coloured sources from diffuse light
                // by peak, saturation and warmth, independently of frame position.
                float lamp = smoothstep(.47,.94,peak)*smoothstep(.07,.36,rangeRGB);
                vec3 bias;
                float gain;
                float lift;
                if (profile == 242) {
                    bias = mix(vec3(.03,.006,-.026),vec3(.069,.025,-.051),light);
                    bias += leaf*vec3(.09,.012,-.03) + skin*vec3(.048,.012,-.011);
                    gain = .78-.19*leaf;
                    lift = .035+.054*skin+.04*leaf;
                } else if (profile == 243) {
                    bias = mix(vec3(-.025,.01,.017),vec3(-.036,.015,.074),light);
                    bias += leaf*vec3(-.09,.004,.065)+skin*vec3(.077,.012,.039);
                    gain = 1.08-.24*skin;
                    lift = .067*skin-.085*leaf+.043*(2.*y-1.);
                } else if (profile == 244) {
                    bias = mix(vec3(.069,.025,.005),vec3(.079,.037,-.064),light);
                    bias += leaf*vec3(.12,-.015,-.046)+skin*vec3(.024,.024,-.033);
                    gain = .89-.35*leaf+.18*skin;
                    lift = -.049-.036*skin-.045*leaf+.046*light;
                } else if (profile == 245) {
                    float signLight = max(red,lamp*warm)*(1.-.86*skin);
                    bias = mix(vec3(.066,-.022,.014),vec3(-.021,.003,.018),light)
                         +signLight*vec3(.48,-.106,-.064);
                    gain = .32+.36*skin+.31*signLight;
                    lift = .078*(2.*y-1.)-.038*signLight;
                } else if (profile == 246) {
                    float tube = smoothstep(.47,.87,t)*(1.-.68*warm);
                    bias = mix(vec3(.012,.072,-.04),vec3(-.016,.012,.046),tube);
                    bias += lamp*vec3(.013,.054,-.07);
                    gain = .55+.22*skin-.21*lamp;
                    lift = .065-.052*light+.05*tube;
                } else {
                    float window = warm*lamp*(1.-skin);
                    bias = mix(vec3(.031,-.031,.057),vec3(.074,.011,.102),light);
                    bias += window*vec3(.12,.19,-.28)+leaf*vec3(-.025,-.045,.015);
                    gain = .72+.24*blue-.32*leaf;
                    lift = -.078+.12*window+.046*light;
                }
                density = y+mid*lift;
                d = d*gain + (bias-dot(bias,L))*envelope;
            }
            return fitChroma(density+d,density);
        }

        // Gardens of Light. Separate reflected colour from illumination so that
        // pale skies, saturated objects and neutral surfaces expose different inks.
        vec3 lanternDyes(vec3 c, int profile) {
            const vec3 luma = vec3(.2126,.7152,.0722);
            float y = dot(c,luma);
            float peak = max(c.r,max(c.g,c.b));
            float chroma = peak-min(c.r,min(c.g,c.b));
            float t = mix(y,peak,.22);
            float light = smoothstep(.24,.86,t);
            float leaf = smoothstep(.012,.14,c.g-c.b)*smoothstep(-.065,.055,c.g-c.r);
            float blue = smoothstep(.008,.13,c.b-dot(c.rg,vec2(.6,.4)));
            float warm = smoothstep(.015,.24,c.r-c.b);
            float red = smoothstep(.035,.3,c.r-max(c.g,c.b));
            float neutral = 1.-smoothstep(.025,.24,chroma);
            // Broad orange guard also catches low-key complexions. Let vivid signs
            // and saturated flowers break through the guard.
            float warmth = (c.r-c.b)/max(.08,peak);
            float orange = (c.g-c.b)/max(.04,c.r-c.b);
            float skin = smoothstep(.025,.16,warmth)*(1.-smoothstep(.62,.92,warmth))
                       * smoothstep(-.38,.045,orange)*(1.-smoothstep(.56,.84,orange));
            vec3 ink;
            float depth = .0;
            float strength = .83;
            if (profile == 232) {
                vec3 petals = mix(mythInk(0x3430c7u),mythInk(0xff9a69u),smoothstep(.29,.65,t));
                ink = mix(mythInk(0x32285cu),mythInk(0xffc7b5u),light);
                ink = mix(ink,mix(mythInk(0x124491u),mythInk(0x63ecf3u),light),blue);
                ink = mix(ink,petals,leaf);
                depth = .09*leaf;
            } else if (profile == 233) {
                float haze = blue*(1.-smoothstep(.19,.48,chroma));
                ink = mix(mythInk(0x133d34u),mythInk(0xffdc98u),light);
                ink = mix(ink,mythInk(0x087865u),leaf);
                ink = mix(ink,mythInk(0x1a47bcu),blue);
                ink = mix(ink,mix(mythInk(0xc05513u),mythInk(0xffcf53u),light),haze);
                depth = .055*haze-.07*leaf;
            } else if (profile == 234) {
                float signal = max(red,warm*.68)*smoothstep(.04,.34,chroma);
                ink = mix(mythInk(0x103536u),mythInk(0xa1e2ccu),light);
                ink = mix(ink,mythInk(0x526fa4u),blue);
                ink = mix(ink,mix(mythInk(0xfa061eu),mythInk(0xff639eu),light),signal);
                depth = .1*signal-.055*neutral;
                strength = .93;
            } else if (profile == 235) {
                ink = mix(mythInk(0x7755a3u),mythInk(0xfffb96u),smoothstep(.45,.85,t));
                ink = mix(ink,mix(mythInk(0x168cabu),mythInk(0x78ffccu),light),leaf);
                ink = mix(ink,mix(mythInk(0x9587f6u),mythInk(0xbfffd2u),light),blue);
                ink = mix(ink,mythInk(0xff9676u),warm);
                depth = .09;
                strength = .68;
            } else if (profile == 236) {
                ink = mix(mythInk(0x810e54u),mythInk(0xf6a353u),light);
                ink = mix(ink,mythInk(0xb51b56u),leaf);
                ink = mix(ink,mix(mythInk(0x57579cu),mythInk(0x65e8ffu),light),blue);
                ink = mix(ink,mythInk(0xffcbc0u),neutral*light);
                depth = -.04+.08*light;
                strength = .72;
            } else {
                float fire = max(leaf, warm*(1.-red));
                ink = mix(mythInk(0x043463u),mythInk(0x16c3a4u),light);
                ink = mix(ink,mythInk(0xc044f9u),max(red,blue*light));
                ink = mix(ink,mix(mythInk(0x00827du),mythInk(0xd4ff29u),smoothstep(.17,.58,t)),fire);
                depth = .18*fire-.105*(1.-fire);
            }
            // Remove ink luminance before mixing. Keep fine texture, black and
            // paper white while allowing a modest midtone lift for luminous dyes.
            float weight = strength*(1.-.93*skin)*smoothstep(.01,.18,peak)*(1.-smoothstep(.82,1.,y));
            float density = y + weight*depth*4.*y*(1.-y);
            vec3 tint = mix(c-y, ink-dot(ink,luma), weight);
            return fitChroma(density+tint,density);
        }

        // Separate the hue of reflected light from the density of each dye.
        vec3 mirageDyes(vec3 c, int profile) {
            float y = dot(c, vec3(.2126,.7152,.0722));
            float peak = max(c.r,max(c.g,c.b));
            float chroma = peak-min(c.r,min(c.g,c.b));
            float t = mix(y,peak,.29);
            float sky = smoothstep(.004,.115,c.b-dot(c.rg,vec2(.55,.45)));
            float leaf = smoothstep(.012,.145,c.g-c.b)*smoothstep(-.105,.035,c.g-c.r);
            float red = smoothstep(.035,.32,c.r-max(c.g,c.b));
            float skin = smoothstep(.016,.11,c.r-c.g)*smoothstep(.005,.10,c.g-c.b)
                       *(1.-smoothstep(.34,.55,chroma));
            float light = smoothstep(.4,.91,t);
            float band = 4.*light*(1.-light);
            vec3 ink;
            if (profile == 226) {
                ink = mythRamp(t,0x171447u,0x9875c5u,0xffe8c1u);
                ink = mix(ink,mix(vec3(.78,.045,.21),vec3(1.,.66,.34),light),sky);
                ink = mix(ink,vec3(.01,.93,.85)*(.42+t),leaf);
                ink += red*vec3(.4,.12,-.17);
            } else if (profile == 227) {
                ink = mythRamp(t,0x3b082fu,0xb14b48u,0xffedadu);
                ink = mix(ink,mix(vec3(.68,.16,.01),vec3(1.,.95,.28),sqrt(t)),leaf);
                ink = mix(ink,mix(vec3(.16,.04,.35),vec3(.74,.58,1.),light),sky);
                ink += vec3(.27,.16,-.06)*band*(1.-sky);
            } else if (profile == 228) {
                // Silver base. Only chromatic lights expose the violet and lime layers.
                ink = vec3(y)*vec3(.83,1.,1.09);
                float neon = smoothstep(.07,.31,chroma);
                ink = mix(ink,mix(vec3(.22,.02,.73),vec3(.95,.16,1.),light),sky*neon);
                ink = mix(ink,vec3(.72,1.,.08)*(.54+t),max(leaf,red)*neon);
                ink += vec3(.09,-.09,.24)*band*(1.-neon);
            } else if (profile == 229) {
                ink = mythRamp(sqrt(t),0x294669u,0xefa1b8u,0xfff4dbu);
                ink = mix(ink,mix(vec3(.27,.71,.91),vec3(.71,1.,.88),light),sky);
                ink = mix(ink,mix(vec3(.49,.32,.86),vec3(1.,.71,.8),light),leaf);
                ink += red*vec3(.17,.09,-.24);
            } else if (profile == 230) {
                ink = mythRamp(t,0x002639u,0x00927au,0xfaff85u);
                ink = mix(ink,mix(vec3(.48,.13,.09),vec3(1.,.57,.22),light),sky);
                ink = mix(ink,mix(vec3(.04,.31,.31),vec3(.25,1.,.68),light),leaf);
                ink += vec3(.61,.27,-.12)*max(red,band*leaf);
            } else {
                ink = mythRamp(t,0x240d29u,0xb01456u,0xff996eu);
                ink = mix(ink,mix(vec3(.11,.06,.21),vec3(.66,.04,.16),light),sky);
                ink = mix(ink,vec3(.025,.64,1.)*(.44+t),max(leaf,band*(1.-sky)));
                ink += red*vec3(.28,-.04,.24);
            }
            // Preserve microcontrast through hue crossings, and taper to paper white.
            float density = mix(t,dot(ink,vec3(.2126,.7152,.0722)),.40);
            ink += density-dot(ink,vec3(.2126,.7152,.0722));
            float weight = smoothstep(.0,.21,t)*(1.-smoothstep(.83,1.,y))*(.87-.57*skin);
            return mix(c,applySoftGamutProtection(ink),weight);
        }

        // Fluorescent dyes respond to chroma and exposure before any lens passes.
        vec3 phosphorDyes(vec3 c, int profile) {
            float y=dot(c,vec3(.2126,.7152,.0722));
            float v=max(c.r,max(c.g,c.b));
            float chroma=v-min(c.r,min(c.g,c.b));
            float cool=smoothstep(-.012,.15,c.b-c.r);
            float leaf=smoothstep(.01,.15,c.g-c.b)*smoothstep(-.09,.04,c.g-c.r);
            float fire=smoothstep(.015,.22,c.r-c.b);
            float sun=smoothstep(.02,.23,min(c.r,c.g)-c.b);
            float mid=4.*y*(1.-y);
            float pale=1.-smoothstep(.04,.25,chroma);
            float edge=exp(-65.*(v-.64)*(v-.64));
            float skin=fire*smoothstep(.01,.11,c.r-c.g)*smoothstep(.0,.12,c.g-c.b)
                       *(1.-smoothstep(.31,.52,chroma));
            vec3 d;
            if(profile==216) {
                d=c.bgr*vec3(.78,.48,1.22)+mid*vec3(.19,.0,.43);
                d=mix(d,vec3(.09,.04,.93)*v+vec3(1.,.03,.28)*edge,leaf);
                d+=cool*vec3(.02,.61,.21)*y;
            } else if(profile==217) {
                d=y*mix(vec3(.16,.52,.52),vec3(1.24,.98,.49),smoothstep(.24,.83,v));
                d+=vec3(.63,.92,.01)*max(sun,leaf)*(.32*mid+.52*edge);
                d+=cool*mid*vec3(.21,.0,.49);
            } else if(profile==218) {
                float frost=sqrt(y)*(.55+.45*y);
                d=frost*vec3(.66,1.07,1.19)+vec3(.33,.06,.13)*pale*mid;
                d=mix(d,vec3(1.5,.13,.28)*v,fire*(1.-.68*sun));
                d+=leaf*vec3(.41,.0,.24)*edge;
            } else if(profile==219) {
                d=y*vec3(.61,.92,1.04)+mid*vec3(.0,.08,.06);
                d=mix(d,vec3(1.63,.19,.025)*v+vec3(.0,.58,.09)*y*y,max(fire,leaf*.72));
                d+=cool*vec3(.06,.02,.39)*edge;
            } else if(profile==220) {
                d=y*vec3(.63,.73,1.19);
                d=mix(d,v*mix(vec3(.12,.02,1.61),vec3(.0,1.42,.83),smoothstep(.32,.83,v)),max(leaf,cool));
                d+=vec3(.97,.13,.51)*mid*max(fire,edge*.32);
            } else if(profile==221) {
                d=mix(vec3(.04,.84,.63)*sqrt(y),vec3(1.21,.63,.84)*sqrt(y),smoothstep(.12,.63,y));
                d+=vec3(.24,.04,.19)*mid*(cool+fire);
                d=mix(d,vec3(.08,1.1,.82)*v,leaf*.81);
            } else if(profile==222) {
                d=vec3(.13,.45,.23)*y+vec3(1.,.56,1.31)*y*y;
                d+=vec3(.54,.03,.94)*max(cool,leaf*edge)*mid;
                d+=vec3(.79,.37,.03)*sun*mid;
            } else if(profile==223) {
                d=vec3(.09,.23,.74)*y+vec3(.51,.23,.56)*y*y;
                d+=vec3(.0,1.17,.73)*max(cool,leaf)*(.62*edge+.38*mid);
                d+=fire*vec3(1.,.23,.48)*v;
            } else if(profile==224) {
                d=mix(vec3(.19,.88,1.45)*y,vec3(1.51,.07,.38)*v,smoothstep(-.08,.11,c.r-c.b));
                d+=vec3(.52,.72,.0)*sun*mid+vec3(.62,.0,.29)*cool*edge;
            } else if(profile==225) {
                d=vec3(.61,.12,.82)*y+vec3(.59,.22,.0)*y*y;
                float heat=smoothstep(.29,.95,v+.26*sun-.19*cool);
                d+=vec3(.94,.44,.015)*heat+vec3(.0,.54,.31)*heat*heat;
            } else return c;
            float white=smoothstep(.77,1.,y)*pale;
            float strength=(1.-white)*(.94-.64*skin)*smoothstep(.0,.12,v);
            return mix(c,applySoftGamutProtection(d),strength);
        }

        vec3 mythDyes(vec3 c, int profile) {
            float y = dot(c,vec3(.2126,.7152,.0722));
            float peak = max(c.r,max(c.g,c.b));
            float sat = peak-min(c.r,min(c.g,c.b));
            float t = mix(y,peak,.31);
            float sky = smoothstep(.002,.17,c.b-dot(c.rg,vec2(.65,.35))) * smoothstep(-.13,.02,c.b-c.g);
            float leaf = smoothstep(.008,.16,c.g-c.b)*smoothstep(-.12,.025,c.g-c.r);
            float flame = smoothstep(.075,.37,c.r-max(c.g,c.b))*smoothstep(.20,.53,sat);
            float skin = smoothstep(.015,.16,c.r-c.g)*smoothstep(-.025,.10,c.g-c.b)
                       * (1.-smoothstep(.34,.59,sat));
            float paper = smoothstep(.79,1.,y)*(1.-smoothstep(.02,.19,sat));
            vec3 base, air, plant, spark;
            if (profile == 196) { // Зелёная комета
                base = mythRamp(y, 0x26123eu, 0x806590u, 0xe9ffbcu);
                air = mythRamp(t, 0x006443u, 0x00ed82u, 0xcdff49u);
                plant = mythRamp(t, 0x201476u, 0x7942edu, 0xfc95eau);
                spark = mythInk(0xff4672u);
            } else if (profile == 197) { // Мотыльковая ночь
                base = mythRamp(y, 0x124366u, 0x377a95u, 0xffe8c4u);
                air = mythRamp(t, 0x1dd8e9u, 0x282272u, 0x19072fu);
                plant = mythRamp(t, 0x068ca3u, 0x8affefu, 0xfffbbdu);
                spark = mythInk(0xffa538u);
            } else if (profile == 198) { // Медовые колокола
                base = mythRamp(y, 0x512139u, 0xb9654du, 0xfff1bcu);
                air = mythRamp(t, 0x512886u, 0xb26bfcu, 0xffb9e6u);
                plant = mythRamp(t, 0x182583u, 0xf59303u, 0xfff84fu);
                spark = mythInk(0xdb1254u);
            } else if (profile == 199) { // Китайский дракон
                base = mythRamp(y, 0x78100du, 0xdf5937u, 0xfff7d9u);
                air = mythRamp(t, 0x8f5b50u, 0xffc3a0u, 0xfffff5u);
                plant = mythRamp(t, 0x003134u, 0x006654u, 0x93e798u);
                spark = mythInk(0x231441u);
            } else if (profile == 200) { // Морской виноград
                base = mythRamp(y, 0x141754u, 0x4650b4u, 0xd8a4ffu);
                air = mythRamp(t, 0x6823a4u, 0xfc3ac5u, 0xffbec1u);
                plant = mythRamp(t, 0x37720au, 0xbcf900u, 0x38ffceu);
                spark = mythInk(0x00e2ffu);
            } else if (profile == 201) { // Маковое молоко
                base = mythRamp(y, 0x5c0016u, 0xf92820u, 0xffc1a6u);
                air = mythRamp(t, 0x00596fu, 0x04b8aau, 0xb0ffcfu);
                plant = mythRamp(t, 0xcd2949u, 0xffb1a4u, 0xfffff2u);
                spark = mythInk(0xffd32cu);
            } else if (profile == 202) { // Жук скарабей
                base = mythRamp(y, 0x003e43u, 0x20736au, 0xf9d67au);
                air = mythRamp(t, 0x802e0au, 0xf16f28u, 0x85273cu);
                plant = mythRamp(t, 0x00876du, 0x2437e7u, 0xe357fcu);
                spark = mythInk(0x6ff782u);
            } else if (profile == 203) { // Свеча под водой
                base = mythRamp(y, 0x713114u, 0x955f33u, 0x51f6ffu);
                air = mythRamp(t, 0x99175cu, 0xfa6a32u, 0xfff656u);
                plant = mythRamp(t, 0x412019u, 0x836512u, 0x8ffef2u);
                spark = mythInk(0x23aaffu);
            } else if (profile == 204) { // Лебединый пух
                base = mythRamp(y, 0x473767u, 0xb8a9ffu, 0xffe9f8u);
                air = mythRamp(t, 0xbd4068u, 0xffa174u, 0xffe684u);
                plant = mythRamp(t, 0x360630u, 0x871944u, 0xff6790u);
                spark = mythInk(0x008690u);
            } else if (profile == 205) { // Синяя спичка
                base = mythRamp(y, 0x251f26u, 0x776f72u, 0xf8f4ecu);
                air = mythRamp(t, 0x161427u, 0x272337u, 0xd9d5bdu);
                plant = mythRamp(t, 0x281805u, 0x9c723eu, 0xffffdau);
                spark = mythInk(0x103affu);
            } else if (profile == 206) { // Кровь дракона
                base = mythRamp(y, 0x180c21u, 0x74304du, 0xffd2acu);
                air = mythRamp(t, 0x530019u, 0xec0924u, 0xffac30u);
                plant = mythRamp(t, 0x092737u, 0x127577u, 0xc3ffd5u);
                spark = mythInk(0xffc938u);
            } else if (profile == 207) { // Море над городом
                base = mythRamp(y, 0x320c32u, 0xe16a5cu, 0xfff3d8u);
                air = mythRamp(t, 0x251060u, 0x0073ccu, 0x39ffdeu);
                plant = mythRamp(t, 0x133743u, 0x9050bcu, 0xffacd3u);
                spark = mythInk(0x25ffcfu);
            } else if (profile == 208) { // Пряничная луна
                base = mythRamp(y, 0x1d1037u, 0x5958a9u, 0xffe9bbu);
                air = mythRamp(t, 0x491945u, 0xff9145u, 0xfff9cdu);
                plant = mythRamp(t, 0x281043u, 0xf65a24u, 0xffe860u);
                spark = mythInk(0x52ffffu);
            } else if (profile == 209) { // Стеклянная нимфа
                base = mythRamp(y, 0x05212cu, 0x5ca499u, 0xffeafau);
                air = mythRamp(t, 0x1c2358u, 0xa986eeu, 0xffffd9u);
                plant = mythRamp(t, 0x065256u, 0x40e8b3u, 0xfffae1u);
                spark = mythInk(0xf05178u);
            } else if (profile == 210) { // Ночная почта
                base = mythRamp(y, 0x170c25u, 0x653153u, 0xffb872u);
                air = mythRamp(t, 0x060d29u, 0x123db1u, 0x47cdfdu);
                plant = mythRamp(t, 0x141133u, 0x136383u, 0xf6a952u);
                spark = mythInk(0xff2109u);
            } else if (profile == 211) { // Блуждающий огонь
                base = mythRamp(y, 0x1b0c41u, 0x6b39a0u, 0xffccebu);
                air = mythRamp(t, 0x162d38u, 0x53f5c2u, 0xefff8au);
                plant = mythRamp(t, 0x23073fu, 0x9722d3u, 0xf67968u);
                spark = mythInk(0xabff0au);
            } else if (profile == 212) { // Песочные часы
                base = mythRamp(y, 0x210d14u, 0xad5523u, 0xfff18eu);
                air = mythRamp(t, 0x832127u, 0xff6121u, 0xfffe93u);
                plant = mythRamp(t, 0x130e36u, 0x333ac1u, 0x71ddebu);
                spark = mythInk(0xff3385u);
            } else if (profile == 213) { // Пепельная лилия
                base = mythRamp(y, 0x171726u, 0x726478u, 0xfff2eau);
                air = mythRamp(t, 0x151130u, 0x92acd4u, 0xffdadbu);
                plant = mythRamp(t, 0x390f2du, 0xe52386u, 0xffe1d4u);
                spark = mythInk(0x41fbeau);
            } else if (profile == 214) { // Гроза в бутылке
                base = mythRamp(y, 0x071817u, 0x087673u, 0xe7ffa2u);
                air = mythRamp(t, 0x1c0c55u, 0x4725fbu, 0x19fcfdu);
                plant = mythRamp(t, 0x0a1632u, 0x2580bau, 0xffff50u);
                spark = mythInk(0xffee16u);
            } else if (profile == 215) { // Ежевичное солнце
                base = mythRamp(y, 0x260c30u, 0x973055u, 0xffb797u);
                air = mythRamp(t, 0x400539u, 0xf02c70u, 0xffeabeu);
                plant = mythRamp(t, 0x082139u, 0x07b4a1u, 0xdfff93u);
                spark = mythInk(0xff8316u);
            } else {
                return c;
            }
            vec3 dye = mix(mix(base,air,sky),plant,leaf);
            dye = mix(dye,spark*(.22+1.24*t)+.18*t,flame);
            float warmth = smoothstep(.025,.25,c.r-c.b)*smoothstep(-.05,.14,c.r-c.g);
            dye = mix(dye,c*vec3(1.05,.95,.94),max(.76*skin,.37*warmth*(1.-flame)));
            return mix(c,applySoftGamutProtection(dye),.92*(1.-paper));
        }

    """

    private const val COMPOSITE_LAB = """
        // uLab stores two vectors per LabTool. Hue is expressed in turns.
        float labHue(float a, float b, float t) {
            return fract(a + (fract(b-a+.5)-.5)*t);
        }
        float labY(vec3 c) { return dot(c,vec3(.2126,.7152,.0722)); }
        vec3 labPigment(float h, float y, float saturation) {
            vec3 ink = hslToRgb(vec3(h,1.,.5));
            vec3 d = ink-labY(ink);
            float head = (1.-y)/max(.001,max(d.r,max(d.g,d.b)));
            float foot = y/max(.001,-min(d.r,min(d.g,d.b)));
            return y+d*min(head,foot)*saturation;
        }
        vec4 labSwap(vec3 p, vec3 band, vec3 trim) {
            if (band.x==band.y && trim.x==.5 && trim.y==.5 && trim.z==1.) return vec4(0.);
            float w=spectralWeight(p,vec4(band.x,0.,.025+.475*band.z,1.));
            float offset=fract(p.x-band.x+.5)-.5;
            p.x=fract(band.y+offset*trim.z);
            p.y=trim.x<.5?p.y*2.*trim.x:mix(p.y,1.,2.*trim.x-1.);
            p.z+=(trim.y-.5)*2.*p.z*(1.-p.z);
            return vec4(hslToRgb(p)*w,w);
        }
        // Soft chromatic mask, not face segmentation. Keep saturated reds out.
        float labSkin(vec3 src) {
            return smoothstep(.008,.125,src.r-src.g)*smoothstep(-.016,.075,src.g-src.b)
                *(1.-smoothstep(.30,.55,src.r-src.b))*smoothstep(.03,.24,labY(src));
        }
        vec3 labColor(vec3 c, vec3 src, vec2 sourceUv) {
            vec4 curve=uLab[0], stops=uLab[1], ir=uLab[2], stock=uLab[3];
            vec3 hsl=rgbToHsl(src);
            float y=labY(src);
            if (ir.x>0.) {
                // Approximate reflectance from visible colour. Use separate gates
                // for pale skies, warm skin and yellow-green foliage.
                float green=smoothstep(.002,.115,src.g-src.b)*smoothstep(-.09,.036,src.g-src.r);
                float blue=smoothstep(.006,.135,src.b-src.r)*smoothstep(-.066,.024,src.b-src.g);
                float portrait=0.;
                for (int i=0;i<4;i++) {
                    vec4 f=uPortraits[i];
                    if (f.z<=0.) break;
                    vec2 d=(sourceUv-f.xy)/f.zw;
                    portrait=max(portrait,1.-smoothstep(.28,1.,dot(d,d)));
                }
                float skin=labSkin(src);
                float chroma=hsl.y*(1.-abs(2.*hsl.z-1.));
                float neutral=1.-smoothstep(.014,.102,chroma);
                float colored=(1.-neutral)*smoothstep(.012,.095,y);
                vec3 masks=vec3(green*(1.-skin),blue,skin);
                masks*=colored/max(1.,dot(masks,vec3(1.)));
                // Route colored light on faces away from foliage and sky, preserving
                // neutral eyes, catchlights and dark detail inside the soft ellipse.
                masks=mix(masks,vec3(0.,0.,colored),portrait);
                float l=clamp(labY(c),0.,1.);
                // Preserve local shading while lifting leaves and deepening sky.
                float reflected=l/(1.-.81*stock.y*(1.-l));
                float sat=uLab[19].w;
                vec3 leaf=labPigment(ir.y,reflected,sat*(.92-.82*smoothstep(.65,1.,stock.y)));
                vec3 sky=labPigment(ir.z,l/(1.+2.3*stock.z*(1.-l)),.92*sat);
                vec3 weights=masks*uLab[19].xyz;
                vec3 dye=c+(labPigment(stock.x,l,.92*sat)-c)*neutral*stock.w
                          +(leaf-c)*weights.x+(sky-c)*weights.y
                          +(labPigment(ir.w,l,.56*sat)-c)*weights.z;
                c=mix(c,dye,ir.x);
            }
            if (curve.x>0.) {
                float pivot=mix(.16,.84,curve.w);
                float h=y<pivot ? labHue(stops.x,stops.y,smoothstep(0.,pivot,y))
                                : labHue(stops.y,stops.z,smoothstep(pivot,1.,y));
                float w=spectralWeight(hsl,vec4(curve.y,0.,.025+.475*curve.z,curve.x));
                c=mix(c,labPigment(h,labY(c),stops.w),w);
            }
            vec4 ramp=uLab[20], balance=uLab[21];
            if (ramp.x>0.) {
                float l=clamp(labY(c),0.,1.);
                float mid=.16+.68*balance.x;
                float h=l<mid ? labHue(ramp.y,ramp.z,smoothstep(0.,mid,l))
                              : labHue(ramp.z,ramp.w,smoothstep(mid,1.,l));
                c=mix(c,labPigment(h,l,balance.y),ramp.x*(1.-balance.z));
            }
            // Select the developed hue, so a preset's false colours can be edited directly.
            vec4 palette=uLab[4], trim=uLab[5];
            if (palette.x>0.) {
                vec3 p=rgbToHsl(c);
                // All selections see the same developed image, never a previous replacement.
                vec4 swaps=uLab[14].x*labSwap(p,palette.yzw,trim.xyz)
                          +uLab[14].y*labSwap(p,uLab[16].xyz,vec3(uLab[16].w,uLab[17].xy))
                          +uLab[14].z*labSwap(p,vec3(uLab[17].zw,uLab[18].x),uLab[18].yzw);
                c=mix(c,swaps.rgb/max(.00001,swaps.a),palette.x*min(1.,swaps.a));
            }
            return c;
        }

        vec2 labAxis(float a) { return vec2(cos(a),sin(a)); }
        vec3 labSample(vec2 uv) {
            return textureLod(uBaseTexture,clamp(uprightToSourceUv(uv),0.,1.),0.).rgb;
        }
        vec3 labOptics(vec3 c, vec3 src, vec2 uv, vec2 res) {
            float span=max(res.x,res.y);
            vec2 ratio=span/res;
            vec2 p=(uv-.5)/ratio;
            vec4 glowBand=uLab[22], spread=uLab[23];
            if (glowBand.x>0.) {
                // Integrate the masked light before diffusion, never threshold the blurred colour.
                float softness=.025+.24*spread.z;
                float radius=.001+.031*glowBand.w*glowBand.w;
                float energy=0., norm=0.;
                for(int i=0;i<37;i++){
                    float r=float(i)/37.;
                    vec3 s=labSample(uv+ratio*radius*r*labAxis(float(i)*2.399963));
                    float w=exp(-3.2*r*r);
                    // Saturated blues and reds can emit light even with low luma.
                    float light=mix(labY(s),max(s.r,max(s.g,s.b)),.43);
                    float mask=spectralWeight(rgbToHsl(s),vec4(glowBand.y,0.,.025+.475*spread.x,1.));
                    energy+=w*mask*light*smoothstep(glowBand.z-softness,glowBand.z+softness,light);
                    norm+=w;
                }
                vec3 tint=hslToRgb(vec3(spread.y,.92,.62));
                c+=(1.-c)*(1.-exp(-4.2*glowBand.x*tint*energy/norm));
            }
            vec4 film=uLab[6], trail=uLab[8], spot=uLab[10];
            if (film.x>0.) {
                // Thin film phase varies with incidence, local density and surface relief.
                float relief=0.;
                if (film.z>0.) {
                    relief=organicGrainCluster(p*5.,17.)+.27*organicGrainCluster(p*21.,5.)-.6;
                }
                float thickness=320.+film.y*900.+(180.+uLab[7].x*1300.)*
                    (dot(p,labAxis(6.283185*film.w))+.23*labY(src)+film.z*.46*relief);
                vec3 phase=12.56637*thickness*sqrt(max(.1,1.-dot(p,p)))/vec3(650.,535.,445.);
                // Average neighboring wavelengths to soften harsh single-channel fringes.
                vec3 fringe=.5+.5*cos(phase)*mix(vec3(1.),cos(.036*phase),.42);
                float l=clamp(labY(c),0.,1.);
                float shadow=mix(1.,smoothstep(.02,.48,l),uLab[7].z);
                float amount=film.x*shadow*(1.-uLab[7].w*labSkin(src));
                vec3 pigment=fringe-labY(fringe);
                // Fit the tint within channel headroom without flattening source detail.
                vec3 room=mix(c,1.-c,step(vec3(0.),pigment));
                vec3 delta=amount*l*(1.-l)*1.9*pigment;
                c+=delta*room/(max(room,vec3(.0001))+.75*abs(delta));
                c+=amount*uLab[7].y*l*(1.-c)*fringe;
                c=applySoftGamutProtection(c);
            }
            if (trail.x>0. && trail.y>0.) {
                vec2 axis=labAxis(6.283185*trail.z);
                vec2 normal=vec2(-axis.y,axis.x);
                vec3 sum=vec3(0.), weights=vec3(0.);
                // One sample per time slice, three overlapping shutter windows.
                float extent=.085*trail.y*trail.y;
                int taps=int(clamp(ceil(extent*span), 8., 64.));
                for (int i=0;i<taps;i++) {
                    float t=(float(i)+.5)/float(taps);
                    vec2 path=axis*t+normal*(uLab[9].x-.5)*2.*t*(1.-t);
                    vec2 coord=uv-ratio*path*extent;
                    vec3 s=labSample(coord);
                    vec3 dt=t-(.5+vec3(-.31,0.,.31)*trail.w);
                    vec3 w=exp(-dt*dt*(3.+32.*trail.w));
                    // Continue with the current pixel outside the frame instead of stretching edge lights.
                    if(any(lessThan(coord,vec2(0.))) || any(greaterThan(coord,vec2(1.)))) s=src;
                    sum+=s*w*smoothstep(uLab[9].y*.88,uLab[9].y*.88+.12,max(s.r,max(s.g,s.b)));
                    weights+=w;
                }
                vec3 drag=sum/weights;
                float gate=smoothstep(uLab[9].y*.88,uLab[9].y*.88+.12,max(src.r,max(src.g,src.b)));
                vec3 delta=drag-src*gate;
                delta=mix(delta,max(delta,vec3(0.))*(1.-c),uLab[9].z);
                c=applySoftGamutProtection(c+trail.x*delta*.85);
            }
            if (spot.x>0. && spot.y>0.) {
                vec2 axis=labAxis(6.283185*spot.z);
                // Treat opposite directions as the same optical axis.
                vec2 radial=p/max(length(p),.00001);
                float turn=uLab[11].x*smoothstep(.0,.45,length(p));
                vec2 direction=mix(axis,radial*dot(axis,radial),turn*.95);
                axis=normalize(direction);
                vec2 radius=ratio*(.001+.029*spot.y*spot.y);
                vec3 glow=vec3(0.);
                // Measure excess over the local background to avoid fogging bright walls.
                vec2 crossAxis=vec2(-axis.y,axis.x);
                vec2 offsetA=axis*radius*.78;
                vec2 offsetB=crossAxis*radius*.78;
                float floorY=.25*labY(labSample(uv+offsetA)+labSample(uv-offsetA)
                                     +labSample(uv+offsetB)+labSample(uv-offsetB));
                float threshold=max(.88*spot.w,floorY);
                float norm=0.;
                int halfSteps=int(clamp(ceil(.029*spot.y*spot.y*span), 5., 24.));
                for(int i=-halfSteps;i<=halfSteps;i++){
                    float t=float(i)/float(halfSteps);
                    float w=exp(-mix(4.6,.6,uLab[11].z)*t*t);
                    vec3 a=labSample(uv+axis*radius*t);
                    vec3 b=uLab[11].y>0. ? labSample(uv+crossAxis*radius*t*.63) : vec3(0.);
                    glow+=w*(a*smoothstep(threshold,threshold+.12,labY(a))
                        +uLab[11].y*b*smoothstep(threshold,threshold+.12,labY(b)));
                    norm+=w;
                }
                c+=(1.-c)*(1.-exp(-2.2*spot.x*glow/norm));
            }
            return c;
        }
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_1B = """
        void main() {
            vec2 frameUv = (uApplyCropViewport == 1)
                ? mix(uCropRect.xy, uCropRect.zw, vTexCoord)
                : vTexCoord;

            vec2 homographyUv = applyHomography(frameUv);

            if (homographyUv.x < 0.0 || homographyUv.x > 1.0 || homographyUv.y < 0.0 || homographyUv.y > 1.0) {
                fragColor = vec4(0.03, 0.03, 0.04, 1.0);
                return;
            }

            vec2 safeUv = clamp(homographyUv, vec2(0.0), vec2(1.0));
            vec2 clampedUv = safeUv;

            // Upright final-frame coordinates & resolution (identical to clampedUv/uResolution when geometry is identity)
            vec2 uprightUv = (uApplyCropViewport == 1) ? vTexCoord : frameUv;
            vec2 uprightCenterVec = uprightUv - vec2(0.5);
            float uprightRadialDist = length(uprightCenterVec);
            vec2 effFrameRes = (uFrameResolution.x > 0.5 && uFrameResolution.y > 0.5) ? uFrameResolution : uResolution;
            float frameAspect = effFrameRes.x / max(1.0, effFrameRes.y);
            vec2 frameTexel = 1.0 / max(effFrameRes, vec2(1.0));
            float frameResScale = clamp(max(effFrameRes.x, effFrameRes.y) / 1800.0, 0.45, 3.5);
            vec2 frameNormTexel = frameTexel * (max(effFrameRes.x,effFrameRes.y)/1800.);

            vec2 centerVec = clampedUv - vec2(0.5);
            float radialDist = length(centerVec);
            vec2 texel = 1.0 / max(uResolution, vec2(1.0));
            // Resolution-normalized texel step so 1920px preview and 4096px export match 1:1
            float resScale = max(uResolution.x, uResolution.y) / 1800.0;
            vec2 normTexel = texel * resScale;

            vec3 rawOriginalColor = texture(uBaseTexture, safeUv).rgb;
            vec3 baseColor = rawOriginalColor;
            vec2 stage1Uv = clampedUv;
            vec2 stage1FrameUv = uprightUv;

            // Filter color intensity scales the color grade, while optical effects respond directly & predictably
            float filterScale = clamp(uFilterIntensity, 0.0, 1.25);

            // 1.0 Edge-Preserving Bilateral Chroma + Luma Denoise
            if (uDenoise > 0.004) {
                vec2 edgeUv = 0.5 * texel;
                vec2 d1 = normTexel * (1.25 + 0.95 * uDenoise);
                vec2 d2 = normTexel * (2.60 + 1.40 * uDenoise);
                vec3 sN  = texture(uBaseTexture, clamp(clampedUv + vec2(0.0, d1.y), edgeUv, 1.0 - edgeUv)).rgb;
                vec3 sS  = texture(uBaseTexture, clamp(clampedUv - vec2(0.0, d1.y), edgeUv, 1.0 - edgeUv)).rgb;
                vec3 sE  = texture(uBaseTexture, clamp(clampedUv + vec2(d1.x, 0.0), edgeUv, 1.0 - edgeUv)).rgb;
                vec3 sW  = texture(uBaseTexture, clamp(clampedUv - vec2(d1.x, 0.0), edgeUv, 1.0 - edgeUv)).rgb;
                vec3 sNE = texture(uBaseTexture, clamp(clampedUv + vec2(d2.x, d2.y) * 0.707, edgeUv, 1.0 - edgeUv)).rgb;
                vec3 sNW = texture(uBaseTexture, clamp(clampedUv + vec2(-d2.x, d2.y) * 0.707, edgeUv, 1.0 - edgeUv)).rgb;
                vec3 sSE = texture(uBaseTexture, clamp(clampedUv + vec2(d2.x, -d2.y) * 0.707, edgeUv, 1.0 - edgeUv)).rgb;
                vec3 sSW = texture(uBaseTexture, clamp(clampedUv + vec2(-d2.x, -d2.y) * 0.707, edgeUv, 1.0 - edgeUv)).rgb;

                float y0 = dot(baseColor, vec3(0.2126, 0.7152, 0.0722));
                vec3 c0 = baseColor - vec3(y0);
                float invSigmaLuma = 1.0 / max(0.015, 0.055 * (0.45 + 0.85 * uDenoise));
                float invSigmaChroma = 1.0 / max(0.025, 0.14 * (0.55 + 0.90 * uDenoise));

                float ySum = y0;
                float yWTotal = 1.0;
                vec3 cSum = c0 * 0.65;
                float cWTotal = 0.65;

                vec3 taps[8] = vec3[](sN, sS, sE, sW, sNE, sNW, sSE, sSW);
                float spatialW[8] = float[](0.90, 0.90, 0.90, 0.90, 0.62, 0.62, 0.62, 0.62);
                for (int k = 0; k < 8; k++) {
                    vec3 tk = taps[k];
                    float yk = dot(tk, vec3(0.2126, 0.7152, 0.0722));
                    vec3 ck = tk - vec3(yk);
                    float dy = abs(yk - y0) * invSigmaLuma;
                    float dc = length(ck - c0) * invSigmaChroma;
                    float wy = exp(-dy * dy) * spatialW[k];
                    float wc = exp(-dc * dc - dy * dy * 0.22) * spatialW[k];
                    ySum += yk * wy;
                    yWTotal += wy;
                    cSum += ck * wc;
                    cWTotal += wc;
                }
                float shadowNoiseWeight = mix(0.62, 1.0, 1.0 - smoothstep(0.15, 0.78, y0));
                // Opposing taps distinguish coherent edges from small noisy residuals.
                float edge = max(length(sN - sS), length(sE - sW));
                float structure = smoothstep(.09, .35, edge);
                float finalY = mix(y0, ySum / yWTotal, clamp(uDenoise * 0.84 * shadowNoiseWeight * (1.0 - .75 * structure), 0.0, 0.92));
                vec3 finalC = mix(c0, cSum / cWTotal, clamp(uDenoise * 1.15 * (1.0 - .45 * structure), 0.0, 0.98));
                baseColor = clamp(vec3(finalY) + finalC, vec3(0.0), vec3(1.0));
            }

            // 1.0b Physically Accurate Analog Magnetic Tape Digitization (VHS / Betacam SP)
            // Scaled relative to frame UV width so phone preview and 4K export match 1:1.
            // Strictly gated: zero texture reads and zero math when VHS params are 0.0 (all existing presets untouched).
            if (uVhsSignal.x > 0.001 || uVhsSignal.y > 0.001 || uVhsSignal.z > 0.001) {
                float vhsSmear = clamp(uVhsSignal.x, 0.0, 1.0);
                float vhsSharp = clamp(uVhsSignal.y, 0.0, 1.0);
                float vhsJitter = clamp(uVhsSignal.z, 0.0, 1.0);

                vec2 vhsFrameUv = uprightUv;
                vec3 vhsCenter = baseColor;

                // (1) Stochastic Per-Line TBC Micro-Jitter & 480i Interlaced Field Softness (No periodic sine wave)
                if (vhsJitter > 0.001) {
                    float tvLines = 480.0;
                    float lineIdx = floor(uprightUv.y * tvLines);
                    float fieldParity = mod(lineIdx, 2.0) * 2.0 - 1.0;

                    // Independent per-line micro-tremor + occasional 2-3 line tracking hiccups + aperiodic tension drift
                    float microLine = (hash12(vec2(lineIdx, uSeed * 3.71 + 11.3)) - 0.5) * 2.0;
                    float clusterLine = (hash12(vec2(floor(lineIdx * 0.34), uSeed * 7.13 + 29.7)) - 0.5) * 1.35;
                    float aperiodicDrift = (organicGrainCluster(vec2(uprightUv.y * 6.5, uSeed * 1.37), uSeed + 17.3) - 0.5) * 1.10;

                    // Sparse individual scanline sync twitches (~7% of lines) rather than a uniform wave across the frame
                    float twitchGate = smoothstep(0.925, 0.996, hash12(vec2(lineIdx + 173.0, uSeed * 5.29 + 41.1)));
                    float lineTwitch = twitchGate * (hash12(vec2(lineIdx + 59.0, uSeed * 9.17)) - 0.5) * 3.4;

                    // Authentic narrow VHS head-switching instability restricted to the very bottom ~2.8% edge on worn tape
                    float headSwitchEdge = smoothstep(0.972, 0.998, uprightUv.y) * smoothstep(0.28, 0.95, vhsJitter);
                    float headSwitchKick = headSwitchEdge * (hash12(vec2(lineIdx + 211.0, uSeed * 2.41)) - 0.35) * 2.6;

                    float jitterNorm = clamp(microLine * 0.48 + clusterLine * 0.32 + aperiodicDrift * 0.28 + lineTwitch + headSwitchKick, -2.8, 2.8);
                    float jitterUvWidth = mix(0.00035, 0.00245, vhsJitter * (0.55 + 0.45 * vhsJitter)) * smoothstep(0.0, 0.06, vhsJitter);
                    float fieldWeave = fieldParity * 0.18 * jitterUvWidth;

                    vhsFrameUv = clamp(
                        uprightUv + vec2(jitterNorm * jitterUvWidth + fieldWeave, 0.0),
                        vec2(0.001),
                        vec2(0.999)
                    );
                    vec3 jitterSample = texture(uBaseTexture, uprightToTightSourceUv(vhsFrameUv)).rgb;

                    // Organic 480i/576i interlaced field vertical softening (no synthetic dark stripes)
                    float fieldStepY = mix(0.00075, 0.00165, vhsJitter);
                    vec3 fieldUp = texture(uBaseTexture, uprightToTightSourceUv(vhsFrameUv + vec2(0.0, fieldStepY))).rgb;
                    vec3 fieldDn = texture(uBaseTexture, uprightToTightSourceUv(vhsFrameUv - vec2(0.0, fieldStepY))).rgb;
                    float interlaceBlend = (0.14 + 0.22 * vhsJitter) * (0.84 + 0.16 * (0.5 + 0.5 * fieldParity));
                    vhsCenter = mix(jitterSample, (fieldUp + fieldDn) * 0.5, interlaceBlend);
                }

                // (2) BT.601 YUV Split: Natural ~240 TVL Horizontal Luma Softness + Contrast-Gated Analog VCR Ringing
                vec3 yuvCenter = rgbToYuv(vhsCenter);
                float vhsY = yuvCenter.x;

                // Soften fine digital micro-detail horizontally to emulate analog tape bandwidth (~240 TVL VHS / ~340 TVL Betacam)
                float lumaSoftDrive = clamp(vhsSmear * 0.72 + vhsJitter * 0.28, 0.0, 1.0);
                float lumaSoftMix = clamp(vhsSmear * 0.66 + vhsJitter * 0.22, 0.0, 0.84);
                if (lumaSoftMix > 0.01) {
                    float bwStep = mix(0.0009, 0.0023, lumaSoftDrive);
                    float yB1 = dot(texture(uBaseTexture, uprightToTightSourceUv(vhsFrameUv - vec2(bwStep, 0.0))).rgb, vec3(0.2990, 0.5870, 0.1140));
                    float yB2 = dot(texture(uBaseTexture, uprightToTightSourceUv(vhsFrameUv + vec2(bwStep, 0.0))).rgb, vec3(0.2990, 0.5870, 0.1140));
                    float yB3 = dot(texture(uBaseTexture, uprightToTightSourceUv(vhsFrameUv - vec2(bwStep * 2.0, 0.0))).rgb, vec3(0.2990, 0.5870, 0.1140));
                    float yB4 = dot(texture(uBaseTexture, uprightToTightSourceUv(vhsFrameUv + vec2(bwStep * 2.0, 0.0))).rgb, vec3(0.2990, 0.5870, 0.1140));
                    float yLowPass = vhsY * 0.30 + (yB1 + yB2) * 0.24 + (yB3 + yB4) * 0.11;
                    vhsY = mix(vhsY, yLowPass, lumaSoftMix);
                }

                // Delicate analog VCR contour ringing (light-dark halo ONLY on high-contrast edges, leaving skin & midtones smooth)
                if (vhsSharp > 0.001) {
                    float ringStep = mix(0.0017, 0.0033, vhsSharp);
                    float yL1 = dot(texture(uBaseTexture, uprightToTightSourceUv(vhsFrameUv - vec2(ringStep, 0.0))).rgb, vec3(0.2990, 0.5870, 0.1140));
                    float yR1 = dot(texture(uBaseTexture, uprightToTightSourceUv(vhsFrameUv + vec2(ringStep, 0.0))).rgb, vec3(0.2990, 0.5870, 0.1140));
                    float yL2 = dot(texture(uBaseTexture, uprightToTightSourceUv(vhsFrameUv - vec2(ringStep * 2.0, 0.0))).rgb, vec3(0.2990, 0.5870, 0.1140));

                    float edgeContrast = max(abs(vhsY - yL1), abs(yL1 - yL2));
                    float highContrastGate = smoothstep(0.075, 0.25, edgeContrast);
                    float softApertureGate = smoothstep(0.035, 0.18, edgeContrast);

                    float softAperture = clamp(vhsY - 0.5 * (yL1 + yR1), -0.14, 0.14) * softApertureGate;
                    // Asymmetric rightward bright/dark analog de-emphasis halo on strong transitions
                    float overshoot = vhsY - yL1;
                    float undershoot = yL1 - yL2;
                    float vcrRinging = clamp(overshoot * 0.54 - undershoot * 0.44, -0.18, 0.18) * highContrastGate;
                    vhsY = clamp(vhsY + softAperture * (0.16 + 0.40 * vhsSharp) + vcrRinging * (0.20 + 0.58 * vhsSharp), 0.0, 1.0);
                }

                // (3) Smooth Exponential YUV Chroma Bleed (U/V causal analog RC tail flowing right, zero 3D anaglyph steps)
                //     + Subtle Horizontal CCD Highlight Comet Tail
                vec2 vhsUV = yuvCenter.yz;
                vec3 ccdCometTail = vec3(0.0);
                float cometWeightSum = 0.0;
                if (vhsSmear > 0.001) {
                    float smearGate = smoothstep(0.0, 0.06, vhsSmear);
                    float chromaTrailUv = mix(0.0065, 0.0265, vhsSmear) * smearGate;
                    float decayBase = mix(4.4, 2.35, vhsSmear);
                    float lineDelayY = mix(0.00055, 0.00135, vhsSmear);

                    // Dense non-uniform offsets concentrated near 0.0 so the chroma edge melts smoothly without stepping
                    float tapU[12] = float[](-0.07, 0.00, 0.04, 0.09, 0.15, 0.23, 0.33, 0.45, 0.59, 0.75, 0.93, 1.14);

                    float uAccum = 0.0;
                    float vAccum = 0.0;
                    float uWSum = 0.0;
                    float vWSum = 0.0;

                    for (int t = 0; t < 12; t++) {
                        float uPos = tapU[t];
                        // Subtle 1H glass delay-line vertical chroma averaging on alternating taps
                        float yJitter = (mod(float(t), 2.0) > 0.5) ? lineDelayY : -lineDelayY * 0.5;
                        vec2 cUv = uprightToTightSourceUv(vhsFrameUv - vec2(uPos * chromaTrailUv, yJitter * smoothstep(0.0, 0.20, abs(uPos))));
                        vec3 cRgb = texture(uBaseTexture, cUv).rgb;
                        vec3 cYuv = rgbToYuv(cRgb);

                        float wU = (uPos < 0.0)
                            ? exp(-22.0 * uPos * uPos) * 0.36
                            : exp(-decayBase * 1.06 * uPos);
                        // V-channel (red/magenta) bleeds slightly farther right on real analog VHS decks
                        float wV = (uPos < 0.0)
                            ? exp(-22.0 * uPos * uPos) * 0.34
                            : exp(-decayBase * 0.84 * uPos);

                        // Saturated vivid pigments bleed slightly more prominently into adjacent lower-chroma areas
                        float satBoost = 1.0 + 0.55 * clamp(length(cYuv.yz) * 2.2, 0.0, 1.0) * smoothstep(0.14, 0.78, cYuv.x);
                        uAccum += cYuv.y * (wU * satBoost);
                        vAccum += cYuv.z * (wV * satBoost);
                        uWSum += wU * satBoost;
                        vWSum += wV * satBoost;

                        // Smooth exponential CCD horizontal comet tail trailing right off specular highlights
                        if (uPos > 0.01) {
                            float hiPeak = smoothstep(0.76, 0.99, cYuv.x);
                            float wComet = exp(-uPos * 3.35) * smoothstep(0.0, 0.09, uPos);
                            ccdCometTail += cRgb * (hiPeak * wComet);
                            cometWeightSum += wComet;
                        }
                    }

                    vec2 uvSmeared = vec2(uAccum / max(uWSum, 1e-4), vAccum / max(vWSum, 1e-4));
                    float chromaMix = clamp(0.62 + 0.38 * vhsSmear, 0.0, 1.0);
                    vhsUV = mix(vhsUV, uvSmeared, chromaMix);
                }

                vec3 vhsRgb = clamp(yuvToRgb(vec3(vhsY, vhsUV)), vec3(0.0), vec3(1.0));
                if (cometWeightSum > 0.001) {
                    vec3 cometNorm = ccdCometTail / cometWeightSum;
                    float cometStrength = (0.14 + 0.32 * clamp(uVhsTape.y, 0.0, 1.0)) * (0.38 + 0.62 * vhsSmear);
                    vec3 cometAdd = clamp(cometNorm * cometStrength, vec3(0.0), vec3(0.38));
                    vhsRgb = 1.0 - (1.0 - vhsRgb) * (1.0 - cometAdd);
                }
                baseColor = clamp(vhsRgb, vec3(0.0), vec3(1.0));
            }

            // 1.1 Lateral Contrast-Edge Chromatic Aberration (Calibrated so 100% gives crisp optical fringe without tearing)
            float effCA = clamp(uChromaticAberration, 0.0, 1.0);
            if (effCA > 0.001) {
                vec3 nLeft = texture(uBaseTexture, uprightToTightSourceUv(stage1FrameUv - vec2(frameNormTexel.x * 2.0, 0.0))).rgb;
                vec3 nRight = texture(uBaseTexture, uprightToTightSourceUv(stage1FrameUv + vec2(frameNormTexel.x * 2.0, 0.0))).rgb;
                vec3 nUp = texture(uBaseTexture, uprightToTightSourceUv(stage1FrameUv - vec2(0.0, frameNormTexel.y * 2.0))).rgb;
                vec3 nDown = texture(uBaseTexture, uprightToTightSourceUv(stage1FrameUv + vec2(0.0, frameNormTexel.y * 2.0))).rgb;
                float edgeGrad = length(nRight - nLeft) + length(nDown - nUp);
                float edgeBoost = mix(0.55, 1.65, smoothstep(0.04, 0.45, edgeGrad));

                vec2 caShift = (uprightCenterVec + vec2(0.12, -0.07)) * (effCA * 0.011 * edgeBoost);
                float rCh = texture(uBaseTexture, uprightToTightSourceUv(stage1FrameUv + caShift)).r;
                float gCh = texture(uBaseTexture, uprightToTightSourceUv(stage1FrameUv + caShift * 0.30)).g;
                float bCh = texture(uBaseTexture, uprightToTightSourceUv(stage1FrameUv - caShift * 1.05)).b;
                vec3 caDelta = vec3(rCh, gCh, bCh) - rawOriginalColor;
                vec3 caComposed = clamp(baseColor + caDelta, vec3(0.0), vec3(1.0));
                baseColor = mix(baseColor, caComposed, clamp(effCA * 0.92, 0.0, 1.0));
            }

            // 1.2 Vintage Helios 44-2 Swirl Bokeh (Protects central subject while swirling peripheral bokeh)
            float effHelios = clamp(uHeliosSwirl, 0.0, 1.0);
            if (effHelios > 0.002) {
                float swirlMask = smoothstep(0.16, 0.68, uprightRadialDist);
                float angleStep = swirlMask * effHelios * 0.072;
                vec2 rel = stage1FrameUv - vec2(0.5);
                vec3 priorHeliosDelta = baseColor - rawOriginalColor;
                vec3 swirlAcc = baseColor * 0.24;
                vec3 comaPeak = vec3(0.0);
                for (int i = 1; i <= 3; i++) {
                    float a = angleStep * float(i) * 0.38;
                    float cs = cos(a);
                    float sn = sin(a);
                    vec2 rotPos = vec2(rel.x * cs - rel.y * sn, rel.x * sn + rel.y * cs) + vec2(0.5);
                    vec2 rotNeg = vec2(rel.x * cs + rel.y * sn, -rel.x * sn + rel.y * cs) + vec2(0.5);
                    vec3 sPos = texture(uBaseTexture, uprightToSafeSourceUv(rotPos)).rgb;
                    vec3 sNeg = texture(uBaseTexture, uprightToSafeSourceUv(rotNeg)).rgb;
                    swirlAcc += (sPos + sNeg) * 0.1266;
                    comaPeak = max(comaPeak, max(sPos, sNeg));
                }
                vec3 comaBlend = mix(swirlAcc, max(swirlAcc, comaPeak * vec3(1.03, 0.99, 0.95)), 0.26 * swirlMask);
                comaBlend = clamp(comaBlend + priorHeliosDelta * 0.62, vec3(0.0), vec3(1.0));
                baseColor = mix(baseColor, comaBlend, swirlMask * min(0.92, effHelios * 0.92));
            }

            // 1.3 Radial Motion / Zoom-Burst Smear (Smooth peripheral zoom-burst with clear center)
            float effLomo = clamp(uLomoAstigmatism, 0.0, 1.0);
            if (effLomo > 0.002) {
                float edgeMask = smoothstep(0.12, 0.66, uprightRadialDist);
                vec2 radDir = uprightCenterVec * (effLomo * 0.068 * edgeMask);
                vec3 priorLomoDelta = baseColor - rawOriginalColor;
                vec3 zoomAcc = baseColor * 0.22;
                vec3 zoomPeak = baseColor;
                float zW[4] = float[](0.25, 0.21, 0.18, 0.14);
                for (int i = 1; i <= 4; i++) {
                    float fi = float(i) / 4.0;
                    vec2 zUv = uprightToSafeSourceUv(stage1FrameUv - radDir * fi);
                    vec3 zTap = texture(uBaseTexture, zUv).rgb;
                    vec3 zTint = mix(vec3(1.05, 0.97, 1.03), vec3(0.92, 1.04, 1.08), fi);
                    zoomAcc += zTap * zTint * zW[i - 1];
                    zoomPeak = max(zoomPeak, zTap);
                }
                vec3 zoomBlend = mix(zoomAcc, max(zoomAcc, zoomPeak * 0.96), 0.32 * edgeMask);
                zoomBlend = clamp(zoomBlend + priorLomoDelta * 0.62, vec3(0.0), vec3(1.0));
                baseColor = mix(baseColor, zoomBlend, edgeMask * min(0.92, effLomo * 0.92));
            }
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_2A = """
            // 1.4 Directional Optical Motion Blur / Slow-Shutter Smear (Preserves core subject structure at 100%)
            float effTrail = clamp(uShutterTrail, 0.0, 1.0);
            if (effTrail > 0.002) {
                vec3 trailAcc = baseColor * 0.16;
                vec3 lightStreak = vec3(0.0);
                float tWeights[7] = float[](0.22, 0.18, 0.15, 0.12, 0.09, 0.05, 0.03);
                for (int i = 1; i <= 7; i++) {
                    float fi = float(i) / 7.0;
                    float sweep = fi * effTrail * 0.052;
                    vec2 offsetUv = vec2(-sweep, sin(fi * 3.14159) * sweep * 0.22 - sweep * 0.10);
                    vec2 samplePos = uprightToSafeSourceUv(stage1FrameUv + offsetUv);

                    vec3 sharpTap = texture(uBaseTexture, samplePos).rgb;
                    vec3 glowTap = texture(uBloomHalfTexture, samplePos).rgb;
                    vec3 tapCol = mix(sharpTap, max(sharpTap, glowTap * 1.12), 0.40);
                    float tapLuma = dot(tapCol, vec3(0.2126, 0.7152, 0.0722));
                    float highlightGate = smoothstep(0.22, 0.82, tapLuma);

                    vec3 smearTint = mix(vec3(1.08, 1.03, 0.86), vec3(1.02, 0.88, 1.08), fi);
                    trailAcc += sharpTap * tWeights[i - 1];
                    lightStreak += tapCol * smearTint * (0.38 + 0.82 * highlightGate) * tWeights[i - 1];
                }
                vec3 motionSmear = mix(baseColor, trailAcc, clamp(effTrail * 0.44, 0.0, 0.56));
                vec3 screenTrail = 1.0 - (1.0 - motionSmear) * (1.0 - clamp(lightStreak * effTrail * 0.85, vec3(0.0), vec3(0.78)));
                baseColor = mix(baseColor, screenTrail, clamp(effTrail * 0.88, 0.0, 0.90));
            }

            // 1.4b Heavy Soft-Focus / Vaseline Lens Optical Melt (Strictly gated: uDreamOptics.x > 0.002; zero cost otherwise)
            // Emulates vintage soft-focus / petroleum-jelly lens edge diffusion with creamy highlight melt & gentle micro-contrast drop.
            if (uDreamOptics.x > 0.002) {
                float sfAmt = clamp(uDreamOptics.x, 0.0, 1.0);
                float sfRadMask = smoothstep(0.08, 0.78, uprightRadialDist);
                float sfStep = mix(2.4, 7.6, sfRadMask) * (0.48 + 0.72 * sfAmt);
                vec2 sfDelta = frameNormTexel * sfStep;
                vec3 priorSfDelta = baseColor - rawOriginalColor;

                vec3 sfAcc = baseColor * 0.20;
                vec3 sfPeak = baseColor;
                vec2 sfDirs[8] = vec2[](
                    vec2( 1.0,  0.0), vec2(-1.0,  0.0),
                    vec2( 0.0,  1.0), vec2( 0.0, -1.0),
                    vec2( 0.707,  0.707), vec2(-0.707,  0.707),
                    vec2( 0.707, -0.707), vec2(-0.707, -0.707)
                );
                for (int i = 0; i < 8; i++) {
                    float ringMul = (i < 4) ? 0.68 : 1.18;
                    vec2 tapUv = uprightToSafeSourceUv(stage1FrameUv + sfDirs[i] * sfDelta * ringMul);
                    vec3 tapC = texture(uBaseTexture, tapUv).rgb;
                    sfAcc += tapC * 0.10;
                    sfPeak = max(sfPeak, tapC);
                }
                // Preserve luminous highlight energy inside the soft-focus optical veil
                float sfPeakLum = dot(sfPeak, vec3(0.2126, 0.7152, 0.0722));
                vec3 sfMelt = mix(sfAcc, max(sfAcc, sfPeak * 0.96), 0.34 * smoothstep(0.32, 0.88, sfPeakLum));
                sfMelt = clamp(sfMelt + priorSfDelta * 0.55, vec3(0.0), vec3(1.0));
                float sfBlend = clamp(sfAmt * (0.28 + 0.44 * sfRadMask), 0.0, 0.76);
                baseColor = mix(baseColor, sfMelt, sfBlend);
            }

            // 1.4c Step-Printing Ghosting / Subtle Motion Smear (Strictly gated: uDreamOptics.y > 0.002; zero cost otherwise)
            // Emulates 90s Hong Kong cinema 12fps->24fps optical step-printing double-contour ghosting.
            if (uDreamOptics.y > 0.002) {
                float ghAmt = clamp(uDreamOptics.y, 0.0, 1.0);
                vec2 ghVec = vec2(0.0135, -0.0042) * (0.52 + 0.68 * ghAmt);
                vec3 ghTap1 = texture(uBaseTexture, uprightToSafeSourceUv(stage1FrameUv + ghVec)).rgb;
                vec3 ghTap2 = texture(uBaseTexture, uprightToSafeSourceUv(stage1FrameUv + ghVec * 1.85)).rgb;
                vec3 ghTapBack = texture(uBaseTexture, uprightToSafeSourceUv(stage1FrameUv - ghVec * 0.48)).rgb;

                // Subtle warm-amber / cool-jade exposure lag between ghost frames
                vec3 ghComposite = ghTap1 * vec3(1.06, 0.99, 0.90) * 0.56
                                 + ghTap2 * vec3(1.10, 0.94, 0.84) * 0.24
                                 + ghTapBack * vec3(0.92, 1.04, 0.98) * 0.20;

                float ghEdge = length(ghTap1 - baseColor);
                float ghLum = dot(ghComposite, vec3(0.2126, 0.7152, 0.0722));
                float ghSilhouetteMask = clamp(smoothstep(0.03, 0.24, ghEdge) * 0.78 + smoothstep(0.36, 0.86, ghLum) * 0.55, 0.0, 1.0);
                vec3 ghScreen = 1.0 - (1.0 - baseColor) * (1.0 - clamp(ghComposite * (ghAmt * 0.42 * smoothstep(0.24, 0.82, ghLum)), vec3(0.0), vec3(0.45)));
                vec3 ghMixed = mix(baseColor, mix(ghComposite, ghScreen, 0.46), clamp(ghAmt * (0.16 + 0.30 * ghSilhouetteMask), 0.0, 0.48));
                baseColor = clamp(ghMixed, vec3(0.0), vec3(1.0));
            }

            // 1.4d Dreamy Film & Architectural Textured Glass 2.0 (uDreamLensA.x > 0.002)
            // pattern 0 = Legacy Sandblast 20-tap Vogel-Spiral (100% bit-identical to original)
            // pattern 1 = Fluted / Reeded Glass, pattern 2 = Architectural Glass Block, pattern 3 = Crystalline Frost Rime
            if (uDreamLensA.x > 0.002) {
                float frostAmt = clamp(uDreamLensA.x, 0.0, 1.0);
                float aspectRatio = frameAspect;
                vec2 frostSpace = vec2(stage1FrameUv.x * aspectRatio, stage1FrameUv.y);
                vec3 priorGlassDelta = baseColor - rawOriginalColor;
                int fgPattern = int(floor(uFrostedGlassExt.x + 0.5));

                if (fgPattern == 0) {
                    // Smooth 2-octave etched glass thickness wave (zero digital sparkle/pixelation)
                    float gWaveA = organicGrainCluster(frostSpace * 9.5 + vec2(3.1, 7.4), 19.3) - 0.5;
                    float gWaveB = organicGrainCluster(frostSpace * 24.0 + vec2(11.2, 5.8), 61.7) - 0.5;
                    float gGradX = organicGrainCluster(frostSpace * 14.0 + vec2(0.18, 0.0), 43.1)
                                 - organicGrainCluster(frostSpace * 14.0 - vec2(0.18, 0.0), 43.1);
                    float gGradY = organicGrainCluster(frostSpace * 14.0 + vec2(0.0, 0.18), 43.1)
                                 - organicGrainCluster(frostSpace * 14.0 - vec2(0.0, 0.18), 43.1);

                    // Gentle optical depth gradient: center silhouette breathes slightly closer to the glass, edges melt deeper
                    float edgeSoftBoost = 0.72 + 0.52 * smoothstep(0.08, 0.76, uprightRadialDist);
                    vec2 glassBend = vec2(gGradX + gWaveA * 0.25, gGradY + gWaveB * 0.25)
                                   * (0.0022 + 0.0058 * frostAmt) * edgeSoftBoost;
                    vec2 frostCenter = clamp(stage1FrameUv + glassBend, vec2(0.002), vec2(0.998));

                    // Aspect-corrected 20-tap Vogel spiral bokeh disc rotated per pixel by Interleaved Gradient Noise (IGN)
                    float ignFrost = ignNoise((gl_FragCoord.xy + uTileOrigin) + vec2(uSeed * 17.3, 11.7));
                    float baseAngle = ignFrost * 6.2831853;
                    float maxRadiusUv = (0.0045 + 0.0195 * pow(frostAmt, 0.90)) * edgeSoftBoost;
                    vec2 aspectScale = vec2(1.0 / max(0.55, aspectRatio), 1.0);

                    vec3 linSum = vec3(0.0);
                    float wSum = 0.0;
                    vec3 linTight = pow(max(texture(uBaseTexture, uprightToSafeSourceUv(frostCenter)).rgb, vec3(0.0)), vec3(2.2));

                    for (int i = 0; i < 20; i++) {
                        float fi = float(i);
                        float r = sqrt((fi + 0.5) / 20.0);
                        float theta = fi * 2.39996323 + baseAngle;
                        vec2 diskDir = vec2(cos(theta), sin(theta)) * (r * maxRadiusUv) * aspectScale;
                        vec2 tapUv = uprightToSafeSourceUv(frostCenter + diskDir);

                        vec2 tapUvR = uprightToSafeSourceUv(frostCenter + diskDir * 1.06);
                        vec2 tapUvB = uprightToSafeSourceUv(frostCenter + diskDir * 0.94);
                        vec3 tapCol = vec3(
                            texture(uBaseTexture, tapUvR).r,
                            texture(uBaseTexture, tapUv).g,
                            texture(uBaseTexture, tapUvB).b
                        );
                        vec3 tapLin = pow(max(tapCol, vec3(0.0)), vec3(2.2));
                        float tapLuma = dot(tapLin, vec3(0.2126, 0.7152, 0.0722));

                        float psfW = exp(-r * r * 1.65) * (1.0 + 0.55 * tapLuma * frostAmt);
                        linSum += tapLin * psfW;
                        wSum += psfW;
                    }

                    vec3 diffusedLin = linSum / max(wSum, 1e-4);
                    float coreKeep = mix(0.26, 0.07, frostAmt) * (1.0 - 0.55 * smoothstep(0.10, 0.72, uprightRadialDist));
                    vec3 glassLin = mix(diffusedLin, linTight, coreKeep);
                    vec3 frostedCol = pow(max(glassLin, vec3(0.0)), vec3(1.0 / 2.2));

                    float satinMicro = (organicGrainCluster(frostSpace * 96.0 + vec2(4.7, 9.1), 83.2) - 0.5) * 0.016 * frostAmt;
                    float frostedLuma = dot(frostedCol, vec3(0.2126, 0.7152, 0.0722));
                    vec3 glassVeilFloor = vec3(0.024, 0.021, 0.020) * (frostAmt * (0.45 + 0.55 * edgeSoftBoost)) * (1.0 - smoothstep(0.0, 0.58, frostedLuma));
                    frostedCol = clamp(frostedCol + glassVeilFloor + vec3(satinMicro * (0.45 + 0.55 * frostedLuma)) + priorGlassDelta * 0.45, vec3(0.0), vec3(1.0));

                    stage1FrameUv = mix(stage1FrameUv, frostCenter, clamp(frostAmt * 0.85, 0.0, 0.85));
                    stage1Uv = uprightToSafeSourceUv(stage1FrameUv);
                    baseColor = mix(baseColor, frostedCol, clamp(0.18 + frostAmt * 0.80, 0.0, 0.96));
                } else {
                    float fgScale = clamp(uFrostedGlassExt.y, 0.05, 1.05);
                    float fgAng = uFrostedGlassExt.z;
                    float fgC = cos(fgAng);
                    float fgS = sin(fgAng);
                    vec2 fgCentered = frostSpace - vec2(0.5 * aspectRatio, 0.5);
                    vec2 fgRot = vec2(fgCentered.x * fgC - fgCentered.y * fgS, fgCentered.x * fgS + fgCentered.y * fgC);
                    vec2 fgAxisX = vec2(fgC / max(0.55, aspectRatio), fgS);
                    vec2 fgAxisY = vec2(-fgS / max(0.55, aspectRatio), fgC);
                    vec2 aspectScale = vec2(1.0 / max(0.55, aspectRatio), 1.0);
                    float ignGlass = ignNoise((gl_FragCoord.xy + uTileOrigin) + vec2(uSeed * 19.1, 7.3));

                    if (fgPattern == 1) {
                        // Pattern 1: Fluted / Reeded Architectural Glass (Cylindrical lens ribs + dispersion + Fresnel ridge glint)
                        float ribFreq = mix(52.0, 11.0, fgScale);
                        float ribPhase = fract(fgRot.x * ribFreq) - 0.5;
                        float ribSlope = sin(ribPhase * 3.14159265) * 0.78 + ribPhase * 0.65;
                        float ribWave = (organicGrainCluster(fgRot * vec2(ribFreq * 0.45, 5.5), 31.7) - 0.5) * 0.14;
                        float refractMag = (0.0085 + 0.028 * frostAmt) * (0.65 + 0.55 * fgScale);
                        vec2 baseRefrUv = stage1FrameUv + fgAxisX * ((ribSlope + ribWave) * refractMag);

                        // 9-tap anisotropic soft diffusion (stronger along flute axis, subtle across rib)
                        vec3 linSum = vec3(0.0);
                        float wSum = 0.0;
                        float blurAlong = (0.0022 + 0.0095 * frostAmt);
                        float blurAcross = (0.0012 + 0.0046 * frostAmt);
                        for (int i = -4; i <= 4; i++) {
                            float fi = (float(i) + (ignGlass - 0.5) * 0.65) / 4.0;
                            vec2 tapOff = fgAxisY * (fi * blurAlong) + fgAxisX * (fi * 0.35 * blurAcross);
                            vec2 dispOff = fgAxisX * (ribSlope * refractMag * 0.11);
                            vec2 uvGFrame = baseRefrUv + tapOff;
                            vec2 uvG = uprightToSafeSourceUv(uvGFrame);
                            vec2 uvR = uprightToSafeSourceUv(uvGFrame + dispOff);
                            vec2 uvB = uprightToSafeSourceUv(uvGFrame - dispOff);
                            vec3 sTap = vec3(
                                texture(uBaseTexture, uvR).r,
                                texture(uBaseTexture, uvG).g,
                                texture(uBaseTexture, uvB).b
                            );
                            float w = exp(-fi * fi * 2.1);
                            linSum += pow(max(sTap, vec3(0.0)), vec3(2.2)) * w;
                            wSum += w;
                        }
                        vec3 flutedCol = pow(max(linSum / max(wSum, 1e-4), vec3(0.0)), vec3(1.0 / 2.2));
                        float ribEdge = pow(smoothstep(0.32, 0.50, abs(ribPhase)), 1.6);
                        float ribCrest = pow(max(0.0, 1.0 - abs(ribPhase * 2.0)), 3.2);
                        float flutedLuma = dot(flutedCol, vec3(0.2126, 0.7152, 0.0722));
                        // Crisp glass specular ridge catchlight + subtle vertical shadow trough at flute seams
                        flutedCol *= (1.0 - ribEdge * 0.11 * frostAmt);
                        flutedCol += vec3(0.96, 0.98, 1.00) * (ribCrest * 0.055 * frostAmt * (0.35 + 0.65 * flutedLuma));
                        flutedCol += vec3(0.92, 0.96, 1.00) * (ribEdge * 0.032 * frostAmt * flutedLuma);
                        flutedCol += priorGlassDelta * 0.45;
                        stage1FrameUv = clamp(mix(stage1FrameUv, baseRefrUv, clamp(frostAmt * 0.85, 0.0, 0.85)), vec2(0.002), vec2(0.998));
                        stage1Uv = uprightToSafeSourceUv(stage1FrameUv);
                        baseColor = mix(baseColor, clamp(flutedCol, vec3(0.0), vec3(1.0)), clamp(0.24 + frostAmt * 0.74, 0.0, 0.96));
                    } else if (fgPattern == 2) {
                        // Pattern 2: Architectural Glass Block (2D pillow-lens square glass tiles + beveled seam sheen)
                        float blockFreq = mix(15.5, 4.0, fgScale);
                        vec2 cellPos = fgRot * blockFreq;
                        vec2 cellId = floor(cellPos);
                        vec2 cellP = fract(cellPos) - 0.5;
                        float cellSeed = hash12(cellId + vec2(17.3, 41.9));
                        vec2 moldedRipple = vec2(
                            sin(cellP.y * 6.28318 + cellSeed * 6.28),
                            cos(cellP.x * 6.28318 + cellSeed * 4.71)
                        ) * 0.16;
                        vec2 pillowSlope = sin(cellP * 3.14159265) * 0.74 + moldedRipple;
                        float blockMag = (0.010 + 0.030 * frostAmt) * (0.65 + 0.50 * fgScale);
                        vec2 blockRefrUv = stage1FrameUv + (fgAxisX * pillowSlope.x + fgAxisY * pillowSlope.y) * blockMag;

                        // 10-tap Vogel disc soft interior cast-glass diffusion
                        vec3 linSum = vec3(0.0);
                        float wSum = 0.0;
                        float discRad = 0.0028 + 0.0115 * frostAmt;
                        float baseRot = ignGlass * 6.2831853;
                        for (int i = 0; i < 10; i++) {
                            float fi = float(i);
                            float r = sqrt((fi + 0.5) / 10.0);
                            float th = fi * 2.39996323 + baseRot;
                            vec2 off = vec2(cos(th), sin(th)) * (r * discRad) * aspectScale;
                            vec2 disp = (fgAxisX * pillowSlope.x + fgAxisY * pillowSlope.y) * (blockMag * 0.095);
                            vec2 uvGFrame = blockRefrUv + off;
                            vec2 uvG = uprightToSafeSourceUv(uvGFrame);
                            vec2 uvR = uprightToSafeSourceUv(uvGFrame + disp);
                            vec2 uvB = uprightToSafeSourceUv(uvGFrame - disp);
                            vec3 sTap = vec3(
                                texture(uBaseTexture, uvR).r,
                                texture(uBaseTexture, uvG).g,
                                texture(uBaseTexture, uvB).b
                            );
                            float w = exp(-r * r * 1.8);
                            linSum += pow(max(sTap, vec3(0.0)), vec3(2.2)) * w;
                            wSum += w;
                        }
                        vec3 blockCol = pow(max(linSum / max(wSum, 1e-4), vec3(0.0)), vec3(1.0 / 2.2));
                        float seamDist = max(abs(cellP.x), abs(cellP.y));
                        float bevelBand = smoothstep(0.36, 0.46, seamDist) * (1.0 - smoothstep(0.46, 0.50, seamDist));
                        float groutSeam = smoothstep(0.465, 0.50, seamDist);
                        float blockLuma = dot(blockCol, vec3(0.2126, 0.7152, 0.0722));
                        // Subtle architectural soda-lime glass tint + beveled internal reflection & mortar edge
                        blockCol *= mix(vec3(1.0), vec3(0.955, 1.005, 0.995), frostAmt * 0.45);
                        blockCol += vec3(0.90, 0.98, 0.97) * (bevelBand * 0.12 * frostAmt * (0.35 + 0.65 * blockLuma));
                        blockCol = mix(blockCol, mix(blockCol * 0.78, vec3(0.82, 0.88, 0.88), 0.28), groutSeam * 0.52 * frostAmt);
                        blockCol += priorGlassDelta * 0.45;
                        stage1FrameUv = clamp(mix(stage1FrameUv, blockRefrUv, clamp(frostAmt * 0.85, 0.0, 0.85)), vec2(0.002), vec2(0.998));
                        stage1Uv = uprightToSafeSourceUv(stage1FrameUv);
                        baseColor = mix(baseColor, clamp(blockCol, vec3(0.0), vec3(1.0)), clamp(0.24 + frostAmt * 0.74, 0.0, 0.96));
                    } else {
                        // Pattern 3: Crystalline Frost Rime («Иней» — anisotropic ice micro-facets + cool silver-cyan glint)
                        float crystFreq = mix(46.0, 14.0, fgScale);
                        vec2 cPosA = fgRot * vec2(crystFreq, crystFreq * 0.58);
                        vec2 cPosB = vec2(fgRot.x * 0.5 - fgRot.y * 0.866, fgRot.x * 0.866 + fgRot.y * 0.5) * vec2(crystFreq * 1.45, crystFreq * 0.85);
                        float fA = organicGrainCluster(cPosA, 23.7);
                        float fB = organicGrainCluster(cPosB, 71.3);
                        float fGradX = (organicGrainCluster(cPosA + vec2(0.22, 0.0), 23.7) - organicGrainCluster(cPosA - vec2(0.22, 0.0), 23.7))
                                     + 0.65 * (organicGrainCluster(cPosB + vec2(0.22, 0.0), 71.3) - organicGrainCluster(cPosB - vec2(0.22, 0.0), 71.3));
                        float fGradY = (organicGrainCluster(cPosA + vec2(0.0, 0.22), 23.7) - organicGrainCluster(cPosA - vec2(0.0, 0.22), 23.7))
                                     + 0.65 * (organicGrainCluster(cPosB + vec2(0.0, 0.22), 71.3) - organicGrainCluster(cPosB - vec2(0.0, 0.22), 71.3));
                        float edgeIceBoost = 0.64 + 0.62 * smoothstep(0.08, 0.78, uprightRadialDist);
                        vec2 iceRefrUv = clamp(stage1FrameUv + vec2(fGradX, fGradY) * (0.005 + 0.015 * frostAmt) * edgeIceBoost, vec2(0.002), vec2(0.998));

                        vec3 linSum = vec3(0.0);
                        float wSum = 0.0;
                        float iceRad = (0.0032 + 0.0135 * frostAmt) * edgeIceBoost;
                        float baseRot = ignGlass * 6.2831853;
                        for (int i = 0; i < 12; i++) {
                            float fi = float(i);
                            float r = sqrt((fi + 0.5) / 12.0);
                            float th = fi * 2.39996323 + baseRot;
                            vec2 off = vec2(cos(th), sin(th)) * (r * iceRad) * aspectScale;
                            vec2 uvG = uprightToSafeSourceUv(iceRefrUv + off);
                            vec2 uvR = uprightToSafeSourceUv(iceRefrUv + off * 1.09);
                            vec2 uvB = uprightToSafeSourceUv(iceRefrUv + off * 0.91);
                            vec3 sTap = vec3(
                                texture(uBaseTexture, uvR).r,
                                texture(uBaseTexture, uvG).g,
                                texture(uBaseTexture, uvB).b
                            );
                            float w = exp(-r * r * 1.75);
                            linSum += pow(max(sTap, vec3(0.0)), vec3(2.2)) * w;
                            wSum += w;
                        }
                        vec3 frostIceCol = pow(max(linSum / max(wSum, 1e-4), vec3(0.0)), vec3(1.0 / 2.2));
                        float ridgeSpark = pow(clamp(abs(fA - fB) * 2.2, 0.0, 1.0), 2.4);
                        float iceLuma = dot(frostIceCol, vec3(0.2126, 0.7152, 0.0722));
                        vec3 rimeTint = vec3(0.84, 0.93, 1.00);
                        frostIceCol += rimeTint * (ridgeSpark * 0.11 * frostAmt * edgeIceBoost * (0.40 + 0.60 * iceLuma));
                        frostIceCol += vec3(0.022, 0.032, 0.044) * (frostAmt * edgeIceBoost) * (1.0 - smoothstep(0.0, 0.56, iceLuma));
                        frostIceCol += priorGlassDelta * 0.45;
                        stage1FrameUv = mix(stage1FrameUv, iceRefrUv, clamp(frostAmt * 0.85, 0.0, 0.85));
                        stage1Uv = uprightToSafeSourceUv(stage1FrameUv);
                        baseColor = mix(baseColor, clamp(frostIceCol, vec3(0.0), vec3(1.0)), clamp(0.22 + frostAmt * 0.76, 0.0, 0.96));
                    }
                }
            }

            // 1.4d-2 Rainy Mist Glass Optical Condensation Blur (Strictly gated: uRainyGlass.x > 0.002; zero drops — pure soft misted pane)
            if (uRainyGlass.x > 0.002) {
                float rainAmt = clamp(uRainyGlass.x, 0.0, 1.0);
                float rainClear = clamp(uRainyGlass.y, 0.0, 1.0);
                float rAspect = frameAspect;
                vec2 rPos = vec2((uprightUv.x - 0.5) * rAspect, uprightUv.y - 0.5);
                float rDist = length(rPos * vec2(0.92, 1.02));
                // Ultra-smooth C-infinity condensation density breath (zero high-frequency noise, zero drops)
                float mistBreath = 0.50 + 0.28 * sin(rPos.x * 3.2 + rPos.y * 2.1 + 0.7)
                                 + 0.22 * cos(rPos.x * 2.1 - rPos.y * 3.4 - 0.5);
                float wipeRadius = mix(0.0, 0.52, rainClear);
                float edgeCondensation = smoothstep(wipeRadius * 0.45, wipeRadius + 0.46, rDist + (mistBreath - 0.5) * 0.14);
                float rainMask = mix(0.84 + 0.16 * mistBreath, edgeCondensation, smoothstep(0.02, 0.35, rainClear));
                float blurStrength = rainAmt * rainMask;

                if (blurStrength > 0.004) {
                    vec3 priorRainDelta = baseColor - texture(uBaseTexture, stage1Uv).rgb;
                    float ignRain = ignNoise((gl_FragCoord.xy + uTileOrigin) + vec2(uSeed * 13.7, 29.3));
                    float baseAng = ignRain * 6.2831853;
                    float maxRad = (0.0035 + 0.0175 * pow(blurStrength, 0.92));
                    vec2 aScale = vec2(1.0 / max(0.55, rAspect), 1.0);

                    vec3 rLinSum = vec3(0.0);
                    float rWSum = 0.0;
                    for (int i = 0; i < 12; i++) {
                        float fi = float(i);
                        float rad = sqrt((fi + 0.5) / 12.0);
                        float th = fi * 2.39996323 + baseAng;
                        vec2 off = vec2(cos(th), sin(th)) * (rad * maxRad) * aScale;
                        vec3 tap = texture(uBaseTexture, uprightToSafeSourceUv(stage1FrameUv + off)).rgb;
                        vec3 tapLin = pow(max(tap, vec3(0.0)), vec3(2.2));
                        float tapLum = dot(tapLin, vec3(0.2126, 0.7152, 0.0722));
                        float w = exp(-rad * rad * 1.50) * (1.0 + 0.45 * tapLum * blurStrength);
                        rLinSum += tapLin * w;
                        rWSum += w;
                    }
                    vec3 mistBlurred = clamp(pow(max(rLinSum / max(rWSum, 1e-4), vec3(0.0)), vec3(1.0 / 2.2)) + priorRainDelta * 0.55, vec3(0.0), vec3(1.0));
                    baseColor = mix(baseColor, mistBlurred, clamp(blurStrength * 0.88, 0.0, 0.92));
                }
            }

            // 1.4d-3 Liquid Glass / Chrome Lens Optical Refraction (Strictly gated: uLiquidChrome.x > 0.002; pure C-infinity smooth normals)
            if (uLiquidChrome.x > 0.002) {
                float lcAmt = clamp(uLiquidChrome.x, 0.0, 1.0);
                float lcScale = clamp(uLiquidChrome.y, 0.0, 1.0);
                float lcMetal = clamp(uLiquidChrome.z, 0.0, 1.0);
                int lcStyle = int(floor(uLiquidChrome.w + 0.5));
                float lcAspect = frameAspect;
                vec2 lcPos = vec2((uprightUv.x - 0.5) * lcAspect, uprightUv.y - 0.5);
                vec3 lcField = evalLiquidChromeField(lcPos, lcScale, lcStyle);
                vec2 lcGrad = lcField.yz;
                vec2 aScale = vec2(1.0 / max(0.55, lcAspect), 1.0);

                vec3 priorLcDelta = baseColor - texture(uBaseTexture, stage1Uv).rgb;
                float styleRefrGain = (lcStyle == 2) ? 0.030 : ((lcStyle == 3) ? 0.022 : ((lcStyle == 1) ? 0.017 : 0.024));
                float dispGain = (1.0 - lcMetal * 0.55) * ((lcStyle == 1) ? 0.14 : 0.28);
                vec2 refrBase = (-lcGrad * styleRefrGain * lcAmt) * aScale;
                vec2 refrGFrame = clamp(stage1FrameUv + refrBase, vec2(0.002), vec2(0.998));
                vec2 uvR = uprightToSafeSourceUv(stage1FrameUv + refrBase * (1.0 + dispGain));
                vec2 uvG = uprightToSafeSourceUv(refrGFrame);
                vec2 uvB = uprightToSafeSourceUv(stage1FrameUv + refrBase * (1.0 - dispGain));
                vec3 refracted = vec3(
                    texture(uBaseTexture, uvR).r,
                    texture(uBaseTexture, uvG).g,
                    texture(uBaseTexture, uvB).b
                );
                refracted = clamp(refracted + priorLcDelta * 0.52, vec3(0.0), vec3(1.0));
                float refrMask = (lcStyle == 2) ? smoothstep(0.06, 0.34, lcField.x) : 1.0;
                stage1FrameUv = mix(stage1FrameUv, refrGFrame, clamp(lcAmt * refrMask * 0.85, 0.0, 0.85));
                stage1Uv = uprightToSafeSourceUv(stage1FrameUv);
                baseColor = mix(baseColor, refracted, clamp(lcAmt * refrMask * 0.94, 0.0, 0.96));
            }

            // 1.4e Prism Edge Smear (Strictly gated: uDreamLensA.y > 0.002; zero cost otherwise)
            // Directional luminous streak ramping smoothly ONLY along one chosen frame edge while keeping the center tack-sharp.
            if (uDreamLensA.y > 0.002) {
                float pSmearAmt = clamp(uDreamLensA.y, 0.0, 1.0);
                float pAngle = uDreamLensA.z;
                float pWidth = clamp(uDreamLensA.w, 0.15, 0.75);
                vec2 pDir = vec2(cos(pAngle), sin(pAngle));
                vec2 pOrtho = vec2(-pDir.y, pDir.x);

                // Project UV onto chosen edge direction: 0 = opposite edge, 0.5 = center, 1 = active prism edge
                float edgeProj = dot(uprightUv - vec2(0.5), pDir) + 0.5;
                float zoneStart = clamp(1.0 - pWidth, 0.16, 0.90);
                float rawMask = smoothstep(zoneStart, 0.995, edgeProj);
                float edgeMask = rawMask * rawMask * (0.35 + 0.65 * rawMask);

                if (edgeMask > 0.002) {
                    vec3 smearAcc = baseColor * 0.12;
                    vec3 streakGlow = vec3(0.0);
                    float pW[8] = float[](0.18, 0.16, 0.14, 0.12, 0.10, 0.08, 0.06, 0.04);
                    float maxSpan = (0.045 + 0.115 * pSmearAmt) * edgeMask;

                    for (int i = 1; i <= 8; i++) {
                        float fi = float(i) / 8.0;
                        float dist = fi * maxSpan;
                        // Pull luminous detail outward from the sharp interior across the frosted prism border
                        vec2 baseTap = stage1FrameUv - pDir * dist + pOrtho * (sin(fi * 3.14159) * dist * 0.05);
                        vec2 uvR = uprightToSafeSourceUv(baseTap - pDir * (dist * 0.09));
                        vec2 uvG = uprightToSafeSourceUv(baseTap);
                        vec2 uvB = uprightToSafeSourceUv(baseTap + pDir * (dist * 0.09));

                        vec3 tapCol = vec3(
                            texture(uBaseTexture, uvR).r,
                            texture(uBaseTexture, uvG).g,
                            texture(uBaseTexture, uvB).b
                        );
                        float tapLum = dot(tapCol, vec3(0.2126, 0.7152, 0.0722));
                        float hiGate = smoothstep(0.24, 0.84, tapLum);
                        smearAcc += tapCol * pW[i - 1];
                        streakGlow += tapCol * (0.32 + 0.92 * hiGate) * pW[i - 1];
                    }
                    vec3 smeared = mix(baseColor, smearAcc, clamp(edgeMask * pSmearAmt * 0.86, 0.0, 0.92));
                    vec3 streakScreen = 1.0 - (1.0 - smeared) * (1.0 - clamp(streakGlow * (edgeMask * pSmearAmt * 0.72), vec3(0.0), vec3(0.76)));
                    baseColor = clamp(mix(smeared, streakScreen, 0.68), vec3(0.0), vec3(1.0));
                }
            }

            // 1.4f Fractal Echo Prism (Strictly gated: uDreamLensB.x > 0.002; zero cost otherwise)
            // Multi-facet optical glass prism filter: 3 displaced, gently scaled & rotated echoes blended via luminous Screen.
            if (uDreamLensB.x > 0.002) {
                float echoAmt = clamp(uDreamLensB.x, 0.0, 1.0);
                float spread = clamp(uDreamLensB.y, 0.15, 1.0);
                vec2 rel = stage1FrameUv - vec2(0.5);

                // Facet 1: primary close prism reflection (+5 deg, slight zoom-in, warm-gold dispersion)
                float c1 = 0.9962; float s1 = 0.0872;
                vec2 uvF1 = vec2(rel.x * c1 - rel.y * s1, rel.x * s1 + rel.y * c1) * 0.94 + vec2(0.5) + vec2(-0.105, -0.078) * spread;
                float m1 = smoothstep(0.0, 0.06, uvF1.x) * (1.0 - smoothstep(0.94, 1.0, uvF1.x)) * smoothstep(0.0, 0.06, uvF1.y) * (1.0 - smoothstep(0.94, 1.0, uvF1.y));
                vec3 f1 = texture(uBaseTexture, uprightToSafeSourceUv(uvF1)).rgb * vec3(1.08, 1.04, 0.88) * m1;

                // Facet 2: opposing glass facet (-6.5 deg, slight zoom-out, chartreuse-mint dispersion)
                float c2 = 0.9936; float s2 = -0.1132;
                vec2 uvF2 = vec2(rel.x * c2 - rel.y * s2, rel.x * s2 + rel.y * c2) * 1.05 + vec2(0.5) + vec2(0.092, 0.112) * spread;
                float m2 = smoothstep(0.0, 0.06, uvF2.x) * (1.0 - smoothstep(0.94, 1.0, uvF2.x)) * smoothstep(0.0, 0.06, uvF2.y) * (1.0 - smoothstep(0.94, 1.0, uvF2.y));
                vec3 f2 = texture(uBaseTexture, uprightToSafeSourceUv(uvF2)).rgb * vec3(0.90, 1.12, 0.94) * m2;

                // Facet 3: distant peripheral ghost facet (+10 deg, subtle cyan-rose chromatic refraction)
                float c3 = 0.9848; float s3 = 0.1736;
                vec2 uvF3 = vec2(rel.x * c3 - rel.y * s3, rel.x * s3 + rel.y * c3) * 0.89 + vec2(0.5) + vec2(-0.162, 0.068) * spread;
                float m3 = smoothstep(0.0, 0.07, uvF3.x) * (1.0 - smoothstep(0.93, 1.0, uvF3.x)) * smoothstep(0.0, 0.07, uvF3.y) * (1.0 - smoothstep(0.93, 1.0, uvF3.y));
                vec3 f3 = texture(uBaseTexture, uprightToSafeSourceUv(uvF3)).rgb * vec3(1.06, 0.96, 1.10) * m3;

                vec3 echoLayer = f1 * 0.50 + f2 * 0.34 + f3 * 0.22;
                vec3 echoScaled = clamp(echoLayer * (echoAmt * 0.72), vec3(0.0), vec3(0.84));
                vec3 echoScreen = 1.0 - (1.0 - baseColor) * (1.0 - echoScaled);
                // Preserve gentle shadow contrast while letting bright glass reflections float cleanly in Screen mode
                vec3 echoSoft = mix(baseColor, echoScreen, clamp(echoAmt * 0.88, 0.0, 0.92));
                baseColor = clamp(mix(echoSoft, mix(baseColor, echoLayer, 0.32), echoAmt * 0.24), vec3(0.0), vec3(1.0));
            }

            // 1.4g Painterly Analog Slow Shutter / ICM Motion Integral (Strictly gated: uDreamLensB.z > 0.002; zero cost otherwise)
            // 24-sample IGN-jittered linear-light exposure integral along an organic curved hand-pan + subtle rotational arc.
            // Eliminates stepped ghosting, preserves velvety shadow depth, and lets vivid petals & highlights brush silky trails.
            if (uDreamLensB.z > 0.002) {
                float icmAmt = clamp(uDreamLensB.z, 0.0, 1.0);
                float icmAng = uDreamLensB.w;
                float aspectRatio = frameAspect;
                vec2 aspectScale = vec2(1.0 / max(0.55, aspectRatio), 1.0);
                vec2 icmDir = vec2(cos(icmAng), sin(icmAng)) * aspectScale;
                vec2 icmOrtho = vec2(-sin(icmAng), cos(icmAng)) * aspectScale;

                float ignIcm = ignNoise((gl_FragCoord.xy + uTileOrigin) + vec2(37.1, uSeed * 13.9));
                float totalSpan = 0.016 + 0.072 * pow(icmAmt, 1.05);
                float rotArcMax = 0.026 * icmAmt;
                vec2 relCtr = stage1FrameUv - vec2(0.5);
                vec3 priorIcmDelta = baseColor - texture(uBaseTexture, stage1Uv).rgb;

                // Exposure anchor weight (subtle pause at start of handheld sweep keeps portraits & flowers poetic and readable)
                vec3 anchorLin = pow(max(baseColor, vec3(0.0)), vec3(2.2));
                vec3 linAccum = anchorLin * 1.15;
                float wTotal = 1.15;

                // 24 continuous IGN-jittered taps along asymmetric handheld camera motion (smooth S-arc + gentle wrist roll)
                for (int k = 0; k < 24; k++) {
                    float u = (float(k) + ignIcm) / 24.0;          // [0..1]
                    float t = (u - 0.34) * 1.52;                    // asymmetric sweep: brief front ease, long trailing brush
                    float arc = sin(t * 2.15) * 0.14 + (t * t - 0.18) * 0.10;

                    // Gentle wrist rotation around frame center so motion breathes organically instead of flat Photoshop blur
                    float rotA = t * rotArcMax;
                    float cr = cos(rotA);
                    float sr = sin(rotA);
                    vec2 rotRel = vec2(relCtr.x * cr - relCtr.y * sr, relCtr.x * sr + relCtr.y * cr);
                    vec2 baseMotionUv = vec2(0.5) + rotRel + icmDir * (t * totalSpan) + icmOrtho * (arc * totalSpan);

                    // Delicate 1.5% chromatic dispersion along the tail of the shutter stroke
                    vec2 dispShift = icmDir * (t * totalSpan * 0.032);
                    vec2 uvR = uprightToSafeSourceUv(baseMotionUv + dispShift);
                    vec2 uvG = uprightToSafeSourceUv(baseMotionUv);
                    vec2 uvB = uprightToSafeSourceUv(baseMotionUv - dispShift);

                    vec3 tapCol = vec3(
                        texture(uBaseTexture, uvR).r,
                        texture(uBaseTexture, uvG).g,
                        texture(uBaseTexture, uvB).b
                    );
                    vec3 tapLin = pow(max(tapCol, vec3(0.0)), vec3(2.2));
                    float tapLuma = dot(tapLin, vec3(0.2126, 0.7152, 0.0722));
                    float tapMax = max(tapLin.r, max(tapLin.g, tapLin.b));
                    float tapSat = tapMax - min(tapLin.r, min(tapLin.g, tapLin.b));

                    // Natural shutter velocity envelope: stronger dwell near t=0, smooth taper toward ends
                    float envW = exp(-t * t * 1.35);
                    // Bright highlights & vivid warm petals naturally carry longer energy into the outer tail of the stroke
                    float tailBoost = smoothstep(0.18, 0.95, abs(t));
                    float energyW = envW * (1.0 + tailBoost * (1.35 * pow(tapLuma, 0.72) + 0.90 * tapSat));

                    linAccum += tapLin * energyW;
                    wTotal += energyW;
                }

                vec3 icmLin = linAccum / max(wTotal, 1e-4);
                vec3 icmRgb = pow(max(icmLin, vec3(0.0)), vec3(1.0 / 2.2));

                // Gentle painterly pigment preservation so brushed colors stay rich instead of turning muddy grey
                float icmLuma = dot(icmRgb, vec3(0.2126, 0.7152, 0.0722));
                icmRgb = clamp(mix(vec3(icmLuma), icmRgb, 1.0 + 0.12 * icmAmt) + priorIcmDelta * 0.45, vec3(0.0), vec3(1.0));
                baseColor = mix(baseColor, icmRgb, clamp(0.24 + icmAmt * 0.76, 0.0, 0.96));
            }

            // 1.4h Split Diopter Glass Prism («Сплит-призма», strictly gated: uDreamLensC.x > 0.002)
            // Classic cinema split-glass facet across the frame: crisp side + refracted double-vision & spectral bevel edge.
            if (uDreamLensC.x > 0.002) {
                float spAmt = clamp(uDreamLensC.x, 0.0, 1.0);
                float spAng = uDreamLensC.y;
                vec2 spNormal = vec2(cos(spAng), sin(spAng));
                vec2 spTangent = vec2(-spNormal.y, spNormal.x);

                // Signed distance from diagonal optical glass seam passing slightly off-center for editorial composition
                float seamDist = dot(uprightUv - vec2(0.5), spNormal) - 0.03;
                float glassSide = smoothstep(-0.075, 0.115, seamDist);
                float bevelBand = exp(-pow(seamDist / 0.072, 2.0));

                if (glassSide > 0.002 || bevelBand > 0.01) {
                    // Subtle optical shift + secondary glass reflection across the split plane
                    float shiftAmp = (0.022 + 0.048 * spAmt);
                    vec2 refractUv = stage1FrameUv - spNormal * (shiftAmp * (0.45 + 0.55 * glassSide))
                                   + spTangent * (0.014 * spAmt * glassSide);
                    vec2 ghostUv   = stage1FrameUv - spNormal * (shiftAmp * 1.48)
                                   - spTangent * (0.022 * spAmt);

                    // Chromatic dispersion strongest right along the glass bevel
                    float caSpread = (0.0035 + 0.0095 * spAmt) * (0.35 + 0.85 * bevelBand);
                    vec3 refracted = vec3(
                        texture(uBaseTexture, uprightToSafeSourceUv(refractUv + spNormal * caSpread)).r,
                        texture(uBaseTexture, uprightToSafeSourceUv(refractUv)).g,
                        texture(uBaseTexture, uprightToSafeSourceUv(refractUv - spNormal * caSpread)).b
                    );

                    // Soft optical defocus along the glass bevel (4-tap tangent soften)
                    vec3 bevelBlur = refracted * 0.40;
                    for (int b = 0; b < 4; b++) {
                        float fb = (float(b) - 1.5) * 0.0075 * (0.5 + spAmt);
                        vec2 bUv = uprightToSafeSourceUv(refractUv + spTangent * fb + spNormal * (fb * 0.35));
                        bevelBlur += texture(uBaseTexture, bUv).rgb * 0.15;
                    }
                    vec3 splitPlane = mix(refracted, bevelBlur, 0.38 + 0.44 * bevelBand);

                    // Ghost internal reflection layered softly in Screen mode across the split side
                    vec3 ghostCol = texture(uBaseTexture, uprightToSafeSourceUv(ghostUv)).rgb;
                    float ghostLum = dot(ghostCol, vec3(0.2126, 0.7152, 0.0722));
                    vec3 ghostTint = ghostCol * vec3(1.06, 1.01, 0.94) * (0.28 + 0.72 * smoothstep(0.20, 0.82, ghostLum));

                    vec3 splitMixed = mix(baseColor, splitPlane, clamp(glassSide * (0.42 + 0.46 * spAmt), 0.0, 0.86));
                    vec3 splitScreen = 1.0 - (1.0 - splitMixed) * (1.0 - clamp(ghostTint * (spAmt * (0.34 * glassSide + 0.42 * bevelBand)), vec3(0.0), vec3(0.62)));

                    // Luminous glass bevel highlight catching scene brightness
                    float localLum = dot(splitPlane, vec3(0.2126, 0.7152, 0.0722));
                    vec3 bevelSheen = vec3(1.06, 0.97, 0.90) * (bevelBand * spAmt * (0.04 + 0.16 * localLum));
                    baseColor = clamp(splitScreen + bevelSheen, vec3(0.0), vec3(1.0));
                }
            }

            // 1.4i Halo Kaleidoscope Ring Prism («Ореол-призма», strictly gated: uDreamLensC.z > 0.002)
            // Circular optical Halo FX lens ring: crisp central portrait window encircled by dreamy refracted glass echoes.
            if (uDreamLensC.z > 0.002) {
                float haloAmt = clamp(uDreamLensC.z, 0.0, 1.0);
                float clearRad = clamp(uDreamLensC.w, 0.20, 0.85) * 0.56;
                float aspectRatio = frameAspect;
                vec2 rel = uprightUv - vec2(0.5);
                vec2 relIso = vec2(rel.x * aspectRatio, rel.y);
                float isoDist = length(relIso);

                // Smooth circular glass collar mask: 0 inside central portrait window, ramps softly to 1 on peripheral ring
                float ringMask = smoothstep(clearRad * 0.62, clearRad + 0.26, isoDist);
                float collarEdge = exp(-pow((isoDist - clearRad * 0.98) / 0.11, 2.0));

                if (ringMask > 0.002 || collarEdge > 0.01) {
                    vec2 radDir = rel / max(length(rel), 1e-4);
                    vec2 tanDir = vec2(-radDir.y, radDir.x);

                    // 4 faceted glass ring reflections (radial inward pull + gentle tangential swirl + spectral glass tint)
                    vec3 ringAcc = vec3(0.0);
                    vec3 ringGhost = vec3(0.0);
                    float dispAmt = (0.004 + 0.011 * haloAmt) * ringMask;

                    for (int h = 0; h < 4; h++) {
                        float fh = float(h);
                        float swirlSign = (mod(fh, 2.0) < 0.5) ? 1.0 : -1.0;
                        float pull = (0.048 + 0.036 * fh) * (0.55 + 0.45 * haloAmt) * ringMask;
                        float tang = swirlSign * (0.028 + 0.022 * fh) * haloAmt * ringMask;

                        vec2 fUv = stage1FrameUv - radDir * pull + tanDir * tang;
                        vec3 facetCol = vec3(
                            texture(uBaseTexture, uprightToSafeSourceUv(fUv + radDir * dispAmt)).r,
                            texture(uBaseTexture, uprightToSafeSourceUv(fUv)).g,
                            texture(uBaseTexture, uprightToSafeSourceUv(fUv - radDir * dispAmt)).b
                        );

                        // Warm pearl on inner glass facet, cool aquamarine-violet sheen on outer facets
                        vec3 facetTint = (h < 2) ? vec3(1.07, 1.01, 0.93) : vec3(0.93, 1.04, 1.09);
                        float fw = (h < 2) ? 0.30 : 0.20;
                        ringAcc += facetCol * facetTint * fw;

                        float fLum = dot(facetCol, vec3(0.2126, 0.7152, 0.0722));
                        ringGhost += facetCol * facetTint * smoothstep(0.22, 0.85, fLum) * fw;
                    }

                    // Soft dreamy blend on outer collar + luminous Screen glass halo around the central clear window
                    vec3 haloSoft = mix(baseColor, ringAcc, clamp(ringMask * haloAmt * 0.72, 0.0, 0.78));
                    vec3 haloScreen = 1.0 - (1.0 - haloSoft) * (1.0 - clamp(ringGhost * (haloAmt * (0.58 * ringMask + 0.34 * collarEdge)), vec3(0.0), vec3(0.72)));
                    // Delicate spectral glass rim whisper where the Halo collar meets the clear center
                    vec3 collarRim = mix(vec3(1.04, 0.88, 0.78), vec3(0.76, 0.96, 1.04), 0.5 + 0.5 * radDir.x)
                                   * (collarEdge * haloAmt * 0.095);
                    baseColor = clamp(haloScreen + collarRim, vec3(0.0), vec3(1.0));
                }
            }
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_2A2 = """
            // 1.4j Triangular Spectral Wedge Prism («Радуга-призма», strictly gated: uDreamLensD.x > 0.002)
            // Real scene-driven 6-band optical dispersion + diagonal triangular glass reflection near a corner/edge.
            if (uDreamLensD.x > 0.002) {
                float specAmt = clamp(uDreamLensD.x, 0.0, 1.0);
                float specAng = uDreamLensD.y;
                vec2 sDir = vec2(cos(specAng), sin(specAng));
                vec2 sOrtho = vec2(-sDir.y, sDir.x);

                // Wedge zone anchored at the chosen perimeter angle, sweeping diagonally inward with feathery glass falloff
                float edgeProj = dot(uprightUv - vec2(0.5), sDir) + 0.5;
                float crossProj = abs(dot(uprightUv - vec2(0.5), sOrtho));
                float wedgeZone = smoothstep(0.24, 0.96, edgeProj) * (1.0 - 0.38 * smoothstep(0.22, 0.68, crossProj));

                if (wedgeZone > 0.003) {
                    // 6 spectral wavelengths sampled progressively along the glass refraction axis (driven by actual scene light!)
                    vec3 specWeights[6] = vec3[](
                        vec3(1.00, 0.14, 0.05),   // Deep Red
                        vec3(1.00, 0.54, 0.08),   // Amber Gold
                        vec3(0.86, 0.92, 0.14),   // Warm Citrine
                        vec3(0.14, 0.92, 0.48),   // Emerald Mint
                        vec3(0.10, 0.62, 1.00),   // Sky Cyan
                        vec3(0.58, 0.22, 1.00)    // Dreamy Violet-Rose
                    );

                    vec3 rainbowAccum = vec3(0.0);
                    float maxDisp = (0.045 + 0.115 * specAmt) * (0.45 + 0.55 * wedgeZone);
                    for (int b = 0; b < 6; b++) {
                        float fb = float(b) / 5.0; // 0..1 across spectrum
                        // Pull scene light from interior through the triangular glass facet, fanning wavelengths outward
                        vec2 dispUv = stage1FrameUv - sDir * (0.035 + fb * maxDisp) + sOrtho * ((fb - 0.5) * maxDisp * 0.42);
                        vec3 sTap = texture(uBaseTexture, uprightToSafeSourceUv(dispUv)).rgb;
                        float sLum = dot(sTap, vec3(0.2126, 0.7152, 0.0722));
                        // Highlight-reactive optical dispersion (bright lights create vivid prism flares; dark shadows stay moody)
                        float lightEnergy = smoothstep(0.14, 0.88, sLum);
                        rainbowAccum += sTap * specWeights[b] * (0.28 + 1.15 * lightEnergy);
                    }
                    rainbowAccum *= (1.0 / 2.65);

                    // Subtle milky triangular glass reflection veil overlapping the dispersion fan
                    vec2 mirrorUv = uprightToSafeSourceUv(stage1FrameUv - sDir * (0.075 * specAmt) + sOrtho * (0.045 * specAmt));
                    vec3 mirrorTap = texture(uBaseTexture, mirrorUv).rgb * vec3(1.04, 1.00, 0.97);
                    vec3 combinedFlare = rainbowAccum * 0.78 + mirrorTap * 0.28;

                    vec3 prismScreen = 1.0 - (1.0 - baseColor) * (1.0 - clamp(combinedFlare * (wedgeZone * specAmt * 0.86), vec3(0.0), vec3(0.84)));
                    baseColor = clamp(mix(baseColor, prismScreen, clamp(0.35 + 0.65 * specAmt, 0.0, 0.94)), vec3(0.0), vec3(1.0));
                }
            }

            // Sample pre-convolved isotropic Halation & multi-scale Bloom maps only when active
            bool needOpticalChemTex = (uFilmChemistry > 1.45 && uFilmChemistry < 1.63) && (uChannelShiftIntensity > 0.005);
            bool needHalTex = (uHalationIntensity > 0.002) || needOpticalChemTex || (uDiagnosticMode == 1);
            bool needBloomTex = (uBloomIntensity > 0.002) || (uDreamMist > 0.002) || (uGelFloodIntensity > 0.002) || (uEditorialOptics.y > 0.002) || (uEditorialOptics.w > 0.002) || (uDreamOptics.x > 0.002) || (uDreamOptics.w > 0.002) || (uDreamLensA.x > 0.002) || (uRainyGlass.x > 0.002) || (uLiquidChrome.x > 0.002) || (uDreamLensC.z > 0.002) || (uDreamLensD.x > 0.002) || (uPorcelainGloss.x > 0.002) || (uSilkNet.x > 0.002) || (uHologram.x > 0.002) || (uDreamcoreOptics.x > 0.002) || (uDreamcoreOptics.z > 0.002) || (uStarDiffraction.x > 0.002) || (uAuraHalo.x > 0.002) || (uEditorialFringe.x > 0.002) || (uEditorialFringe.w > 0.002) || (uBatch11Optics.y > 0.002) || (uCrtMonitor.x > 0.002) || (uBleachBypass > 0.002) || (uAutochromeStarch > 0.002) || (uCollodionPlate > 0.002) || (uDyeTransfer > 0.002) || (abs(uClarity) > 0.005) || (uSpotlightIntensity > 0.005) || needOpticalChemTex || (uDiagnosticMode == 2);
            vec4 scatter = needHalTex ? texture(uHalationTexture, clampedUv) : vec4(0.0);
            vec3 halationGlow = scatter.rgb;
            if (needHalTex && uLinearScatter) {
                vec3 light = max(scatter.rgb / max(scatter.a, 1e-6), vec3(0.0));
                halationGlow = scatter.a * mix(light * 12.92, 1.055 * pow(light, vec3(1.0 / 2.4)) - .055,
                                             step(vec3(.0031308), light));
            }
            vec3 bloomNear = needBloomTex ? texture(uBloomHalfTexture, clampedUv).rgb : vec3(0.0);
            vec3 bloomMid  = needBloomTex ? texture(uBloomQuarterTexture, clampedUv).rgb : vec3(0.0);
            vec3 bloomFar  = needBloomTex ? texture(uBloomEighthTexture, clampedUv).rgb : vec3(0.0);
            float softnessMix = clamp((uBloomSoftness - 0.5) / 9.5, 0.0, 1.0);
            vec3 bloomWide = mix(bloomMid, bloomFar, 0.54);
            // Multi-stage Black Pro-Mist optical PSF: tight core + medium halo + wide atmospheric scatter
            float wBloomNear = mix(0.46, 0.20, softnessMix);
            float wBloomMid  = mix(0.36, 0.38, softnessMix);
            float wBloomFar  = mix(0.18, 0.42, softnessMix);
            vec3 bloomCombined = bloomNear * wBloomNear + bloomMid * wBloomMid + bloomFar * wBloomFar;

            // Dreamy Film Highlight Wrap for Frosted Glass, Halo Prism & Spectral Prism (uses real 3-tier isotropic bloom pyramid)
            if (uDreamLensA.x > 0.002) {
                float fAmt = clamp(uDreamLensA.x, 0.0, 1.0);
                vec3 frostHaze = mix(bloomMid, bloomFar, 0.62) * vec3(1.03, 0.99, 0.95);
                vec3 frostWrap = 1.0 - (1.0 - baseColor) * (1.0 - clamp(frostHaze * (fAmt * 0.54), vec3(0.0), vec3(0.58)));
                baseColor = mix(baseColor, frostWrap, clamp(fAmt * 0.82, 0.0, 0.85));
            }
            if (uDreamLensC.z > 0.002) {
                float hAmt = clamp(uDreamLensC.z, 0.0, 1.0);
                float hClear = clamp(uDreamLensC.w, 0.20, 0.85) * 0.56;
                float hAspect = frameAspect;
                vec2 hRel = uprightUv - vec2(0.5);
                float hRing = smoothstep(hClear * 0.65, hClear + 0.28, length(vec2(hRel.x * hAspect, hRel.y)));
                vec3 haloGlow = clamp(bloomWide * (hAmt * hRing * 0.48), vec3(0.0), vec3(0.52));
                baseColor = 1.0 - (1.0 - baseColor) * (1.0 - haloGlow);
            }
            if (uDreamLensD.x > 0.002) {
                float sAmt = clamp(uDreamLensD.x, 0.0, 1.0);
                float sEdge = smoothstep(0.28, 0.98, dot(uprightUv - vec2(0.5), vec2(cos(uDreamLensD.y), sin(uDreamLensD.y))) + 0.5);
                vec3 specGlow = clamp(bloomMid * vec3(1.06, 0.98, 1.04) * (sAmt * sEdge * 0.42), vec3(0.0), vec3(0.46));
                baseColor = 1.0 - (1.0 - baseColor) * (1.0 - specGlow);
            }

            // Diagnostic Pass Views (1 = Halation Map, 2 = Bloom Map)
            if (uDiagnosticMode == 1) {
                vec3 hMap = 1.0 - exp(-halationGlow * max(0.35, uHalationIntensity) * 2.4);
                fragColor = vec4(hMap, 1.0);
                return;
            }
            if (uDiagnosticMode == 2) {
                vec3 bMap = 1.0 - exp(-bloomCombined * max(0.45, uBloomIntensity + uDreamMist) * 2.1);
                fragColor = vec4(bMap, 1.0);
                return;
            }

            // 2. Calibrated Color Filter Grading Pipeline (Protected Highlights, Shadows & Gamut)
            vec3 graded = baseColor;
            float gradeScale = clamp(filterScale, 0.0, 1.0);

            // 2.1 Highlight-Safe Exposure & Midtone Brightness
            if (abs(uExposure) > 0.001 || abs(uBrightness) > 0.001) {
                graded = toneExposure(graded, uExposure, uBrightness);
            }

            // 2.1b Darkroom Chemical Push / Pull Development (with toe/shoulder guard)
            if (abs(uPushProcess) > 0.005) {
                float pLum = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                if (uPushProcess > 0.0) {
                    float pushAmt = clamp(uPushProcess * 0.42, 0.0, 0.85);
                    float midEnv = smoothstep(0.04, 0.24, pLum) * (1.0 - 0.65 * smoothstep(0.72, 0.98, pLum));
                    vec3 pushed = mix(graded, (graded - 0.46) * (1.0 + pushAmt * 0.34) + 0.46, midEnv);
                    float shPush = smoothstep(0.02, 0.12, pLum) * (1.0 - smoothstep(0.15, 0.52, pLum));
                    float hiPush = smoothstep(0.45, 0.86, pLum) * (1.0 - smoothstep(0.86, 0.99, pLum));
                    pushed += vec3(-0.020, 0.016, 0.024) * shPush * pushAmt;
                    pushed += vec3(0.036, 0.020, -0.020) * hiPush * pushAmt;
                    graded = clamp(pushed, vec3(0.0), vec3(1.0));
                } else {
                    float pullAmt = clamp(-uPushProcess, 0.0, 1.0);
                    vec3 pulled = (graded - 0.5) * (1.0 - pullAmt * 0.22) + 0.5;
                    pulled = pulled * (1.0 - pullAmt * 0.10) + vec3(pullAmt * 0.05);
                    graded = clamp(pulled, vec3(0.0), vec3(1.0));
                }
            }

            // 2.2 Two-Axis White Balance (Shadow- & Highlight-Protected Chromatic Adaptation)
            if (abs(uWarmthShift) > 0.001 || abs(uTintShift) > 0.001) {
                float lumaWB = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float maxChWB = max(graded.r, max(graded.g, graded.b));
                float wbEnvelope = smoothstep(0.0, 0.09, lumaWB) * (0.38 + 0.62 * (1.0 - smoothstep(0.74, 0.99, maxChWB)));
                vec3 wbDelta = vec3(
                    uWarmthShift * 0.135 + uTintShift * 0.068,
                    uWarmthShift * 0.024 - uTintShift * 0.086,
                    -uWarmthShift * 0.135 + uTintShift * 0.068
                ) * wbEnvelope;
                vec3 wbShifted = max(vec3(0.0), graded + wbDelta);
                float wbPostLuma = dot(wbShifted, vec3(0.2126, 0.7152, 0.0722));
                graded = clamp(wbShifted + vec3(lumaWB - wbPostLuma) * 0.55, vec3(0.0), vec3(1.0));
            }

            // 2.3 Soft-Knee Shadows & Highlights Recovery / Boost (with Black-Anchored Proportional Lift)
            if (abs(uShadows) > 0.001 || abs(uHighlights) > 0.001) {
                float lumaPre = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float shadowMask = pow(clamp(1.0 - lumaPre, 0.0, 1.0), 1.65);
                float highlightMask = pow(clamp(lumaPre, 0.0, 1.0), 1.65);
                if (uShadows > 0.0) {
                    // Anchor deep D-max black (0.0 stays 0.0) and lift shadow detail proportionally so blacks never turn gray
                    float toeAnchor = smoothstep(0.0, 0.075, lumaPre);
                    graded *= (1.0 + uShadows * 0.92 * shadowMask * toeAnchor);
                } else if (uShadows < 0.0) {
                    float shDarken = clamp(-uShadows * 0.42 * shadowMask, 0.0, 0.36);
                    graded *= (1.0 - shDarken * smoothstep(0.02, 0.25, lumaPre));
                }
                if (uHighlights < 0.0) {
                    // Proportional highlight compression that preserves color saturation without adding flat gray
                    float hiRec = clamp(-uHighlights * 0.32 * highlightMask, 0.0, 0.28);
                    graded *= (1.0 - hiRec * 0.55);
                } else if (uHighlights > 0.0) {
                    graded += (vec3(1.0) - graded) * (uHighlights * 0.40 * highlightMask);
                }
                graded = clamp(graded, vec3(0.0), vec3(1.0));
            }

            // 2.4 Balanced Filmic S-Curve Contrast (with Toe & Shoulder Protection) & Matte Fade
            float effContrast = clamp(uContrast, -0.50, 0.50);
            if (abs(effContrast) > 0.003) {
                graded = toneContrast(graded, effContrast);
            }
            if (uFade > 0.002) {
                float effFade = uFade * 0.68;
                float fadeToe = 1.0 - smoothstep(0.0, 0.55, dot(graded, vec3(0.2126, 0.7152, 0.0722)));
                graded = graded * (1.0 - effFade * 0.28) + vec3(effFade * 0.18 * (0.55 + 0.45 * fadeToe));
                graded = clamp(graded, vec3(0.0), vec3(1.0));
            }

            // 2.4b Atmospheric Dehaze / Aerial Perspective Mist (Protected Shadows & Highlights)
            if (abs(uDehaze) > 0.005) {
                float minChannel = min(graded.r, min(graded.g, graded.b));
                float maxChannel = max(graded.r, max(graded.g, graded.b));
                float lumaHaze = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                if (uDehaze > 0.0) {
                    float effDehaze = uDehaze * 0.68;
                    float veil = minChannel * (1.0 - (maxChannel - minChannel) * 0.58) * smoothstep(0.08, 0.35, lumaHaze);
                    float transmission = clamp(1.0 - veil * effDehaze * 0.54, 0.42, 1.0);
                    vec3 dehazed = (graded - vec3(0.82, 0.86, 0.92) * (1.0 - transmission) * 0.52) / transmission;
                    graded = clamp(mix(graded, dehazed, 0.82), vec3(0.0), vec3(1.0));
                } else {
                    float mistAmt = clamp(-uDehaze, 0.0, 0.65);
                    float depthWeight = smoothstep(0.10, 0.88, lumaHaze);
                    vec3 aerialVeil = vec3(0.86, 0.90, 0.96);
                    graded = mix(graded, aerialVeil, mistAmt * (0.22 + 0.30 * depthWeight));
                    graded = clamp(graded, vec3(0.0), vec3(1.0));
                }
            }

            // 2.5 Clean Parabolic Split-Toning (Shadow Tint & Highlight Tint without Clipping or Mud)
            if (length(uShadowTint) > 0.001 || length(uHighlightTint) > 0.001) {
                float lumaMid = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float maxMid = max(graded.r, max(graded.g, graded.b));
                float shWeight = smoothstep(0.0, 0.08, lumaMid) * (1.0 - smoothstep(0.12, 0.66, lumaMid));
                float hiWeight = smoothstep(0.28, 0.82, lumaMid) * (1.0 - 0.68 * smoothstep(0.82, 1.0, maxMid));
                vec3 tinted = graded + uShadowTint * (shWeight * 0.62) + uHighlightTint * (hiWeight * 0.58);
                float postTintLuma = dot(tinted, vec3(0.2126, 0.7152, 0.0722));
                graded = clamp(tinted + vec3(lumaMid - postTintLuma) * 0.72, vec3(0.0), vec3(1.0));
            }

            // 2.6 Gamut-Safe Vibrance, Saturation & Subtractive Film Color Density
            if (abs(uSaturation - 1.0) > 0.001) {
                float lumaSat = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float maxC = max(graded.r, max(graded.g, graded.b));
                float minC = min(graded.r, min(graded.g, graded.b));
                float currentSat = maxC - minC;
                float tonalSatGuard = smoothstep(0.02, 0.14, lumaSat) * (1.0 - 0.52 * smoothstep(0.78, 0.99, maxC));
                float vibranceScale = (uSaturation > 1.0)
                    ? (1.0 + (uSaturation - 1.0) * (1.0 - currentSat * 0.56) * (0.45 + 0.55 * tonalSatGuard))
                    : uSaturation;
                if (vibranceScale > 1. && currentSat > .0001) {
                    graded = perceptualVibrance(clamp(graded,0.,1.),vibranceScale);
                } else {
                    graded = mix(vec3(lumaSat), graded, max(0.0,vibranceScale));
                }
                graded = clamp(graded,0.,1.);
            }

            // Subtractive Film Dye Density (Selective Beer-Lambert Pigment Absorption — Filmbox / CinePrint benchmark)
            float totalSubDepth = clamp((uColorDensity + uSubtractiveDepth * 0.55) * 0.68, -0.35, 0.48);
            if (abs(totalSubDepth) > 0.005) {
                float cMax = max(graded.r, max(graded.g, graded.b));
                float cMin = min(graded.r, min(graded.g, graded.b));
                float chroma = clamp(cMax - cMin, 0.0, 1.0);
                float preSubLuma = dot(graded, vec3(0.2126, 0.7152, 0.0722));

                // Selective spectral dominance weights (Red, Blue, Foliage Green, Golden Yellow, and Skin Protection)
                float redDom   = clamp((graded.r - max(graded.g * 0.85, graded.b * 0.82)) * 2.1, 0.0, 1.0);
                float blueDom  = clamp((graded.b - max(graded.r * 0.82, graded.g * 0.86)) * 2.1, 0.0, 1.0);
                float greenDom = clamp((graded.g - max(graded.r * 0.86, graded.b * 0.84)) * 2.1, 0.0, 1.0);
                float goldDom  = clamp((min(graded.r, graded.g * 1.12) - graded.b * 1.05) * 1.9, 0.0, 1.0);
                // Natural warm skin-tone protection gate (prevents over-darkening faces)
                float skinGate = clamp((graded.r - graded.g * 0.85) * 2.4, 0.0, 1.0)
                               * clamp((graded.g - graded.b * 0.92) * 2.2, 0.0, 1.0)
                               * smoothstep(0.22, 0.78, preSubLuma) * (1.0 - redDom * 0.65);

                // Saturated primaries deepen in luminance like real Kodak/Fuji subtractive dyes (never neon)
                float selectiveWeight = 1.0 + 0.45 * redDom + 0.42 * blueDom + 0.35 * greenDom + 0.28 * goldDom - 0.38 * skinGate;
                float densityFactor = exp(-chroma * totalSubDepth * 0.62 * selectiveWeight);
                vec3 denseCol = graded * mix(1.0, densityFactor, 0.76);

                // Noble filmic hue shifts under high dye density:
                // - Greens transform toward olive / pine / emerald
                // - Blues deepen toward rich cobalt / sapphire
                // - Reds & Golds gain warm vermilion / amber richness
                if (totalSubDepth > 0.0) {
                    denseCol.r *= (1.0 + 0.06 * redDom * totalSubDepth + 0.04 * goldDom * totalSubDepth - 0.05 * greenDom * totalSubDepth);
                    denseCol.g *= (1.0 - 0.04 * greenDom * totalSubDepth - 0.05 * redDom * totalSubDepth + 0.03 * blueDom * totalSubDepth);
                    denseCol.b *= (1.0 + 0.07 * blueDom * totalSubDepth + 0.04 * greenDom * totalSubDepth - 0.08 * goldDom * totalSubDepth);
                }

                float dLuma = dot(denseCol, vec3(0.2126, 0.7152, 0.0722));
                denseCol = mix(vec3(dLuma), denseCol, 1.0 + max(0.0, totalSubDepth) * 0.34 * (1.0 - chroma * 0.38));
                // Preserve natural luminance in neutral/skin areas while allowing saturated primaries to stay deep and rich
                float postSubLuma = dot(denseCol, vec3(0.2126, 0.7152, 0.0722));
                float lumaRestore = mix(0.28, 0.68, clamp(1.0 - chroma * 0.85 + skinGate * 0.55, 0.0, 1.0));
                denseCol += vec3(preSubLuma - postSubLuma) * lumaRestore;
                graded = clamp(denseCol, vec3(0.0), vec3(1.0));
            }

            // 2.7 Calibrated Cross-Processing & Spectral Channel Shift Engine (with Luma & Highlight Guard)
            float shiftMix = clamp(uChannelShiftIntensity, 0.0, 1.25);
            if (uFilmChemistry > 0.005 && shiftMix > 0.005) {
                float lumC = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float shZ = clamp(1.0 - smoothstep(0.0, 0.58, lumC), 0.0, 1.0);
                float midZ = clamp(1.0 - abs(lumC - 0.50) * 1.9, 0.0, 1.0);
                float hiZ = clamp(smoothstep(0.36, 0.96, lumC), 0.0, 1.0);
                vec3 chemResult = graded;

                // Bound GLSL parser stack depth on ANGLE. Each group ends at
                // the same exclusive threshold as its final recipe.
                if (uFilmChemistry < 0.87) {
                if (uFilmChemistry < 0.09) {
                    // 0.06 = Цианотипия 1842 (Prussian Blue & Platinum-Silver Highlights)
                    vec3 prussianShadow = vec3(0.04, 0.15, 0.35);
                    vec3 cyanMid = vec3(0.15, 0.45, 0.69);
                    vec3 paperHi = vec3(0.90, 0.94, 0.97);
                    vec3 cyano = mix(prussianShadow, cyanMid, smoothstep(0.0, 0.55, lumC));
                    cyano = mix(cyano, paperHi, smoothstep(0.45, 0.98, lumC));
                    chemResult = clamp(cyano, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 0.17) {
                    // 0.12 = Kodak Aerochrome IV (Reference 3.jpg: Rose-Magenta Canopy, Luminous Mint Meadow & Silhouette Rim)
                    float greenDominance = clamp((graded.g - max(graded.r * 0.84, graded.b * 0.80)) * 2.25, 0.0, 1.0);
                    float brightGrassGate = greenDominance * smoothstep(0.32, 0.78, lumC) * smoothstep(0.28, 0.86, clampedUv.y);
                    float canopyGate = clamp(greenDominance - brightGrassGate * 0.72, 0.0, 1.0);
                    float upperSkyOrCanopy = (1.0 - smoothstep(0.10, 0.66, clampedUv.y)) * (1.0 - brightGrassGate);

                    vec3 roseCanopy = vec3(
                        clamp(graded.g * 1.10 + graded.r * 0.30 + 0.03, 0.0, 0.94),
                        graded.r * 0.35 + graded.b * 0.18,
                        clamp(graded.b * 0.76 + graded.g * 0.44 + 0.03, 0.0, 0.92)
                    );
                    vec3 mintMeadow = vec3(
                        clamp(graded.r * 0.72 + hiZ * 0.18, 0.0, 0.95),
                        clamp(graded.g * 1.08 + hiZ * 0.12, 0.0, 0.96),
                        clamp(graded.b * 0.92 + graded.g * 0.24, 0.0, 0.95)
                    );
                    vec3 irPinkSky = vec3(
                        clamp(max(graded.r, graded.b) * 0.98 + 0.05, 0.0, 0.94),
                        graded.g * 0.48 + 0.03,
                        clamp(graded.b * 0.88 + 0.06, 0.0, 0.94)
                    );
                    float lumaDiff = max(0.0, dot(bloomNear, vec3(0.333)) - lumC);
                    float silhouetteRim = smoothstep(0.025, 0.22, lumaDiff) * (1.0 - smoothstep(0.18, 0.54, lumC));

                    vec3 aero = mix(graded, irPinkSky, upperSkyOrCanopy * 0.60);
                    aero = mix(aero, roseCanopy, canopyGate * 0.85);
                    aero = mix(aero, mintMeadow, brightGrassGate * 0.80);
                    aero += vec3(0.92, 0.86, 0.98) * silhouetteRim * 0.46;
                    chemResult = clamp(aero, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 0.27) {
                    // 0.22 = Альпы 16мм (CinePrint16 Aquamarine-Teal Sky, Creamy Clouds & Olive-Emerald Foliage)
                    float skyBlueGate = clamp((graded.b - graded.r * 0.76) * 2.15, 0.0, 1.0);
                    float foliageGate = clamp((graded.g - max(graded.r * 0.88, graded.b * 0.86)) * 2.0, 0.0, 1.0);
                    vec3 alpine = vec3(
                        graded.r * (1.02 + 0.06 * hiZ - 0.13 * skyBlueGate - 0.04 * foliageGate) + hiZ * 0.02,
                        graded.g * (1.01 + 0.09 * skyBlueGate - 0.03 * foliageGate) + hiZ * 0.02,
                        graded.b * (0.93 - 0.06 * hiZ + 0.07 * shZ + 0.04 * foliageGate)
                    );
                    chemResult = mix(graded, clamp(alpine, vec3(0.0), vec3(1.0)), 0.82);
                } else if (uFilmChemistry < 0.37) {
                    // 0.32 = LomoChrome Purple XR (Green -> Royal Amethyst-Violet)
                    float greenChannelMask = clamp((graded.g - graded.r * 0.65) * 2.15, 0.0, 1.0);
                    vec3 purpleShifted = vec3(
                        clamp(graded.r * 0.68 + graded.g * 0.58, 0.0, 0.94),
                        graded.g * 0.32 + graded.b * 0.18,
                        clamp(graded.b * 0.64 + graded.g * 0.76, 0.0, 0.95)
                    );
                    vec3 baseWarm = graded * vec3(1.02, 0.96, 1.03) + vec3(0.02, 0.0, 0.03) * shZ;
                    chemResult = clamp(mix(baseWarm, purpleShifted, greenChannelMask * 0.84), vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 0.45) {
                    // 0.42 = LomoChrome Turquoise XR (Warm -> Aqua-Cobalt, Sky -> Bronze Gold)
                    vec3 turq = vec3(
                        graded.b * 0.74 + graded.g * 0.26 + shZ * 0.02,
                        graded.g * 0.92 + graded.r * 0.10,
                        graded.r * 0.78 + graded.g * 0.26 + hiZ * 0.04
                    );
                    chemResult = mix(graded, clamp(turq, vec3(0.0), vec3(1.0)), 0.78);
                } else if (uFilmChemistry < 0.52) {
                    // 0.48 = Сценическая Аура (Reference 4.jpg: Prussian-Blue Stage, Porcelain Skin & Silky Pearl-Cyan Halo)
                    float maxChStage = max(graded.r, max(graded.g, graded.b));
                    float minChStage = min(graded.r, min(graded.g, graded.b));
                    float whiteDressGate = smoothstep(0.44, 0.86, lumC) * clamp(1.0 - (maxChStage - minChStage) * 1.6, 0.0, 1.0);
                    float warmSkinGate = clamp((graded.r - graded.b * 0.88) * 2.0, 0.0, 1.0) * smoothstep(0.15, 0.78, lumC);
                    vec3 stageBlue = vec3(
                        graded.r * 0.72 + 0.01,
                        graded.g * 0.89 + 0.02,
                        clamp(graded.b * 1.14 + shZ * 0.09 + 0.02, 0.0, 0.95)
                    );
                    vec3 pearlSilk = vec3(
                        clamp(graded.r * 0.94 + 0.03, 0.0, 0.96),
                        clamp(graded.g * 0.98 + 0.02, 0.0, 0.97),
                        clamp(graded.b * 1.03 + 0.03, 0.0, 0.98)
                    );
                    vec3 contourAura = (bloomNear * 0.30 + bloomWide * 0.48) * vec3(0.66, 0.94, 1.18) * (1.0 - smoothstep(0.68, 0.95, lumC));
                    vec3 stageRes = mix(stageBlue, pearlSilk, whiteDressGate * 0.80);
                    stageRes = mix(stageRes, graded * vec3(1.02, 0.97, 0.95), warmSkinGate * 0.75);
                    stageRes += contourAura * 0.58;
                    chemResult = clamp(stageRes, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 0.60) {
                    // 0.56 = Алый Сад (Reference 1 Алый Сад.jpg: Subtractive Crimson-Vermilion Wood, Teal-Emerald Foliage, Golden Petals & Electric-Cyan Sky)
                    float redWoodDom = clamp((graded.r - max(graded.g * 0.78, graded.b * 0.80)) * 2.25, 0.0, 1.0);
                    float yellowPetalDom = clamp(min(graded.r, graded.g * 1.08) - graded.b * 1.10, 0.0, 1.0) * 2.15;
                    float greenStemDom = clamp((graded.g - max(graded.r * 0.88, graded.b * 0.86)) * 2.2, 0.0, 1.0);
                    float coolSkyDom = clamp((graded.b - graded.r * 0.78) * 2.0 + (1.0 - smoothstep(0.10, 0.55, clampedUv.y)) * (1.0 - redWoodDom - greenStemDom) * 0.48, 0.0, 1.0);

                    // Deep subtractive crimson-vermilion (rich & dark, never neon)
                    vec3 crimsonVelvet = vec3(
                        clamp(graded.r * 1.06 + 0.02, 0.0, 0.92),
                        graded.g * 0.50 + yellowPetalDom * 0.32,
                        graded.b * 0.40 + 0.01
                    );
                    float cloudBrightPhase = smoothstep(0.34, 0.80, lumC);
                    vec3 deepIndigoCloud = vec3(
                        0.14 + lumC * 0.26,
                        0.16 + lumC * 0.34,
                        clamp(0.38 + graded.b * 0.56, 0.0, 0.94)
                    );
                    vec3 electricCyanCloud = vec3(
                        0.26 + cloudBrightPhase * 0.28,
                        clamp(0.60 + cloudBrightPhase * 0.34, 0.0, 0.95),
                        clamp(0.78 + cloudBrightPhase * 0.18, 0.0, 0.96)
                    );
                    vec3 fairySky = mix(deepIndigoCloud, electricCyanCloud, cloudBrightPhase);
                    vec3 forestFoliage = vec3(
                        graded.r * 0.68 + 0.01,
                        graded.g * 0.86 + 0.02,
                        graded.b * 0.62 + 0.02
                    );

                    vec3 res = graded;
                    res = mix(res, forestFoliage, greenStemDom * 0.68);
                    res = mix(res, crimsonVelvet, max(redWoodDom, yellowPetalDom * 0.65) * 0.80);
                    res = mix(res, fairySky, coolSkyDom * 0.74);
                    chemResult = clamp(res, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 0.68) {
                    // 0.64 = Орхидея и Сапфир / УФ-Луна (Reference 8.jpg: Deep Indigo-Amethyst Night, Radiant Golden-Amber Tower & Coral Trails)
                    float foliageOrGrass = clamp((graded.g - graded.b * 0.70) * 2.0, 0.0, 1.0) * (1.0 - smoothstep(0.68, 0.95, lumC));
                    float warmAmberTower = clamp((min(graded.r, graded.g * 1.20) - graded.b * 1.05) * 2.2, 0.0, 1.0);
                    vec3 cyanBiolum = vec3(
                        graded.r * 0.38,
                        clamp(graded.g * 0.92 + graded.r * 0.16, 0.0, 0.94),
                        clamp(graded.g * 1.04 + graded.b * 0.36, 0.0, 0.95)
                    );
                    vec3 uvSky = vec3(
                        clamp(graded.b * 0.56 + graded.r * 0.44 + hiZ * 0.07, 0.0, 0.94),
                        graded.g * 0.46 + hiZ * 0.08,
                        clamp(graded.b * 1.10 + graded.g * 0.22 + shZ * 0.07, 0.0, 0.95)
                    );
                    vec3 goldenTower = vec3(
                        clamp(graded.r * 1.08 + 0.03, 0.0, 0.96),
                        clamp(graded.g * 0.92 + hiZ * 0.08, 0.0, 0.94),
                        graded.b * 0.48
                    );
                    vec3 uvMix = mix(uvSky, cyanBiolum, foliageOrGrass * 0.74);
                    chemResult = clamp(mix(uvMix, goldenTower, warmAmberTower * 0.78), vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 0.75) {
                    // 0.72 = Кобальт и Лайм ночь (Warm Lights -> Chartreuse-Lime, Exterior -> Electric Cobalt-Blue)
                    float warmWindowMask = clamp((min(graded.r, graded.g * 1.15) - graded.b * 1.05) * 2.2, 0.0, 1.0);
                    vec3 acidLimeWindow = vec3(
                        graded.g * 0.56 + graded.r * 0.28,
                        clamp(graded.r * 0.68 + graded.g * 0.56 + 0.03, 0.0, 0.94),
                        graded.b * 0.42 + 0.02
                    );
                    vec3 electricCobalt = vec3(
                        graded.r * 0.62 + shZ * 0.03,
                        graded.g * 0.80 + hiZ * 0.05,
                        clamp(graded.b * 1.12 + lumC * 0.14 + shZ * 0.06, 0.0, 0.95)
                    );
                    chemResult = clamp(mix(electricCobalt, acidLimeWindow, warmWindowMask * 0.78), vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 0.81) {
                    // 0.78 = Неон Дифракция (Crimson-Magenta & Mint-Cyan Dual-Neon)
                    float warmRedRimGate = clamp((graded.r - graded.b * 0.80) * 2.0, 0.0, 1.0);
                    float coolCyanGate = clamp((max(graded.g, graded.b) - graded.r * 0.70) * 2.0 + hiZ * 0.28, 0.0, 1.0);
                    vec3 crimsonNeon = vec3(
                        clamp(graded.r * 1.10 + 0.04, 0.0, 0.95),
                        graded.g * 0.42 + hiZ * 0.06,
                        clamp(graded.b * 0.72 + graded.r * 0.22, 0.0, 0.94)
                    );
                    vec3 cyanVioletTone = vec3(
                        graded.r * 0.66 + midZ * 0.08,
                        clamp(graded.g * 1.02 + hiZ * 0.06, 0.0, 0.95),
                        clamp(graded.b * 1.12 + 0.04, 0.0, 0.96)
                    );
                    vec3 neonMix = mix(cyanVioletTone, crimsonNeon, warmRedRimGate * 0.78);
                    chemResult = clamp(mix(graded, neonMix, max(warmRedRimGate, coolCyanGate) * 0.78), vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 0.87) {
                    // 0.84 = Призма Фьюда (Reference 2.jpg: Iridescent Pink-Cyan-Lime Neon, Golden-Amber Cabin & Velvety Crimson-Brown Night)
                    float brightNeonGate = smoothstep(0.36, 0.88, lumC) * (1.0 - smoothstep(0.90, 0.99, lumC) * 0.48);
                    float warmGoldBulb = clamp((graded.r - graded.b * 1.06) * 2.25, 0.0, 1.0);
                    float darkSkyGate = 1.0 - smoothstep(0.04, 0.34, lumC);
                    float bandPhase = lumC * 9.5 + clampedUv.x * 3.8 - clampedUv.y * 4.2;
                    vec3 rainbowNeon = vec3(
                        0.64 + 0.30 * sin(bandPhase + 0.2),
                        0.60 + 0.32 * sin(bandPhase + 2.15),
                        0.68 + 0.28 * sin(bandPhase + 4.25)
                    ) * clamp(lumC * 1.15, 0.15, 0.95);
                    vec3 cabinAmber = vec3(
                        clamp(graded.r * 1.10 + 0.03, 0.0, 0.95),
                        clamp(graded.g * 0.86 + hiZ * 0.08, 0.0, 0.94),
                        graded.b * 0.44
                    );
                    vec3 crimsonNight = graded * vec3(1.12, 0.82, 0.86) + vec3(0.025, 0.004, 0.006) * darkSkyGate;
                    vec3 res = mix(crimsonNight, mix(graded, rainbowNeon, 0.48), brightNeonGate * (1.0 - warmGoldBulb * 0.72));
                    res = mix(res, cabinAmber, warmGoldBulb * 0.80);
                    chemResult = clamp(res, vec3(0.0), vec3(1.0));
                }
                } else if (uFilmChemistry < 1.51) {
                if (uFilmChemistry < 0.93) {
                    // 0.90 = Аврора Спектр (Northern Lights: Deep Amethyst-Indigo Shadows & Luminous Aquamarine-Emerald Highlights)
                    vec3 auroraShadow = vec3(
                        graded.r * 0.68 + shZ * 0.06,
                        graded.g * 0.64 + shZ * 0.02,
                        clamp(graded.b * 1.10 + shZ * 0.10, 0.0, 0.94)
                    );
                    vec3 auroraHighlight = vec3(
                        graded.r * 0.72 + hiZ * 0.04,
                        clamp(graded.g * 1.08 + hiZ * 0.06, 0.0, 0.96),
                        clamp(graded.b * 1.04 + graded.g * 0.16, 0.0, 0.96)
                    );
                    chemResult = clamp(mix(auroraShadow, auroraHighlight, smoothstep(0.18, 0.82, lumC)), vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.01) {
                    // 0.96 = Кросс-Процесс C-41 / E-6 (Balanced Golden-Chartreuse Highlights & Teal-Indigo Shadows)
                    vec3 crossShadow = vec3(
                        graded.r * 0.64,
                        graded.g * 0.88 + 0.02,
                        clamp(graded.b * 1.12 + 0.04, 0.0, 0.94)
                    );
                    vec3 crossHighlight = vec3(
                        clamp(graded.r * 1.04 + graded.g * 0.10, 0.0, 0.95),
                        clamp(graded.g * 1.08 + 0.03, 0.0, 0.95),
                        graded.b * 0.64
                    );
                    chemResult = clamp(mix(crossShadow, crossHighlight, smoothstep(0.20, 0.82, lumC)), vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.09) {
                    // 1.06 = Зимняя Дача / Северный Кедр (Ref 7_562ca12d.jpg: Slate-Petrol Sky, Verdigris-Turquoise Fence, Copper-Amber Wood & Icy Cyan Snow)
                    float warmTimberDom = clamp((graded.r - graded.b * 0.92) * 2.1, 0.0, 1.0) * smoothstep(0.10, 0.82, lumC);
                    float crimsonRoofDom = clamp((graded.r - max(graded.g * 1.12, graded.b * 1.10)) * 2.5, 0.0, 1.0);
                    float coolSnowOrSky = clamp(1.0 - warmTimberDom * 0.88, 0.0, 1.0);
                    float upperPetrolSky = (1.0 - smoothstep(0.08, 0.55, clampedUv.y)) * coolSnowOrSky;

                    vec3 petrolSky = vec3(
                        graded.r * 0.56 + 0.02,
                        clamp(graded.g * 0.88 + graded.b * 0.12 + 0.03, 0.0, 0.92),
                        clamp(graded.b * 0.96 + graded.g * 0.14 + 0.04, 0.0, 0.94)
                    );
                    vec3 turquoiseFence = vec3(
                        graded.r * 0.52 + shZ * 0.02,
                        clamp(graded.g * 0.96 + graded.b * 0.18 + 0.02, 0.0, 0.94),
                        clamp(graded.b * 1.06 + graded.g * 0.16 + hiZ * 0.06, 0.0, 0.96)
                    );
                    vec3 copperTimber = vec3(
                        clamp(graded.r * 1.10 + 0.03, 0.0, 0.95),
                        clamp(graded.g * 0.84 + 0.02, 0.0, 0.92),
                        graded.b * 0.58 + 0.01
                    );
                    vec3 crimsonTrim = vec3(
                        clamp(graded.r * 1.12 + 0.03, 0.0, 0.94),
                        graded.g * 0.42,
                        graded.b * 0.44
                    );

                    vec3 res = mix(turquoiseFence, petrolSky, upperPetrolSky * 0.68);
                    res = mix(res, copperTimber, warmTimberDom * 0.84);
                    res = mix(res, crimsonTrim, crimsonRoofDom * 0.82);
                    chemResult = clamp(res, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.15) {
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_2B = """
                    // 1.12 = Неоновое Пламя / Солярис (Ref 12_56a6a287.jpg: Solarized Cyan Outer Flame, Acid-Lime Rim, Neon Rose-Magenta Core & Matte Charcoal Night)
                    float flameHeat = clamp(lumC * 1.08 + max(0.0, graded.r - graded.b * 0.75) * 0.42, 0.0, 1.0);
                    float darkBgGate = smoothstep(0.0, 0.18, flameHeat);
                    float cyanTongueGate = smoothstep(0.14, 0.46, flameHeat) * (1.0 - smoothstep(0.52, 0.78, flameHeat));
                    float limeRimGate = smoothstep(0.42, 0.66, flameHeat) * (1.0 - smoothstep(0.68, 0.88, flameHeat));
                    float roseCoreGate = smoothstep(0.60, 0.92, flameHeat);

                    vec3 matteCharcoal = vec3(0.065, 0.052, 0.055) + graded * vec3(0.18, 0.24, 0.28);
                    vec3 electricCyanFlame = vec3(
                        0.04 + flameHeat * 0.14,
                        clamp(0.58 + flameHeat * 0.42, 0.0, 0.96),
                        clamp(0.76 + flameHeat * 0.24, 0.0, 0.98)
                    );
                    vec3 acidLimeRim = vec3(
                        clamp(0.72 + flameHeat * 0.24, 0.0, 0.96),
                        clamp(0.88 + flameHeat * 0.10, 0.0, 0.98),
                        0.34 + (1.0 - flameHeat) * 0.22
                    );
                    vec3 neonRoseCore = vec3(
                        clamp(0.94 + hiZ * 0.05, 0.0, 0.99),
                        clamp(0.38 + smoothstep(0.78, 0.98, flameHeat) * 0.52, 0.0, 0.96),
                        clamp(0.58 + smoothstep(0.76, 0.98, flameHeat) * 0.36, 0.0, 0.97)
                    );

                    vec3 solar = mix(matteCharcoal, electricCyanFlame, darkBgGate);
                    solar = mix(solar, electricCyanFlame, cyanTongueGate * 0.85);
                    solar = mix(solar, acidLimeRim, limeRimGate * 0.82);
                    solar = mix(solar, neonRoseCore, roseCoreGate * 0.90);
                    chemResult = clamp(solar, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.21) {
                    // 1.18 = Малиновый Закат (Ref 9_2a05abf9.jpg: Crimson-Magenta Dusk Sky, Fiery Rose-Amber Horizon Clouds & Deep Olive-Emerald Pines)
                    float greenForestDom = clamp((graded.g - max(graded.r * 0.86, graded.b * 0.84)) * 2.35, 0.0, 1.0);
                    float warmCloudBand = clamp((graded.r - graded.b * 0.92) * 2.0, 0.0, 1.0) * smoothstep(0.34, 0.85, lumC) * (1.0 - greenForestDom);
                    float skyCanopyGate = clamp((1.0 - greenForestDom * 0.92) * smoothstep(0.18, 0.78, lumC + (1.0 - clampedUv.y) * 0.28), 0.0, 1.0);

                    vec3 crimsonMagentaSky = vec3(
                        clamp(max(graded.r, graded.b) * 1.04 + 0.08, 0.0, 0.94),
                        graded.g * 0.36 + hiZ * 0.08,
                        clamp(graded.b * 0.68 + graded.r * 0.26 + 0.04, 0.0, 0.88)
                    );
                    vec3 fieryAmberCloud = vec3(
                        clamp(graded.r * 1.12 + 0.06, 0.0, 0.96),
                        clamp(graded.g * 0.64 + hiZ * 0.14, 0.0, 0.88),
                        graded.b * 0.42 + 0.02
                    );
                    vec3 oliveEmeraldForest = vec3(
                        graded.r * 0.64 + 0.01,
                        clamp(graded.g * 0.92 + 0.02, 0.0, 0.88),
                        graded.b * 0.38 + 0.01
                    );

                    vec3 duskRes = mix(graded, oliveEmeraldForest, greenForestDom * 0.82);
                    duskRes = mix(duskRes, crimsonMagentaSky, skyCanopyGate * 0.82);
                    duskRes = mix(duskRes, fieryAmberCloud, warmCloudBand * 0.72);
                    chemResult = clamp(duskRes, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.27) {
                    // 1.24 = Лавандовый Фьорд (Ref 8_b320f922.jpg: Pastel Amethyst-Lavender Sky, Deep Prussian-Cobalt Mountains, Emerald Meadow & Brick-Crimson Cabins)
                    float greenMeadowDom = clamp((graded.g - max(graded.r * 0.88, graded.b * 0.84)) * 2.2, 0.0, 1.0);
                    float redCabinDom = clamp((graded.r - max(graded.g * 1.06, graded.b * 1.04)) * 2.4, 0.0, 1.0);
                    float brightLavenderSky = smoothstep(0.44, 0.86, lumC) * (1.0 - greenMeadowDom * 0.85) * (1.0 - redCabinDom * 0.85);
                    float cobaltMountainGate = (1.0 - brightLavenderSky) * (1.0 - greenMeadowDom * 0.85) * (1.0 - redCabinDom * 0.85);

                    vec3 lavenderSky = vec3(
                        clamp(graded.r * 0.86 + graded.b * 0.22 + 0.04, 0.0, 0.94),
                        graded.g * 0.72 + 0.02,
                        clamp(graded.b * 1.06 + graded.r * 0.14 + 0.05, 0.0, 0.96)
                    );
                    vec3 prussianMountain = vec3(
                        graded.r * 0.48 + 0.01,
                        graded.g * 0.68 + 0.02,
                        clamp(graded.b * 1.14 + shZ * 0.08 + 0.04, 0.0, 0.94)
                    );
                    vec3 nordicMeadow = vec3(
                        graded.r * 0.56 + 0.01,
                        clamp(graded.g * 0.94 + 0.02, 0.0, 0.90),
                        graded.b * 0.66 + 0.02
                    );
                    vec3 brickCabin = vec3(
                        clamp(graded.r * 1.08 + 0.03, 0.0, 0.92),
                        graded.g * 0.46,
                        graded.b * 0.52
                    );

                    vec3 fjordRes = mix(graded, prussianMountain, cobaltMountainGate * 0.78);
                    fjordRes = mix(fjordRes, lavenderSky, brightLavenderSky * 0.82);
                    fjordRes = mix(fjordRes, nordicMeadow, greenMeadowDom * 0.78);
                    fjordRes = mix(fjordRes, brickCabin, redCabinDom * 0.84);
                    chemResult = clamp(fjordRes, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.33) {
                    // 1.30 = Золотая Лестница / Шартрез и Сирень (Ref 11_c26ce4ce.jpg: Lemon-Chartreuse & Amber Highlights, Rose-Lilac Railings/Clearing & Sage-Olive Trees)
                    float warmSunlightDom = clamp((min(graded.r, graded.g * 1.12) - graded.b * 0.88) * 2.1 + hiZ * 0.35, 0.0, 1.0);
                    float foliageSageDom = clamp((graded.g - max(graded.r * 0.92, graded.b * 0.88)) * 2.1, 0.0, 1.0);
                    float lilacMidShadowGate = clamp(1.0 - warmSunlightDom * 0.75 - foliageSageDom * 0.75, 0.0, 1.0);

                    vec3 chartreuseGold = vec3(
                        clamp(graded.r * 1.06 + graded.g * 0.12 + 0.03, 0.0, 0.96),
                        clamp(graded.g * 1.04 + graded.r * 0.08 + 0.02, 0.0, 0.95),
                        graded.b * 0.46 + 0.01
                    );
                    vec3 roseLilacTone = vec3(
                        clamp(graded.r * 0.96 + graded.b * 0.24 + 0.04, 0.0, 0.94),
                        graded.g * 0.64 + 0.02,
                        clamp(graded.b * 0.98 + graded.r * 0.20 + 0.04, 0.0, 0.94)
                    );
                    vec3 sageOlive = vec3(
                        graded.r * 0.76 + 0.02,
                        clamp(graded.g * 0.88 + 0.02, 0.0, 0.90),
                        graded.b * 0.48 + 0.01
                    );

                    vec3 stairRes = mix(graded, roseLilacTone, lilacMidShadowGate * 0.78);
                    stairRes = mix(stairRes, sageOlive, foliageSageDom * 0.76);
                    stairRes = mix(stairRes, chartreuseGold, warmSunlightDom * 0.82);
                    chemResult = clamp(stairRes, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.39) {
                    // 1.36 = Бирюзовая Веранда / Циан и Коралл (Ref 10_ace5fd18.jpg: Electric Sky-Cyan Veranda, Coral-Crimson Bicycle, Pine-Teal Bushes & Chartreuse Lantern)
                    float coralRedDom = clamp((graded.r - max(graded.g * 0.82, graded.b * 0.82)) * 2.25, 0.0, 1.0);
                    float lanternGlowDom = smoothstep(0.72, 0.96, lumC) * clamp((min(graded.r, graded.g) - graded.b * 0.85) * 2.2, 0.0, 1.0);
                    float pineFoliageDom = clamp((graded.g - max(graded.r * 0.88, graded.b * 0.88)) * 2.1, 0.0, 1.0) * (1.0 - lanternGlowDom);
                    float cyanVerandaGate = clamp(1.0 - coralRedDom * 0.88 - lanternGlowDom * 0.85, 0.0, 1.0);

                    vec3 electricCyanWood = vec3(
                        graded.r * 0.44 + hiZ * 0.06,
                        clamp(graded.g * 0.98 + graded.b * 0.18 + 0.02, 0.0, 0.95),
                        clamp(max(graded.b, graded.g) * 1.12 + 0.04, 0.0, 0.97)
                    );
                    vec3 coralCrimson = vec3(
                        clamp(graded.r * 1.12 + 0.04, 0.0, 0.95),
                        graded.g * 0.44 + 0.01,
                        graded.b * 0.42 + 0.01
                    );
                    vec3 pineTealFoliage = vec3(
                        graded.r * 0.46 + 0.01,
                        clamp(graded.g * 0.88 + 0.02, 0.0, 0.90),
                        clamp(graded.b * 0.78 + graded.g * 0.16, 0.0, 0.90)
                    );
                    vec3 chartreuseLantern = vec3(
                        clamp(graded.r * 1.04 + 0.04, 0.0, 0.98),
                        clamp(graded.g * 1.08 + 0.04, 0.0, 0.98),
                        graded.b * 0.56 + 0.04
                    );

                    vec3 verandaRes = mix(graded, electricCyanWood, cyanVerandaGate * 0.82);
                    verandaRes = mix(verandaRes, pineTealFoliage, pineFoliageDom * 0.76);
                    verandaRes = mix(verandaRes, coralCrimson, coralRedDom * 0.86);
                    verandaRes = mix(verandaRes, chartreuseLantern, lanternGlowDom * 0.84);
                    chemResult = clamp(verandaRes, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.45) {
                    // 1.42 = Кислотный Кросс (Ref photo_2026-02-25_20-32-16_5c466961.jpg: Cold Cyan-Turquoise Architecture, Acid Lemon-Yellow Sky & Crimson Shopfronts)
                    float crimsonAccentDom = clamp((graded.r - max(graded.g * 0.76, graded.b * 0.78)) * 2.55, 0.0, 1.0);
                    float maxChAcid = max(graded.r, max(graded.g, graded.b));
                    float minChAcid = min(graded.r, min(graded.g, graded.b));
                    float lowSatSky = 1.0 - smoothstep(0.18, 0.55, maxChAcid - minChAcid);
                    float blueOrNeutralSky = clamp((graded.b - graded.r * 0.72) * 1.85 + lowSatSky * 0.65, 0.0, 1.0);
                    float acidSkyGate = smoothstep(0.56, 0.88, lumC) * (1.0 - smoothstep(0.12, 0.62, clampedUv.y)) * blueOrNeutralSky * (1.0 - crimsonAccentDom);
                    float cyanArchitectureGate = clamp(1.0 - crimsonAccentDom * 0.92 - acidSkyGate * 0.90, 0.0, 1.0);

                    vec3 deepPetrolShadow = vec3(0.02, 0.18, 0.28);
                    vec3 coldTurquoiseMid = vec3(
                        graded.r * 0.22 + 0.02,
                        clamp(graded.g * 0.92 + graded.b * 0.22 + 0.04, 0.0, 0.94),
                        clamp(max(graded.b, graded.g) * 1.14 + 0.06, 0.0, 0.97)
                    );
                    vec3 cyanArchTone = mix(deepPetrolShadow, coldTurquoiseMid, smoothstep(0.04, 0.52, lumC));
                    vec3 acidYellowSky = vec3(
                        clamp(0.84 + lumC * 0.14, 0.0, 0.98),
                        clamp(0.90 + lumC * 0.08, 0.0, 0.98),
                        0.12 + (1.0 - smoothstep(0.62, 0.94, lumC)) * 0.16
                    );
                    vec3 crimsonShopfront = vec3(
                        clamp(graded.r * 1.18 + 0.06, 0.0, 0.97),
                        graded.g * 0.26 + 0.01,
                        graded.b * 0.18 + 0.01
                    );

                    vec3 acidRes = mix(graded, cyanArchTone, cyanArchitectureGate * 0.86);
                    acidRes = mix(acidRes, acidYellowSky, acidSkyGate * 0.88);
                    acidRes = mix(acidRes, crimsonShopfront, crimsonAccentDom * 0.90);
                    chemResult = clamp(acidRes, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.51) {
                    // 1.48 = Ночной Неон 800 (Ref photo_2022-02-28_12-06-21_d9b2acc4.jpg: Deep Cyan-Teal Twilight, Electric-Blue Sign Glow & Ruby-Red Curb Halation)
                    float warmRedCurbDom = clamp((graded.r - max(graded.g * 0.82, graded.b * 0.80)) * 2.35, 0.0, 1.0);
                    float coolSignDom = clamp((graded.b - graded.r * 0.78) * 2.15 + smoothstep(0.64, 0.94, lumC) * 0.55, 0.0, 1.0) * (1.0 - warmRedCurbDom);
                    float greenVinesDom = clamp((graded.g - max(graded.r * 0.88, graded.b * 0.86)) * 2.15, 0.0, 1.0);
                    float lowerRoadCurbZone = smoothstep(0.46, 0.88, clampedUv.y);

                    vec3 tealTwilightBase = vec3(
                        graded.r * 0.56 + 0.02,
                        clamp(graded.g * 0.88 + 0.04, 0.0, 0.92),
                        clamp(graded.b * 1.08 + 0.06, 0.0, 0.96)
                    );
                    vec3 forestOliveVines = vec3(
                        graded.r * 0.52 + 0.02,
                        clamp(graded.g * 0.84 + 0.02, 0.0, 0.88),
                        graded.b * 0.54 + 0.02
                    );
                    vec3 rubyCurbAccent = vec3(
                        clamp(graded.r * 1.18 + 0.08, 0.0, 0.98),
                        graded.g * 0.28 + 0.01,
                        graded.b * 0.34 + 0.02
                    );
                    vec3 electricBlueAura = max(bloomNear * 0.75, bloomWide * 1.18) * vec3(0.14, 0.52, 1.38);
                    vec3 rubyHalationScatter = (halationGlow * 0.85 + bloomWide * 0.35) * vec3(1.16, 0.14, 0.28);

                    vec3 neonRes = mix(graded, tealTwilightBase, (1.0 - warmRedCurbDom * 0.85) * 0.80);
                    neonRes = mix(neonRes, forestOliveVines, greenVinesDom * 0.72);
                    neonRes = mix(neonRes, rubyCurbAccent, warmRedCurbDom * 0.88);
                    neonRes += electricBlueAura * (0.42 + 0.48 * coolSignDom) * (1.0 - lowerRoadCurbZone * 0.45);
                    neonRes += rubyHalationScatter * (0.34 + 0.52 * max(warmRedCurbDom, lowerRoadCurbZone * smoothstep(0.28, 0.78, lumC)));
                    chemResult = clamp(neonRes, vec3(0.0), vec3(1.0));
                }
                } else {
                if (uFilmChemistry < 1.57) {
                    // 1.54 = Маджента Аура (Ref photo_2026-02-14_15-50-13_0eb85f95.jpg: Pale Cyan Subject, Vivid Hot-Pink Contour Aura, Magenta IR Sky & Warm-Brown Shadows)
                    float upperSkyRegion = (1.0 - smoothstep(0.12, 0.68, clampedUv.y));
                    float lowerSubjectRegion = smoothstep(0.24, 0.78, clampedUv.y);
                    float brightSubjectMask = smoothstep(0.46, 0.84, lumC) * lowerSubjectRegion;
                    float skyCloudMask = smoothstep(0.32, 0.86, lumC) * upperSkyRegion * (1.0 - brightSubjectMask * 0.75);
                    float darkTreeGroundMask = clamp(1.0 - smoothstep(0.06, 0.48, lumC), 0.0, 1.0);

                    // Contrast contour boundary detection between bright subject and darker surroundings
                    float bNearLum = dot(bloomNear, vec3(0.2126, 0.7152, 0.0722));
                    float bWideLum = dot(bloomWide, vec3(0.2126, 0.7152, 0.0722));
                    float outerRimDelta = max(0.0, max(bNearLum, bWideLum * 1.08) - lumC);
                    float innerRimEdge = smoothstep(0.36, 0.74, lumC) * (1.0 - smoothstep(0.74, 0.94, lumC)) * clamp((bNearLum - bWideLum) * 2.5 + 0.35, 0.0, 1.0);
                    float contourAuraMask = clamp(smoothstep(0.015, 0.24, outerRimDelta) * (1.0 - smoothstep(0.62, 0.90, lumC)) + innerRimEdge * 0.42, 0.0, 1.0);

                    vec3 crushedWarmBrownShadow = vec3(
                        graded.r * 0.58 + 0.03,
                        graded.g * 0.34 + 0.015,
                        graded.b * 0.12 + 0.005
                    );
                    vec3 magentaIrSky = mix(
                        vec3(0.76, 0.28, 0.54),
                        vec3(0.95, 0.78, 0.88),
                        smoothstep(0.42, 0.90, lumC)
                    );
                    vec3 icyCyanSubject = vec3(
                        clamp(0.68 + lumC * 0.24, 0.0, 0.95),
                        clamp(0.80 + lumC * 0.17, 0.0, 0.97),
                        clamp(0.92 + lumC * 0.08, 0.0, 0.99)
                    );
                    vec3 hotPinkContour = vec3(1.00, 0.08, 0.52);

                    vec3 irRes = mix(graded, crushedWarmBrownShadow, darkTreeGroundMask * 0.86);
                    irRes = mix(irRes, magentaIrSky, skyCloudMask * 0.84);
                    irRes = mix(irRes, icyCyanSubject, brightSubjectMask * 0.88);
                    irRes = mix(irRes, hotPinkContour, contourAuraMask * 0.78);
                    irRes += hotPinkContour * contourAuraMask * 0.28;
                    chemResult = clamp(irRes, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.63) {
                    // 1.60 = Солнечный Блум (Ref photo_2025-07-20_19-51-37_0c379013.jpg: Wide Golden Solar Backlight Diffusion, Sunlit Lime-Emerald Grass & Cyan-Blue Shadow Pavement)
                    float foliageGreenDom = clamp((graded.g - max(graded.r * 0.86, graded.b * 0.84)) * 2.25, 0.0, 1.0);
                    float maxChSol = max(graded.r, max(graded.g, graded.b));
                    float minChSol = min(graded.r, min(graded.g, graded.b));
                    float neutralPavementGate = (1.0 - smoothstep(0.16, 0.48, maxChSol - minChSol)) * (1.0 - foliageGreenDom);
                    float coolShadowPavement = neutralPavementGate * (1.0 - smoothstep(0.18, 0.68, lumC));
                    float sunlitGrassGate = foliageGreenDom * smoothstep(0.28, 0.78, lumC);
                    float deepForestShadow = foliageGreenDom * (1.0 - smoothstep(0.08, 0.42, lumC));

                    vec3 cyanBlueAsphalt = vec3(
                        graded.r * 0.56 + 0.01,
                        clamp(graded.g * 0.86 + 0.02, 0.0, 0.88),
                        clamp(graded.b * 1.18 + 0.05, 0.0, 0.95)
                    );
                    vec3 sunlitLimeGrass = vec3(
                        clamp(graded.r * 1.06 + graded.g * 0.14 + 0.02, 0.0, 0.94),
                        clamp(graded.g * 1.08 + 0.03, 0.0, 0.96),
                        graded.b * 0.42 + 0.01
                    );
                    vec3 darkEmeraldPine = vec3(
                        graded.r * 0.44 + 0.005,
                        graded.g * 0.72 + 0.01,
                        graded.b * 0.48 + 0.005
                    );
                    vec3 solarBacklightGlow = (bloomNear * 0.42 + bloomWide * 0.92) * vec3(1.24, 0.82, 0.32);

                    vec3 solRes = mix(graded, cyanBlueAsphalt, coolShadowPavement * 0.78);
                    solRes = mix(solRes, darkEmeraldPine, deepForestShadow * 0.80);
                    solRes = mix(solRes, sunlitLimeGrass, sunlitGrassGate * 0.82);
                    solRes += solarBacklightGlow * 0.52 * (1.0 - 0.55 * smoothstep(0.72, 0.98, lumC));
                    chemResult = clamp(solRes, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.69) {
                    // 1.66 = Техниколор 2-Strip (1920s Two-Color Cinema Print: Coral-Terracotta Red & Emerald-Turquoise Cyan)
                    float warmRec = clamp(graded.r * 0.76 + graded.g * 0.24, 0.0, 1.0);
                    float coolRec = clamp(graded.g * 0.62 + graded.b * 0.38, 0.0, 1.0);
                    float warmDom = clamp((graded.r - max(graded.g * 0.85, graded.b * 0.75)) * 2.4, 0.0, 1.0);
                    float coolDom = clamp((max(graded.g, graded.b) - graded.r * 0.82) * 2.1, 0.0, 1.0);

                    // 2-Strip complementary dye matrix: pure cobalt/violet collapses into sea-turquoise, yellow shifts to coral-amber
                    vec3 twoStripBase = vec3(
                        clamp(warmRec * 1.12 - coolRec * 0.10 + 0.01, 0.0, 1.0),
                        clamp(coolRec * 0.94 + warmRec * 0.14, 0.0, 1.0),
                        clamp(coolRec * 0.82 - warmRec * 0.16 + 0.02, 0.0, 1.0)
                    );
                    vec3 coralTerracotta = vec3(
                        clamp(lumC * 1.18 + 0.06, 0.0, 1.0),
                        clamp(lumC * 0.54 + 0.02, 0.0, 0.92),
                        clamp(lumC * 0.32, 0.0, 0.75)
                    );
                    vec3 emeraldTurquoise = vec3(
                        clamp(lumC * 0.28, 0.0, 0.72),
                        clamp(lumC * 0.98 + 0.03, 0.0, 0.96),
                        clamp(lumC * 0.88 + 0.04, 0.0, 0.94)
                    );
                    vec3 tc2 = mix(twoStripBase, coralTerracotta, warmDom * 0.58);
                    tc2 = mix(tc2, emeraldTurquoise, coolDom * 0.56);
                    // Creamy silver-nitrate highlight roll-off
                    vec3 creamHi = vec3(1.00, 0.95, 0.86) * lumC;
                    tc2 = mix(tc2, creamHi, smoothstep(0.76, 0.98, lumC) * 0.42);
                    chemResult = clamp(tc2, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.75) {
                    // 1.72 = Метрополис (LomoChrome Metropolis: Gritty Desaturated Urban S-Curve, Olive-Charcoal Shadows & Punchy Amber/Crimson Street Accents)
                    float warmStreetAccent = clamp((graded.r - graded.b * 1.12) * 2.35, 0.0, 1.0)
                                           * smoothstep(0.08, 0.32, graded.r - min(graded.g, graded.b));
                    float skyPewterMask = clamp((graded.b - graded.r * 0.88) * 2.1, 0.0, 1.0) * smoothstep(0.32, 0.85, lumC);
                    float shadowMask = 1.0 - smoothstep(0.06, 0.48, lumC);

                    // High-contrast urban S-curve on luminance
                    float metroLuma = smoothstep(0.03, 0.97, lumC);
                    metroLuma = mix(lumC, metroLuma * metroLuma * (3.0 - 2.0 * metroLuma), 0.52);

                    vec3 desaturatedUrban = mix(vec3(metroLuma), graded, 0.34);
                    // Olive-graphite shadow cast & cool stone midtones
                    vec3 oliveGraphite = desaturatedUrban * vec3(0.88, 0.95, 0.84) + vec3(0.008, 0.016, 0.010) * shadowMask;
                    // Bleached cool pewter-cyan sky
                    vec3 pewterSky = vec3(metroLuma * 0.84, metroLuma * 0.95, min(1.0, metroLuma * 0.98 + 0.03));
                    // Protected & intensified amber/crimson/yellow street signs, taxis & skin accents
                    vec3 punchyWarm = vec3(
                        clamp(graded.r * 1.14 + 0.02, 0.0, 1.0),
                        clamp(graded.g * 0.88 + graded.r * 0.08, 0.0, 0.96),
                        graded.b * 0.48
                    );

                    vec3 metroRes = mix(oliveGraphite, pewterSky, skyPewterMask * 0.68);
                    metroRes = mix(metroRes, punchyWarm, warmStreetAccent * 0.84);
                    chemResult = clamp(metroRes, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.81) {
                    // 1.78 = Цианотипия + Золото (Prussian Blue Iron-Ferrocyanide Print with Antique Gold & Ivory Highlights)
                    float shadowZone = 1.0 - smoothstep(0.0, 0.46, lumC);
                    float midZone = smoothstep(0.10, 0.52, lumC) * (1.0 - smoothstep(0.52, 0.88, lumC));
                    float goldHiZone = smoothstep(0.44, 0.88, lumC);
                    float ivoryPeak = smoothstep(0.76, 0.99, lumC);

                    vec3 deepPrussian = vec3(0.03, 0.13, 0.32) * (0.25 + 1.45 * lumC);
                    vec3 cyanotypeMid = vec3(0.10, 0.42, 0.68) * (0.35 + 0.95 * lumC);
                    vec3 antiqueGold = vec3(0.96, 0.78, 0.46) * (0.45 + 0.65 * lumC);
                    vec3 warmIvoryPaper = vec3(1.00, 0.96, 0.86) * lumC;

                    // Subtle retention of original warm vs cool separation so portraits keep dimensional depth
                    float origWarmth = clamp((graded.r - graded.b) * 1.35, -0.35, 0.45);
                    vec3 cyanoBase = deepPrussian * shadowZone + cyanotypeMid * midZone;
                    cyanoBase = mix(cyanoBase, antiqueGold, clamp(goldHiZone + max(0.0, origWarmth) * 0.32, 0.0, 1.0));
                    cyanoBase = mix(cyanoBase, warmIvoryPaper, ivoryPeak * 0.82);
                    cyanoBase = mix(cyanoBase, graded, 0.14);
                    chemResult = clamp(cyanoBase, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.87) {
                    // 1.84 = Селен и Уран (Darkroom Dual Silver Toning: Deep Eggplant-Selenium Shadows, Copper-Uranium Midtones & Silver-Ivory Highlights)
                    float selShadow = 1.0 - smoothstep(0.04, 0.48, lumC);
                    float uranMid = smoothstep(0.14, 0.48, lumC) * (1.0 - smoothstep(0.48, 0.84, lumC));
                    float silverHi = smoothstep(0.54, 0.96, lumC);

                    vec3 seleniumPlum = vec3(
                        lumC * 0.78 + 0.022,
                        lumC * 0.58 + 0.008,
                        lumC * 0.88 + 0.036
                    );
                    vec3 uraniumCopper = vec3(
                        clamp(lumC * 1.18 + 0.04, 0.0, 0.98),
                        clamp(lumC * 0.74 + 0.01, 0.0, 0.90),
                        lumC * 0.50
                    );
                    vec3 silverPlatinum = vec3(
                        clamp(lumC * 0.97 + 0.02, 0.0, 1.0),
                        clamp(lumC * 0.98 + 0.02, 0.0, 1.0),
                        clamp(lumC * 1.02 + 0.03, 0.0, 1.0)
                    );

                    vec3 dualTone = mix(seleniumPlum, uraniumCopper, clamp(uranMid * 1.15 + clamp(graded.r - graded.b, 0.0, 0.35), 0.0, 1.0));
                    dualTone = mix(dualTone, seleniumPlum, selShadow * 0.75);
                    dualTone = mix(dualTone, silverPlatinum, silverHi * 0.86);
                    dualTone = mix(dualTone, graded, 0.18);
                    chemResult = clamp(dualTone, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.93) {
                    // 1.90 = Американская ночь (Classic Hollywood Day-for-Night: Cobalt-Indigo Twilight, Compressed Cyan Sky, Warm Tungsten Windows & Lunar Rim)
                    float blueSkyGate = clamp((graded.b - graded.r * 0.82) * 2.2, 0.0, 1.0) * smoothstep(0.32, 0.88, lumC);
                    float warmLampGate = clamp((graded.r - graded.b * 1.18) * 2.6, 0.0, 1.0) * smoothstep(0.42, 0.92, graded.r);
                    float lunarRimGate = smoothstep(0.68, 0.96, lumC) * (1.0 - blueSkyGate * 0.75);

                    // Underexposed twilight luminance curve (-1.1 EV feel with compressed sky)
                    float nightLuma = pow(clamp(lumC, 0.0, 1.0), 1.38) * (0.72 - 0.28 * blueSkyGate);
                    vec3 indigoTwilight = vec3(
                        nightLuma * 0.38 + graded.r * 0.10,
                        nightLuma * 0.62 + graded.g * 0.14,
                        clamp(nightLuma * 1.26 + graded.b * 0.22 + 0.025, 0.0, 0.96)
                    );
                    // Preserve warm amber tungsten streetlamps / windows / skin warmth
                    vec3 tungstenGlow = vec3(
                        clamp(graded.r * 1.06 + 0.03, 0.0, 0.98),
                        clamp(graded.g * 0.76 + 0.01, 0.0, 0.88),
                        graded.b * 0.46
                    );
                    // Silvery-cyan moonlight specular rim
                    vec3 moonlightSilver = vec3(0.74, 0.88, 1.00) * lumC;

                    vec3 dfnRes = mix(indigoTwilight, tungstenGlow, warmLampGate * 0.78);
                    dfnRes = mix(dfnRes, moonlightSilver, lunarRimGate * 0.48);
                    chemResult = clamp(dfnRes, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 1.99) {
                    // 1.96 = Аквамарин-Неон (Flash-Aquamarine Denim & Skin Cross-Tone + Blazing Orange-Red Marquee Bulbs)
                    float warmBulbGate = clamp((graded.r - graded.b * 1.04) * 2.5, 0.0, 1.0) * smoothstep(0.30, 0.84, graded.r);
                    float shadowMask = smoothstep(0.02, 0.22, lumC);
                    vec3 aquaFlash = vec3(
                        lumC * 0.42 + graded.r * 0.14,
                        clamp(lumC * 0.98 + graded.g * 0.14, 0.0, 0.97),
                        clamp(lumC * 1.12 + graded.b * 0.18 + 0.015 * shadowMask, 0.0, 1.0)
                    );
                    float hotCore = smoothstep(0.68, 0.96, graded.r) * smoothstep(0.42, 0.88, graded.g);
                    vec3 marqueeFlame = mix(
                        vec3(clamp(graded.r * 1.14 + 0.05, 0.0, 1.0), clamp(graded.g * 0.56 + 0.02, 0.0, 0.86), graded.b * 0.14),
                        vec3(1.00, 0.80, 0.36),
                        hotCore * 0.62
                    );
                    vec3 marqueeBlend = mix(aquaFlash, marqueeFlame, clamp(warmBulbGate * 0.92, 0.0, 1.0));
                    chemResult = clamp(mix(marqueeBlend, graded, 0.08), vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 2.05) {
                    // 2.02 = Ортохром 1920 (Orthochromatic Portrait & Architecture: Red-Blind Bronze-Graphite Skin/Brick & Luminous Porcelain-Cyan Skies)
                    float orthoSensitivity = clamp(graded.b * 0.56 + graded.g * 0.38 + graded.r * 0.06, 0.0, 1.0);
                    float redAbsorption = clamp((graded.r - max(graded.g * 0.88, graded.b * 0.82)) * 2.35, 0.0, 1.0);
                    float coolSkyWater = clamp((max(graded.b, graded.g * 0.92) - graded.r * 0.84) * 2.2, 0.0, 1.0);
                    float orthoS = smoothstep(0.02, 0.96, orthoSensitivity);
                    orthoS = mix(orthoSensitivity, orthoS * orthoS * (3.0 - 2.0 * orthoS), 0.55);

                    vec3 bronzeGraphite = vec3(
                        orthoS * 0.78 + graded.r * 0.14,
                        orthoS * 0.72 + graded.g * 0.12,
                        orthoS * 0.68 + graded.b * 0.10
                    ) * (1.0 - 0.34 * redAbsorption);
                    vec3 porcelainCyan = vec3(
                        clamp(orthoS * 0.80 + 0.03, 0.0, 0.96),
                        clamp(orthoS * 1.04 + 0.04, 0.0, 0.98),
                        clamp(orthoS * 1.18 + 0.06, 0.0, 1.0)
                    );
                    vec3 orthoRes = mix(bronzeGraphite, porcelainCyan, clamp(coolSkyWater * 0.76 + smoothstep(0.45, 0.92, orthoS) * 0.45, 0.0, 1.0));
                    chemResult = clamp(orthoRes, vec3(0.0), vec3(1.0));
                } else if (uFilmChemistry < 2.11) {
                    // 2.08 = Ночной пуш 3200 (High-ISO Cinema Push: Deep Malachite-Emerald Shadows & Molten Copper-Tungsten Highlights)
                    float shPush = 1.0 - smoothstep(0.04, 0.56, lumC);
                    float warmLightGate = clamp((graded.r - graded.b * 0.94) * 2.3 + smoothstep(0.48, 0.92, lumC) * 0.45, 0.0, 1.0);
                    float pushCurve = smoothstep(0.02, 0.96, lumC);

                    vec3 malachiteShadow = vec3(
                        graded.r * 0.42 + 0.008,
                        clamp(graded.g * 0.96 + 0.038 * shPush + 0.015, 0.0, 0.92),
                        clamp(graded.b * 0.84 + graded.g * 0.18 + 0.024 * shPush, 0.0, 0.90)
                    );
                    vec3 moltenTungsten = vec3(
                        clamp(graded.r * 1.18 + 0.05, 0.0, 1.0),
                        clamp(graded.g * 0.86 + pushCurve * 0.10, 0.0, 0.95),
                        graded.b * 0.42
                    );
                    vec3 pushRes = mix(malachiteShadow, moltenTungsten, clamp(warmLightGate * 0.86 + smoothstep(0.38, 0.86, lumC) * 0.35, 0.0, 1.0));
                    chemResult = clamp(pushRes, vec3(0.0), vec3(1.0));
                } else {
                    // 2.14 = Слайд Вельвет (High-Density E-6 Reversal Slide: Deep Ultramarine Cobalt, Velvet Emerald & Ruby-Amber Sunset)
                    float blueDomV = clamp((graded.b - max(graded.r * 0.85, graded.g * 0.88)) * 2.4, 0.0, 1.0);
                    float greenDomV = clamp((graded.g - max(graded.r * 0.88, graded.b * 0.86)) * 2.3, 0.0, 1.0);
                    float warmDomV = clamp((graded.r - graded.b * 0.88) * 2.2, 0.0, 1.0);

                    vec3 slideS = smoothstep(vec3(0.02), vec3(0.98), graded);
                    vec3 velvetBase = mix(graded, slideS, 0.42);
                    // Subtractive dye darkening on saturated primaries
                    float dyeAbsorb = exp(-(blueDomV * 0.32 + greenDomV * 0.28 + warmDomV * 0.26) * (1.0 - 0.55 * hiZ));
                    vec3 deepCobalt = vec3(velvetBase.r * 0.62, velvetBase.g * 0.84, clamp(velvetBase.b * 1.24 + 0.03, 0.0, 0.98));
                    vec3 deepEmerald = vec3(velvetBase.r * 0.64, clamp(velvetBase.g * 1.10 + 0.02, 0.0, 0.95), velvetBase.b * 0.68);
                    vec3 rubyAmber = vec3(clamp(velvetBase.r * 1.18 + 0.03, 0.0, 0.99), clamp(velvetBase.g * 0.88 + 0.01, 0.0, 0.94), velvetBase.b * 0.52);

                    vec3 velvetRes = velvetBase * mix(1.0, dyeAbsorb, 0.72);
                    velvetRes = mix(velvetRes, deepCobalt, blueDomV * 0.78);
                    velvetRes = mix(velvetRes, deepEmerald, greenDomV * 0.74);
                    velvetRes = mix(velvetRes, rubyAmber, warmDomV * 0.80);
                    chemResult = clamp(velvetRes, vec3(0.0), vec3(1.0));
                }

                }
                // Preserve natural luminance structure (with full solarized/cross depth for 1.12 and > 1.39)
                float lumaPreserveWeight = ((uFilmChemistry > 1.09 && uFilmChemistry < 1.15) || uFilmChemistry > 1.39) ? 0.22 : 0.58;
                float chemLuma = dot(chemResult, vec3(0.2126, 0.7152, 0.0722));
                chemResult = clamp(chemResult + vec3(lumC - chemLuma) * lumaPreserveWeight, vec3(0.0), vec3(1.0));
                if (shiftMix <= 1.0) {
                    graded = mix(graded, chemResult, clamp(shiftMix * 0.88, 0.0, 1.0));
                } else {
                    float overdrive = clamp(shiftMix - 1.0, 0.0, 0.25) * 4.0; // [0..1] for 100%..125%
                    vec3 baseBlend = mix(graded, chemResult, 0.88);
                    vec3 boostedChem = mix(baseBlend, chemResult, overdrive * 0.85) + (chemResult - graded) * (overdrive * 0.18);
                    graded = clamp(boostedChem, vec3(0.0), vec3(1.0));
                }
            }

            // 2.7b Dedicated spectral profiles (0 = Off)
            if (uSpectralProfile >= 84 && uSpectralProfile <= 247) {
            if (uSpectralProfile >= 238 && uSpectralProfile <= 247) {
                graded = prismPrint(clamp(graded,0.,1.),uSpectralProfile);
            } else if (uSpectralProfile >= 232 && uSpectralProfile <= 237) {
                graded = lanternDyes(clamp(graded,0.,1.),uSpectralProfile);
            } else if (uSpectralProfile >= 226 && uSpectralProfile <= 231) {
                graded = mirageDyes(clamp(graded,0.,1.),uSpectralProfile);
            } else if (uSpectralProfile >= 216 && uSpectralProfile <= 225) {
                graded = phosphorDyes(clamp(graded,0.,1.),uSpectralProfile);
            } else if (uSpectralProfile >= 196 && uSpectralProfile <= 215) {
                graded = mythDyes(clamp(graded, 0.0, 1.0), uSpectralProfile);
            } else if (uSpectralProfile >= 188 && uSpectralProfile <= 195) {
                graded = lookingGlassDyes(clamp(graded, 0.0, 1.0), uSpectralProfile);
            } else if (uSpectralProfile >= 178 && uSpectralProfile <= 187) {
                graded = fableDyes(clamp(graded, 0.0, 1.0), uSpectralProfile);
            } else if (uSpectralProfile >= 173 && uSpectralProfile <= 177) {
                graded = districtDyes(clamp(graded, 0.0, 1.0), uSpectralProfile);
            } else if (uSpectralProfile >= 156 && uSpectralProfile <= 172) {
                graded = cityDyes(clamp(graded, 0.0, 1.0), uSpectralProfile);
            } else if (uSpectralProfile >= 125 && uSpectralProfile <= 155) {
                graded = nightDyes(clamp(graded, 0.0, 1.0), uSpectralProfile);
            } else if (uSpectralProfile >= 120 && uSpectralProfile <= 124) {
                graded = lightPrint(clamp(graded, 0.0, 1.0), uSpectralProfile);
            } else if (uSpectralProfile >= 110 && uSpectralProfile <= 119) {
                graded = referenceRegrade(graded, uSpectralProfile);
            } else if (uSpectralProfile >= 97 && uSpectralProfile <= 109) {
                graded = vividPrintColor(graded, uSpectralProfile);
            } else if (uSpectralProfile >= 84 && uSpectralProfile <= 96) {
                graded = curatedColor(graded, uSpectralProfile);
            }
            }
            #ifdef LEGACY_DYES
            else if (uSpectralProfile > 0) {
                float spLum = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float spMax = max(graded.r, max(graded.g, graded.b));
                float spMin = min(graded.r, min(graded.g, graded.b));
                float spChroma = spMax - spMin;
                float spSh = 1.0 - smoothstep(0.04, 0.44, spLum);
                float spHi = smoothstep(0.46, 0.94, spLum);
                vec3 spOut = graded;

                if (uSpectralProfile == 1) {
                    // Profile 1 = Глянец 98 (Editorial Gloss Portrait: Cool Porcelain Skin, Cyan-Navy Hair Sheen & Coral-Vermilion Accents)
                    float warmCoralDom = clamp((graded.r - max(graded.g * 0.80, graded.b * 0.82)) * 2.35, 0.0, 1.0);
                    float coolDarkSheen = smoothstep(0.03, 0.16, spLum) * (1.0 - smoothstep(0.20, 0.48, spLum)) * (1.0 - warmCoralDom * 0.85);
                    float porcelainHi = smoothstep(0.56, 0.94, spLum) * (1.0 - warmCoralDom * 0.75);

                    vec3 cyanHairTint = vec3(
                        graded.r * 0.82,
                        clamp(graded.g * 0.96 + 0.015, 0.0, 0.96),
                        clamp(graded.b * 1.16 + 0.035, 0.0, 0.98)
                    );
                    vec3 retroCoral = vec3(
                        clamp(graded.r * 1.12 + 0.035, 0.0, 0.98),
                        clamp(graded.g * 0.84 + 0.015, 0.0, 0.92),
                        graded.b * 0.76
                    );
                    vec3 ivoryGloss = vec3(
                        clamp(graded.r * 0.98 + 0.02, 0.0, 0.99),
                        clamp(graded.g * 1.01 + 0.02, 0.0, 0.99),
                        clamp(graded.b * 1.04 + 0.025, 0.0, 1.00)
                    );
                    spOut = mix(graded, cyanHairTint, coolDarkSheen * 0.52);
                    spOut = mix(spOut, retroCoral, warmCoralDom * 0.68);
                    spOut = mix(spOut, ivoryGloss, porcelainHi * 0.42);
                } else if (uSpectralProfile == 2) {
                    // Profile 2 = Янтарный Смог (Dense Cadmium-Amber Atmosphere vs Cool Dusty Slate-Lavender Concrete & Silhouettes)
                    float neutralCoolMask = (1.0 - smoothstep(0.14, 0.46, spChroma)) + clamp((graded.b - graded.r * 0.85) * 1.8, 0.0, 1.0);
                    float skyUpperMask = (1.0 - smoothstep(0.14, 0.76, clampedUv.y)) * smoothstep(0.42, 0.84, spLum) * clamp(neutralCoolMask * 0.72 + 0.32, 0.0, 1.0);
                    float warmMidMask = clamp((min(graded.r, graded.g * 1.10) - graded.b * 0.92) * 2.0, 0.0, 1.0) * (1.0 - skyUpperMask * 0.6);
                    float coolShadowSlate = (1.0 - smoothstep(0.06, 0.56, spLum)) * (1.0 - warmMidMask * 0.75);

                    vec3 smogAmberSky = vec3(
                        clamp(0.86 + spLum * 0.14, 0.0, 0.99),
                        clamp(0.46 + spLum * 0.34, 0.0, 0.84),
                        clamp(0.07 + spLum * 0.14, 0.0, 0.28)
                    );
                    vec3 dustySlate = vec3(
                        graded.r * 0.82 + 0.025,
                        graded.g * 0.86 + 0.030,
                        clamp(graded.b * 1.04 + 0.055, 0.0, 0.94)
                    );
                    vec3 concreteOchre = vec3(
                        clamp(graded.r * 1.04 + 0.02, 0.0, 0.92),
                        clamp(graded.g * 0.96 + 0.015, 0.0, 0.88),
                        graded.b * 0.66
                    );
                    spOut = mix(graded, dustySlate, coolShadowSlate * 0.70);
                    spOut = mix(spOut, concreteOchre, warmMidMask * 0.62);
                    spOut = mix(spOut, smogAmberSky, skyUpperMask * 0.74);
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_2C = """
                } else if (uSpectralProfile == 3) {
                    // Profile 3 = Кобальт и Охра (Blue Hour Reversal Slide: Electric Cobalt-Cerulean Shadows vs Glowing Sodium-Gold Facades)
                    float coolBlueGate = clamp((graded.b - graded.r * 0.82) * 2.2 + (1.0 - smoothstep(0.10, 0.45, spChroma)) * spSh * 0.65, 0.0, 1.0);
                    float warmGoldGate = clamp((min(graded.r, graded.g * 1.15) - graded.b * 0.96) * 2.25, 0.0, 1.0);
                    float scarletAccent = clamp((graded.r - max(graded.g * 1.08, graded.b * 1.08)) * 2.5, 0.0, 1.0);

                    vec3 royalCobalt = vec3(
                        graded.r * 0.56 + 0.01,
                        clamp(graded.g * 0.82 + 0.02, 0.0, 0.94),
                        clamp(graded.b * 1.24 + 0.055, 0.0, 0.98)
                    );
                    vec3 sodiumOchre = vec3(
                        clamp(graded.r * 1.14 + 0.03, 0.0, 0.98),
                        clamp(graded.g * 0.98 + 0.015, 0.0, 0.92),
                        graded.b * 0.52
                    );
                    vec3 vermilionTrim = vec3(
                        clamp(graded.r * 1.18 + 0.04, 0.0, 0.98),
                        graded.g * 0.50,
                        graded.b * 0.42
                    );
                    spOut = mix(graded, royalCobalt, coolBlueGate * 0.74);
                    spOut = mix(spOut, sodiumOchre, warmGoldGate * 0.74);
                    spOut = mix(spOut, vermilionTrim, scarletAccent * 0.72);
                } else if (uSpectralProfile == 4) {
                    // Profile 4 = Ночной Причал (Velvet Mahogany-Crimson Night, Electric Glacial Aqua Hull, Neon Fuchsia Lights & Acid Emerald Accents)
                    float nightBgGate = 1.0 - smoothstep(0.03, 0.28, spLum);
                    float fuchsiaPeakGate = smoothstep(0.68, 0.96, spLum) * clamp((graded.r - graded.b * 0.70) * 1.85 + 0.48, 0.0, 1.0);
                    float scarletLineDom = clamp((graded.r - max(graded.g * 1.08, graded.b * 1.02)) * 2.45, 0.0, 1.0) * (1.0 - nightBgGate * 0.7);
                    float emeraldLineDom = clamp((graded.g - max(graded.r * 0.90, graded.b * 0.86)) * 2.35, 0.0, 1.0);
                    float aquaHullGate = smoothstep(0.16, 0.76, spLum) * (1.0 - fuchsiaPeakGate * 0.82) * (1.0 - scarletLineDom * 0.85) * (1.0 - emeraldLineDom * 0.75);

                    vec3 mahoganyNight = vec3(
                        clamp(0.155 + spLum * 0.52, 0.0, 0.48),
                        clamp(0.032 + spLum * 0.16, 0.0, 0.22),
                        clamp(0.018 + spLum * 0.09, 0.0, 0.14)
                    );
                    vec3 electricAqua = vec3(
                        clamp(graded.r * 0.24 + 0.03, 0.0, 0.65),
                        clamp(0.32 + spLum * 0.72 + graded.g * 0.18, 0.0, 0.96),
                        clamp(0.46 + spLum * 0.62 + graded.b * 0.18, 0.0, 0.98)
                    );
                    vec3 hotFuchsia = vec3(
                        clamp(0.92 + spHi * 0.07, 0.0, 0.99),
                        clamp(0.14 + smoothstep(0.84, 0.99, spLum) * 0.58, 0.0, 0.92),
                        clamp(0.62 + spHi * 0.34, 0.0, 0.98)
                    );
                    vec3 acidEmerald = vec3(
                        graded.r * 0.32,
                        clamp(0.44 + spLum * 0.64, 0.0, 0.94),
                        graded.b * 0.22
                    );
                    vec3 vividScarlet = vec3(
                        clamp(graded.r * 1.22 + 0.06, 0.0, 0.98),
                        graded.g * 0.22,
                        graded.b * 0.26
                    );
                    spOut = mix(graded, electricAqua, aquaHullGate * 0.84);
                    spOut = mix(spOut, mahoganyNight, nightBgGate * 0.86);
                    spOut = mix(spOut, acidEmerald, emeraldLineDom * 0.76);
                    spOut = mix(spOut, vividScarlet, scarletLineDom * 0.84);
                    spOut = mix(spOut, hotFuchsia, fuchsiaPeakGate * 0.78);
                } else if (uSpectralProfile == 5) {
                    // Profile 5 = Терракота Ночь (Burnt Terracotta-Crimson Night Sky, Periwinkle-Indigo Facades, Peach Tungsten Windows & Copper Foliage)
                    float upperSkyBand = (1.0 - smoothstep(0.10, 0.66, clampedUv.y));
                    float lowSatRegion = 1.0 - smoothstep(0.12, 0.42, spChroma);
                    float darkSkyGate = upperSkyBand * lowSatRegion * smoothstep(0.02, 0.18, spLum) * (1.0 - smoothstep(0.56, 0.88, spLum));
                    float warmWindowGate = smoothstep(0.54, 0.94, spLum) * clamp((graded.r - graded.b * 0.78) * 1.9 + 0.35, 0.0, 1.0);
                    float foliageCopperGate = clamp((graded.g - max(graded.r * 0.84, graded.b * 0.82)) * 2.25, 0.0, 1.0);
                    float indigoWallGate = smoothstep(0.12, 0.72, spLum) * (1.0 - darkSkyGate * 0.88) * (1.0 - warmWindowGate * 0.85) * (1.0 - foliageCopperGate * 0.78);

                    vec3 burntTerracotta = vec3(
                        clamp(0.42 + spLum * 0.56, 0.0, 0.78),
                        clamp(0.11 + spLum * 0.24, 0.0, 0.34),
                        clamp(0.065 + spLum * 0.14, 0.0, 0.22)
                    );
                    vec3 periwinkleIndigo = vec3(
                        clamp(graded.r * 0.74 + 0.04, 0.0, 0.84),
                        clamp(graded.g * 0.80 + 0.05, 0.0, 0.88),
                        clamp(graded.b * 1.12 + 0.11, 0.0, 0.94)
                    );
                    vec3 copperAutumn = vec3(
                        clamp(graded.r * 1.08 + graded.g * 0.22 + 0.03, 0.0, 0.92),
                        clamp(graded.g * 0.72 + 0.02, 0.0, 0.76),
                        graded.b * 0.42 + 0.01
                    );
                    vec3 tungstenPeach = vec3(
                        clamp(graded.r * 1.12 + 0.05, 0.0, 0.99),
                        clamp(graded.g * 0.92 + 0.03, 0.0, 0.95),
                        clamp(graded.b * 0.74 + 0.02, 0.0, 0.88)
                    );
                    spOut = mix(graded, periwinkleIndigo, indigoWallGate * 0.76);
                    spOut = mix(spOut, copperAutumn, foliageCopperGate * 0.78);
                    spOut = mix(spOut, burntTerracotta, darkSkyGate * 0.84);
                    spOut = mix(spOut, tungstenPeach, warmWindowGate * 0.76);
                } else if (uSpectralProfile == 6) {
                    // Profile 6 = Перламутр XR (Iridescent Metallic Cross: Shimmering Chartreuse-Gold Highlights, Glacial Cyan Midtones & Plum-Ruby Shadows)
                    float plumShadowGate = 1.0 - smoothstep(0.05, 0.34, spLum);
                    float rubySparkDom = clamp((graded.r - max(graded.g * 1.05, graded.b * 1.05)) * 2.5, 0.0, 1.0);
                    float sunlitChartreuseGate = smoothstep(0.42, 0.88, spLum) * clamp((min(graded.r, graded.g * 1.15) - graded.b * 0.72) * 1.65 + 0.42, 0.0, 1.0) * (1.0 - rubySparkDom * 0.85);
                    float glacialCyanGate = smoothstep(0.14, 0.78, spLum) * (1.0 - sunlitChartreuseGate * 0.80) * (1.0 - rubySparkDom * 0.85);

                    vec3 plumBurgundyShadow = vec3(
                        clamp(graded.r * 1.16 + 0.055 * plumShadowGate, 0.0, 0.65),
                        graded.g * 0.68,
                        clamp(graded.b * 1.04 + 0.045 * plumShadowGate, 0.0, 0.65)
                    );
                    vec3 glacialCyanMid = vec3(
                        graded.r * 0.46 + 0.02,
                        clamp(graded.g * 1.04 + 0.04, 0.0, 0.95),
                        clamp(graded.b * 1.18 + 0.08, 0.0, 0.98)
                    );
                    vec3 chartreuseCitrine = vec3(
                        clamp(0.48 + spLum * 0.52, 0.0, 0.96),
                        clamp(0.56 + spLum * 0.46, 0.0, 0.98),
                        clamp(graded.b * 0.42 + 0.04, 0.0, 0.54)
                    );
                    vec3 rubyGlint = vec3(
                        clamp(graded.r * 1.24 + 0.06, 0.0, 0.99),
                        graded.g * 0.34,
                        graded.b * 0.38
                    );
                    spOut = mix(graded, glacialCyanMid, glacialCyanGate * 0.76);
                    spOut = mix(spOut, plumBurgundyShadow, plumShadowGate * 0.82);
                    spOut = mix(spOut, chartreuseCitrine, sunlitChartreuseGate * 0.78);
                    spOut = mix(spOut, rubyGlint, rubySparkDom * 0.84);
                } else if (uSpectralProfile == 7) {
                    // Profile 7 = Фосфор 3200 (Bioluminescent Phosphor Chartreuse-Lime vs Deep Nocturnal Aubergine-Violet)
                    float branchDrive = clamp(spLum * 1.14 + max(0.0, graded.g - graded.b * 0.65) * 0.34, 0.0, 1.0);
                    float aubergineGate = 1.0 - smoothstep(0.08, 0.36, branchDrive);
                    float phosphorMidGate = smoothstep(0.16, 0.72, branchDrive);
                    float mintTipGate = smoothstep(0.76, 0.98, branchDrive);

                    vec3 aubergineNight = vec3(
                        clamp(0.095 + branchDrive * 0.34, 0.0, 0.30),
                        clamp(0.052 + branchDrive * 0.22, 0.0, 0.20),
                        clamp(0.135 + branchDrive * 0.44, 0.0, 0.36)
                    );
                    vec3 phosphorLime = vec3(
                        clamp(0.16 + branchDrive * 0.46, 0.0, 0.64),
                        clamp(0.48 + branchDrive * 0.56, 0.0, 0.98),
                        clamp(0.02 + pow(branchDrive, 2.2) * 0.14, 0.0, 0.20)
                    );
                    vec3 luminousMintPeak = vec3(
                        clamp(0.78 + mintTipGate * 0.18, 0.0, 0.96),
                        clamp(0.95 + mintTipGate * 0.04, 0.0, 0.99),
                        clamp(0.56 + mintTipGate * 0.32, 0.0, 0.90)
                    );
                    spOut = mix(aubergineNight, phosphorLime, phosphorMidGate);
                    spOut = mix(spOut, aubergineNight, aubergineGate * 0.55);
                    spOut = mix(spOut, luminousMintPeak, mintTipGate * 0.84);
                } else if (uSpectralProfile == 8) {
                    // Profile 8 = Сумерки Индиго (Cobalt-Ultramarine Twilight Sky vs Luminous Rose-Coral Glow & Golden Petals)
                    float warmPetalDom = clamp((min(graded.r, graded.g * 1.18) - graded.b * 0.88) * 2.15, 0.0, 1.0);
                    float roseHighlightGate = smoothstep(0.56, 0.94, spLum) * (1.0 - clamp((graded.b - graded.r * 1.10) * 2.0, 0.0, 1.0) * 0.45);
                    float darkFoliageGate = 1.0 - smoothstep(0.03, 0.24, spLum);
                    float cobaltSkyGate = smoothstep(0.10, 0.68, spLum) * (1.0 - warmPetalDom * 0.82) * (1.0 - roseHighlightGate * 0.68);

                    vec3 twilightCobalt = vec3(
                        clamp(graded.r * 0.52 + 0.055, 0.0, 0.68),
                        clamp(graded.g * 0.72 + 0.085, 0.0, 0.82),
                        clamp(graded.b * 1.24 + 0.165, 0.0, 0.97)
                    );
                    vec3 coralGlowHi = vec3(
                        clamp(graded.r * 1.14 + 0.095, 0.0, 0.99),
                        clamp(graded.g * 0.84 + 0.045, 0.0, 0.90),
                        clamp(graded.b * 0.92 + 0.075, 0.0, 0.94)
                    );
                    vec3 amberPetal = vec3(
                        clamp(graded.r * 1.18 + 0.055, 0.0, 0.98),
                        clamp(graded.g * 0.92 + 0.025, 0.0, 0.88),
                        graded.b * 0.54 + 0.03
                    );
                    vec3 deepOliveInk = vec3(
                        clamp(graded.r * 0.74 + 0.028, 0.0, 0.24),
                        clamp(graded.g * 0.84 + 0.038, 0.0, 0.26),
                        clamp(graded.b * 0.88 + 0.042, 0.0, 0.28)
                    );
                    spOut = mix(graded, twilightCobalt, cobaltSkyGate * 0.76);
                    spOut = mix(spOut, deepOliveInk, darkFoliageGate * 0.64);
                    spOut = mix(spOut, amberPetal, warmPetalDom * 0.72);
                    spOut = mix(spOut, coralGlowHi, roseHighlightGate * 0.66);
                } else if (uSpectralProfile == 9) {
                    // Profile 9 = Жалюзи 500T (Nocturnal Hong Kong Cinema: Velvety Emerald-Jade Shadows vs Sodium-Amber Skin & Highlights)
                    float jadeShadowGate = (1.0 - smoothstep(0.05, 0.44, spLum));
                    float coolSlitGate = clamp((max(graded.g, graded.b) - graded.r * 0.88) * 2.15, 0.0, 1.0);
                    float sodiumWarmGate = smoothstep(0.22, 0.88, spLum) * (1.0 - coolSlitGate * 0.78);

                    vec3 emeraldJadeDark = vec3(
                        clamp(graded.r * 0.62 + 0.024, 0.0, 0.44),
                        clamp(graded.g * 0.94 + 0.068, 0.0, 0.54),
                        clamp(graded.b * 0.78 + 0.042, 0.0, 0.46)
                    );
                    vec3 sodiumHoney = vec3(
                        clamp(graded.r * 1.18 + 0.060, 0.0, 0.99),
                        clamp(graded.g * 0.96 + 0.028, 0.0, 0.90),
                        clamp(graded.b * 0.56 + 0.010, 0.0, 0.68)
                    );
                    vec3 fluorescentJade = vec3(
                        clamp(graded.r * 0.68 + 0.02, 0.0, 0.78),
                        clamp(graded.g * 1.12 + 0.065, 0.0, 0.96),
                        clamp(graded.b * 0.82 + 0.03, 0.0, 0.82)
                    );
                    spOut = mix(graded, sodiumHoney, sodiumWarmGate * 0.72);
                    spOut = mix(spOut, emeraldJadeDark, jadeShadowGate * 0.78);
                    spOut = mix(spOut, fluorescentJade, coolSlitGate * 0.62);
                } else if (uSpectralProfile == 10) {
                    // Profile 10 = Призма Тумана (Cold Slate-Teal Fog Atmosphere vs Oxidized Rust-Crimson Foreground Earth)
                    float rustEarthDom = clamp((graded.r - max(graded.g * 0.96, graded.b * 0.94)) * 2.45, 0.0, 1.0) * (1.0 - smoothstep(0.45, 0.82, spLum));
                    float mistUpperGate = smoothstep(0.22, 0.84, spLum) * (1.0 - rustEarthDom * 0.85);
                    float slateShadowGate = (1.0 - smoothstep(0.06, 0.42, spLum)) * (1.0 - rustEarthDom * 0.80);

                    vec3 foggySlateTeal = vec3(
                        clamp(graded.r * 0.70 + 0.075, 0.0, 0.78),
                        clamp(graded.g * 0.86 + 0.115, 0.0, 0.84),
                        clamp(graded.b * 0.98 + 0.135, 0.0, 0.88)
                    );
                    vec3 darkMossSlate = vec3(
                        clamp(graded.r * 0.74 + 0.032, 0.0, 0.42),
                        clamp(graded.g * 0.86 + 0.052, 0.0, 0.48),
                        clamp(graded.b * 0.84 + 0.048, 0.0, 0.48)
                    );
                    vec3 oxidizedRust = vec3(
                        clamp(graded.r * 1.18 + 0.045, 0.0, 0.76),
                        clamp(graded.g * 0.62 + 0.015, 0.0, 0.46),
                        clamp(graded.b * 0.48 + 0.012, 0.0, 0.38)
                    );
                    spOut = mix(graded, darkMossSlate, slateShadowGate * 0.74);
                    spOut = mix(spOut, foggySlateTeal, mistUpperGate * 0.76);
                    spOut = mix(spOut, oxidizedRust, rustEarthDom * 0.76);
                }
                if (uSpectralProfile == 11) {
                    // Profile 11 = Гель Бирюза (Dual-Gel Graphic Print: Electric Turquoise-Cyan Shadows vs Fiery Tangerine-Vermilion Highlights)
                    float warmGelDom = clamp((graded.r - graded.b * 0.82) * 2.10, 0.0, 1.0) * smoothstep(0.16, 0.62, spLum);
                    float coolCyanDom = clamp((max(graded.g, graded.b) - graded.r * 0.86) * 2.15, 0.0, 1.0) + (1.0 - smoothstep(0.08, 0.42, spLum)) * (1.0 - warmGelDom * 0.85) * 0.65;
                    float peachWashHi = smoothstep(0.72, 0.98, spLum);

                    vec3 electricTurquoise = vec3(
                        graded.r * 0.24 + 0.015,
                        clamp(graded.g * 1.06 + 0.065, 0.0, 0.92),
                        clamp(graded.b * 1.18 + 0.095, 0.0, 0.96)
                    );
                    vec3 moltenTangerine = vec3(
                        clamp(graded.r * 1.24 + 0.065, 0.0, 0.99),
                        clamp(graded.g * 0.82 + 0.022, 0.0, 0.84),
                        graded.b * 0.34
                    );
                    vec3 blushPeachHi = vec3(
                        clamp(graded.r * 1.06 + 0.055, 0.0, 0.99),
                        clamp(graded.g * 0.92 + 0.025, 0.0, 0.94),
                        clamp(graded.b * 0.84 + 0.020, 0.0, 0.90)
                    );
                    spOut = mix(graded, electricTurquoise, clamp(coolCyanDom, 0.0, 1.0) * 0.76);
                    spOut = mix(spOut, moltenTangerine, warmGelDom * 0.78);
                    spOut = mix(spOut, blushPeachHi, peachWashHi * 0.56);
                } else if (uSpectralProfile == 12) {
                    // Profile 12 = Огненная Вуаль (90s HK Dreamy Soft-Focus: Warm Umber-Chocolate Shadows, Cool Sage-Jade Fabric Sheen & Molten Amber-Redscale Lights)
                    float warmFieryDom = clamp((graded.r - graded.b * 0.88) * 1.95, 0.0, 1.0) * smoothstep(0.16, 0.74, spLum);
                    float maxCh12 = max(graded.r, max(graded.g, graded.b));
                    float minCh12 = min(graded.r, min(graded.g, graded.b));
                    float lowSatNeutral = 1.0 - smoothstep(0.14, 0.44, maxCh12 - minCh12);
                    float coolFabricGate = clamp((max(graded.g, graded.b) - graded.r * 0.84) * 2.15 + lowSatNeutral * 0.58, 0.0, 1.0)
                                         * smoothstep(0.12, 0.48, spLum) * (1.0 - smoothstep(0.62, 0.90, spLum)) * (1.0 - warmFieryDom * 0.85);
                    float umberShadowGate = (1.0 - smoothstep(0.04, 0.36, spLum)) * (1.0 - coolFabricGate * 0.55);

                    vec3 roastedUmber = vec3(
                        clamp(graded.r * 1.08 + 0.026, 0.0, 0.48),
                        clamp(graded.g * 0.82 + 0.012, 0.0, 0.38),
                        clamp(graded.b * 0.64 + 0.006, 0.0, 0.30)
                    );
                    vec3 sageSilkMid = vec3(
                        clamp(graded.r * 0.80 + 0.020, 0.0, 0.74),
                        clamp(graded.g * 1.06 + 0.048, 0.0, 0.84),
                        clamp(graded.b * 0.92 + 0.030, 0.0, 0.78)
                    );
                    vec3 moltenRedscale = vec3(
                        clamp(graded.r * 1.22 + 0.055, 0.0, 0.99),
                        clamp(graded.g * 0.86 + 0.020, 0.0, 0.88),
                        clamp(graded.b * 0.44 + 0.006, 0.0, 0.62)
                    );
                    spOut = mix(graded, roastedUmber, umberShadowGate * 0.74);
                    spOut = mix(spOut, sageSilkMid, coolFabricGate * 0.66);
                    spOut = mix(spOut, moltenRedscale, warmFieryDom * 0.76);
                } else if (uSpectralProfile == 13) {
                    // Profile 13 = Изумрудный Дым (90s HK Wong Kar-Wai Split: Golden-Amber Skin/Haze vs Dirty Smoky Jade-Emerald Background & Lifted Matte Toe)
                    float warmAmberDom = clamp((graded.r - graded.b * 0.86) * 2.05, 0.0, 1.0) * smoothstep(0.18, 0.72, spLum);
                    float coolJadeBgGate = clamp((max(graded.g, graded.b) - graded.r * 0.82) * 2.20, 0.0, 1.0)
                                         + (1.0 - smoothstep(0.08, 0.52, spLum)) * (1.0 - warmAmberDom * 0.82) * 0.72;
                    float matteBlackLift = 1.0 - smoothstep(0.02, 0.24, spLum);

                    vec3 dirtyEmeraldJade = vec3(
                        clamp(graded.r * 0.72 + 0.024, 0.0, 0.64),
                        clamp(graded.g * 1.08 + 0.058, 0.0, 0.80),
                        clamp(graded.b * 0.76 + 0.026, 0.0, 0.62)
                    );
                    vec3 goldenHoneyAmber = vec3(
                        clamp(graded.r * 1.20 + 0.058, 0.0, 0.99),
                        clamp(graded.g * 1.00 + 0.032, 0.0, 0.92),
                        clamp(graded.b * 0.52 + 0.010, 0.0, 0.68)
                    );
                    vec3 espressoJadeToe = vec3(
                        clamp(graded.r * 0.92 + 0.042, 0.0, 0.34),
                        clamp(graded.g * 0.94 + 0.036, 0.0, 0.34),
                        clamp(graded.b * 0.80 + 0.024, 0.0, 0.28)
                    );
                    spOut = mix(graded, dirtyEmeraldJade, clamp(coolJadeBgGate, 0.0, 1.0) * 0.76);
                    spOut = mix(spOut, goldenHoneyAmber, warmAmberDom * 0.78);
                    spOut = mix(spOut, espressoJadeToe, matteBlackLift * 0.62);
                } else if (uSpectralProfile == 14) {
                    // Profile 14 = Киноварь и Мята (Blazing Tangerine-Vermilion Fairy Lights vs Oxidized Verdigris-Mint Canopy & Brocade Satin)
                    float warmCinnabarDom = clamp((graded.r - graded.b * 0.84) * 2.15, 0.0, 1.0) * smoothstep(0.14, 0.72, spLum);
                    float maxCh14 = max(graded.r, max(graded.g, graded.b));
                    float minCh14 = min(graded.r, min(graded.g, graded.b));
                    float neutralSilk14 = 1.0 - smoothstep(0.12, 0.42, maxCh14 - minCh14);
                    float oxidizedMintGate = clamp((max(graded.g, graded.b) - graded.r * 0.80) * 2.25 + neutralSilk14 * 0.66, 0.0, 1.0)
                                           * smoothstep(0.08, 0.46, spLum) * (1.0 - smoothstep(0.66, 0.92, spLum)) * (1.0 - warmCinnabarDom * 0.86);
                    float deepBronzeToe = (1.0 - smoothstep(0.03, 0.30, spLum)) * (1.0 - oxidizedMintGate * 0.45);

                    vec3 charredBronze = vec3(
                        clamp(graded.r * 1.02 + 0.018, 0.0, 0.42),
                        clamp(graded.g * 0.76 + 0.014, 0.0, 0.34),
                        clamp(graded.b * 0.66 + 0.010, 0.0, 0.30)
                    );
                    vec3 oxidizedMintSilk = vec3(
                        clamp(graded.r * 0.72 + 0.018, 0.0, 0.68),
                        clamp(graded.g * 1.12 + 0.056, 0.0, 0.86),
                        clamp(graded.b * 1.06 + 0.048, 0.0, 0.84)
                    );
                    vec3 blazingCinnabar = vec3(
                        clamp(graded.r * 1.26 + 0.068, 0.0, 1.00),
                        clamp(graded.g * 0.78 + 0.016, 0.0, 0.84),
                        clamp(graded.b * 0.34 + 0.004, 0.0, 0.52)
                    );
                    spOut = mix(graded, charredBronze, deepBronzeToe * 0.70);
                    spOut = mix(spOut, oxidizedMintSilk, oxidizedMintGate * 0.76);
                    spOut = mix(spOut, blazingCinnabar, warmCinnabarDom * 0.80);
                } else if (uSpectralProfile == 15) {
                    // Profile 15 = Ботаника 70 (70s Psychedelic Botanicals: Green-led Peak G250>R242>B210, Cocoa-Umber Toe, Porcelain Skin, Lime-Aqua Projection)
                    float cocoaToeGate = 1.0 - smoothstep(0.03, 0.34, spLum);
                    float greenLeadHiGate = smoothstep(0.62, 0.96, spLum);
                    float coolBotanicGate = clamp((max(graded.g, graded.b) - graded.r * 0.78) * 2.15, 0.0, 1.0) * smoothstep(0.14, 0.82, spLum);
                    float skinPorcelainGate = clamp((graded.r - graded.b * 0.84) * 1.85, 0.0, 1.0)
                                            * smoothstep(0.24, 0.78, spLum) * (1.0 - coolBotanicGate * 0.80);
                    float aquaShift15 = clamp((graded.b - graded.g * 0.72) * 2.40, 0.0, 1.0);

                    vec3 cocoaUmberShadow = vec3(
                        clamp(graded.r * 0.98 + 0.018, 0.0, 0.38),
                        clamp(graded.g * 0.76 + 0.010, 0.0, 0.30),
                        clamp(graded.b * 0.54 + 0.004, 0.0, 0.22)
                    );
                    vec3 porcelainBlush = vec3(
                        clamp(graded.r * 1.06 + 0.032, 0.0, 0.95),
                        clamp(graded.g * 1.04 + 0.030, 0.0, 0.96),
                        clamp(graded.b * 0.90 + 0.016, 0.0, 0.84)
                    );
                    vec3 limeChartreuseProj = vec3(
                        clamp(graded.r * 0.94 + 0.032, 0.0, 0.92),
                        clamp(graded.g * 1.22 + 0.068, 0.0, 0.98),
                        clamp(graded.b * 0.66 + 0.014, 0.0, 0.74)
                    );
                    vec3 aquamarineProj = vec3(
                        clamp(graded.r * 0.62 + 0.014, 0.0, 0.68),
                        clamp(graded.g * 1.16 + 0.056, 0.0, 0.96),
                        clamp(graded.b * 1.18 + 0.062, 0.0, 0.94)
                    );
                    vec3 botanicProjection = mix(limeChartreuseProj, aquamarineProj, aquaShift15);
                    // Exact Green-led highlight roll peak: G(250/255=0.980) > R(242/255=0.949) > B(210/255=0.824)
                    vec3 greenLedPeak = vec3(
                        min(0.949, graded.r * 0.98 + 0.022),
                        min(0.980, graded.g * 1.06 + 0.044),
                        min(0.824, graded.b * 0.88 + 0.014)
                    );
                    spOut = mix(graded, cocoaUmberShadow, cocoaToeGate * 0.76);
                    spOut = mix(spOut, porcelainBlush, skinPorcelainGate * 0.56);
                    spOut = mix(spOut, botanicProjection, coolBotanicGate * 0.78);
                    spOut = mix(spOut, greenLedPeak, greenLeadHiGate * 0.72);
                } else if (uSpectralProfile == 16) {
                    // Profile 16 = Чайная Дымка (High-Key Luminous HK Teahouse: Warm Plum-Espresso Hair/Darks, Apricot-Honey Midtones & Absinthe-Celadon Wall Patina)
                    float plumEspressoGate = 1.0 - smoothstep(0.03, 0.28, spLum);
                    float apricotMidGate = clamp((graded.r - graded.b * 0.82) * 1.90, 0.0, 1.0) * smoothstep(0.20, 0.86, spLum);
                    float celadonWallGate = clamp((max(graded.g, graded.b) - graded.r * 0.82) * 2.25, 0.0, 1.0) * smoothstep(0.18, 0.88, spLum);
                    float highKeyVeilGate = smoothstep(0.45, 0.94, spLum);

                    vec3 plumEspresso = vec3(
                        clamp(graded.r * 1.08 + 0.042, 0.0, 0.36),
                        clamp(graded.g * 0.76 + 0.018, 0.0, 0.28),
                        clamp(graded.b * 0.84 + 0.024, 0.0, 0.32)
                    );
                    vec3 apricotHoney = vec3(
                        clamp(graded.r * 1.16 + 0.068, 0.0, 0.99),
                        clamp(graded.g * 1.03 + 0.046, 0.0, 0.95),
                        clamp(graded.b * 0.66 + 0.022, 0.0, 0.78)
                    );
                    vec3 absintheCeladon = vec3(
                        clamp(graded.r * 0.82 + 0.046, 0.0, 0.78),
                        clamp(graded.g * 1.14 + 0.072, 0.0, 0.92),
                        clamp(graded.b * 0.90 + 0.048, 0.0, 0.82)
                    );
                    vec3 luminousTeaHi = vec3(
                        clamp(graded.r * 1.05 + 0.048, 0.0, 0.99),
                        clamp(graded.g * 1.04 + 0.042, 0.0, 0.98),
                        clamp(graded.b * 0.86 + 0.026, 0.0, 0.90)
                    );
                    spOut = mix(graded, absintheCeladon, celadonWallGate * 0.76);
                    spOut = mix(spOut, apricotHoney, apricotMidGate * 0.72);
                    spOut = mix(spOut, plumEspresso, plumEspressoGate * 0.74);
                    spOut = mix(spOut, luminousTeaHi, highKeyVeilGate * 0.42);
                } else if (uSpectralProfile == 17) {
                    // Profile 17 = Каустика дня (Clean Daylight Magazine Editorial: Jewel-Emerald Shadows, Sunlit Cream Skin & Vermilion Goldfish Accents)
                    float emeraldShadowGate = (1.0 - smoothstep(0.06, 0.46, spLum)) * clamp((graded.g - graded.r * 0.74) * 2.20 + 0.55, 0.0, 1.0);
                    float emeraldFoliageGate = clamp((graded.g - max(graded.r, graded.b * 0.92)) * 2.40, 0.0, 1.0) * smoothstep(0.06, 0.64, spLum);
                    float vermilionAccentGate = clamp((graded.r - graded.g * 1.16) * 2.60, 0.0, 1.0) * smoothstep(0.18, 0.78, spLum);
                    float sunlitSkinGate = clamp((graded.r - graded.b * 0.85) * 1.75, 0.0, 1.0)
                                         * smoothstep(0.32, 0.92, spLum) * (1.0 - vermilionAccentGate * 0.75);

                    vec3 jewelEmerald = vec3(
                        clamp(graded.r * 0.58 + 0.004, 0.0, 0.44),
                        clamp(graded.g * 1.16 + 0.026, 0.0, 0.68),
                        clamp(graded.b * 0.88 + 0.018, 0.0, 0.54)
                    );
                    vec3 sunlitIvory = vec3(
                        clamp(graded.r * 1.08 + 0.024, 0.0, 0.99),
                        clamp(graded.g * 1.04 + 0.018, 0.0, 0.98),
                        clamp(graded.b * 0.92 + 0.010, 0.0, 0.94)
                    );
                    vec3 goldfishVermilion = vec3(
                        clamp(graded.r * 1.20 + 0.044, 0.0, 0.99),
                        clamp(graded.g * 0.82 + 0.010, 0.0, 0.76),
                        clamp(graded.b * 0.62 + 0.004, 0.0, 0.58)
                    );
                    spOut = mix(graded, jewelEmerald, clamp(emeraldShadowGate * 0.64 + emeraldFoliageGate * 0.68, 0.0, 0.84));
                    spOut = mix(spOut, sunlitIvory, sunlitSkinGate * 0.52);
                    spOut = mix(spOut, goldfishVermilion, vermilionAccentGate * 0.72);
                } else if (uSpectralProfile == 18) {
                    // Profile 18 = Алый Неон (Heart-Mirror Darkroom Cinema: Deep Blood-Crimson Tile Walls, Obsidian Shadows & Bioluminescent Phosphor-Mint Speculars)
                    float obsidianToeGate = 1.0 - smoothstep(0.02, 0.24, spLum);
                    float crimsonWallGate = clamp((graded.r - graded.b * 0.82) * 2.10, 0.0, 1.0) * smoothstep(0.08, 0.72, spLum);
                    float phosphorMintGate = clamp((max(graded.g, graded.b) - graded.r * 0.76) * 2.35, 0.0, 1.0) * smoothstep(0.18, 0.95, spLum)
                                           + smoothstep(0.74, 0.96, spLum) * (1.0 - clamp((graded.r - graded.g) * 2.6, 0.0, 1.0)) * 0.78;

                    vec3 obsidianVelvet = vec3(
                        clamp(graded.r * 0.88 + 0.012, 0.0, 0.24),
                        clamp(graded.g * 0.64 + 0.004, 0.0, 0.18),
                        clamp(graded.b * 0.62 + 0.004, 0.0, 0.18)
                    );
                    vec3 darkroomCrimson = vec3(
                        clamp(graded.r * 1.26 + 0.052, 0.0, 0.96),
                        clamp(graded.g * 0.62 + 0.006, 0.0, 0.64),
                        clamp(graded.b * 0.42 + 0.004, 0.0, 0.46)
                    );
                    vec3 phosphorMintGlow = vec3(
                        clamp(graded.r * 0.56 + 0.026, 0.0, 0.74),
                        clamp(graded.g * 1.24 + 0.078, 0.0, 0.99),
                        clamp(graded.b * 1.18 + 0.068, 0.0, 0.96)
                    );
                    spOut = mix(graded, darkroomCrimson, crimsonWallGate * 0.82);
                    spOut = mix(spOut, phosphorMintGlow, clamp(phosphorMintGate, 0.0, 1.0) * 0.84);
                    spOut = mix(spOut, obsidianVelvet, obsidianToeGate * 0.72);
                } else if (uSpectralProfile == 19) {
                    // Profile 19 = Янтарный Хрусталь (Clean Medium-Format Golden-Hour Editorial: Sunlit Honey-Amber, Mineral-Teal Shadows & Crystal Ivory Highlights)
                    float tealShadowGate = (1.0 - smoothstep(0.05, 0.42, spLum)) * clamp((max(graded.g, graded.b) - graded.r * 0.78) * 1.85 + 0.45, 0.0, 1.0);
                    float amberSunGate = clamp((graded.r - graded.b * 0.84) * 1.95, 0.0, 1.0) * smoothstep(0.22, 0.86, spLum);
                    float crystalIvoryGate = smoothstep(0.70, 0.97, spLum);

                    vec3 mineralTeal = vec3(
                        clamp(graded.r * 0.68 + 0.008, 0.0, 0.46),
                        clamp(graded.g * 1.04 + 0.020, 0.0, 0.62),
                        clamp(graded.b * 1.08 + 0.026, 0.0, 0.66)
                    );
                    vec3 honeySunMid = vec3(
                        clamp(graded.r * 1.14 + 0.036, 0.0, 0.98),
                        clamp(graded.g * 1.02 + 0.022, 0.0, 0.94),
                        clamp(graded.b * 0.76 + 0.008, 0.0, 0.82)
                    );
                    vec3 crystalIvory = vec3(
                        clamp(graded.r * 1.04 + 0.020, 0.0, 0.99),
                        clamp(graded.g * 1.03 + 0.018, 0.0, 0.99),
                        clamp(graded.b * 0.98 + 0.016, 0.0, 0.97)
                    );
                    spOut = mix(graded, mineralTeal, tealShadowGate * 0.64);
                    spOut = mix(spOut, honeySunMid, amberSunGate * 0.62);
                    spOut = mix(spOut, crystalIvory, crystalIvoryGate * 0.48);
                } else if (uSpectralProfile == 20) {
                    // Profile 20 = Матовый Янтарь (Frosted Glass Burnt Tangerine-Amber Glow, Obsidian Velvet Shadows & Subtle Cool Eucalyptus Rim)
                    float obsToe20 = 1.0 - smoothstep(0.03, 0.28, spLum);
                    float amberGlow20 = clamp((graded.r - graded.b * 0.82) * 2.15, 0.0, 1.0) * smoothstep(0.14, 0.84, spLum);
                    float coolRim20 = clamp((max(graded.g, graded.b) - graded.r * 0.84) * 2.30, 0.0, 1.0) * smoothstep(0.10, 0.54, spLum);

                    vec3 obsidianUmber20 = vec3(
                        clamp(graded.r * 0.90 + 0.012, 0.0, 0.28),
                        clamp(graded.g * 0.68 + 0.006, 0.0, 0.22),
                        clamp(graded.b * 0.56 + 0.004, 0.0, 0.20)
                    );
                    vec3 burntAmberGlass = vec3(
                        clamp(graded.r * 1.26 + 0.064, 0.0, 0.99),
                        clamp(graded.g * 0.82 + 0.016, 0.0, 0.80),
                        clamp(graded.b * 0.36 + 0.004, 0.0, 0.48)
                    );
                    vec3 eucalyptusRim = vec3(
                        clamp(graded.r * 0.72 + 0.014, 0.0, 0.56),
                        clamp(graded.g * 1.04 + 0.034, 0.0, 0.72),
                        clamp(graded.b * 0.98 + 0.030, 0.0, 0.68)
                    );
                    spOut = mix(graded, burntAmberGlass, amberGlow20 * 0.82);
                    spOut = mix(spOut, eucalyptusRim, coolRim20 * 0.58);
                    spOut = mix(spOut, obsidianUmber20, obsToe20 * 0.76);
                }
                if (uSpectralProfile == 21) {
                    // Profile 21 = Неон Призмы (Nocturnal Emerald-Jade Neon Shadows, Iridescent Aqua-Pearl Sparkles & Warm Peach-Coral Skin/Hair)
                    float emeraldNightGate = (1.0 - smoothstep(0.05, 0.52, spLum)) * (1.0 - clamp((graded.r - graded.g * 1.12) * 2.2, 0.0, 1.0) * 0.72);
                    float peachCoralGate = clamp((graded.r - graded.b * 0.88) * 2.05, 0.0, 1.0) * smoothstep(0.22, 0.82, spLum);
                    float aquaGlitterGate = clamp((max(graded.g, graded.b) - graded.r * 0.82) * 2.30, 0.0, 1.0) * smoothstep(0.32, 0.96, spLum);

                    vec3 nocturnalEmerald = vec3(
                        clamp(graded.r * 0.58 + 0.010, 0.0, 0.42),
                        clamp(graded.g * 1.14 + 0.048, 0.0, 0.74),
                        clamp(graded.b * 0.96 + 0.034, 0.0, 0.66)
                    );
                    vec3 coralPeachSkin = vec3(
                        clamp(graded.r * 1.14 + 0.038, 0.0, 0.97),
                        clamp(graded.g * 0.98 + 0.024, 0.0, 0.90),
                        clamp(graded.b * 0.86 + 0.018, 0.0, 0.84)
                    );
                    vec3 iridescAqua = vec3(
                        clamp(graded.r * 0.78 + 0.026, 0.0, 0.88),
                        clamp(graded.g * 1.18 + 0.058, 0.0, 0.99),
                        clamp(graded.b * 1.16 + 0.056, 0.0, 0.98)
                    );
                    spOut = mix(graded, nocturnalEmerald, clamp(emeraldNightGate, 0.0, 1.0) * 0.80);
                    spOut = mix(spOut, coralPeachSkin, peachCoralGate * 0.68);
                    spOut = mix(spOut, iridescAqua, aquaGlitterGate * 0.74);
                } else if (uSpectralProfile == 22) {
                    // Profile 22 = Эхо Шартрез (Dreamy Yellow-Green / Chartreuse-Mint Haze, Glowing Golden-Lemon Skin & Lifted Olive-Charcoal Shadows)
                    float oliveLiftGate = 1.0 - smoothstep(0.04, 0.34, spLum);
                    float lemonSkinGate = clamp((graded.r - graded.b * 0.82) * 1.95, 0.0, 1.0) * smoothstep(0.24, 0.88, spLum);
                    float chartreuseMistGate = clamp((max(graded.g, graded.b) - graded.r * 0.76) * 2.15, 0.0, 1.0)
                                             + smoothstep(0.42, 0.94, spLum) * (1.0 - lemonSkinGate * 0.65) * 0.58;

                    vec3 oliveCharcoal = vec3(
                        clamp(graded.r * 0.86 + 0.034, 0.0, 0.38),
                        clamp(graded.g * 0.98 + 0.046, 0.0, 0.44),
                        clamp(graded.b * 0.72 + 0.024, 0.0, 0.34)
                    );
                    vec3 chartreuseHaze = vec3(
                        clamp(graded.r * 0.86 + 0.044, 0.0, 0.86),
                        clamp(graded.g * 1.18 + 0.074, 0.0, 0.96),
                        clamp(graded.b * 0.82 + 0.038, 0.0, 0.82)
                    );
                    vec3 goldenLemonGlow = vec3(
                        clamp(graded.r * 1.16 + 0.062, 0.0, 0.99),
                        clamp(graded.g * 1.14 + 0.056, 0.0, 0.98),
                        clamp(graded.b * 0.58 + 0.016, 0.0, 0.72)
                    );
                    spOut = mix(graded, chartreuseHaze, clamp(chartreuseMistGate, 0.0, 1.0) * 0.74);
                    spOut = mix(spOut, goldenLemonGlow, lemonSkinGate * 0.76);
                    spOut = mix(spOut, oliveCharcoal, oliveLiftGate * 0.62);
                } else if (uSpectralProfile == 23) {
                    // Profile 23 = Медный Ветер (Pastel Slate-Cyan Sky, Painterly Copper-Persimmon Petals & Cool Velvety Umber Shadows)
                    float slateSkyGate = clamp((max(graded.g, graded.b) - graded.r * 0.82) * 2.10, 0.0, 1.0) * smoothstep(0.28, 0.94, spLum);
                    float copperPetalGate = clamp((graded.r - graded.b * 0.88) * 2.25, 0.0, 1.0) * smoothstep(0.16, 0.80, spLum);
                    float umberShadow23 = 1.0 - smoothstep(0.04, 0.32, spLum);

                    vec3 pastelSlateCyan = vec3(
                        clamp(graded.r * 0.84 + 0.034, 0.0, 0.86),
                        clamp(graded.g * 1.04 + 0.050, 0.0, 0.92),
                        clamp(graded.b * 1.08 + 0.056, 0.0, 0.94)
                    );
                    vec3 copperPersimmon = vec3(
                        clamp(graded.r * 1.20 + 0.046, 0.0, 0.98),
                        clamp(graded.g * 0.88 + 0.016, 0.0, 0.84),
                        clamp(graded.b * 0.62 + 0.008, 0.0, 0.66)
                    );
                    vec3 coolUmberToe = vec3(
                        clamp(graded.r * 0.92 + 0.020, 0.0, 0.34),
                        clamp(graded.g * 0.84 + 0.018, 0.0, 0.32),
                        clamp(graded.b * 0.82 + 0.022, 0.0, 0.34)
                    );
                    spOut = mix(graded, pastelSlateCyan, slateSkyGate * 0.72);
                    spOut = mix(spOut, copperPersimmon, copperPetalGate * 0.74);
                    spOut = mix(spOut, coolUmberToe, umberShadow23 * 0.64);
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_2C2 = """
                } else if (uSpectralProfile == 25) {
                    // Profile 25 = Лиминальный Сон 2.0 (Liminal Dreamcore: Bold Ultraviolet-Indigo & Neon Orchid Space + Marigold Sunset Portal Highlights)
                    float tLum = clamp(spLum, 0.0, 1.0);
                    float roomSweep = smoothstep(0.10, 0.90, clampedUv.x * 0.78 + clampedUv.y * 0.22);

                    vec3 uvDeep   = vec3(0.07, 0.04, 0.28);
                    vec3 uvMid    = mix(vec3(0.18, 0.26, 0.98), vec3(0.88, 0.22, 0.96), roomSweep);
                    vec3 peachHi  = vec3(1.00, 0.48, 0.36);
                    vec3 goldSun  = vec3(1.00, 0.88, 0.26);

                    vec3 pal = mix(uvDeep, uvMid, smoothstep(0.04, 0.44, tLum));
                    pal = mix(pal, peachHi, smoothstep(0.46, 0.76, tLum));
                    pal = mix(pal, goldSun, smoothstep(0.72, 0.96, tLum));

                    // Preserve surreal emerald & crimson portal accents when present
                    float emeraldPortal = clamp((graded.g - graded.r * 0.88) * 2.5, 0.0, 1.0) * smoothstep(0.12, 0.72, tLum);
                    vec3 vividEmerald = vec3(0.12, 0.86, 0.56) * (0.45 + 0.75 * tLum);
                    pal = mix(pal, vividEmerald, emeraldPortal * 0.58);

                    // Sculptural blend: bold transformation on ANY daylight photo while keeping form & texture crisp
                    vec3 lumMod = pal * (0.42 + 0.74 * pow(tLum, 0.65));
                    spOut = mix(graded, clamp(mix(pal, lumMod, 0.46), vec3(0.0), vec3(1.0)), 0.82);
                } else if (uSpectralProfile == 27) {
                    // Profile 27 = Тропический Сюр (Zone-Graded Tropical Dream: Deep Plum-Teal Shadows, Electric Cyan-Petrol Midtones, Lush Lime-Chartreuse Foliage & Warm Solar-Gold Highlights)
                    float foliageGate27 = clamp((graded.g - max(graded.r * 0.88, graded.b * 0.86)) * 2.45, 0.0, 1.0) * smoothstep(0.10, 0.82, spLum);
                    float cyanMidGate27 = clamp((max(graded.g, graded.b) - graded.r * 0.84) * 2.15, 0.0, 1.0)
                                        * smoothstep(0.14, 0.80, spLum) * (1.0 - foliageGate27 * 0.65);
                    float plumShGate27  = (1.0 - smoothstep(0.04, 0.42, spLum)) * (1.0 - cyanMidGate27 * 0.60);
                    float solarHiGate27 = smoothstep(0.58, 0.94, spLum) * (0.55 + clamp((graded.r + graded.g * 0.5 - graded.b * 1.1) * 1.6, 0.0, 1.0) * 0.45);

                    vec3 plumShadow27 = vec3(
                        clamp(graded.r * 1.08 + 0.036, 0.0, 0.44),
                        clamp(graded.g * 0.72 + 0.012, 0.0, 0.34),
                        clamp(graded.b * 1.04 + 0.042, 0.0, 0.46)
                    );
                    vec3 petrolCyan27 = vec3(
                        clamp(graded.r * 0.56 + 0.010, 0.0, 0.58),
                        clamp(graded.g * 1.12 + 0.044, 0.0, 0.90),
                        clamp(graded.b * 1.14 + 0.048, 0.0, 0.92)
                    );
                    vec3 tropicalLime27 = vec3(
                        clamp(graded.r * 0.98 + 0.022, 0.0, 0.86),
                        clamp(graded.g * 1.14 + 0.040, 0.0, 0.94),
                        clamp(graded.b * 0.62 + 0.008, 0.0, 0.54)
                    );
                    vec3 solarGold27 = vec3(
                        clamp(graded.r * 1.12 + 0.032, 0.0, 0.98),
                        clamp(graded.g * 1.08 + 0.026, 0.0, 0.96),
                        clamp(graded.b * 0.68 + 0.006, 0.0, 0.72)
                    );
                    spOut = mix(graded, plumShadow27, plumShGate27 * 0.70);
                    spOut = mix(spOut, petrolCyan27, cyanMidGate27 * 0.68);
                    spOut = mix(spOut, tropicalLime27, foliageGate27 * 0.66);
                    spOut = mix(spOut, solarGold27, clamp(solarHiGate27, 0.0, 1.0) * 0.66);
                } else if (uSpectralProfile == 28) {
                    // Profile 28 = Домашний Сон (Zone-Graded Domestic Twilight: Deep Twilight Cobalt Room Shadows, Moody Forest-Emerald Houseplants, Soft Rosy-Orchid Mids & Warm Apricot Window Glow)
                    float leafGate28    = clamp((graded.g - max(graded.r, graded.b) * 0.88) * 2.50, 0.0, 1.0) * (1.0 - smoothstep(0.40, 0.82, spLum));
                    float warmWinGate28 = clamp((graded.r * 0.85 + graded.g * 0.25 - graded.b * 0.92) * 2.10, 0.0, 1.0) * smoothstep(0.20, 0.90, spLum);
                    float twilightGate28 = ((1.0 - smoothstep(0.05, 0.44, spLum)) + clamp((graded.b - graded.r * 0.86) * 2.0, 0.0, 1.0) * 0.55)
                                         * (1.0 - warmWinGate28 * 0.82) * (1.0 - leafGate28 * 0.72);
                    float orchidMidGate28 = smoothstep(0.24, 0.78, spLum) * (1.0 - leafGate28 * 0.75) * (1.0 - twilightGate28 * 0.60);

                    vec3 twilightCobalt28 = vec3(
                        clamp(graded.r * 0.62 + 0.014, 0.0, 0.42),
                        clamp(graded.g * 0.78 + 0.022, 0.0, 0.52),
                        clamp(graded.b * 1.16 + 0.062, 0.0, 0.80)
                    );
                    vec3 forestLeaf28 = vec3(
                        clamp(graded.r * 0.64 + 0.010, 0.0, 0.46),
                        clamp(graded.g * 1.04 + 0.026, 0.0, 0.68),
                        clamp(graded.b * 0.78 + 0.014, 0.0, 0.52)
                    );
                    vec3 rosyOrchid28 = vec3(
                        clamp(graded.r * 1.08 + 0.032, 0.0, 0.92),
                        clamp(graded.g * 0.90 + 0.018, 0.0, 0.82),
                        clamp(graded.b * 1.06 + 0.034, 0.0, 0.92)
                    );
                    vec3 apricotWindow28 = vec3(
                        clamp(graded.r * 1.14 + 0.038, 0.0, 0.98),
                        clamp(graded.g * 1.00 + 0.020, 0.0, 0.92),
                        clamp(graded.b * 0.74 + 0.008, 0.0, 0.76)
                    );
                    spOut = mix(graded, twilightCobalt28, clamp(twilightGate28, 0.0, 1.0) * 0.70);
                    spOut = mix(spOut, rosyOrchid28, orchidMidGate28 * 0.48);
                    spOut = mix(spOut, forestLeaf28, leafGate28 * 0.66);
                    spOut = mix(spOut, apricotWindow28, warmWinGate28 * 0.70);
                } else if (uSpectralProfile == 29) {
                    // Profile 29 = Алый Радар 2.0 (Retro-Futuristic Dreamcore: Matte Offset Charcoal-Ink, Sculpted Azure-Steel Chrome, Lilac Airbrush & Glowing Scarlet CRT Radar)
                    float tLum = clamp(spLum, 0.0, 1.0);
                    float airbrushSplit = smoothstep(0.28, 0.88, clampedUv.x * 0.78 + (1.0 - clampedUv.y) * 0.32);
                    float warmAccent = clamp((graded.r - max(graded.g, graded.b) * 0.82) * 2.6, 0.0, 1.0);

                    vec3 matteInk     = vec3(0.10, 0.12, 0.15);
                    vec3 steelShadow  = mix(vec3(0.14, 0.36, 0.56), vec3(0.46, 0.28, 0.54), airbrushSplit);
                    vec3 azureChrome  = mix(vec3(0.28, 0.72, 0.94), vec3(0.68, 0.46, 0.82), airbrushSplit * 0.78);
                    vec3 chromeSpec   = vec3(0.84, 0.95, 1.00);

                    vec3 pal = mix(matteInk, steelShadow, smoothstep(0.06, 0.36, tLum));
                    pal = mix(pal, azureChrome, smoothstep(0.34, 0.72, tLum));
                    pal = mix(pal, chromeSpec, smoothstep(0.74, 0.98, tLum));

                    // Warm red/orange zones & skin highlights ignite into glowing scarlet-vermilion CRT radar
                    vec3 scarletRadar = mix(vec3(0.72, 0.14, 0.10), vec3(1.00, 0.36, 0.16), smoothstep(0.22, 0.86, tLum));
                    pal = mix(pal, scarletRadar, clamp(warmAccent * 0.88, 0.0, 0.90) * smoothstep(0.10, 0.92, tLum));

                    vec3 lumMod = pal * (0.46 + 0.68 * pow(tLum, 0.68));
                    spOut = mix(graded, clamp(mix(pal, lumMod, 0.46), vec3(0.0), vec3(1.0)), 0.82);
                } else if (uSpectralProfile == 30) {
                    // Profile 30 = Призрачная Вуаль 2.0 (Gothic-Ethereal Dreamcore: Obsidian-Velvet Blacks, Crimson & Cobalt-Indigo Mid-Darks, Luminous Icy Porcelain-Mint Highlights)
                    float tLum = clamp(spLum, 0.0, 1.0);
                    float warmBias = clamp((graded.r - graded.b * 0.84) * 2.3 + 0.30, 0.0, 1.0);

                    vec3 obsidian     = vec3(0.03, 0.02, 0.05);
                    vec3 crimsonBruise = mix(vec3(0.22, 0.18, 0.62), vec3(0.82, 0.08, 0.14), warmBias);
                    vec3 ghostLilac   = vec3(0.66, 0.86, 0.92);
                    vec3 icyPorcelain = vec3(0.92, 1.00, 0.98);

                    vec3 pal = mix(obsidian, crimsonBruise, smoothstep(0.06, 0.34, tLum));
                    pal = mix(pal, ghostLilac, smoothstep(0.36, 0.68, tLum));
                    pal = mix(pal, icyPorcelain, smoothstep(0.66, 0.94, tLum));

                    vec3 lumMod = pal * (0.40 + 0.76 * pow(tLum, 0.64));
                    spOut = mix(graded, clamp(mix(pal, lumMod, 0.46), vec3(0.0), vec3(1.0)), 0.84);
                }
                if (uSpectralProfile == 31) {
                    // Profile 31 = Коралловый Мир (Zone-Graded Coral-Cobalt Film: Deep Ultramarine Shadows, Crisp Aquamarine Cool Zones & Vibrant Living Coral Warm Accents)
                    float coralGate31  = clamp((graded.r - graded.b * 0.84) * 2.25, 0.0, 1.0) * smoothstep(0.12, 0.86, spLum);
                    float aquaGate31   = clamp((graded.g + graded.b * 0.45 - graded.r * 1.18) * 2.15, 0.0, 1.0)
                                       * smoothstep(0.16, 0.88, spLum) * (1.0 - coralGate31 * 0.80);
                    float cobaltSh31   = (1.0 - smoothstep(0.04, 0.44, spLum)) * (1.0 - coralGate31 * 0.75);
                    float seafoamHi31  = smoothstep(0.60, 0.95, spLum) * (1.0 - coralGate31 * 0.72);

                    vec3 ultraMarine31 = vec3(
                        clamp(graded.r * 0.56 + 0.010, 0.0, 0.38),
                        clamp(graded.g * 0.80 + 0.022, 0.0, 0.52),
                        clamp(graded.b * 1.18 + 0.056, 0.0, 0.78)
                    );
                    vec3 aquaMid31 = vec3(
                        clamp(graded.r * 0.66 + 0.014, 0.0, 0.68),
                        clamp(graded.g * 1.10 + 0.040, 0.0, 0.92),
                        clamp(graded.b * 1.12 + 0.044, 0.0, 0.94)
                    );
                    vec3 livingCoral31 = vec3(
                        clamp(graded.r * 1.16 + 0.042, 0.0, 0.96),
                        clamp(graded.g * 0.84 + 0.014, 0.0, 0.78),
                        clamp(graded.b * 0.76 + 0.012, 0.0, 0.72)
                    );
                    vec3 seafoamPearl31 = vec3(
                        clamp(graded.r * 0.88 + 0.018, 0.0, 0.90),
                        clamp(graded.g * 1.06 + 0.032, 0.0, 0.96),
                        clamp(graded.b * 1.06 + 0.034, 0.0, 0.96)
                    );
                    spOut = mix(graded, ultraMarine31, cobaltSh31 * 0.72);
                    spOut = mix(spOut, aquaMid31, aquaGate31 * 0.68);
                    spOut = mix(spOut, seafoamPearl31, seafoamHi31 * 0.52);
                    spOut = mix(spOut, livingCoral31, coralGate31 * 0.72);
                } else if (uSpectralProfile == 32) {
                    // Profile 32 = Аметист и Золото (Zone-Graded Amethyst & Gold: Velvety Plum-Amethyst Shadows, Cool Violet Midtones & Burnished Antique-Gold Highlights)
                    float goldGate32    = clamp((graded.r * 0.75 + graded.g * 0.35 - graded.b * 0.95) * 2.10, 0.0, 1.0) * smoothstep(0.22, 0.90, spLum);
                    float coolMidGate32 = clamp((graded.b - graded.g * 0.82) * 2.10, 0.0, 1.0) * smoothstep(0.14, 0.78, spLum) * (1.0 - goldGate32 * 0.80);
                    float plumShGate32  = (1.0 - smoothstep(0.04, 0.44, spLum)) * (1.0 - goldGate32 * 0.72);
                    float sunHiGate32   = smoothstep(0.62, 0.95, spLum) * (0.45 + goldGate32 * 0.55);

                    vec3 plumShadow32 = vec3(
                        clamp(graded.r * 1.06 + 0.034, 0.0, 0.44),
                        clamp(graded.g * 0.72 + 0.012, 0.0, 0.34),
                        clamp(graded.b * 1.14 + 0.052, 0.0, 0.54)
                    );
                    vec3 amethystMid32 = vec3(
                        clamp(graded.r * 1.04 + 0.028, 0.0, 0.82),
                        clamp(graded.g * 0.80 + 0.016, 0.0, 0.68),
                        clamp(graded.b * 1.14 + 0.048, 0.0, 0.92)
                    );
                    vec3 moltenGold32 = vec3(
                        clamp(graded.r * 1.12 + 0.034, 0.0, 0.98),
                        clamp(graded.g * 1.04 + 0.024, 0.0, 0.92),
                        clamp(graded.b * 0.68 + 0.008, 0.0, 0.70)
                    );
                    spOut = mix(graded, plumShadow32, plumShGate32 * 0.72);
                    spOut = mix(spOut, amethystMid32, coolMidGate32 * 0.66);
                    spOut = mix(spOut, moltenGold32, clamp(goldGate32 * 0.62 + sunHiGate32 * 0.48, 0.0, 0.76));
                } else if (uSpectralProfile == 33) {
                    // Profile 33 = Алый Фишай 8мм (Street-Poster Fisheye Alchemy: Deep Midnight Indigo Shadows, Vermilion-Scarlet Warm Accents & Icy Mint Highlights)
                    float tLum = clamp(spLum, 0.0, 1.0);
                    float redSpark = clamp((graded.r - max(graded.g, graded.b) * 0.82) * 2.7, 0.0, 1.0);

                    vec3 indigoInk   = vec3(0.03, 0.05, 0.22);
                    vec3 cobaltSlate = vec3(0.12, 0.28, 0.64);
                    vec3 glacierMint = vec3(0.56, 0.88, 0.88);
                    vec3 iceWhite    = vec3(0.90, 0.99, 0.96);

                    vec3 pal = mix(indigoInk, cobaltSlate, smoothstep(0.05, 0.38, tLum));
                    pal = mix(pal, glacierMint, smoothstep(0.38, 0.74, tLum));
                    pal = mix(pal, iceWhite, smoothstep(0.74, 0.98, tLum));

                    vec3 vermilion = mix(vec3(0.84, 0.12, 0.12), vec3(1.00, 0.36, 0.20), smoothstep(0.18, 0.86, tLum));
                    pal = mix(pal, vermilion, clamp(redSpark * 0.90, 0.0, 0.92) * smoothstep(0.10, 0.94, tLum));

                    vec3 lumMod = pal * (0.46 + 0.70 * pow(tLum, 0.66));
                    spOut = mix(graded, clamp(mix(pal, lumMod, 0.48), vec3(0.0), vec3(1.0)), 0.82);
                } else if (uSpectralProfile == 34) {
                    // Profile 34 = Опаловый Сад (Zone-Graded Botanical Opal-Jade: Deep Sapphire-Teal Shadows, Lush Jade-Emerald Foliage, Soft Orchid Floral Warmth & Pearl-Mint Highlights)
                    float leafGate34   = clamp((graded.g - max(graded.r * 0.88, graded.b * 0.88)) * 2.55, 0.0, 1.0) * smoothstep(0.10, 0.84, spLum);
                    float orchidGate34 = clamp((graded.r - graded.g * 0.84) * 2.30, 0.0, 1.0) * smoothstep(0.14, 0.86, spLum) * (1.0 - leafGate34 * 0.80);
                    float shadowGate34 = (1.0 - smoothstep(0.04, 0.42, spLum)) * (1.0 - orchidGate34 * 0.70);
                    float pearlHi34    = smoothstep(0.58, 0.95, spLum) * (1.0 - orchidGate34 * 0.72) * (1.0 - leafGate34 * 0.60);

                    vec3 sapphireTeal34 = vec3(
                        clamp(graded.r * 0.56 + 0.010, 0.0, 0.36),
                        clamp(graded.g * 0.92 + 0.026, 0.0, 0.52),
                        clamp(graded.b * 1.12 + 0.046, 0.0, 0.68)
                    );
                    vec3 bioJade34 = vec3(
                        clamp(graded.r * 0.58 + 0.010, 0.0, 0.58),
                        clamp(graded.g * 1.14 + 0.040, 0.0, 0.90),
                        clamp(graded.b * 0.96 + 0.028, 0.0, 0.80)
                    );
                    vec3 floralOrchid34 = vec3(
                        clamp(graded.r * 1.14 + 0.036, 0.0, 0.96),
                        clamp(graded.g * 0.76 + 0.012, 0.0, 0.72),
                        clamp(graded.b * 1.08 + 0.036, 0.0, 0.92)
                    );
                    vec3 opalPearl34 = vec3(
                        clamp(graded.r * 0.92 + 0.020, 0.0, 0.94),
                        clamp(graded.g * 1.04 + 0.032, 0.0, 0.98),
                        clamp(graded.b * 1.06 + 0.036, 0.0, 0.98)
                    );
                    spOut = mix(graded, sapphireTeal34, shadowGate34 * 0.70);
                    spOut = mix(spOut, bioJade34, leafGate34 * 0.70);
                    spOut = mix(spOut, floralOrchid34, orchidGate34 * 0.70);
                    spOut = mix(spOut, opalPearl34, pearlHi34 * 0.56);
                } else if (uSpectralProfile == 35) {
                    // Profile 35 = Ночной Токио (Cyberpunk Rain Neon: Deep Electric Indigo-Cyan Shadows, Pulsing Fuchsia-Coral Signage & Ice-Cyan Specular Highlights)
                    float tLum = clamp(spLum, 0.0, 1.0);
                    float warmNeon = clamp((graded.r - graded.b * 0.76) * 2.5, 0.0, 1.0);
                    float cyanSignal = clamp((max(graded.g, graded.b) - graded.r * 0.78) * 2.4, 0.0, 1.0);

                    vec3 midnightIndigo = vec3(0.02, 0.05, 0.16);
                    vec3 electricTeal   = vec3(0.03, 0.34, 0.56);
                    vec3 cyberCyan      = vec3(0.18, 0.84, 0.96);
                    vec3 neonIce        = vec3(0.92, 0.96, 1.00);

                    vec3 pal = mix(midnightIndigo, electricTeal, smoothstep(0.04, 0.36, tLum));
                    pal = mix(pal, cyberCyan, smoothstep(0.36, 0.74, tLum));
                    pal = mix(pal, neonIce, smoothstep(0.74, 0.98, tLum));

                    vec3 fuchsiaSign = mix(vec3(0.84, 0.08, 0.52), vec3(1.00, 0.34, 0.72), smoothstep(0.16, 0.86, tLum));
                    pal = mix(pal, fuchsiaSign, warmNeon * 0.90 * smoothstep(0.08, 0.94, tLum));
                    pal = mix(pal, vec3(0.08, 0.96, 0.92), cyanSignal * 0.38 * smoothstep(0.22, 0.88, tLum));

                    vec3 lumMod = pal * (0.44 + 0.72 * pow(tLum, 0.66));
                    spOut = mix(graded, clamp(mix(pal, lumMod, 0.46), vec3(0.0), vec3(1.0)), 0.84);
                } else if (uSpectralProfile == 36) {
                    // Profile 36 = Синтвейв Закат (Retrofuturistic 80s Dusk: Deep Ultraviolet-Plum Twilight Shadows, Magenta Horizon & Molten Mango-Gold Highlights)
                    float tLum = clamp(spLum, 0.0, 1.0);
                    float coolSky = clamp((graded.b - graded.r * 0.74) * 2.4, 0.0, 1.0);
                    float sunGlow = clamp((graded.r * 0.65 + graded.g * 0.35 - graded.b * 0.82) * 2.5, 0.0, 1.0);

                    vec3 deepUv      = vec3(0.08, 0.03, 0.24);
                    vec3 synthViolet = vec3(0.46, 0.12, 0.58);
                    vec3 sunsetRose  = vec3(0.96, 0.36, 0.54);
                    vec3 mangoGold   = vec3(1.00, 0.82, 0.42);

                    vec3 pal = mix(deepUv, synthViolet, smoothstep(0.04, 0.34, tLum));
                    pal = mix(pal, sunsetRose, smoothstep(0.34, 0.68, tLum));
                    pal = mix(pal, mangoGold, smoothstep(0.68, 0.96, tLum));

                    pal = mix(pal, vec3(0.28, 0.14, 0.74), coolSky * 0.48 * smoothstep(0.06, 0.78, tLum));
                    pal = mix(pal, vec3(1.00, 0.64, 0.22), sunGlow * 0.46 * smoothstep(0.28, 0.94, tLum));

                    vec3 lumMod = pal * (0.46 + 0.70 * pow(tLum, 0.66));
                    spOut = mix(graded, clamp(mix(pal, lumMod, 0.48), vec3(0.0), vec3(1.0)), 0.83);
                } else if (uSpectralProfile == 37) {
                    // Profile 37 = Кибер Янтарь (Molten Copper-Amber Speculars vs Liquid Cobalt-Teal Chrome Midtones & Gunmetal Shadows)
                    float tLum = clamp(spLum, 0.0, 1.0);
                    float warmMetal = clamp((graded.r - graded.b * 0.78) * 2.4, 0.0, 1.0);
                    float coolSteel = clamp((graded.b * 0.6 + graded.g * 0.4 - graded.r * 0.78) * 2.4, 0.0, 1.0);

                    vec3 gunmetal   = vec3(0.03, 0.06, 0.11);
                    vec3 steelTeal  = vec3(0.08, 0.34, 0.48);
                    vec3 moltenCopp = vec3(0.92, 0.50, 0.18);
                    vec3 chromeGold = vec3(1.00, 0.90, 0.72);

                    vec3 pal = mix(gunmetal, steelTeal, smoothstep(0.05, 0.38, tLum));
                    pal = mix(pal, moltenCopp, smoothstep(0.38, 0.72, tLum));
                    pal = mix(pal, chromeGold, smoothstep(0.72, 0.97, tLum));

                    pal = mix(pal, vec3(1.00, 0.56, 0.14), warmMetal * 0.62 * smoothstep(0.18, 0.92, tLum));
                    pal = mix(pal, vec3(0.14, 0.68, 0.88), coolSteel * 0.56 * smoothstep(0.10, 0.80, tLum));

                    vec3 lumMod = pal * (0.46 + 0.70 * pow(tLum, 0.65));
                    spOut = mix(graded, clamp(mix(pal, lumMod, 0.46), vec3(0.0), vec3(1.0)), 0.82);
                } else if (uSpectralProfile == 38) {
                    // Profile 38 = Фиалковый Неон (Zone-Graded Twilight Violet Dusk: Deep Indigo-Violet Shadows, Teal-Mist Cool Zones, Soft Lilac Sky & Rose-Magenta Neon Highlights)
                    float tealGate38  = clamp((graded.g + graded.b * 0.4 - graded.r * 1.15) * 2.15, 0.0, 1.0) * smoothstep(0.12, 0.82, spLum);
                    float roseGate38  = clamp((graded.r - graded.g * 0.84) * 2.25, 0.0, 1.0) * smoothstep(0.16, 0.90, spLum) * (1.0 - tealGate38 * 0.80);
                    float duskSh38    = (1.0 - smoothstep(0.04, 0.44, spLum)) * (1.0 - roseGate38 * 0.72);
                    float lilacHi38   = smoothstep(0.54, 0.94, spLum) * (1.0 - tealGate38 * 0.72);

                    vec3 indigoDusk38 = vec3(
                        clamp(graded.r * 0.86 + 0.026, 0.0, 0.42),
                        clamp(graded.g * 0.72 + 0.016, 0.0, 0.36),
                        clamp(graded.b * 1.16 + 0.058, 0.0, 0.64)
                    );
                    vec3 tealMist38 = vec3(
                        clamp(graded.r * 0.62 + 0.012, 0.0, 0.62),
                        clamp(graded.g * 1.08 + 0.036, 0.0, 0.88),
                        clamp(graded.b * 1.12 + 0.042, 0.0, 0.92)
                    );
                    vec3 neonRose38 = vec3(
                        clamp(graded.r * 1.15 + 0.040, 0.0, 0.98),
                        clamp(graded.g * 0.82 + 0.016, 0.0, 0.80),
                        clamp(graded.b * 1.06 + 0.036, 0.0, 0.94)
                    );
                    vec3 lilacChampagne38 = vec3(
                        clamp(graded.r * 1.04 + 0.026, 0.0, 0.96),
                        clamp(graded.g * 0.94 + 0.018, 0.0, 0.90),
                        clamp(graded.b * 1.08 + 0.036, 0.0, 0.98)
                    );
                    spOut = mix(graded, indigoDusk38, duskSh38 * 0.70);
                    spOut = mix(spOut, tealMist38, tealGate38 * 0.64);
                    spOut = mix(spOut, lilacChampagne38, lilacHi38 * 0.54);
                    spOut = mix(spOut, neonRose38, roseGate38 * 0.68);
                } else if (uSpectralProfile == 39) {
                    // Profile 39 = Инфра Сакура (Japanese Infrared Sakura False-Color: Luminous Rose-Sakura Foliage, Prussian Indigo Sky & Plum-Sapphire Shadows)
                    float tLum = clamp(spLum, 0.0, 1.0);
                    float foliageIR = clamp((graded.g - max(graded.r * 0.72, graded.b * 0.76)) * 2.8, 0.0, 1.0);
                    float skyIndigo = clamp((graded.b - graded.r * 0.80) * 2.5, 0.0, 1.0);
                    float warmSkin  = clamp((graded.r - graded.b * 0.85) * 2.1, 0.0, 1.0) * (1.0 - foliageIR);

                    vec3 plumShadow   = vec3(0.06, 0.05, 0.16);
                    vec3 dustyRose    = vec3(0.68, 0.28, 0.48);
                    vec3 sakuraPetal  = vec3(0.98, 0.64, 0.78);
                    vec3 pearlBlossom = vec3(1.00, 0.92, 0.95);

                    vec3 pal = mix(plumShadow, dustyRose, smoothstep(0.06, 0.40, tLum));
                    pal = mix(pal, sakuraPetal, smoothstep(0.40, 0.76, tLum));
                    pal = mix(pal, pearlBlossom, smoothstep(0.76, 0.98, tLum));

                    vec3 irSakura = mix(vec3(0.96, 0.40, 0.66), vec3(1.00, 0.82, 0.90), smoothstep(0.18, 0.86, tLum));
                    vec3 prussianSky = mix(vec3(0.05, 0.12, 0.36), vec3(0.18, 0.38, 0.72), smoothstep(0.14, 0.88, tLum));
                    pal = mix(pal, irSakura, foliageIR * 0.74 * smoothstep(0.08, 0.90, tLum));
                    pal = mix(pal, prussianSky, skyIndigo * 0.64 * smoothstep(0.16, 0.94, tLum));
                    pal = mix(pal, vec3(0.98, 0.82, 0.76), warmSkin * 0.36 * smoothstep(0.24, 0.88, tLum));

                    vec3 lumMod = pal * (0.48 + 0.68 * pow(tLum, 0.65));
                    spOut = mix(graded, clamp(mix(pal, lumMod, 0.44), vec3(0.0), vec3(1.0)), 0.84);
                } else if (uSpectralProfile == 40) {
                    // Profile 40 = Северная Призма (Zone-Graded Glacial Aurora: Nordic Slate-Cobalt Shadows, Crisp Mint-Emerald Cool Zones & Opalescent Lilac-Frost Highlights)
                    float auroraGate40 = clamp((graded.g + graded.b * 0.45 - graded.r * 1.15) * 2.15, 0.0, 1.0) * smoothstep(0.12, 0.86, spLum);
                    float warmPrism40  = clamp((graded.r - graded.b * 0.84) * 2.15, 0.0, 1.0) * smoothstep(0.18, 0.88, spLum) * (1.0 - auroraGate40 * 0.78);
                    float arcticSh40   = (1.0 - smoothstep(0.04, 0.42, spLum)) * (1.0 - warmPrism40 * 0.70);
                    float frostHi40    = smoothstep(0.58, 0.95, spLum) * (1.0 - warmPrism40 * 0.65);

                    vec3 arcticNavy40 = vec3(
                        clamp(graded.r * 0.58 + 0.010, 0.0, 0.38),
                        clamp(graded.g * 0.88 + 0.024, 0.0, 0.54),
                        clamp(graded.b * 1.16 + 0.052, 0.0, 0.74)
                    );
                    vec3 auroraMint40 = vec3(
                        clamp(graded.r * 0.64 + 0.014, 0.0, 0.68),
                        clamp(graded.g * 1.14 + 0.044, 0.0, 0.94),
                        clamp(graded.b * 1.08 + 0.036, 0.0, 0.92)
                    );
                    vec3 prismRose40 = vec3(
                        clamp(graded.r * 1.08 + 0.030, 0.0, 0.94),
                        clamp(graded.g * 0.90 + 0.018, 0.0, 0.84),
                        clamp(graded.b * 1.08 + 0.036, 0.0, 0.96)
                    );
                    vec3 lilacFrost40 = vec3(
                        clamp(graded.r * 0.94 + 0.022, 0.0, 0.94),
                        clamp(graded.g * 0.98 + 0.024, 0.0, 0.95),
                        clamp(graded.b * 1.10 + 0.040, 0.0, 0.99)
                    );
                    spOut = mix(graded, arcticNavy40, arcticSh40 * 0.70);
                    spOut = mix(spOut, auroraMint40, auroraGate40 * 0.68);
                    spOut = mix(spOut, lilacFrost40, frostHi40 * 0.56);
                    spOut = mix(spOut, prismRose40, warmPrism40 * 0.58);
                }
                if (uSpectralProfile == 41) {
                    // Profile 41 = Малиновый Мираж (Zone-Graded Raspberry-Apricot Dusk: Velvety Mulberry-Plum Shadows, Dusty Twilight Cool Zones, Rose-Crimson Midtones & Warm Apricot Highlights)
                    float warmGate41   = clamp((graded.r - graded.b * 0.82) * 2.10, 0.0, 1.0) * smoothstep(0.16, 0.88, spLum);
                    float coolGate41   = clamp((graded.b + graded.g * 0.35 - graded.r * 1.08) * 2.00, 0.0, 1.0) * smoothstep(0.10, 0.78, spLum) * (1.0 - warmGate41 * 0.78);
                    float mulberrySh41 = (1.0 - smoothstep(0.04, 0.44, spLum)) * (1.0 - warmGate41 * 0.68);
                    float apricotHi41  = smoothstep(0.58, 0.95, spLum) * (0.45 + warmGate41 * 0.55);

                    vec3 mulberryNight41 = vec3(
                        clamp(graded.r * 1.08 + 0.036, 0.0, 0.46),
                        clamp(graded.g * 0.74 + 0.014, 0.0, 0.34),
                        clamp(graded.b * 0.98 + 0.032, 0.0, 0.46)
                    );
                    vec3 twilightPlum41 = vec3(
                        clamp(graded.r * 0.88 + 0.022, 0.0, 0.66),
                        clamp(graded.g * 0.80 + 0.018, 0.0, 0.62),
                        clamp(graded.b * 1.12 + 0.046, 0.0, 0.86)
                    );
                    vec3 raspberryRose41 = vec3(
                        clamp(graded.r * 1.15 + 0.040, 0.0, 0.96),
                        clamp(graded.g * 0.84 + 0.016, 0.0, 0.80),
                        clamp(graded.b * 0.90 + 0.024, 0.0, 0.84)
                    );
                    vec3 apricotSilk41 = vec3(
                        clamp(graded.r * 1.12 + 0.034, 0.0, 0.98),
                        clamp(graded.g * 1.00 + 0.022, 0.0, 0.92),
                        clamp(graded.b * 0.80 + 0.012, 0.0, 0.82)
                    );
                    spOut = mix(graded, mulberryNight41, mulberrySh41 * 0.70);
                    spOut = mix(spOut, twilightPlum41, coolGate41 * 0.60);
                    spOut = mix(spOut, raspberryRose41, warmGate41 * 0.66);
                    spOut = mix(spOut, apricotSilk41, clamp(apricotHi41, 0.0, 1.0) * 0.60);
                } else if (uSpectralProfile == 42) {
                    // Profile 42 = Медный Сапфир (Zone-Graded Venetian Copper & Sapphire: Deep Lapis-Sapphire Shadows, Crisp Cobalt Cool Zones, Burnished Oxidized-Copper Mids & Warm Brass Highlights)
                    float copperGate42 = clamp((graded.r - graded.b * 0.86) * 2.25, 0.0, 1.0) * smoothstep(0.14, 0.86, spLum);
                    float lapisGate42  = clamp((graded.b - graded.r * 0.84) * 2.20, 0.0, 1.0) * smoothstep(0.10, 0.84, spLum) * (1.0 - copperGate42 * 0.82);
                    float shadowSh42   = (1.0 - smoothstep(0.04, 0.42, spLum)) * (1.0 - copperGate42 * 0.75);
                    float brassHi42    = smoothstep(0.62, 0.96, spLum) * (0.45 + copperGate42 * 0.55);

                    vec3 deepLapis42 = vec3(
                        clamp(graded.r * 0.56 + 0.010, 0.0, 0.36),
                        clamp(graded.g * 0.78 + 0.020, 0.0, 0.50),
                        clamp(graded.b * 1.18 + 0.056, 0.0, 0.76)
                    );
                    vec3 enamelCobalt42 = vec3(
                        clamp(graded.r * 0.60 + 0.012, 0.0, 0.54),
                        clamp(graded.g * 0.88 + 0.026, 0.0, 0.74),
                        clamp(graded.b * 1.16 + 0.052, 0.0, 0.94)
                    );
                    vec3 venetianCopper42 = vec3(
                        clamp(graded.r * 1.14 + 0.036, 0.0, 0.94),
                        clamp(graded.g * 0.92 + 0.018, 0.0, 0.78),
                        clamp(graded.b * 0.64 + 0.006, 0.0, 0.58)
                    );
                    vec3 warmBrass42 = vec3(
                        clamp(graded.r * 1.10 + 0.028, 0.0, 0.98),
                        clamp(graded.g * 1.02 + 0.020, 0.0, 0.92),
                        clamp(graded.b * 0.78 + 0.010, 0.0, 0.78)
                    );
                    spOut = mix(graded, deepLapis42, shadowSh42 * 0.72);
                    spOut = mix(spOut, enamelCobalt42, lapisGate42 * 0.66);
                    spOut = mix(spOut, venetianCopper42, copperGate42 * 0.70);
                    spOut = mix(spOut, warmBrass42, clamp(brassHi42, 0.0, 1.0) * 0.58);
                } else if (uSpectralProfile == 43) {
                    // Profile 43 = Ангельская Аура (Ethereal Angelic Portrait on Pitch-Black: Obsidian Void, Icy Porcelain-Aqua Highlights & Crimson Shadow Kiss)
                    float tLum = clamp(spLum, 0.0, 1.0);
                    float redAccent = clamp((graded.r - max(graded.g, graded.b) * 0.78) * 2.8, 0.0, 1.0);
                    float blackAnchor = smoothstep(0.025, 0.14, tLum);

                    vec3 obsidianBlack = vec3(0.015, 0.010, 0.020);
                    vec3 twilightPlum  = vec3(0.24, 0.14, 0.30);
                    vec3 icePorcelain  = vec3(0.74, 0.90, 0.98);
                    vec3 angelicWhite  = vec3(0.92, 0.99, 1.00);

                    vec3 pal = mix(obsidianBlack, twilightPlum, smoothstep(0.05, 0.30, tLum));
                    pal = mix(pal, icePorcelain, smoothstep(0.30, 0.72, tLum));
                    pal = mix(pal, angelicWhite, smoothstep(0.72, 0.98, tLum));

                    vec3 crimsonKiss = mix(vec3(0.56, 0.05, 0.10), vec3(0.96, 0.18, 0.22), smoothstep(0.14, 0.74, tLum));
                    pal = mix(pal, crimsonKiss, redAccent * 0.72 * blackAnchor * (1.0 - smoothstep(0.76, 0.96, tLum) * 0.55));

                    vec3 lumMod = pal * (0.36 + 0.74 * pow(tLum, 0.68));
                    spOut = mix(graded, clamp(mix(pal, lumMod, 0.44), vec3(0.0), vec3(1.0)), 0.80 * (0.35 + 0.65 * blackAnchor));
                } else if (uSpectralProfile == 44) {
                    // Profile 44 = Алая Фата (Zone-Graded Scarlet Editorial: Deep Charcoal-Garnet Shadows, Natural Porcelain Skin, Rich Scarlet-Ruby Accents & Cool Frost-Ivory Highlights)
                    float scarletGate44 = clamp((graded.r - max(graded.g * 0.96, graded.b * 0.88)) * 2.40, 0.0, 1.0) * smoothstep(0.10, 0.82, spLum);
                    float garnetSh44    = (1.0 - smoothstep(0.03, 0.36, spLum)) * (1.0 - scarletGate44 * 0.60);
                    float frostHi44     = smoothstep(0.58, 0.95, spLum) * (1.0 - scarletGate44 * 0.75);
                    float skinMid44     = clamp((graded.r - graded.b * 0.88) * 1.75, 0.0, 1.0) * smoothstep(0.22, 0.84, spLum) * (1.0 - scarletGate44 * 0.82);

                    vec3 garnetObsidian44 = vec3(
                        clamp(graded.r * 1.06 + 0.022, 0.0, 0.34),
                        clamp(graded.g * 0.70 + 0.006, 0.0, 0.24),
                        clamp(graded.b * 0.74 + 0.008, 0.0, 0.26)
                    );
                    vec3 rubyScarlet44 = vec3(
                        clamp(graded.r * 1.16 + 0.036, 0.0, 0.96),
                        clamp(graded.g * 0.68 + 0.008, 0.0, 0.58),
                        clamp(graded.b * 0.72 + 0.010, 0.0, 0.62)
                    );
                    vec3 porcelainSkin44 = vec3(
                        clamp(graded.r * 1.04 + 0.018, 0.0, 0.95),
                        clamp(graded.g * 0.98 + 0.012, 0.0, 0.91),
                        clamp(graded.b * 0.96 + 0.014, 0.0, 0.90)
                    );
                    vec3 frostIvory44 = vec3(
                        clamp(graded.r * 0.98 + 0.014, 0.0, 0.97),
                        clamp(graded.g * 1.02 + 0.022, 0.0, 0.99),
                        clamp(graded.b * 1.04 + 0.026, 0.0, 1.00)
                    );
                    spOut = mix(graded, garnetObsidian44, garnetSh44 * 0.70);
                    spOut = mix(spOut, porcelainSkin44, skinMid44 * 0.56);
                    spOut = mix(spOut, frostIvory44, frostHi44 * 0.52);
                    spOut = mix(spOut, rubyScarlet44, scarletGate44 * 0.72);
                } else if (uSpectralProfile == 45) {
                    // Profile 45 = Кобальт и Рубин (Avant-Garde 3-Zone Stage Gel Editorial: Electric Cobalt, Blazing Crimson, Acid-Lime & Champagne Gold)
                    float tLum = clamp(spLum, 0.0, 1.0);
                    float warmChroma = clamp((graded.r - graded.b * 0.74) * 2.5, 0.0, 1.0);
                    float coolChroma = clamp((graded.b - graded.r * 0.74) * 2.5, 0.0, 1.0);
                    float greenPop   = clamp((graded.g - max(graded.r, graded.b) * 0.76) * 2.8, 0.0, 1.0);

                    vec3 stageCobalt   = vec3(0.05, 0.16, 0.64);
                    vec3 royalBlue     = vec3(0.16, 0.42, 0.94);
                    vec3 satinPeach    = vec3(0.94, 0.74, 0.66);
                    vec3 champagneGold = vec3(1.00, 0.94, 0.82);

                    vec3 pal = mix(stageCobalt, royalBlue, smoothstep(0.06, 0.34, tLum));
                    pal = mix(pal, satinPeach, smoothstep(0.34, 0.74, tLum));
                    pal = mix(pal, champagneGold, smoothstep(0.74, 0.98, tLum));

                    vec3 blazingRuby = mix(vec3(0.72, 0.06, 0.18), vec3(1.00, 0.22, 0.24), smoothstep(0.14, 0.86, tLum));
                    vec3 electricCob = mix(vec3(0.06, 0.28, 0.88), vec3(0.24, 0.68, 1.00), smoothstep(0.10, 0.84, tLum));
                    vec3 acidLime    = mix(vec3(0.36, 0.86, 0.20), vec3(0.78, 1.00, 0.32), smoothstep(0.20, 0.88, tLum));
                    pal = mix(pal, blazingRuby, warmChroma * 0.68 * smoothstep(0.10, 0.92, tLum));
                    pal = mix(pal, electricCob, coolChroma * 0.64 * smoothstep(0.08, 0.86, tLum));
                    pal = mix(pal, acidLime, greenPop * 0.72 * smoothstep(0.14, 0.90, tLum));

                    vec3 lumMod = pal * (0.48 + 0.66 * pow(tLum, 0.64));
                    spOut = mix(graded, clamp(mix(pal, lumMod, 0.44), vec3(0.0), vec3(1.0)), 0.82);
                } else if (uSpectralProfile == 46) {
                    // Profile 46 = Кислотный Хром (Cyber-Chrome Acid Flash: Lifted Electric-Cyan Shadows, Warm Ochre-Gold Highlights & Metallic Bloom)
                    float tLum = clamp(spLum, 0.0, 1.0);
                    float warmMetal = clamp((graded.r + graded.g * 0.35 - graded.b * 0.95) * 2.1, 0.0, 1.0);
                    float coolLab   = clamp((graded.b + graded.g * 0.45 - graded.r * 1.10) * 2.0, 0.0, 1.0);

                    vec3 cyberTeal     = vec3(0.05, 0.28, 0.40);
                    vec3 electricCyan  = vec3(0.18, 0.66, 0.76);
                    vec3 chromeOchre   = vec3(0.92, 0.72, 0.30);
                    vec3 acidFlashGold = vec3(1.00, 0.94, 0.72);

                    vec3 pal = mix(cyberTeal, electricCyan, smoothstep(0.05, 0.36, tLum));
                    pal = mix(pal, chromeOchre, smoothstep(0.36, 0.74, tLum));
                    pal = mix(pal, acidFlashGold, smoothstep(0.74, 0.98, tLum));

                    vec3 metallicGold = mix(vec3(0.84, 0.56, 0.16), vec3(1.00, 0.86, 0.44), smoothstep(0.18, 0.90, tLum));
                    vec3 cyanLab      = mix(vec3(0.06, 0.48, 0.64), vec3(0.36, 0.90, 0.98), smoothstep(0.10, 0.84, tLum));
                    pal = mix(pal, metallicGold, warmMetal * 0.62 * smoothstep(0.14, 0.92, tLum));
                    pal = mix(pal, cyanLab, coolLab * 0.64 * smoothstep(0.08, 0.86, tLum));

                    vec3 lumMod = pal * (0.48 + 0.66 * pow(tLum, 0.64));
                    spOut = mix(graded, clamp(mix(pal, lumMod, 0.44), vec3(0.0), vec3(1.0)), 0.82);
                } else if (uSpectralProfile == 47) {
                    // Profile 47 = Радужная Дымка (Zone-Graded Pastel Dreamcore: Airy Lifted Plum-Lavender Shadows, Soft Sky-Cyan Cool Zones, Clean Botanical Greens & Warm Peach-Silk Highlights)
                    float skyGate47    = clamp((graded.b - graded.r * 0.84) * 2.15, 0.0, 1.0) * smoothstep(0.16, 0.90, spLum);
                    float leafGate47   = clamp((graded.g - max(graded.r * 0.86, graded.b * 0.88)) * 2.35, 0.0, 1.0) * smoothstep(0.12, 0.84, spLum);
                    float coralGate47  = clamp((graded.r - max(graded.g * 0.88, graded.b * 0.86)) * 2.20, 0.0, 1.0) * smoothstep(0.14, 0.86, spLum);
                    float pastelSh47   = (1.0 - smoothstep(0.04, 0.46, spLum)) * (1.0 - coralGate47 * 0.65);
                    float peachHi47    = smoothstep(0.56, 0.95, spLum) * (1.0 - skyGate47 * 0.72);

                    vec3 lavenderMist47 = vec3(
                        clamp(graded.r * 0.90 + 0.056, 0.0, 0.48),
                        clamp(graded.g * 0.84 + 0.044, 0.0, 0.44),
                        clamp(graded.b * 1.02 + 0.068, 0.0, 0.54)
                    );
                    vec3 candySky47 = vec3(
                        clamp(graded.r * 0.78 + 0.036, 0.0, 0.82),
                        clamp(graded.g * 1.02 + 0.048, 0.0, 0.94),
                        clamp(graded.b * 1.12 + 0.062, 0.0, 0.98)
                    );
                    vec3 emeraldPastel47 = vec3(
                        clamp(graded.r * 0.70 + 0.022, 0.0, 0.64),
                        clamp(graded.g * 1.08 + 0.042, 0.0, 0.88),
                        clamp(graded.b * 0.86 + 0.028, 0.0, 0.74)
                    );
                    vec3 peachSilk47 = vec3(
                        clamp(graded.r * 1.10 + 0.042, 0.0, 0.98),
                        clamp(graded.g * 0.98 + 0.030, 0.0, 0.94),
                        clamp(graded.b * 0.88 + 0.024, 0.0, 0.88)
                    );
                    spOut = mix(graded, lavenderMist47, pastelSh47 * 0.70);
                    spOut = mix(spOut, candySky47, skyGate47 * 0.64);
                    spOut = mix(spOut, emeraldPastel47, leafGate47 * 0.62);
                    spOut = mix(spOut, peachSilk47, clamp(peachHi47 * 0.58 + coralGate47 * 0.56, 0.0, 0.74));
                } else if (uSpectralProfile == 48) {
                    // Profile 48 = Опаловые Искры (Zone-Graded Iridescent Opal-Pearl: Soft Lilac-Slate Shadows, Shimmering Opal-Aqua Cool Zones, Warm Coral Accents & Luminous Pearl Highlights)
                    float aquaGate48  = clamp((graded.g + graded.b * 0.5 - graded.r * 1.18) * 2.15, 0.0, 1.0) * smoothstep(0.14, 0.90, spLum);
                    float coralGate48 = clamp((graded.r - graded.b * 0.84) * 2.20, 0.0, 1.0) * smoothstep(0.14, 0.86, spLum) * (1.0 - aquaGate48 * 0.80);
                    float lilacSh48   = (1.0 - smoothstep(0.04, 0.44, spLum)) * (1.0 - coralGate48 * 0.68);
                    float pearlHi48   = smoothstep(0.58, 0.96, spLum) * (1.0 - coralGate48 * 0.65);

                    vec3 lilacDusk48 = vec3(
                        clamp(graded.r * 0.88 + 0.048, 0.0, 0.46),
                        clamp(graded.g * 0.86 + 0.044, 0.0, 0.46),
                        clamp(graded.b * 1.08 + 0.072, 0.0, 0.58)
                    );
                    vec3 opalAqua48 = vec3(
                        clamp(graded.r * 0.72 + 0.024, 0.0, 0.76),
                        clamp(graded.g * 1.10 + 0.046, 0.0, 0.96),
                        clamp(graded.b * 1.14 + 0.052, 0.0, 0.98)
                    );
                    vec3 coralSpark48 = vec3(
                        clamp(graded.r * 1.14 + 0.038, 0.0, 0.98),
                        clamp(graded.g * 0.86 + 0.020, 0.0, 0.84),
                        clamp(graded.b * 0.82 + 0.018, 0.0, 0.82)
                    );
                    vec3 pearlLight48 = vec3(
                        clamp(graded.r * 1.04 + 0.028, 0.0, 0.98),
                        clamp(graded.g * 1.00 + 0.026, 0.0, 0.96),
                        clamp(graded.b * 1.00 + 0.026, 0.0, 0.96)
                    );
                    spOut = mix(graded, lilacDusk48, lilacSh48 * 0.68);
                    spOut = mix(spOut, opalAqua48, aquaGate48 * 0.66);
                    spOut = mix(spOut, pearlLight48, pearlHi48 * 0.54);
                    spOut = mix(spOut, coralSpark48, coralGate48 * 0.66);
                } else if (uSpectralProfile == 49) {
                    // Profile 49 = Зимняя Полночь (Winter Midnight 800T: Prussian-Cobalt Night Sky, Fluorescent Mint-Cyan Snow, Warm Sodium Streetlight & Clean Ruby-Crimson Accents)
                    float redCarGate    = clamp((graded.r - max(graded.g, graded.b) * 0.88) * 2.40, 0.0, 1.0) * smoothstep(0.08, 0.78, spLum);
                    float warmSidingGate = clamp((graded.r * 0.82 + graded.g * 0.28 - graded.b * 0.96) * 2.00, 0.0, 1.0)
                                         * smoothstep(0.18, 0.86, spLum) * (1.0 - redCarGate * 0.82);
                    float maxCh49 = max(graded.r, max(graded.g, graded.b));
                    float minCh49 = min(graded.r, min(graded.g, graded.b));
                    float neutral49 = 1.0 - smoothstep(0.14, 0.44, maxCh49 - minCh49);
                    float prussianGate  = ((1.0 - smoothstep(0.04, 0.42, spLum)) + clamp((graded.b - graded.r * 0.86) * 2.10, 0.0, 1.0) * 0.65)
                                         * (1.0 - redCarGate * 0.85) * (1.0 - warmSidingGate * 0.65);
                    float mintSnowGate  = clamp((max(graded.g, graded.b) - graded.r * 0.82) * 1.90 + neutral49 * 0.62, 0.0, 1.0)
                                         * smoothstep(0.16, 0.56, spLum) * (1.0 - smoothstep(0.76, 0.97, spLum))
                                         * (1.0 - redCarGate * 0.90) * (1.0 - warmSidingGate * 0.72);
                    float sodiumHiGate  = smoothstep(0.68, 0.96, spLum) * (0.45 + warmSidingGate * 0.55);

                    vec3 prussianNight = vec3(
                        clamp(graded.r * 0.52 + 0.008, 0.0, 0.34),
                        clamp(graded.g * 0.82 + 0.022, 0.0, 0.52),
                        clamp(graded.b * 1.18 + 0.056, 0.0, 0.78)
                    );
                    vec3 fluorescentMint = vec3(
                        clamp(graded.r * 0.68 + 0.012, 0.0, 0.68),
                        clamp(graded.g * 1.08 + 0.042, 0.0, 0.90),
                        clamp(graded.b * 1.06 + 0.036, 0.0, 0.88)
                    );
                    vec3 sodiumLight = vec3(
                        clamp(graded.r * 1.10 + 0.028, 0.0, 0.98),
                        clamp(graded.g * 1.02 + 0.018, 0.0, 0.94),
                        clamp(graded.b * 0.74 + 0.006, 0.0, 0.76)
                    );
                    vec3 rubyLacquer = vec3(
                        clamp(graded.r * 1.15 + 0.030, 0.0, 0.96),
                        clamp(graded.g * 0.70 + 0.006, 0.0, 0.56),
                        clamp(graded.b * 0.60 + 0.004, 0.0, 0.48)
                    );
                    spOut = mix(graded, prussianNight, clamp(prussianGate, 0.0, 1.0) * 0.70);
                    spOut = mix(spOut, fluorescentMint, clamp(mintSnowGate, 0.0, 1.0) * 0.66);
                    spOut = mix(spOut, sodiumLight, clamp(warmSidingGate * 0.48 + sodiumHiGate * 0.46, 0.0, 0.74));
                    spOut = mix(spOut, rubyLacquer, redCarGate * 0.72);
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_2C3 = """
                } else if (uSpectralProfile == 50) {
                    // Profile 50 = Коралл Сумерек (Coastal Twilight Neon: Velvety Burgundy-Rose Road & Shadows, Calm Cobalt Night Sky, Soft Coral-Salmon Walls & Crisp Mint-Aqua Lights)
                    float cobaltSkyGate = clamp((graded.b - graded.r * 0.88) * 2.25, 0.0, 1.0);
                    float mintLampGate  = clamp((graded.g + graded.b * 0.30 - graded.r * 1.18) * 2.35, 0.0, 1.0) * smoothstep(0.14, 0.88, spLum);
                    float coralMidGate  = clamp((graded.r - graded.b * 0.82) * 1.95, 0.0, 1.0)
                                        * smoothstep(0.16, 0.82, spLum) * (1.0 - cobaltSkyGate * 0.80) * (1.0 - mintLampGate * 0.85);
                    float burgundyShGate = (1.0 - smoothstep(0.04, 0.46, spLum)) * (1.0 - cobaltSkyGate * 0.82) * (1.0 - mintLampGate * 0.80);

                    vec3 velvetBurgundy = vec3(
                        clamp(graded.r * 1.12 + 0.058, 0.0, 0.48),
                        clamp(graded.g * 0.74 + 0.014, 0.0, 0.34),
                        clamp(graded.b * 0.86 + 0.032, 0.0, 0.42)
                    );
                    vec3 coastalCobalt = vec3(
                        clamp(graded.r * 0.56 + 0.010, 0.0, 0.46),
                        clamp(graded.g * 0.82 + 0.024, 0.0, 0.64),
                        clamp(graded.b * 1.16 + 0.056, 0.0, 0.88)
                    );
                    vec3 coralTwilight = vec3(
                        clamp(graded.r * 1.14 + 0.042, 0.0, 0.96),
                        clamp(graded.g * 0.88 + 0.018, 0.0, 0.84),
                        clamp(graded.b * 0.86 + 0.020, 0.0, 0.84)
                    );
                    vec3 neonMintLamp = vec3(
                        clamp(graded.r * 0.52 + 0.012, 0.0, 0.60),
                        clamp(graded.g * 1.18 + 0.058, 0.0, 0.98),
                        clamp(graded.b * 1.10 + 0.044, 0.0, 0.94)
                    );
                    spOut = mix(graded, velvetBurgundy, burgundyShGate * 0.72);
                    spOut = mix(spOut, coastalCobalt, cobaltSkyGate * 0.68);
                    spOut = mix(spOut, coralTwilight, coralMidGate * 0.66);
                    spOut = mix(spOut, neonMintLamp, mintLampGate * 0.72);
                }
                if (uSpectralProfile == 51) {
                    // Profile 51 = Софит Сцены (Stage Spotlight 500T: Clean Velvety Concert Black, Creamy Warm Honey-Peach Skin, Glossy Rose-Crimson Accents & Silky Xenon Ice-Cyan Rim Highlights)
                    float deepVoidGate = 1.0 - smoothstep(0.02, 0.24, spLum);
                    float crimsonLipGate = clamp((graded.r - max(graded.g * 1.02, graded.b * 0.92)) * 2.55, 0.0, 1.0) * smoothstep(0.12, 0.76, spLum);
                    float warmSkinGate = clamp((graded.r - graded.b * 0.86) * 1.85, 0.0, 1.0)
                                       * smoothstep(0.14, 0.82, spLum) * (1.0 - crimsonLipGate * 0.76);
                    float iceRimGate   = (smoothstep(0.54, 0.94, spLum) * (1.0 - warmSkinGate * 0.82) * (1.0 - crimsonLipGate * 0.85))
                                       + clamp((graded.b + graded.g * 0.25 - graded.r * 0.98) * 2.10, 0.0, 1.0) * smoothstep(0.24, 0.92, spLum) * 0.65;

                    vec3 concertObsidian = vec3(
                        clamp(graded.r * 0.84, 0.0, 0.24),
                        clamp(graded.g * 0.85, 0.0, 0.24),
                        clamp(graded.b * 0.88 + 0.004, 0.0, 0.26)
                    );
                    vec3 honeySkin = vec3(
                        clamp(graded.r * 1.09 + 0.024, 0.0, 0.96),
                        clamp(graded.g * 0.99 + 0.012, 0.0, 0.90),
                        clamp(graded.b * 0.84 + 0.004, 0.0, 0.82)
                    );
                    vec3 velvetCrimson = vec3(
                        clamp(graded.r * 1.12 + 0.024, 0.0, 0.96),
                        clamp(graded.g * 0.78 + 0.008, 0.0, 0.68),
                        clamp(graded.b * 0.80 + 0.010, 0.0, 0.70)
                    );
                    vec3 xenonIceLight = vec3(
                        clamp(graded.r * 0.86 + 0.012, 0.0, 0.92),
                        clamp(graded.g * 1.03 + 0.026, 0.0, 0.98),
                        clamp(graded.b * 1.12 + 0.044, 0.0, 1.00)
                    );
                    spOut = mix(graded, honeySkin, warmSkinGate * 0.64);
                    spOut = mix(spOut, velvetCrimson, crimsonLipGate * 0.68);
                    spOut = mix(spOut, xenonIceLight, clamp(iceRimGate, 0.0, 1.0) * 0.68);
                    spOut = mix(spOut, concertObsidian, deepVoidGate * 0.66);
                } else if (uSpectralProfile == 52) {
                    // Profile 52 = Туман Сумерек (Dreamcore Twilight Mist: Soft Lifted Lavender-Slate Fog, Dusty Periwinkle Blue-Hour Sky, Muted Moss Foliage & Soft Rose-Coral Window Glow)
                    float roseWindowGate = clamp((graded.r - max(graded.g, graded.b) * 0.82) * 2.25, 0.0, 1.0) * smoothstep(0.14, 0.88, spLum);
                    float mossFoliageGate = clamp((graded.g - max(graded.r * 0.88, graded.b * 0.94)) * 2.35, 0.0, 1.0) * (1.0 - smoothstep(0.56, 0.88, spLum));
                    float fogShadowGate  = (1.0 - smoothstep(0.04, 0.46, spLum)) * (1.0 - roseWindowGate * 0.65);
                    float periwinkleGate = smoothstep(0.24, 0.90, spLum) * (1.0 - roseWindowGate * 0.85) * (1.0 - mossFoliageGate * 0.75);

                    vec3 smokyLavenderFog = vec3(
                        clamp(graded.r * 0.84 + 0.068, 0.0, 0.48),
                        clamp(graded.g * 0.82 + 0.062, 0.0, 0.46),
                        clamp(graded.b * 0.94 + 0.082, 0.0, 0.54)
                    );
                    vec3 periwinkleDusk = vec3(
                        clamp(graded.r * 0.82 + 0.048, 0.0, 0.84),
                        clamp(graded.g * 0.88 + 0.056, 0.0, 0.88),
                        clamp(graded.b * 1.08 + 0.092, 0.0, 0.96)
                    );
                    vec3 mistyOliveMoss = vec3(
                        clamp(graded.r * 0.90 + 0.036, 0.0, 0.56),
                        clamp(graded.g * 0.94 + 0.038, 0.0, 0.58),
                        clamp(graded.b * 0.72 + 0.024, 0.0, 0.44)
                    );
                    vec3 roseCoralGlow = vec3(
                        clamp(graded.r * 1.16 + 0.056, 0.0, 0.98),
                        clamp(graded.g * 0.88 + 0.028, 0.0, 0.86),
                        clamp(graded.b * 0.86 + 0.028, 0.0, 0.84)
                    );
                    spOut = mix(graded, smokyLavenderFog, fogShadowGate * 0.72);
                    spOut = mix(spOut, periwinkleDusk, periwinkleGate * 0.70);
                    spOut = mix(spOut, mistyOliveMoss, mossFoliageGate * 0.64);
                    spOut = mix(spOut, roseCoralGlow, roseWindowGate * 0.72);
                } else if (uSpectralProfile == 53) {
                    // Profile 53 = Тихий Пригород (1970s Suburban Indie Print: Dusty Plum-Mauve Asphalt & Shadows, Vintage Celadon-Mint Overcast Sky, Earthy Olive Moss & Subtle Terracotta/Turquoise)
                    float aquaAccentGate = clamp((graded.g + graded.b - graded.r * 1.46) * 2.25, 0.0, 1.0) * smoothstep(0.16, 0.88, spLum);
                    float mossOliveGate  = clamp((graded.g - max(graded.r * 0.92, graded.b * 0.94)) * 2.35, 0.0, 1.0) * (1.0 - aquaAccentGate * 0.80);
                    float terracottaGate = clamp((graded.r - graded.b * 0.86) * 2.15, 0.0, 1.0) * smoothstep(0.18, 0.82, spLum);
                    float plumShadowGate = (1.0 - smoothstep(0.05, 0.48, spLum)) * (1.0 - mossOliveGate * 0.78) * (1.0 - aquaAccentGate * 0.85);
                    float celadonSkyGate = smoothstep(0.42, 0.90, spLum) * (1.0 - terracottaGate * 0.68) * (1.0 - aquaAccentGate * 0.75);

                    vec3 dustyPlum = vec3(
                        clamp(graded.r * 1.04 + 0.042, 0.0, 0.50),
                        clamp(graded.g * 0.82 + 0.018, 0.0, 0.40),
                        clamp(graded.b * 0.94 + 0.034, 0.0, 0.46)
                    );
                    vec3 celadonOvercast = vec3(
                        clamp(graded.r * 0.86 + 0.024, 0.0, 0.82),
                        clamp(graded.g * 1.02 + 0.046, 0.0, 0.88),
                        clamp(graded.b * 0.96 + 0.034, 0.0, 0.84)
                    );
                    vec3 indieOlive = vec3(
                        clamp(graded.r * 0.92 + 0.018, 0.0, 0.58),
                        clamp(graded.g * 0.98 + 0.022, 0.0, 0.62),
                        clamp(graded.b * 0.68 + 0.008, 0.0, 0.44)
                    );
                    vec3 vintageRust = vec3(
                        clamp(graded.r * 1.10 + 0.028, 0.0, 0.92),
                        clamp(graded.g * 0.90 + 0.014, 0.0, 0.80),
                        clamp(graded.b * 0.72 + 0.008, 0.0, 0.68)
                    );
                    vec3 vintageAqua = vec3(
                        clamp(graded.r * 0.56 + 0.012, 0.0, 0.64),
                        clamp(graded.g * 1.10 + 0.042, 0.0, 0.92),
                        clamp(graded.b * 1.12 + 0.046, 0.0, 0.92)
                    );
                    spOut = mix(graded, dustyPlum, plumShadowGate * 0.70);
                    spOut = mix(spOut, celadonOvercast, celadonSkyGate * 0.68);
                    spOut = mix(spOut, indieOlive, mossOliveGate * 0.64);
                    spOut = mix(spOut, vintageRust, terracottaGate * 0.62);
                    spOut = mix(spOut, vintageAqua, aquaAccentGate * 0.68);
                } else if (uSpectralProfile == 54) {
                    // Profile 54 = Бархат Луны (Theatrical Paper Moon Editorial: Warm Espresso-Mahogany Shadows, Burnished Venetian Rust Velvet, Antique Moon-Gold & Cool Celadon-Jade Tulle Highlights)
                    float espressoGate  = 1.0 - smoothstep(0.03, 0.34, spLum);
                    float rustVelvetGate = clamp((graded.r - max(graded.g * 0.92, graded.b * 0.84)) * 2.25, 0.0, 1.0) * smoothstep(0.10, 0.76, spLum);
                    float moonGoldGate  = clamp((min(graded.r, graded.g * 1.12) - graded.b * 0.94) * 2.15, 0.0, 1.0)
                                        * smoothstep(0.22, 0.86, spLum) * (1.0 - rustVelvetGate * 0.65);
                    float maxCh54 = max(graded.r, max(graded.g, graded.b));
                    float minCh54 = min(graded.r, min(graded.g, graded.b));
                    float neutralHi54 = 1.0 - smoothstep(0.14, 0.42, maxCh54 - minCh54);
                    float celadonTulleGate = smoothstep(0.42, 0.90, spLum) * clamp(neutralHi54 * 0.82 + clamp((max(graded.g, graded.b) - graded.r * 0.86) * 2.0, 0.0, 1.0) * 0.55, 0.0, 1.0)
                                           * (1.0 - rustVelvetGate * 0.88) * (1.0 - moonGoldGate * 0.72);

                    vec3 espressoUmber = vec3(
                        clamp(graded.r * 1.02 + 0.018, 0.0, 0.42),
                        clamp(graded.g * 0.78 + 0.008, 0.0, 0.32),
                        clamp(graded.b * 0.58 + 0.004, 0.0, 0.24)
                    );
                    vec3 venetianVelvet = vec3(
                        clamp(graded.r * 1.14 + 0.032, 0.0, 0.90),
                        clamp(graded.g * 0.86 + 0.012, 0.0, 0.68),
                        clamp(graded.b * 0.58 + 0.004, 0.0, 0.46)
                    );
                    vec3 antiqueMoonGold = vec3(
                        clamp(graded.r * 1.08 + 0.028, 0.0, 0.95),
                        clamp(graded.g * 1.04 + 0.026, 0.0, 0.90),
                        clamp(graded.b * 0.64 + 0.008, 0.0, 0.62)
                    );
                    vec3 celadonJadeTulle = vec3(
                        clamp(graded.r * 0.86 + 0.022, 0.0, 0.84),
                        clamp(graded.g * 1.04 + 0.046, 0.0, 0.92),
                        clamp(graded.b * 0.98 + 0.038, 0.0, 0.88)
                    );
                    spOut = mix(graded, espressoUmber, espressoGate * 0.70);
                    spOut = mix(spOut, venetianVelvet, rustVelvetGate * 0.72);
                    spOut = mix(spOut, antiqueMoonGold, moonGoldGate * 0.68);
                    spOut = mix(spOut, celadonJadeTulle, celadonTulleGate * 0.72);
                } else if (uSpectralProfile == 55) {
                    // Profile 55 = Пламя Ризо (Vermilion & Cyan Risograph: Ink-Petrol Silhouettes, Cyan-Teal Wing Mid-Shadows, Fiery Vermilion & Molten Amber Sky Highlights)
                    float inkSilhouetteGate = 1.0 - smoothstep(0.04, 0.24, spLum);
                    float cyanPlateGate = smoothstep(0.08, 0.24, spLum) * (1.0 - smoothstep(0.32, 0.58, spLum))
                                        * clamp(0.68 + (max(graded.g, graded.b) - graded.r * 0.78) * 1.65, 0.0, 1.0);
                    float vermilionGate = smoothstep(0.34, 0.76, spLum) * (1.0 - smoothstep(0.76, 0.96, spLum) * 0.55);
                    float moltenGoldGate = smoothstep(0.66, 0.96, spLum);

                    vec3 inkPetrol = vec3(
                        clamp(graded.r * 0.42 + 0.006, 0.0, 0.16),
                        clamp(graded.g * 0.56 + 0.014, 0.0, 0.22),
                        clamp(graded.b * 0.58 + 0.016, 0.0, 0.24)
                    );
                    vec3 risoCyanPlate = vec3(
                        clamp(graded.r * 0.34 + 0.045, 0.0, 0.42),
                        clamp(graded.g * 1.12 + 0.140, 0.0, 0.82),
                        clamp(graded.b * 1.16 + 0.155, 0.0, 0.84)
                    );
                    vec3 risoVermilion = vec3(
                        clamp(graded.r * 1.24 + 0.145, 0.0, 0.98),
                        clamp(graded.g * 0.72 + 0.032, 0.0, 0.66),
                        clamp(graded.b * 0.34 + 0.012, 0.0, 0.36)
                    );
                    vec3 risoAmberPaper = vec3(
                        clamp(graded.r * 1.12 + 0.090, 0.0, 0.99),
                        clamp(graded.g * 0.98 + 0.068, 0.0, 0.92),
                        clamp(graded.b * 0.56 + 0.022, 0.0, 0.64)
                    );
                    spOut = mix(graded, inkPetrol, inkSilhouetteGate * 0.80);
                    spOut = mix(spOut, risoCyanPlate, cyanPlateGate * 0.76);
                    spOut = mix(spOut, risoVermilion, vermilionGate * 0.78);
                    spOut = mix(spOut, risoAmberPaper, moltenGoldGate * 0.76);
                } else if (uSpectralProfile == 56) {
                    // Profile 56 = Кислотный Пуш (Nocturnal Street Push 3200: Deep Nocturnal Shadows, Acid Phosphor-Lime Light Spill, Neon Magenta-Rose Ground Bounce)
                    float nightBaseGate = 1.0 - smoothstep(0.04, 0.30, spLum);
                    float neonRoseGate  = clamp((graded.r - graded.g * 0.82) * 2.35 + (graded.b - graded.g * 0.90) * 1.45, 0.0, 1.0)
                                        * smoothstep(0.10, 0.72, spLum);
                    float acidLimeGate  = clamp((graded.g - graded.b * 0.72) * 2.10 + smoothstep(0.56, 0.92, spLum) * 0.82, 0.0, 1.0)
                                        * (1.0 - neonRoseGate * 0.78);
                    float warmFloorGate = smoothstep(0.16, 0.58, spLum) * (1.0 - acidLimeGate * 0.72) * (1.0 - neonRoseGate * 0.65);

                    vec3 nightMossBlack = vec3(
                        clamp(graded.r * 0.72 + 0.016, 0.0, 0.30),
                        clamp(graded.g * 0.76 + 0.014, 0.0, 0.32),
                        clamp(graded.b * 0.64 + 0.010, 0.0, 0.26)
                    );
                    vec3 acidPhosphor = vec3(
                        clamp(graded.r * 1.04 + 0.048, 0.0, 0.96),
                        clamp(graded.g * 1.24 + 0.096, 0.0, 0.99),
                        clamp(graded.b * 0.42 + 0.012, 0.0, 0.52)
                    );
                    vec3 neonMagentaBounce = vec3(
                        clamp(graded.r * 1.26 + 0.088, 0.0, 0.99),
                        clamp(graded.g * 0.58 + 0.018, 0.0, 0.62),
                        clamp(graded.b * 1.16 + 0.068, 0.0, 0.94)
                    );
                    vec3 dustyAmberAsphalt = vec3(
                        clamp(graded.r * 1.06 + 0.032, 0.0, 0.76),
                        clamp(graded.g * 0.88 + 0.016, 0.0, 0.64),
                        clamp(graded.b * 0.80 + 0.018, 0.0, 0.60)
                    );
                    spOut = mix(graded, nightMossBlack, nightBaseGate * 0.72);
                    spOut = mix(spOut, dustyAmberAsphalt, warmFloorGate * 0.52);
                    spOut = mix(spOut, acidPhosphor, acidLimeGate * 0.76);
                    spOut = mix(spOut, neonMagentaBounce, neonRoseGate * 0.78);
                } else if (uSpectralProfile == 57) {
                    // Profile 57 = Золотой Ортон (Sunlit Birch Grove Orton: Crisp Espresso Bark Silhouettes, Autumn Honey-Gold Foliage Shift, Peach-Cream Glow, Lilac-Cobalt Sky Gaps)
                    float barkShadowGate   = 1.0 - smoothstep(0.03, 0.26, spLum);
                    float lilacSkyGate     = clamp((graded.b - max(graded.r * 0.92, graded.g * 0.90)) * 2.45, 0.0, 1.0)
                                           * smoothstep(0.24, 0.92, spLum);
                    float goldenLeafGate   = clamp((graded.g - graded.b * 0.80) * 2.25 + (graded.r - graded.b * 0.86) * 0.85, 0.0, 1.0)
                                           * smoothstep(0.14, 0.88, spLum) * (1.0 - lilacSkyGate * 0.85);
                    float peachPathGate    = smoothstep(0.54, 0.96, spLum) * (1.0 - lilacSkyGate * 0.78);

                    vec3 crispBark = vec3(
                        clamp(graded.r * 0.88 + 0.012, 0.0, 0.28),
                        clamp(graded.g * 0.74 + 0.006, 0.0, 0.22),
                        clamp(graded.b * 0.58 + 0.004, 0.0, 0.18)
                    );
                    vec3 autumnHoneyGold = vec3(
                        clamp(graded.r * 1.18 + 0.068, 0.0, 0.98),
                        clamp(graded.g * 1.06 + 0.044, 0.0, 0.92),
                        clamp(graded.b * 0.54 + 0.010, 0.0, 0.58)
                    );
                    vec3 peachSunbeam = vec3(
                        clamp(graded.r * 1.14 + 0.056, 0.0, 0.99),
                        clamp(graded.g * 1.00 + 0.036, 0.0, 0.95),
                        clamp(graded.b * 0.82 + 0.024, 0.0, 0.86)
                    );
                    vec3 lilacCobaltSky = vec3(
                        clamp(graded.r * 0.82 + 0.048, 0.0, 0.78),
                        clamp(graded.g * 0.86 + 0.044, 0.0, 0.82),
                        clamp(graded.b * 1.16 + 0.088, 0.0, 0.96)
                    );
                    spOut = mix(graded, crispBark, barkShadowGate * 0.74);
                    spOut = mix(spOut, autumnHoneyGold, goldenLeafGate * 0.74);
                    spOut = mix(spOut, peachSunbeam, peachPathGate * 0.70);
                    spOut = mix(spOut, lilacCobaltSky, lilacSkyGate * 0.72);
                } else if (uSpectralProfile == 58) {
                    // Profile 58 = Ночной Дым (Nocturnal Ember Push 6400: Velvety Charcoal-Indigo Shadows, Ultramarine-Lavender Smoke, Fiery Tangerine-Ember Lights, Magenta Transition)
                    float coalShadowGate   = 1.0 - smoothstep(0.03, 0.28, spLum);
                    float emberFireGate    = clamp((graded.r - graded.b * 0.78) * 2.35, 0.0, 1.0) * smoothstep(0.14, 0.94, spLum);
                    float smokeBlueGate    = clamp((graded.b - graded.r * 0.78) * 2.15 + smoothstep(0.28, 0.82, spLum) * 0.58, 0.0, 1.0)
                                           * (1.0 - emberFireGate * 0.86);
                    float magentaMistGate  = smoothstep(0.12, 0.48, spLum) * clamp(1.0 - abs(graded.r - graded.b) * 3.0, 0.0, 1.0)
                                           * (1.0 - emberFireGate * 0.65) * (1.0 - smokeBlueGate * 0.55);

                    vec3 charcoalIndigo = vec3(
                        clamp(graded.r * 0.74 + 0.012, 0.0, 0.28),
                        clamp(graded.g * 0.74 + 0.012, 0.0, 0.28),
                        clamp(graded.b * 0.88 + 0.022, 0.0, 0.34)
                    );
                    vec3 ultramarineSmoke = vec3(
                        clamp(graded.r * 0.82 + 0.044, 0.0, 0.82),
                        clamp(graded.g * 0.86 + 0.046, 0.0, 0.86),
                        clamp(graded.b * 1.24 + 0.105, 0.0, 0.98)
                    );
                    vec3 tangerineEmber = vec3(
                        clamp(graded.r * 1.28 + 0.092, 0.0, 0.99),
                        clamp(graded.g * 0.82 + 0.026, 0.0, 0.78),
                        clamp(graded.b * 0.38 + 0.008, 0.0, 0.42)
                    );
                    vec3 smokeMagenta = vec3(
                        clamp(graded.r * 1.14 + 0.056, 0.0, 0.84),
                        clamp(graded.g * 0.64 + 0.016, 0.0, 0.56),
                        clamp(graded.b * 1.20 + 0.072, 0.0, 0.90)
                    );
                    spOut = mix(graded, charcoalIndigo, coalShadowGate * 0.74);
                    spOut = mix(spOut, ultramarineSmoke, smokeBlueGate * 0.74);
                    spOut = mix(spOut, smokeMagenta, magentaMistGate * 0.62);
                    spOut = mix(spOut, tangerineEmber, emberFireGate * 0.82);
                } else if (uSpectralProfile == 59) {
                    // Profile 59 = Ночная Вспышка (Nocturnal Macro Strobe: Pitch-Velvet Obsidian Falloff, Hyper-Vivid Fuchsia-Crimson Petals, Electric Lemon-Yellow Rims, Cool Lavender Speculars)
                    float obsidianGate     = 1.0 - smoothstep(0.03, 0.25, spLum);
                    float lemonRimGate     = clamp((min(graded.r * 1.05, graded.g * 1.15) - graded.b * 0.92) * 2.45, 0.0, 1.0)
                                           * smoothstep(0.32, 0.94, spLum);
                    float fuchsiaPetalGate = clamp((graded.r - graded.g * 0.74) * 2.30, 0.0, 1.0)
                                           * smoothstep(0.12, 0.88, spLum) * (1.0 - lemonRimGate * 0.72);
                    float maxCh59 = max(graded.r, max(graded.g, graded.b));
                    float minCh59 = min(graded.r, min(graded.g, graded.b));
                    float webNeutralGate   = (1.0 - smoothstep(0.14, 0.40, maxCh59 - minCh59))
                                           * smoothstep(0.28, 0.88, spLum) * (1.0 - fuchsiaPetalGate * 0.85) * (1.0 - lemonRimGate * 0.85);

                    vec3 obsidianFlash = vec3(
                        clamp(graded.r * 0.56 + 0.008, 0.0, 0.18),
                        clamp(graded.g * 0.52 + 0.006, 0.0, 0.16),
                        clamp(graded.b * 0.66 + 0.014, 0.0, 0.22)
                    );
                    vec3 vividFuchsia = vec3(
                        clamp(graded.r * 1.26 + 0.072, 0.0, 0.99),
                        clamp(graded.g * 0.46 + 0.010, 0.0, 0.52),
                        clamp(graded.b * 1.16 + 0.068, 0.0, 0.92)
                    );
                    vec3 electricLemon = vec3(
                        clamp(graded.r * 1.20 + 0.070, 0.0, 0.99),
                        clamp(graded.g * 1.18 + 0.068, 0.0, 0.99),
                        clamp(graded.b * 0.22 + 0.006, 0.0, 0.34)
                    );
                    vec3 lavenderWeb = vec3(
                        clamp(graded.r * 1.06 + 0.036, 0.0, 0.96),
                        clamp(graded.g * 0.94 + 0.022, 0.0, 0.90),
                        clamp(graded.b * 1.14 + 0.056, 0.0, 0.98)
                    );
                    spOut = mix(graded, obsidianFlash, obsidianGate * 0.82);
                    spOut = mix(spOut, vividFuchsia, fuchsiaPetalGate * 0.80);
                    spOut = mix(spOut, electricLemon, lemonRimGate * 0.82);
                    spOut = mix(spOut, lavenderWeb, webNeutralGate * 0.66);
                } else if (uSpectralProfile == 60) {
                    // Profile 60 = Реечный Свет (Fluted Gallery Glass: Cool Slate-Cobalt Shadows, Clean Architectural Silver Mids, Warm Champagne-Ivory Highlights)
                    float slateSh60     = 1.0 - smoothstep(0.04, 0.36, spLum);
                    float coolGlass60   = clamp((graded.b - graded.r * 0.88) * 2.15, 0.0, 1.0) * smoothstep(0.12, 0.84, spLum);
                    float warmSkin60    = clamp((graded.r - graded.b * 0.86) * 1.95, 0.0, 1.0) * smoothstep(0.16, 0.88, spLum) * (1.0 - coolGlass60 * 0.75);
                    float champHi60     = smoothstep(0.58, 0.96, spLum) * (1.0 - coolGlass60 * 0.55);

                    vec3 gallerySlate60 = vec3(
                        clamp(graded.r * 0.78 + 0.016, 0.0, 0.36),
                        clamp(graded.g * 0.84 + 0.022, 0.0, 0.40),
                        clamp(graded.b * 1.04 + 0.044, 0.0, 0.50)
                    );
                    vec3 architecturalBlue60 = vec3(
                        clamp(graded.r * 0.74 + 0.020, 0.0, 0.72),
                        clamp(graded.g * 0.96 + 0.032, 0.0, 0.86),
                        clamp(graded.b * 1.14 + 0.056, 0.0, 0.96)
                    );
                    vec3 warmLinen60 = vec3(
                        clamp(graded.r * 1.10 + 0.032, 0.0, 0.96),
                        clamp(graded.g * 1.02 + 0.020, 0.0, 0.92),
                        clamp(graded.b * 0.86 + 0.008, 0.0, 0.84)
                    );
                    vec3 champagneSun60 = vec3(
                        clamp(graded.r * 1.08 + 0.042, 0.0, 0.99),
                        clamp(graded.g * 1.04 + 0.034, 0.0, 0.96),
                        clamp(graded.b * 0.90 + 0.018, 0.0, 0.90)
                    );
                    spOut = mix(graded, gallerySlate60, slateSh60 * 0.70);
                    spOut = mix(spOut, architecturalBlue60, coolGlass60 * 0.64);
                    spOut = mix(spOut, warmLinen60, warmSkin60 * 0.60);
                    spOut = mix(spOut, champagneSun60, champHi60 * 0.64);
                }
                if (uSpectralProfile == 61) {
                    // Profile 61 = Стеклоблок 90-х (Retro Glass Block 90s: Translucent Emerald-Teal Shadows, Soda-Lime Aqua Glass Midtones, Warm Tungsten-Coral Neon Glow)
                    float tealSh61      = 1.0 - smoothstep(0.04, 0.40, spLum);
                    float neonWarm61    = clamp((graded.r - graded.b * 0.82) * 2.25, 0.0, 1.0) * smoothstep(0.14, 0.90, spLum);
                    float glassAqua61   = clamp((graded.g + graded.b * 0.45 - graded.r * 1.12) * 2.05 + smoothstep(0.24, 0.78, spLum) * 0.42, 0.0, 1.0)
                                        * (1.0 - neonWarm61 * 0.82);

                    vec3 bottleEmerald61 = vec3(
                        clamp(graded.r * 0.62 + 0.012, 0.0, 0.30),
                        clamp(graded.g * 1.02 + 0.036, 0.0, 0.46),
                        clamp(graded.b * 0.96 + 0.034, 0.0, 0.44)
                    );
                    vec3 sodaLimeAqua61 = vec3(
                        clamp(graded.r * 0.72 + 0.022, 0.0, 0.74),
                        clamp(graded.g * 1.12 + 0.050, 0.0, 0.94),
                        clamp(graded.b * 1.06 + 0.044, 0.0, 0.92)
                    );
                    vec3 tungstenCoral61 = vec3(
                        clamp(graded.r * 1.18 + 0.056, 0.0, 0.99),
                        clamp(graded.g * 0.90 + 0.024, 0.0, 0.86),
                        clamp(graded.b * 0.68 + 0.012, 0.0, 0.72)
                    );
                    spOut = mix(graded, bottleEmerald61, tealSh61 * 0.72);
                    spOut = mix(spOut, sodaLimeAqua61, glassAqua61 * 0.66);
                    spOut = mix(spOut, tungstenCoral61, neonWarm61 * 0.74);
                } else if (uSpectralProfile == 62) {
                    // Profile 62 = Кольцо Эйри (Airy Corona Night: Deep Midnight-Indigo Shadows, Crisp Sapphire-Cyan Night Air, Vivid Magenta/Emerald City Speculars)
                    float midnightSh62  = 1.0 - smoothstep(0.03, 0.34, spLum);
                    float magentaCity62 = clamp((graded.r - graded.g * 0.84) * 2.30, 0.0, 1.0) * smoothstep(0.14, 0.88, spLum);
                    float emeraldCity62 = clamp((graded.g - max(graded.r * 0.88, graded.b * 0.88)) * 2.25, 0.0, 1.0) * smoothstep(0.14, 0.88, spLum);
                    float sapphireAir62 = smoothstep(0.16, 0.84, spLum) * (1.0 - magentaCity62 * 0.82) * (1.0 - emeraldCity62 * 0.78);

                    vec3 midnightIndigo62 = vec3(
                        clamp(graded.r * 0.68 + 0.010, 0.0, 0.28),
                        clamp(graded.g * 0.74 + 0.014, 0.0, 0.32),
                        clamp(graded.b * 1.12 + 0.044, 0.0, 0.46)
                    );
                    vec3 sapphireCyan62 = vec3(
                        clamp(graded.r * 0.74 + 0.016, 0.0, 0.78),
                        clamp(graded.g * 0.98 + 0.030, 0.0, 0.90),
                        clamp(graded.b * 1.18 + 0.062, 0.0, 0.98)
                    );
                    vec3 neonRoseCity62 = vec3(
                        clamp(graded.r * 1.22 + 0.062, 0.0, 0.99),
                        clamp(graded.g * 0.68 + 0.016, 0.0, 0.72),
                        clamp(graded.b * 1.12 + 0.052, 0.0, 0.94)
                    );
                    vec3 jadeLamp62 = vec3(
                        clamp(graded.r * 0.56 + 0.010, 0.0, 0.60),
                        clamp(graded.g * 1.18 + 0.052, 0.0, 0.98),
                        clamp(graded.b * 1.02 + 0.036, 0.0, 0.90)
                    );
                    spOut = mix(graded, midnightIndigo62, midnightSh62 * 0.76);
                    spOut = mix(spOut, sapphireCyan62, sapphireAir62 * 0.64);
                    spOut = mix(spOut, neonRoseCity62, magentaCity62 * 0.74);
                    spOut = mix(spOut, jadeLamp62, emeraldCity62 * 0.70);
                } else if (uSpectralProfile == 63) {
                    // Profile 63 = Кобальт Стрик (Cobalt Anamorphic 500T: Deep Slate-Teal Cinema Shadows, Steel-Cobalt Cool Zones, Warm Amber-Gold Practicals & Clean Skin)
                    float cinemaSh63    = 1.0 - smoothstep(0.03, 0.34, spLum);
                    float amberLamp63   = clamp((graded.r - graded.b * 0.84) * 2.15, 0.0, 1.0) * smoothstep(0.14, 0.92, spLum);
                    float steelCobalt63 = clamp((graded.b + graded.g * 0.28 - graded.r * 0.96) * 2.15, 0.0, 1.0)
                                        * smoothstep(0.12, 0.88, spLum) * (1.0 - amberLamp63 * 0.82);

                    vec3 cinemaTeal63 = vec3(
                        clamp(graded.r * 0.66 + 0.008, 0.0, 0.28),
                        clamp(graded.g * 0.86 + 0.018, 0.0, 0.36),
                        clamp(graded.b * 1.04 + 0.032, 0.0, 0.44)
                    );
                    vec3 anamorphicCobalt63 = vec3(
                        clamp(graded.r * 0.64 + 0.014, 0.0, 0.68),
                        clamp(graded.g * 0.94 + 0.032, 0.0, 0.86),
                        clamp(graded.b * 1.22 + 0.068, 0.0, 0.98)
                    );
                    vec3 practicalAmber63 = vec3(
                        clamp(graded.r * 1.16 + 0.044, 0.0, 0.98),
                        clamp(graded.g * 0.98 + 0.024, 0.0, 0.90),
                        clamp(graded.b * 0.68 + 0.008, 0.0, 0.72)
                    );
                    spOut = mix(graded, cinemaTeal63, cinemaSh63 * 0.74);
                    spOut = mix(spOut, anamorphicCobalt63, steelCobalt63 * 0.72);
                    spOut = mix(spOut, practicalAmber63, amberLamp63 * 0.72);
                } else if (uSpectralProfile == 64) {
                    // Profile 64 = Багряный Сад (Ref 1: Blazing Vermilion-Scarlet Wood Wall, Electric Cyan-Aqua & Deep Indigo Posterized Sky, Molten Marigold Flowers & Deep Malachite-Emerald Foliage/Bicycle)
                    float tLum64 = clamp(spLum, 0.0, 1.0);
                    float redDom64    = clamp((graded.r - max(graded.g * 0.88, graded.b * 0.92)) * 2.85, 0.0, 1.0);
                    float yellowDom64 = clamp((min(graded.r, graded.g * 1.12) - graded.b * 1.05) * 3.10, 0.0, 1.0)
                                      * smoothstep(0.18, 0.96, tLum64);
                    float greenDom64  = clamp((graded.g - max(graded.r * 0.84, graded.b * 0.92)) * 2.75, 0.0, 1.0);
                    float coolSky64   = clamp((graded.b - graded.r * 0.82) * 2.60 + smoothstep(0.28, 0.92, tLum64) * (1.0 - redDom64) * (1.0 - yellowDom64) * (1.0 - greenDom64 * 0.75) * 0.65, 0.0, 1.0)
                                      * (1.0 - redDom64 * 0.95) * (1.0 - yellowDom64 * 0.92);

                    // Base shadow-to-highlight cross-processed canvas: deep emerald-petrol shadows -> indigo mids -> electric cyan-periwinkle highs
                    vec3 deepMalachiteShadow = vec3(0.04, 0.16, 0.14);
                    vec3 indigoCloudMid      = vec3(0.20, 0.24, 0.58);
                    vec3 electricAquaSky     = vec3(0.22, 0.86, 0.99);
                    vec3 baseCanvas64 = mix(deepMalachiteShadow, indigoCloudMid, smoothstep(0.06, 0.46, tLum64));
                    baseCanvas64 = mix(baseCanvas64, electricAquaSky, smoothstep(0.46, 0.88, tLum64));

                    // Sky cloud separation: darker sky clouds shift deep violet-indigo, bright sky gaps glow electric cyan-aqua
                    vec3 skyRamp64 = mix(vec3(0.18, 0.20, 0.54), vec3(0.20, 0.88, 1.00), smoothstep(0.30, 0.82, tLum64));
                    skyRamp64 = mix(skyRamp64, vec3(0.58, 0.48, 0.88), smoothstep(0.24, 0.56, tLum64) * (1.0 - smoothstep(0.56, 0.84, tLum64)) * 0.65);

                    // Blazing vermilion-scarlet wood wall & crimson midtones
                    vec3 vermilionWall64 = mix(vec3(0.48, 0.04, 0.03), vec3(0.97, 0.14, 0.07), smoothstep(0.08, 0.74, tLum64));
                    // Molten marigold-orange & glowing golden-yellow petals
                    vec3 marigoldPetal64 = mix(vec3(0.98, 0.34, 0.02), vec3(1.00, 0.90, 0.12), smoothstep(0.26, 0.92, tLum64));
                    // Deep malachite-teal foliage & bicycle frame
                    vec3 malachiteLeaf64 = mix(vec3(0.04, 0.20, 0.16), vec3(0.14, 0.52, 0.42), smoothstep(0.06, 0.68, tLum64));

                    vec3 pal64 = mix(baseCanvas64, skyRamp64, coolSky64 * 0.92);
                    pal64 = mix(pal64, malachiteLeaf64, clamp(greenDom64 * 0.90 + (1.0 - smoothstep(0.05, 0.38, tLum64)) * (1.0 - redDom64) * 0.55, 0.0, 1.0));
                    pal64 = mix(pal64, vermilionWall64, redDom64 * (1.0 - yellowDom64 * 0.55) * 0.94);
                    pal64 = mix(pal64, marigoldPetal64, yellowDom64 * 0.94);

                    vec3 lumMod64 = pal64 * (0.42 + 0.72 * pow(tLum64, 0.68));
                    spOut = mix(graded, clamp(mix(pal64, lumMod64, 0.38), vec3(0.0), vec3(1.0)), 0.92);
                } else if (uSpectralProfile == 65) {
                    // Profile 65 = Парижское Бистро (Ref 2: Deep Kodachrome Parisian Carmine Awning & Chairs, Cool Steel-Slate Blue Shadowed Street, Obsidian Storefront Glass & Golden Parchment Sunlit Stone)
                    float tLum65 = clamp(spLum, 0.0, 1.0);
                    float obsidianGlass65 = 1.0 - smoothstep(0.02, 0.26, tLum65);
                    float carmineRed65    = clamp((graded.r - max(graded.g * 0.84, graded.b * 0.86)) * 2.75, 0.0, 1.0)
                                          * smoothstep(0.06, 0.94, tLum65);
                    float warmGoldSun65   = clamp((min(graded.r, graded.g * 1.12) - graded.b * 0.92) * 2.25, 0.0, 1.0)
                                          * smoothstep(0.24, 0.96, tLum65) * (1.0 - carmineRed65 * 0.70);
                    float slateShadow65   = (1.0 - carmineRed65 * 0.92) * (1.0 - warmGoldSun65 * 0.75)
                                          * smoothstep(0.08, 0.76, tLum65) * (1.0 - smoothstep(0.62, 0.92, tLum65) * 0.65);

                    vec3 espressoObsidian65 = vec3(
                        clamp(graded.r * 0.64 + 0.004, 0.0, 0.18),
                        clamp(graded.g * 0.60 + 0.004, 0.0, 0.16),
                        clamp(graded.b * 0.68 + 0.008, 0.0, 0.20)
                    );
                    vec3 parisCarmine65 = mix(
                        vec3(0.58, 0.05, 0.06),
                        vec3(0.96, 0.18, 0.14),
                        smoothstep(0.10, 0.82, tLum65)
                    );
                    vec3 steelSlateStreet65 = vec3(
                        clamp(graded.r * 0.72 + 0.010, 0.0, 0.56),
                        clamp(graded.g * 0.86 + 0.022, 0.0, 0.68),
                        clamp(graded.b * 1.14 + 0.048, 0.0, 0.84)
                    );
                    vec3 parchmentSunStone65 = vec3(
                        clamp(graded.r * 1.14 + 0.042, 0.0, 0.99),
                        clamp(graded.g * 1.04 + 0.028, 0.0, 0.94),
                        clamp(graded.b * 0.82 + 0.008, 0.0, 0.82)
                    );
                    spOut = mix(graded, steelSlateStreet65, slateShadow65 * 0.82);
                    spOut = mix(spOut, espressoObsidian65, obsidianGlass65 * 0.86);
                    spOut = mix(spOut, parchmentSunStone65, clamp(warmGoldSun65 + smoothstep(0.62, 0.96, tLum65) * (1.0 - carmineRed65) * 0.55, 0.0, 1.0) * 0.78);
                    spOut = mix(spOut, parisCarmine65, carmineRed65 * 0.90);
                } else if (uSpectralProfile == 66) {
                    // Profile 66 = Жемчужное Небо (Ref 3: Deep Royal Cobalt-Ultramarine Sky Gradient, Pastel Sakura-Pink & Butter-Yellow Satin, Luminous Peach-Porcelain Skin & Pearlescent Violet-White Lace Clouds)
                    float tLum66 = clamp(spLum, 0.0, 1.0);
                    float cobaltSky66   = clamp((graded.b - max(graded.r * 0.86, graded.g * 0.82)) * 2.65, 0.0, 1.0)
                                        * smoothstep(0.08, 0.92, tLum66);
                    float sakuraPink66  = clamp((graded.r - graded.g * 0.86) * 2.55, 0.0, 1.0)
                                        * smoothstep(0.20, 0.94, tLum66) * (1.0 - cobaltSky66 * 0.88);
                    float butterSatin66 = clamp((min(graded.r, graded.g * 1.08) - graded.b * 0.90) * 2.40, 0.0, 1.0)
                                        * smoothstep(0.22, 0.96, tLum66) * (1.0 - cobaltSky66 * 0.90);
                    float pearlCloud66  = smoothstep(0.62, 0.97, tLum66) * (1.0 - cobaltSky66 * 0.48);
                    float violetShadow66 = (1.0 - smoothstep(0.04, 0.42, tLum66)) * (1.0 - butterSatin66 * 0.65);

                    vec3 royalUltramarine66 = mix(
                        vec3(0.08, 0.22, 0.64),
                        vec3(0.22, 0.46, 0.95),
                        smoothstep(0.14, 0.82, tLum66)
                    );
                    vec3 sakuraPastel66 = mix(
                        vec3(0.84, 0.42, 0.62),
                        vec3(0.99, 0.68, 0.84),
                        smoothstep(0.24, 0.88, tLum66)
                    );
                    vec3 butterCreamSatin66 = mix(
                        vec3(0.88, 0.70, 0.44),
                        vec3(0.99, 0.93, 0.66),
                        smoothstep(0.24, 0.90, tLum66)
                    );
                    vec3 periwinkleShadow66 = vec3(
                        clamp(graded.r * 0.82 + 0.036, 0.0, 0.46),
                        clamp(graded.g * 0.84 + 0.038, 0.0, 0.48),
                        clamp(graded.b * 1.14 + 0.078, 0.0, 0.64)
                    );
                    vec3 pearlescentLace66 = vec3(
                        clamp(graded.r * 1.06 + 0.042, 0.0, 0.99),
                        clamp(graded.g * 1.04 + 0.038, 0.0, 0.98),
                        clamp(graded.b * 1.10 + 0.052, 0.0, 1.00)
                    );
                    spOut = mix(graded, periwinkleShadow66, violetShadow66 * 0.72);
                    spOut = mix(spOut, royalUltramarine66, cobaltSky66 * 0.88);
                    spOut = mix(spOut, butterCreamSatin66, butterSatin66 * 0.80);
                    spOut = mix(spOut, sakuraPastel66, sakuraPink66 * 0.78);
                    spOut = mix(spOut, pearlescentLace66, pearlCloud66 * 0.74);
                } else if (uSpectralProfile == 67) {
                    // Profile 67 = Гирлянда Снов (Ref 4: Warm Honey-Amber Fairy-Light Bulbs & Golden Skin, Pastel Lavender-Lilac Dress & Ceiling Shadows, Olive-Sage Room Patina)
                    float tLum67 = clamp(spLum, 0.0, 1.0);
                    float warmGarland67 = clamp((graded.r - graded.b * 0.82) * 2.45, 0.0, 1.0)
                                        * smoothstep(0.14, 0.96, tLum67);
                    float coolLilac67   = clamp((graded.b - graded.g * 0.86) * 2.40 + (1.0 - warmGarland67) * smoothstep(0.24, 0.84, tLum67) * 0.52, 0.0, 1.0)
                                        * (1.0 - warmGarland67 * 0.78);
                    float oliveSage67   = clamp((graded.g - graded.r * 0.80) * 2.20 + (1.0 - smoothstep(0.05, 0.56, tLum67)) * 0.68, 0.0, 1.0)
                                        * (1.0 - warmGarland67 * 0.72) * (1.0 - coolLilac67 * 0.58);
                    float bulbCore67    = smoothstep(0.74, 0.98, tLum67);

                    vec3 oliveSageRoom67 = mix(
                        vec3(0.16, 0.22, 0.15),
                        vec3(0.46, 0.56, 0.42),
                        smoothstep(0.06, 0.64, tLum67)
                    );
                    vec3 pastelLavender67 = mix(
                        vec3(0.44, 0.40, 0.58),
                        vec3(0.76, 0.70, 0.90),
                        smoothstep(0.18, 0.86, tLum67)
                    );
                    vec3 honeyTungstenSkin67 = mix(
                        vec3(0.62, 0.44, 0.20),
                        vec3(0.96, 0.82, 0.52),
                        smoothstep(0.16, 0.88, tLum67)
                    );
                    vec3 fairyBulbCream67 = vec3(1.00, 0.96, 0.80);

                    vec3 pal67 = mix(graded, oliveSageRoom67, oliveSage67 * 0.82);
                    pal67 = mix(pal67, pastelLavender67, coolLilac67 * 0.84);
                    pal67 = mix(pal67, honeyTungstenSkin67, warmGarland67 * 0.84);
                    pal67 = mix(pal67, fairyBulbCream67, bulbCore67 * 0.80);

                    vec3 lumMod67 = pal67 * (0.46 + 0.68 * pow(tLum67, 0.66));
                    spOut = mix(graded, clamp(mix(pal67, lumMod67, 0.36), vec3(0.0), vec3(1.0)), 0.88);
                } else if (uSpectralProfile == 68) {
                    // Rooftop daylight: selective blue sky, peach skin, and cool concrete shadows.
                    float sky = smoothstep(0.04, 0.27, graded.b - graded.r)
                              * smoothstep(0.01, 0.22, graded.b - graded.g);
                    float skin = smoothstep(0.03, 0.24, graded.r - graded.b)
                               * smoothstep(0.06, 0.30, graded.g)
                               * smoothstep(0.02, 0.17, graded.g - graded.b);
                    spOut += vec3(-0.037, 0.005, 0.065) * sky;
                    spOut += vec3(0.043, 0.019, -0.014) * skin * (1.0 - spHi * 0.7);
                    spOut += vec3(-0.016, 0.015, 0.038) * spSh * (1.0 - skin);
                } else if (uSpectralProfile == 69) {
                    // Blue-hour monochrome: a dark navy toe, cobalt midtones and cyan-white peaks.
                    float light = clamp(mix(spLum, graded.b, 0.19), 0.0, 1.0);
                    vec3 cobalt = vec3(0.021, 0.23, 0.88);
                    spOut = mix(vec3(0.004, 0.011, 0.047), cobalt, smoothstep(0.025, 0.59, light));
                    spOut = mix(spOut, vec3(0.83, 0.98, 1.0), smoothstep(0.52, 0.98, light));
                } else if (uSpectralProfile == 70) {
                    // Twilight veranda: preserve green grass while warming wood and orange leaves.
                    float amber = smoothstep(0.025, 0.23, graded.r - graded.b)
                                * smoothstep(-0.035, 0.16, graded.r - graded.g);
                    float indigo = smoothstep(0.015, 0.17, graded.b - graded.r);
                    spOut = mix(graded, vec3(spLum), 0.14);
                    spOut += vec3(0.12, -0.021, -0.043) * amber * (1.0 - 0.4 * spHi);
                    spOut += vec3(0.016, -0.032, 0.056) * indigo;
                    spOut += vec3(0.023, 0.009, 0.017) * spSh;
                }
                if (uSpectralProfile == 71) {
                    // Neon snow: cool lights retain their hue while dark neutrals take on a bronze cast.
                    float cool = smoothstep(0.021, 0.24, graded.b - graded.r);
                    float pink = smoothstep(0.025, 0.22, min(graded.r, graded.b) - graded.g);
                    float bronze = spSh * (1.0 - max(cool, pink));
                    spOut += vec3(-0.053, 0.017, 0.14) * cool;
                    spOut += vec3(0.098, -0.034, 0.10) * pink;
                    spOut += vec3(0.095, 0.045, -0.008) * bronze;
                } else if (uSpectralProfile == 72) {
                    // False color: blue/cyan sky, green foliage and warm bark get separate mappings.
                    // Chroma gates leave neutral pixels and white clouds outside the remapping.
                    float sky = clearBlueWeight(graded, spLum);
                    float foliage = smoothstep(0.017, 0.15, graded.g - graded.r)
                                  * smoothstep(0.025, 0.18, graded.g - graded.b);
                    float bark = smoothstep(0.035, 0.21, graded.r - graded.b)
                               * smoothstep(0.028, 0.17, graded.r - graded.g);
                    vec3 scarlet = mix(vec3(0.76, 0.047, 0.026), vec3(1.0, 0.16, 0.077),
                                       smoothstep(0.18, 0.77, spLum));
                    vec3 cobalt = mix(vec3(0.03, 0.046, 0.13), vec3(0.31, 0.42, 0.82), pow(spLum, 0.92));
                    vec3 rose = mix(vec3(0.28, 0.084, 0.115), vec3(0.87, 0.39, 0.46), spLum);
                    spOut = mix(graded, rose, bark * 0.89);
                    spOut = mix(spOut, cobalt, foliage);
                    spOut = mix(spOut, scarlet, sky);
                } else if (uSpectralProfile == 73) {
                    // Night traffic: green-black pavement and colored practicals with neutral lamp cores.
                    float amber = smoothstep(0.035, 0.32, graded.r - graded.b) * smoothstep(0.20, 0.72, spMax);
                    float teal = smoothstep(0.025, 0.24, graded.g - graded.r) * smoothstep(0.17, 0.62, spMax);
                    spOut *= mix(vec3(0.74, 0.92, 0.83), vec3(1.0), smoothstep(0.04, 0.55, spLum));
                    spOut += vec3(0.11, 0.037, -0.025) * amber * (1.0 - spHi);
                    spOut += vec3(-0.028, 0.08, 0.031) * teal * (1.0 - spHi);
                } else if (uSpectralProfile == 74) {
                    // Sunlit blues to raspberry. Keep warm materials and neutral white clouds.
                    float blue = clearBlueWeight(graded, spLum);
                    vec3 raspberry = mix(vec3(0.30, 0.045, 0.23), vec3(1.0, 0.41, 0.69),
                                         smoothstep(0.10, 0.83, spLum));
                    spOut = mix(graded, raspberry, blue);
                } else if (uSpectralProfile == 75) {
                    // Near-neutral midtones to lilac, fading to the original at either end.
                    float neutral = 1.0 - smoothstep(0.024, 0.11, spChroma);
                    float cool = smoothstep(-0.045, 0.005, graded.b - graded.r);
                    float middle = smoothstep(0.12, 0.33, spLum) * (1.0 - smoothstep(0.74, 0.94, spLum));
                    vec3 lilac = mix(vec3(0.24, 0.17, 0.36), vec3(0.86, 0.75, 0.98), spLum);
                    spOut = mix(graded, lilac, neutral * cool * middle * 0.84);
                } else if (uSpectralProfile == 76) {
                    // Saturated orange and red-lit clouds. Spare modest warm tones, deep reds and white.
                    float saturation = spChroma / max(spMax, 0.001);
                    float hot = smoothstep(0.24, 0.43, graded.r - graded.b)
                              * smoothstep(0.045, 0.20, graded.r - graded.g)
                              * smoothstep(0.29, 0.54, spLum)
                              * smoothstep(0.50, 0.72, saturation);
                    vec3 turquoise = mix(vec3(0.035, 0.37, 0.43), vec3(0.40, 1.0, 0.86),
                                         smoothstep(0.24, 0.87, spLum));
                    spOut = mix(graded, turquoise, hot);
                } else if (uSpectralProfile == 77) {
                    // Blue-hour indigo to copper. Leave black silhouettes and neutral lights.
                    float indigo = smoothstep(0.045, 0.19, graded.b - graded.r)
                                 * smoothstep(0.01, 0.10, graded.b - graded.g)
                                 * smoothstep(0.045, 0.14, spLum)
                                 * (1.0 - smoothstep(0.30, 0.52, spLum));
                    vec3 copper = mix(vec3(0.22, 0.060, 0.076), vec3(0.93, 0.51, 0.28),
                                      smoothstep(0.035, 0.52, spLum));
                    spOut = mix(graded, copper, indigo);
                } else if (uSpectralProfile == 78) {
                    // Icy silver highlights, navy shadows and strong coral practicals.
                    float coral = smoothstep(0.05, 0.34, graded.r - graded.g)
                                * smoothstep(0.08, 0.37, graded.r - graded.b);
                    float silver = smoothstep(0.43, 0.89, spLum)
                                 * (1.0 - smoothstep(0.09, 0.35, spChroma));
                    float slate = smoothstep(0.025, 0.13, spMax)
                                * (1.0 - smoothstep(0.25, 0.54, spLum)) * (1.0 - coral);
                    spOut += vec3(-0.055, 0.039, 0.108) * slate;
                    spOut += vec3(0.015, 0.055, 0.088) * silver;
                    spOut += vec3(0.18, -0.020, -0.023) * coral * (1.0 - spHi);
                } else if (uSpectralProfile == 79) {
                    // Indigo ambient light, pink-violet transitions and yellow sunlight.
                    float blue = smoothstep(0.025, 0.22, graded.b - graded.r)
                               * smoothstep(0.012, 0.21, graded.b - graded.g);
                    float purple = smoothstep(0.025, 0.24, min(graded.r, graded.b) - graded.g);
                    float warm = smoothstep(0.055, 0.29, graded.g - graded.b)
                               * smoothstep(-0.02, 0.16, graded.r - graded.g)
                               * smoothstep(0.20, 0.65, spLum);
                    float ambient = smoothstep(0.026, 0.14, spLum)
                                  * (1.0 - smoothstep(0.24, 0.56, spLum))
                                  * (1.0 - smoothstep(0.12, 0.38, spChroma));
                    spOut += vec3(-0.031, -0.015, 0.22) * blue * (1.0 - spHi);
                    spOut += vec3(0.10, -0.053, 0.12) * purple * (1.0 - spHi);
                    spOut += vec3(0.15, 0.065, -0.093) * warm;
                    spOut += vec3(0.004, -0.032, 0.13) * ambient;
                } else if (uSpectralProfile == 80) {
                    // Saturated primary accents stay distinct from warm, softly lit skin.
                    float cobalt = smoothstep(0.04, 0.29, graded.b - graded.r)
                                 * smoothstep(0.018, 0.20, graded.b - graded.g);
                    float lime = smoothstep(0.025, 0.23, graded.g - graded.r)
                               * smoothstep(0.04, 0.29, graded.g - graded.b);
                    float ruby = smoothstep(0.09, 0.36, graded.r - graded.g)
                               * smoothstep(0.045, 0.22, graded.r - graded.b);
                    float warmLight = smoothstep(0.31, 0.77, spLum)
                                    * smoothstep(0.034, 0.25, graded.r - graded.b)
                                    * (1.0 - max(ruby, lime));
                    float lowSatShadow = spSh * smoothstep(0.02, 0.12, spLum)
                                       * (1.0 - smoothstep(0.09, 0.34, spChroma));
                    spOut += vec3(-0.067, -0.081, 0.22) * cobalt;
                    spOut += vec3(0.11, 0.20, -0.10) * lime;
                    spOut += vec3(0.19, -0.058, 0.025) * ruby;
                    spOut += vec3(0.053, 0.051, -0.019) * warmLight;
                    spOut += vec3(0.022, -0.040, 0.14) * lowSatShadow;
                }
                if (uSpectralProfile == 81) {
                    // Luma separates ember-colored blues and gold cloud highlights from cyan-edged blacks.
                    float blue = clearBlueWeight(graded, spLum);
                    float cloud = smoothstep(0.54, 0.87, spLum)
                                * (1.0 - smoothstep(0.13, 0.30, spChroma));
                    float edge = smoothstep(0.018, 0.07, spLum)
                               * (1.0 - smoothstep(0.20, 0.40, spLum)) * (1.0 - blue);
                    vec3 ember = mix(vec3(0.61, 0.072, 0.085), vec3(1.0, 0.33, 0.11),
                                     smoothstep(0.16, 0.71, spLum));
                    vec3 gold = mix(vec3(0.99, 0.61, 0.19), vec3(1.0, 0.94, 0.58),
                                    smoothstep(0.53, 1.0, spLum));
                    spOut += vec3(-0.046, 0.025, 0.037) * edge;
                    spOut = mix(spOut, ember, blue);
                    spOut = mix(spOut, gold, cloud * 0.73);
                } else if (uSpectralProfile == 82) {
                    // Red and magenta petals, golden margins and lavender detail in low-chroma shade.
                    float petal = smoothstep(0.063, 0.31, graded.r - graded.g)
                                * smoothstep(0.016, 0.19, graded.r - graded.b * 0.88);
                    float gold = smoothstep(0.062, 0.36, min(graded.r, graded.g) - graded.b)
                               * smoothstep(0.28, 0.71, spLum);
                    float violet = smoothstep(0.038, 0.20, spMax)
                                 * (1.0 - smoothstep(0.24, 0.48, spLum))
                                 * (1.0 - max(petal, gold));
                    spOut += vec3(0.19, -0.12, 0.11) * petal * (1.0 - 0.40 * spHi);
                    spOut += vec3(0.10, 0.080, -0.096) * gold;
                    spOut += vec3(0.036, 0.002, 0.105) * violet;
                } else if (uSpectralProfile == 83) {
                    // Night-city split: cobalt/lavender ambience with soft amber-lit stone and traffic.
                    float warm = smoothstep(0.040, 0.31, graded.r - graded.b)
                               * smoothstep(-0.025, 0.16, graded.r - graded.g)
                               * smoothstep(0.25, 0.67, spMax);
                    float haze = smoothstep(0.035, 0.23, spLum)
                               * (1.0 - smoothstep(0.55, 0.92, spLum)) * (1.0 - warm);
                    float cool = smoothstep(0.020, 0.24, graded.b - graded.r);
                    spOut += mix(vec3(0.057, 0.018, 0.11), vec3(0.12, 0.026, 0.18), cool) * haze;
                    spOut += vec3(0.21, 0.075, -0.045) * warm * (1.0 - 0.58 * spHi);
                }

                bool isPosterRampProfile = (uSpectralProfile == 25 || uSpectralProfile == 29 || uSpectralProfile == 30 ||
                    uSpectralProfile == 33 || uSpectralProfile == 35 || uSpectralProfile == 36 || uSpectralProfile == 37 ||
                    uSpectralProfile == 39 || uSpectralProfile == 43 || uSpectralProfile == 45 || uSpectralProfile == 46 ||
                    uSpectralProfile == 64 || uSpectralProfile == 66 || uSpectralProfile == 67 ||
                    uSpectralProfile == 69 || uSpectralProfile == 72 ||
                    uSpectralProfile == 74 || uSpectralProfile == 76 || uSpectralProfile == 77 || uSpectralProfile == 81);
                float spPreserve = isPosterRampProfile
                    ? 0.12
                    : ((uSpectralProfile == 4 || uSpectralProfile == 5 || uSpectralProfile == 7 || uSpectralProfile == 65)
                        ? 0.16
                        : ((uSpectralProfile >= 8) ? 0.30 : 0.46));
                float postSpLum = dot(spOut, vec3(0.2126, 0.7152, 0.0722));
                spOut = clamp(spOut + vec3(spLum - postSpLum) * spPreserve, vec3(0.0), vec3(1.0));
                float spMix = isPosterRampProfile ? 0.94 : 0.88;
                graded = clamp(mix(graded, spOut, spMix), vec3(0.0), vec3(1.0));
            }
            #endif
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_3A = """
            // 2.8 6-Vector Selective Color Calibration (HSL Matrix with Highlight/Shadow Gamut Guard)
            if (uHasHslAdjustments != 0) {
                vec3 hsl = rgbToHsl(graded);
                float h = hsl.x;
                float s = hsl.y;
                float l = hsl.z;

                float wRed    = hueBellWeight(h, 0.000, 0.105);
                float wOrange = hueBellWeight(h, 0.078, 0.090);
                float wYellow = hueBellWeight(h, 0.160, 0.095);
                float wGreen  = hueBellWeight(h, 0.345, 0.145);
                float wCyan   = hueBellWeight(h, 0.515, 0.125);
                float wBlue   = hueBellWeight(h, 0.720, 0.175);

                float chromaGate = smoothstep(0.02, 0.16, s) * smoothstep(0.02, 0.12, l) * (1.0 - 0.55 * smoothstep(0.84, 0.99, l));

                float dHue = (wRed * uHslRed.x + wOrange * uHslOrange.x + wYellow * uHslYellow.x +
                              wGreen * uHslGreen.x + wCyan * uHslCyan.x + wBlue * uHslBlue.x) * 0.15 * chromaGate;
                float dSat = (wRed * uHslRed.y + wOrange * uHslOrange.y + wYellow * uHslYellow.y +
                              wGreen * uHslGreen.y + wCyan * uHslCyan.y + wBlue * uHslBlue.y) * 0.78 * (1.0 - s * 0.38);
                float dLum = (wRed * uHslRed.z + wOrange * uHslOrange.z + wYellow * uHslYellow.z +
                              wGreen * uHslGreen.z + wCyan * uHslCyan.z + wBlue * uHslBlue.z) * 0.36 * chromaGate;

                hsl.x = fract(h + dHue);
                // Unselected colours must keep their original saturation, including pure primaries.
                hsl.y = clamp(s * (1.0 + dSat), 0.0, max(s, 0.96));
                hsl.z = clamp(l + dLum * (1.0 - abs(l - 0.5) * 0.85), 0.0, 1.0);
                if (uHasHslAdjustments == 2) {
                    // Key both axes from the untouched source, including during LUT baking.
                    vec3 src = rgbToHsl(rawOriginalColor);
                    float chroma = src.y * (1.0 - abs(2.0 * src.z - 1.0));
                    float warm = abs(fract(src.x - .065 + .5) - .5);
                    float skin = (1.0 - smoothstep(.052, .089, warm)) *
                                 (1.0 - smoothstep(.64, .88, src.y));
                    float gate = smoothstep(.045, .15, chroma) * (1.0 - max(skin, labSkin(rawOriginalColor)));
                    vec2 angles = uToneAngles[0] * hueBellWeight(src.x, .000, .105)
                                + uToneAngles[1] * hueBellWeight(src.x, .078, .090)
                                + uToneAngles[2] * hueBellWeight(src.x, .160, .115)
                                + uToneAngles[3] * hueBellWeight(src.x, .345, .175)
                                + uToneAngles[4] * hueBellWeight(src.x, .515, .125)
                                + uToneAngles[5] * hueBellWeight(src.x, .680, .175);
                    float light = smoothstep(.17, .76, mix(src.z, labY(rawOriginalColor), .45));
                    float shift = mix(angles.x, angles.y, light) * gate;
                    if (abs(shift) > .00001) {
                        // Preserve detail: fit rotated chroma around the previous luma
                        // rather than clipping bright channels after a large rotation.
                        float y = labY(hslToRgb(hsl));
                        vec3 rotated = hslToRgb(vec3(fract(hsl.x + shift), hsl.yz));
                        vec3 delta = rotated - labY(rotated);
                        float top = max(max(delta.r, delta.g), max(delta.b, .00001));
                        float bottom = max(max(-delta.r, -delta.g), max(-delta.b, .00001));
                        graded = y + delta * min(1.0, min((1.0-y)/top, y/bottom));
                    } else {
                        graded = hslToRgb(hsl);
                    }
                } else {
                    graded = hslToRgb(hsl);
                }
            }

            // 2.9 5-Point Catmull-Rom Spline Tone & RGB Curves (with Tonal Headroom Blending)
            if (uHasCustomCurve == 1) {
                vec3 curved = graded;
                curved.r = evalSpline5(curved.r, uCurveBlack.y, uCurveShadows.y, uCurveMidtones.y, uCurveHighlights.y, uCurveWhite.y);
                curved.g = evalSpline5(curved.g, uCurveBlack.z, uCurveShadows.z, uCurveMidtones.z, uCurveHighlights.z, uCurveWhite.z);
                curved.b = evalSpline5(curved.b, uCurveBlack.w, uCurveShadows.w, uCurveMidtones.w, uCurveHighlights.w, uCurveWhite.w);

                curved.r = evalSpline5(curved.r, uCurveBlack.x, uCurveShadows.x, uCurveMidtones.x, uCurveHighlights.x, uCurveWhite.x);
                curved.g = evalSpline5(curved.g, uCurveBlack.x, uCurveShadows.x, uCurveMidtones.x, uCurveHighlights.x, uCurveWhite.x);
                curved.b = evalSpline5(curved.b, uCurveBlack.x, uCurveShadows.x, uCurveMidtones.x, uCurveHighlights.x, uCurveWhite.x);
                graded = mix(graded, curved, 0.78);
            }

            // 2.10a DEHANCER STAGE: Film Developer (Проявитель — Contrast Boost, Gamma, Color Separation)
            float devContrast = uDeveloperParams.x;
            float devGamma = uDeveloperParams.y;
            float devColSep = uDeveloperParams.z;
            if (abs(devContrast) > 0.005 || abs(devGamma) > 0.005 || abs(devColSep) > 0.005) {
                // Gamma (midtone chemical density curve)
                if (abs(devGamma) > 0.005) {
                    vec3 gammaExp = vec3(clamp(1.0 - devGamma * 0.56, 0.45, 1.65));
                    graded = pow(max(vec3(1e-4), graded), gammaExp);
                }
                // Contrast Boost (chemical agitation S-curve with velvety toe)
                if (abs(devContrast) > 0.005) {
                    float dLum = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                    float env = smoothstep(0.02, 0.22, dLum) * (1.0 - 0.55 * smoothstep(0.76, 0.99, dLum));
                    vec3 sDev = smoothstep(vec3(0.0), vec3(1.0), graded);
                    vec3 boosted = mix(graded, sDev, devContrast * (0.46 + 0.40 * env));
                    boosted = (boosted - 0.46) * (1.0 + devContrast * 0.38 * (0.50 + 0.50 * env)) + 0.46;
                    graded = clamp(boosted, vec3(0.0), vec3(1.0));
                }
                // Color Separation (deep channel divergence + skin-safe photochemical matrix)
                if (abs(devColSep) > 0.005) {
                    float avgC = (graded.r + graded.g + graded.b) * 0.333333;
                    vec3 chDiff = graded - vec3(avgC);
                    float maxChS = max(graded.r, max(graded.g, graded.b));
                    float minChS = min(graded.r, min(graded.g, graded.b));
                    float satGuard = 1.0 - 0.48 * smoothstep(0.65, 0.98, maxChS - minChS);
                    vec3 sep = vec3(avgC) + chDiff * vec3(
                        1.0 + devColSep * 0.56 * satGuard,
                        1.0 + devColSep * 0.40 * satGuard,
                        1.0 + devColSep * 0.64 * satGuard
                    );
                    float preSepLum = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                    float postSepLum = dot(sep, vec3(0.2126, 0.7152, 0.0722));
                    graded = clamp(sep + vec3(preSepLum - postSepLum) * 0.65, vec3(0.0), vec3(1.0));
                }
            }

            // 2.10b DEHANCER STAGE: Film Compression (Аналоговая компрессия светов — White Point, Tonal Range, Impact)
            float compWhitePt = clamp(uCompressionParams.x, 0.50, 1.00);
            float compRange = clamp(uCompressionParams.y, 0.05, 1.00);
            float compImpact = clamp(uCompressionParams.z, 0.0, 1.00);
            if (compImpact > 0.005) {
                float kneeStart = clamp(compWhitePt - compRange * 0.38, 0.42, compWhitePt - 0.04);
                float span = max(0.06, compWhitePt - kneeStart);
                vec3 excess = max(vec3(0.0), graded - vec3(kneeStart));
                float kC = 0.28 + compImpact * 0.55;
                float normC = (1.0 + kC) / (1.0 + kC * 0.06);
                vec3 compressed = min(graded, vec3(kneeStart)) + ((excess * span) / (span + excess * kC)) * normC;
                compressed = min(compressed, vec3(compWhitePt));
                graded = clamp(mix(graded, compressed, compImpact * 0.75), vec3(0.0), vec3(1.0));
            }

            // 2.10c DEHANCER STAGE: Print (Фотобумага — Clean, Kodak Endura, Fujifilm, Ilford B&W)
            if (uPrintPaperProfile > 0 || abs(uPrintTonalContrast) > 0.005) {
                float pLum = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                if (uPrintPaperProfile == 1) {
                    // Kodak Endura (CinePrint / Kodak 2383 style): deep velvety D-max blacks, warm golden highlights, cool cyan-emerald shadow toe
                    vec3 enduraS = smoothstep(vec3(0.0), vec3(1.0), graded);
                    vec3 endura = mix(graded, enduraS, 0.25);
                    float shToe = smoothstep(0.02, 0.10, pLum) * (1.0 - smoothstep(0.10, 0.44, pLum));
                    float hiShoulder = smoothstep(0.42, 0.95, pLum);
                    endura += vec3(0.022, 0.011, -0.016) * hiShoulder;
                    endura += vec3(-0.010, -0.003, 0.012) * shToe;
                    graded = clamp(endura, vec3(0.0), vec3(1.0));
                } else if (uPrintPaperProfile == 2) {
                    // Fujifilm Crystal Archive / Eterna Print: delicate peach skin tones, cyan-mint shadow separation, creamy highlights
                    float shToe = smoothstep(0.02, 0.10, pLum) * (1.0 - smoothstep(0.10, 0.48, pLum));
                    float midSkin = 4.0 * pLum * (1.0 - pLum);
                    vec3 fuji = graded;
                    fuji += vec3(-0.015, 0.012, 0.018) * shToe;
                    fuji += vec3(0.012, 0.006, -0.006) * midSkin;
                    fuji = mix(fuji, smoothstep(vec3(0.0), vec3(1.0), fuji), 0.14);
                    graded = clamp(fuji, vec3(0.0), vec3(1.0));
                } else if (uPrintPaperProfile == 3) {
                    // Ilford Multigrade Silver-Gelatin B&W Paper
                    float panLuma = dot(graded, vec3(0.26, 0.64, 0.10));
                    float silverCurve = smoothstep(0.0, 1.0, panLuma);
                    float bwTone = mix(panLuma, silverCurve, 0.34);
                    vec3 ilfordPaper = vec3(bwTone) * vec3(1.008, 1.002, 0.986);
                    graded = clamp(ilfordPaper, vec3(0.0), vec3(1.0));
                }
                if (abs(uPrintTonalContrast) > 0.005) {
                    vec3 pCurve = smoothstep(vec3(0.0), vec3(1.0), graded);
                    graded = clamp(mix(graded, pCurve, uPrintTonalContrast * 0.55), vec3(0.0), vec3(1.0));
                }
            }

            // 2.10d DEHANCER STAGE: Color Head (Субтрактивная цветоголовка YMC-RGB + Tonal Zones + Preserve Exposure)
            if (length(uColorHeadYMC) > 0.005) {
                float preHeadLum = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float zSh = clamp(1.0 - smoothstep(0.0, 0.54, preHeadLum), 0.0, 1.0) * uColorHeadTones.x;
                float zMid = (4.0 * preHeadLum * (1.0 - preHeadLum)) * uColorHeadTones.y;
                float zHi = clamp(smoothstep(0.38, 0.98, preHeadLum), 0.0, 1.0) * uColorHeadTones.z;
                float zoneMask = clamp(zSh * 0.85 + zMid * 1.10 + zHi * 0.85, 0.0, 1.65);

                float yb = uColorHeadYMC.x;
                float mg = uColorHeadYMC.y;
                float cr = uColorHeadYMC.z;

                vec3 dyeShift = vec3(
                    cr * 0.18 - yb * 0.07 - mg * 0.05,
                    mg * 0.18 - yb * 0.06 - cr * 0.05,
                    yb * 0.18 - cr * 0.06 - mg * 0.05
                ) * zoneMask;

                vec3 filtered = graded * exp(dyeShift * 0.85) + dyeShift * 0.32 * smoothstep(0.01, 0.16, preHeadLum);
                filtered = clamp(filtered, vec3(0.0), vec3(1.0));

                if (uColorHeadPreserveExp > 0.005) {
                    float postHeadLum = dot(filtered, vec3(0.2126, 0.7152, 0.0722));
                    float lumDelta = preHeadLum - postHeadLum;
                    filtered = clamp(filtered + vec3(lumDelta * uColorHeadPreserveExp * 0.88), vec3(0.0), vec3(1.0));
                }
                graded = filtered;
            }

            // 2.10e DEHANCER STAGE: Expand (Точки черного и белого на финальном тональном этапе)
            if (abs(uExpandParams.x) > 0.003 || abs(uExpandParams.y) > 0.003) {
                float blkPt = clamp(uExpandParams.x * 0.38, -0.25, 0.25);
                float whtPt = clamp(1.0 - uExpandParams.y * 0.38, 0.65, 1.25);
                vec3 expanded = (graded - vec3(blkPt)) / max(vec3(0.15), vec3(whtPt - blkPt));
                graded = applySoftGamutProtection(expanded);
            }

            // 2.11 Analog Film Highlight Roll-Off, Velvety Toe & Smooth 0%..125% Filter Blend
            if (uFilmRollOff > 0.005) {
                graded = applyAnalogToneProtection(graded, baseColor, uFilmRollOff, gradeScale);
            }
            graded = blendGrade(baseColor, graded, filterScale);

            // 2.12 Local Midtone Micro-Contrast / Clarity (Structure)
            if (abs(uClarity) > 0.005) {
                float clLuma = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float midtoneEnvelope = 4.0 * clLuma * (1.0 - clLuma);
                vec3 highFreqDetail = graded - mix(graded, bloomNear, 0.65);
                graded = clamp(graded + highFreqDetail * (uClarity * 1.35 * midtoneEnvelope), vec3(0.0), vec3(1.0));
            }

            // 2.13 Optical Lens Acutance / Film Micro-Sharpness (Halo-Free Edge Definition)
            if (uSharpness > 0.005) {
                vec3 acN = texture(uBaseTexture, clamp(clampedUv + vec2(0.0, -normTexel.y), vec2(0.001), vec2(0.999))).rgb;
                vec3 acS = texture(uBaseTexture, clamp(clampedUv + vec2(0.0,  normTexel.y), vec2(0.001), vec2(0.999))).rgb;
                vec3 acE = texture(uBaseTexture, clamp(clampedUv + vec2( normTexel.x, 0.0), vec2(0.001), vec2(0.999))).rgb;
                vec3 acW = texture(uBaseTexture, clamp(clampedUv + vec2(-normTexel.x, 0.0), vec2(0.001), vec2(0.999))).rgb;
                float lC = dot(baseColor, vec3(0.2126, 0.7152, 0.0722));
                float lBlur = dot((acN + acS + acE + acW) * 0.25, vec3(0.2126, 0.7152, 0.0722));
                float edgeDelta = lC - lBlur;
                float noiseGate = smoothstep(0.005, 0.028, abs(edgeDelta));
                float clampedEdge = clamp(edgeDelta, -0.16, 0.16) * noiseGate;
                float midMask = smoothstep(0.03, 0.18, lC) * (1.0 - smoothstep(0.85, 0.98, lC));
                graded = clamp(graded + vec3(clampedEdge * uSharpness * 1.95 * midMask), vec3(0.0), vec3(1.0));
            }

            // 2.13b Silver Retention / Bleach Bypass («Серебро» — Metallic Shadow Density & Tactile Micro-Etch)
            if (uBleachBypass > 0.002) {
                float bbMix = clamp(uBleachBypass, 0.0, 1.0);
                float bbLuma = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                vec3 highFreqSilver = graded - mix(graded, bloomNear, 0.54);
                float silverPlate = clamp(bbLuma + dot(highFreqSilver, vec3(0.333)) * 0.85, 0.0, 1.0);
                vec3 silverSoftOverlay = mix(
                    2.0 * graded * silverPlate,
                    vec3(1.0) - 2.0 * (vec3(1.0) - graded) * (1.0 - silverPlate),
                    smoothstep(0.24, 0.72, bbLuma)
                );
                vec3 desaturatedSilver = mix(graded, vec3(silverPlate * 0.96, silverPlate * 0.98, silverPlate * 1.02), 0.38);
                vec3 bleachResult = mix(desaturatedSilver, silverSoftOverlay, 0.62)
                                  + highFreqSilver * (0.42 * bbMix * (1.0 - smoothstep(0.82, 0.98, bbLuma)));
                graded = clamp(mix(graded, bleachResult, bbMix * 0.82), vec3(0.0), vec3(1.0));
            }

            // 2.13c Wet-Plate Collodion / Ambrotype («Оптика» -> «Коллодий» — Orthochromatic Blue-UV Silver Sensitivity & Hand-Poured Emulsion Plate)
            if (uCollodionPlate > 0.002) {
                float colMix = clamp(uCollodionPlate, 0.0, 1.0);
                // Orthochromatic silver sensitivity: blue & UV wavelengths expose brightly into porcelain silver,
                // while red & warm amber wavelengths record with rich, dark tactile density
                float orthoLuma = clamp(graded.b * 0.54 + graded.g * 0.38 + graded.r * 0.08, 0.0, 1.0);
                vec3 highFreqEtch = graded - mix(graded, bloomNear, 0.50);
                float orthoMicro = clamp(orthoLuma + dot(highFreqEtch, vec3(0.25, 0.45, 0.30)) * 0.95, 0.0, 1.0);

                // S-curve silver plate response with luminous porcelain highlights & deep pewter-bronze shadows
                float plateCurve = smoothstep(0.02, 0.96, orthoMicro);
                vec3 collodionTone = mix(
                    vec3(0.11, 0.095, 0.085) * (plateCurve * 1.45),
                    vec3(0.96, 0.95, 0.91) * plateCurve + vec3(0.03, 0.025, 0.015) * pow(plateCurve, 3.0),
                    smoothstep(0.16, 0.78, plateCurve)
                );
                // Blend with partial color retention so low-to-mid slider acts as an orthochromatic color-silver hybrid
                vec3 orthoHybrid = mix(graded * vec3(0.76, 0.94, 1.16), collodionTone, 0.68 + 0.24 * colMix);

                // Organic hand-poured collodion corner meniscus & glass-plate edge tide mark
                vec2 plateUv = (uprightUv - vec2(0.5)) * 2.0;
                float cornerWarp = sin(plateUv.x * 5.2 + plateUv.y * 3.8) * 0.035
                                 + cos(plateUv.y * 6.4 - plateUv.x * 4.1) * 0.028;
                float plateRad = length(plateUv * vec2(0.96, 1.04)) + cornerWarp;
                float pourMeniscus = smoothstep(0.92, 1.12, plateRad) * (1.0 - smoothstep(1.12, 1.26, plateRad));
                float cornerDarken = smoothstep(0.96, 1.34, plateRad);

                vec3 wetPlate = orthoHybrid * (1.0 - cornerDarken * 0.52 * colMix)
                              + vec3(0.16, 0.14, 0.11) * (pourMeniscus * 0.28 * colMix);
                graded = clamp(mix(graded, wetPlate, colMix * 0.88), vec3(0.0), vec3(1.0));
            }

            // 2.13d Technicolor IB Dye Transfer («Оптика» -> «Гидротип» — Sharp Silver Key Matrix + Diffused High-Density YMC Dye Imbibition)
            if (uDyeTransfer > 0.002) {
                float dtMix = clamp(uDyeTransfer, 0.0, 1.0);
                // 1) Razor-sharp silver key receiver matrix (luminance + micro-edge acutance)
                float sharpLuma = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float bloomLuma = dot(bloomNear, vec3(0.2126, 0.7152, 0.0722));
                float keyMicroEdge = clamp(sharpLuma + (sharpLuma - bloomLuma) * (0.48 * dtMix), 0.0, 1.0);

                // 2) Softly diffused YMC gelatin dye matrices (slight lateral dye bleed from bloomNear)
                vec3 diffusedDyeSource = mix(graded, bloomNear, 0.52);
                float diffLuma = max(dot(diffusedDyeSource, vec3(0.2126, 0.7152, 0.0722)), 1e-4);
                vec3 chromaRatio = clamp(diffusedDyeSource / diffLuma, vec3(0.15), vec3(2.65));

                // Subtractive Beer-Lambert dye enrichment in midtones and shadows (prevents neon clipping in highlights)
                float dyeDepthEnv = smoothstep(0.02, 0.20, keyMicroEdge) * (1.0 - 0.65 * smoothstep(0.74, 0.98, keyMicroEdge));
                vec3 richChroma = mix(vec3(1.0), chromaRatio, 1.0 + 0.46 * dtMix * dyeDepthEnv);
                vec3 imbibedColor = clamp(richChroma * keyMicroEdge, vec3(0.0), vec3(1.0));

                // Deep subtractive shadow density characteristic of 3-matrix IB prints
                vec3 beerDeposit = pow(max(imbibedColor, vec3(1e-4)), vec3(1.0 + 0.22 * dtMix * (1.0 - keyMicroEdge)));
                graded = clamp(mix(graded, beerDeposit, dtMix * 0.86), vec3(0.0), vec3(1.0));
            }

            // 2.14 Interactive Spotlight Radial Mask («Световой акцент»)
            if (uSpotlightIntensity > 0.005) {
                float aspect = max(0.2, frameAspect);
                vec2 spotDelta = (uprightUv - uSpotlightCenter) * vec2(aspect, 1.0);
                float spotDist = length(spotDelta);
                float innerRadius = max(0.08, uSpotlightRadius * 0.42);
                float outerRadius = max(innerRadius + 0.15, uSpotlightRadius * 1.35);
                float spotCore = 1.0 - smoothstep(0.0, innerRadius * 1.35, spotDist);
                float spotSurround = smoothstep(innerRadius * 0.75, outerRadius, spotDist);

                vec3 subjectLift = graded * (1.0 + uSpotlightIntensity * 0.22 * spotCore)
                                 + (graded - mix(graded, bloomNear, 0.55)) * (uSpotlightIntensity * 0.36 * spotCore);
                float surroundDim = 1.0 - uSpotlightIntensity * 0.48 * spotSurround;
                graded = clamp(subjectLift * surroundDim, vec3(0.0), vec3(1.0));
            }

            // 3. Selectable Optical Bloom & Multi-Stage Black Pro-Mist Diffusion Modes
            vec3 shapedBloom = bloomCombined;
            vec3 mistTint = vec3(1.02, 0.98, 1.02);

            if (uBloomIntensity <= .0 && uDreamMist <= .001) {
                // Other optics can use the raw pyramid without shaping a bloom.
                shapedBloom = vec3(0.);
            } else if (uBloomMode == 9) {
                float core = emberEnergy(bloomNear);
                float spread = emberEnergy(bloomWide);
                float warmth = emberEnergy(bloomCombined);
                shapedBloom = vec3(1.45,0.16,0.018)*warmth + vec3(0.93,0.27,0.025)*spread;
                shapedBloom *= 1.0 - 0.64*smoothstep(0.12,0.66,core);
                mistTint = vec3(1.0,0.64,0.41);
            } else if (uBloomMode == 10) {
                vec2 radius = frameNormTexel * mix(1.2,6.8,softnessMix);
                shapedBloom = giltBoundary(rawOriginalColor, uprightUv, radius, bloomNear);
                mistTint = vec3(1.0,0.83,0.47);
            } else if (uBloomMode == 7) {
                // Mode 7 = Свет кадра (Native Light)
                float shadowGuard = smoothstep(0.05, 0.44, dot(graded, vec3(0.2126, 0.7152, 0.0722)));
                float bLum = dot(shapedBloom, vec3(0.2126, 0.7152, 0.0722));
                vec3 vividSource = mix(vec3(bLum), shapedBloom, 1.24);
                shapedBloom = clamp(vividSource, vec3(0.0), vec3(1.45)) * mix(0.76, 1.15, shadowGuard);
                mistTint = vec3(1.0, 1.0, 1.0);
            } else if (uBloomMode == 8) {
                // Mode 8 = Цветной туман (Multi-Spectral Chromatic Bleed — each light source casts its own saturated color fog)
                vec3 rawFog = bloomNear * 0.24 + bloomMid * 0.42 + bloomFar * 0.56;
                float fogLum = dot(rawFog, vec3(0.2126, 0.7152, 0.0722));
                float fogMax = max(rawFog.r, max(rawFog.g, rawFog.b));
                float fogMin = min(rawFog.r, min(rawFog.g, rawFog.b));
                float fogSat = (fogMax - fogMin) / max(fogMax, 1e-4);
                vec3 pureFogHue = rawFog / max(fogMax, 1e-4);
                vec3 hyperChroma = mix(vec3(fogLum), rawFog, 1.90 + 0.95 * fogSat);
                shapedBloom = clamp(hyperChroma, vec3(0.0), vec3(1.60)) * (0.86 + 0.46 * fogSat);
                mistTint = mix(vec3(1.0), clamp(pureFogHue * 1.20, vec3(0.62), vec3(1.38)), 0.58);
            } else if (uBloomMode == 0) {
                // Mode 0 = Диффузор Pro-Mist (Wide Multi-Stage Black Pro-Mist Optical Scatter)
                float proMistLuma = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float proMistWrap = mix(0.86, 1.14, smoothstep(0.05, 0.52, proMistLuma));
                vec3 proMistPsf = bloomNear * (wBloomNear * 0.92)
                                + bloomMid  * (wBloomMid  * 1.08)
                                + bloomFar  * (wBloomFar  * 1.24);
                shapedBloom = proMistPsf * vec3(1.03, 0.99, 0.95) * proMistWrap;
                mistTint = vec3(1.04, 0.99, 0.94);
            } else if (uBloomMode == 1) {
                // Mode 1 = Сказочный Витраж
                float warmBloom = max(0.0, shapedBloom.r * 0.72 + shapedBloom.g * 0.52 - shapedBloom.b * 0.58);
                float coolBloom = max(0.0, shapedBloom.b - shapedBloom.r * 0.62);
                vec3 fairyPetalAura = vec3(1.22, 0.84, 0.14) * warmBloom * 1.45;
                vec3 fairyCloudAura = vec3(0.20, 0.95, 1.28) * coolBloom * 1.32;
                vec3 ortonBase = max(bloomNear * 0.88, bloomWide * 1.15);
                shapedBloom = ortonBase * 0.68 + fairyPetalAura + fairyCloudAura;
                mistTint = vec3(1.04, 0.96, 1.08);
            } else if (uBloomMode == 2) {
                // Mode 2 = Неоновый ореол
                float bLuma = dot(shapedBloom, vec3(0.2126, 0.7152, 0.0722));
                vec3 hyperBloom = mix(vec3(bLuma), shapedBloom, 2.05) * vec3(1.06, 0.96, 1.18);
                shapedBloom = clamp(hyperBloom, vec3(0.0), vec3(1.45));
                mistTint = vec3(0.88, 1.02, 1.16);
            } else if (uBloomMode == 3) {
                // Mode 3 = Ангельский шёлк / Kirlian Rim
                float cLum = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float bLum = dot(bloomNear, vec3(0.2126, 0.7152, 0.0722));
                float rimEdge = smoothstep(0.02, 0.25, max(0.0, bLum - cLum)) * (1.0 - smoothstep(0.20, 0.58, cLum));
                vec3 vSilk1 = texture(uBloomHalfTexture, uprightToSafeSourceUv(uprightUv + vec2(0.0, frameNormTexel.y * 16.0))).rgb;
                vec3 vSilk2 = texture(uBloomHalfTexture, uprightToSafeSourceUv(uprightUv - vec2(0.0, frameNormTexel.y * 16.0))).rgb;
                shapedBloom = (shapedBloom * 0.55 + (vSilk1 + vSilk2) * 0.22) * vec3(1.04, 1.00, 1.08)
                            + vec3(0.94, 0.88, 1.05) * rimEdge * 1.18;
                mistTint = vec3(1.04, 1.00, 1.08);
            } else if (uBloomMode == 4) {
                // Mode 4 = Жемчужный Контур
                float darkSurround = 1.0 - smoothstep(0.16, 0.74, dot(graded, vec3(0.2126, 0.7152, 0.0722)));
                shapedBloom = (bloomNear * vec3(0.96, 1.04, 1.16) * 0.58 + bloomWide * vec3(0.72, 0.96, 1.28) * 0.95) * (0.80 + 0.65 * darkSurround);
                mistTint = vec3(0.84, 0.98, 1.18);
            } else if (uBloomMode == 5) {
                // Mode 5 = Золотой час FX
                float darkSurround = 1.0 - smoothstep(0.18, 0.78, dot(graded, vec3(0.2126, 0.7152, 0.0722)));
                shapedBloom = shapedBloom * vec3(1.24, 0.95, 0.58) * (0.88 + 0.42 * darkSurround);
                mistTint = vec3(1.16, 0.94, 0.68);
            } else {
                // Mode 6 = Хрустальная Призма
                vec2 dispStep = normalize(uprightCenterVec + vec2(1e-4)) * (0.016 + 0.020 * softnessMix);
                float bR = texture(uBloomHalfTexture, uprightToSafeSourceUv(uprightUv + dispStep)).r;
                float bG = shapedBloom.g;
                float bB = texture(uBloomHalfTexture, uprightToSafeSourceUv(uprightUv - dispStep)).b;
                shapedBloom = vec3(bR * 1.16, bG * 1.05, bB * 1.20);
                mistTint = vec3(1.06, 0.96, 1.16);
            }

            float effMist = uDreamMist;
            if (effMist > 0.001) {
                vec3 dryDetail = graded;
                float mistLuma = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                // Protect deep shadows from foggy veil while diffusing midtones and highlights
                float shadowCleanMist = smoothstep(0.05, 0.28, mistLuma);
                float mistHeadroom = (1.0 - 0.62 * smoothstep(0.65, 0.96, mistLuma)) * (0.35 + 0.65 * shadowCleanMist);
                vec3 mistColor = mix(bloomWide, shapedBloom, 0.50) * mistTint * mistHeadroom;
                if (uBloomMode == 1) {
                    vec3 ortonMult = graded * mix(vec3(1.0), clamp(mistColor * 1.18 + vec3(0.16), vec3(0.0), vec3(1.1)), 0.32);
                    vec3 ortonScr = 1.0 - (1.0 - ortonMult) * (1.0 - clamp(mistColor * 0.68, vec3(0.0), vec3(0.82)));
                    graded = mix(graded, ortonScr, clamp(effMist * 0.64, 0.0, 0.88));
                } else {
                    vec3 ortonScreen = 1.0 - (1.0 - graded) * (1.0 - clamp(mistColor * (effMist * 0.62), vec3(0.0), vec3(0.80)));
                    graded = mix(graded, ortonScreen, clamp(effMist * 0.52, 0.0, 0.85));
                }
                if (uPrintOptics.z > 0.001) {
                    // Scatter light from the existing optical pyramid without filtering the base.
                    vec3 light = max(vec3(0.0), mix(bloomWide, bloomCombined, 0.36) * mistTint);
                    vec3 veil = 1.0 - exp(-light * (1.65 * effMist));
                    vec3 diffused = dryDetail + (1.0 - dryDetail) * veil * mistHeadroom * 0.56;
                    graded = mix(graded, diffused, uPrintOptics.z);
                }
            }

            // 3b. 3D Relief & Atmospheric Dual/Tri-Zone Studio Gel Flood 2.0 («Световой гель» — 8 Cinema + 6 Editorial 3-Zone Palettes + Softness/Balance)
            if (uGelFloodIntensity > 0.002) {
                float gelMix = clamp(uGelFloodIntensity, 0.0, 1.0);
                float gelSoft = clamp(uGelFloodExtra.x, 0.0, 1.0);
                float gelBal  = clamp(uGelFloodExtra.y, -1.0, 1.0);
                float gelRad = radians(uGelFloodAngle);
                vec2 gelDir = vec2(-sin(gelRad), cos(gelRad));
                vec2 orthoDir = vec2(gelDir.y, -gelDir.x);
                vec2 relCenter = uprightUv - vec2(0.5);
                float axisProj = dot(relCenter, gelDir) - uPrintOptics.y * 0.60;
                float crossWave = sin(dot(relCenter, orthoDir) * 4.2) * mix(0.03, 0.09, gelSoft);

                // At default gelSoft=0.50: spreadLo=0.22, spreadHi=0.44 (100% identical to original math!)
                float spreadLo = mix(0.06, 0.38, gelSoft);
                float spreadHi = mix(0.24, 0.64, gelSoft);
                float zoneA = 1.0 - smoothstep(-spreadHi, spreadLo, axisProj + crossWave);
                float zoneB = smoothstep(-spreadLo, spreadHi, axisProj - crossWave);
                float zoneC = 0.0;

                vec3 gelA = vec3(0.06, 0.48, 1.38); // 0 = Кобальт / Рубин
                vec3 gelB = vec3(1.34, 0.10, 0.34);
                vec3 gelC = vec3(0.0);
                if (uGelFloodPalette == 1) {
                    // 1 = Алый / Циан (Wong Kar-Wai / Алый Сад)
                    gelA = vec3(1.36, 0.12, 0.22);
                    gelB = vec3(0.06, 0.88, 1.32);
                } else if (uGelFloodPalette == 2) {
                    // 2 = Лазурь / Медь (Winter Petrol & Copper-Amber)
                    gelA = vec3(0.06, 0.76, 0.96);
                    gelB = vec3(1.28, 0.56, 0.16);
                } else if (uGelFloodPalette == 3) {
                    // 3 = УФ / Лайм (Deep Ultraviolet & Acid Chartreuse-Lime)
                    gelA = vec3(0.56, 0.16, 1.38);
                    gelB = vec3(0.68, 1.28, 0.12);
                } else if (uGelFloodPalette == 4) {
                    // 4 = Бирюза / Янтарь (Anamorphic Teal & Warm Amber)
                    gelA = vec3(0.06, 0.86, 1.22);
                    gelB = vec3(1.30, 0.64, 0.10);
                } else if (uGelFloodPalette == 5) {
                    // 5 = Маджента / Золото (Neon Magenta & Stage Gold)
                    gelA = vec3(1.32, 0.12, 0.68);
                    gelB = vec3(1.26, 0.88, 0.16);
                } else if (uGelFloodPalette == 6) {
                    // 6 = Изумруд / Медь (Cinema Emerald & Warm Terracotta)
                    gelA = vec3(0.08, 0.96, 0.48);
                    gelB = vec3(1.28, 0.44, 0.18);
                } else if (uGelFloodPalette == 7) {
                    // 7 = Сапфир / Жемчуг (Prussian Stage Blue & Silky Pearl Rim)
                    gelA = vec3(0.14, 0.38, 1.36);
                    gelB = vec3(0.92, 1.06, 1.24);
                } else if (uGelFloodPalette == 8) {
                    // 8 = Кобальт / Рубин / Лайм (3-Zone Avant-Garde Fashion Stage Gel)
                    gelA = vec3(0.08, 0.34, 1.44);
                    gelB = vec3(1.42, 0.08, 0.24);
                    gelC = vec3(0.76, 1.30, 0.18);
                    zoneC = exp(-pow((axisProj + crossWave * 0.5) / mix(0.16, 0.36, gelSoft), 2.0)) * 0.48;
                } else if (uGelFloodPalette == 9) {
                    // 9 = Лёд / Алый (Ethereal Angelic Ice-Cyan vs Crimson-Ruby Halo)
                    gelA = vec3(0.70, 1.18, 1.36);
                    gelB = vec3(1.38, 0.08, 0.16);
                    gelC = vec3(0.92, 0.74, 1.12);
                    zoneC = exp(-pow((axisProj - crossWave * 0.4) / mix(0.16, 0.36, gelSoft), 2.0)) * 0.36;
                } else if (uGelFloodPalette == 10) {
                    // 10 = Циан / Охра (Cyber-Chrome Electric Cyan vs Warm Metallic Ochre)
                    gelA = vec3(0.08, 1.02, 1.28);
                    gelB = vec3(1.36, 0.88, 0.22);
                    gelC = vec3(0.86, 1.22, 0.40);
                    zoneC = exp(-pow((axisProj + crossWave * 0.5) / mix(0.18, 0.38, gelSoft), 2.0)) * 0.38;
                } else if (uGelFloodPalette == 11) {
                    // 11 = Небо / Роза / Персик (Surreal Pastel Dreamcore Sky-Cyan / Orchid / Peach Cloud)
                    gelA = vec3(0.56, 0.98, 1.28);
                    gelB = vec3(1.32, 0.74, 0.54);
                    gelC = vec3(1.24, 0.56, 0.98);
                    zoneC = exp(-pow((axisProj + crossWave * 0.6) / mix(0.20, 0.42, gelSoft), 2.0)) * 0.58;
                } else if (uGelFloodPalette == 12) {
                    // 12 = Ультрамарин / Персик (Deep Ultramarine vs Luminous Coral-Peach)
                    gelA = vec3(0.14, 0.26, 1.44);
                    gelB = vec3(1.38, 0.68, 0.44);
                    gelC = vec3(1.18, 0.42, 0.84);
                    zoneC = exp(-pow((axisProj - crossWave * 0.5) / mix(0.18, 0.38, gelSoft), 2.0)) * 0.42;
                } else if (uGelFloodPalette == 13) {
                    // 13 = Изумруд / Фуксия (Editorial Emerald vs Vivid Fuchsia)
                    gelA = vec3(0.08, 1.24, 0.64);
                    gelB = vec3(1.38, 0.16, 0.82);
                    gelC = vec3(0.56, 0.96, 1.28);
                    zoneC = exp(-pow((axisProj + crossWave * 0.5) / mix(0.18, 0.38, gelSoft), 2.0)) * 0.42;
                } else if (uGelFloodPalette == 14 || uGelFloodPalette == 15) {
                    // Hard cross-light on planar surfaces or a soft pool around coloured light.
                    bool planar = uGelFloodPalette == 14;
                    gelA = planar ? vec3(1.42,0.025,0.49) : vec3(1.49,0.12,0.22);
                    gelB = planar ? vec3(0.015,1.24,1.34) : vec3(0.34,0.12,1.54);
                    float width = mix(0.025,0.46,gelSoft);
                    float response = planar ? (graded.b-graded.r)*0.22 : (bloomWide.b-bloomWide.r)*0.65;
                    zoneB = smoothstep(-width,width,axisProj+response);
                    zoneA = 1.0-zoneB;
                    float anchor = smoothstep(0.035,0.27,max(graded.r,max(graded.g,graded.b)));
                    anchor *= 1.0-smoothstep(0.70,0.97,min(graded.r,min(graded.g,graded.b)));
                    gelMix *= anchor;
                }

                // Surface relief gradient along the gel beam so object contours catch directional gel rim light
                vec2 reliefStep = gelDir * frameNormTexel * 3.5;
                float lFwd = dot(texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + reliefStep)).rgb, vec3(0.2126, 0.7152, 0.0722));
                float lBwd = dot(texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - reliefStep)).rgb, vec3(0.2126, 0.7152, 0.0722));
                float slope = (lBwd - lFwd) * 2.8;
                float rimCatchA = clamp(slope, 0.0, 0.65) * (0.35 + 0.65 * zoneA);
                float rimCatchB = clamp(-slope, 0.0, 0.65) * (0.35 + 0.65 * zoneB);

                float gLuma = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float toeGuard = smoothstep(0.01, 0.14, gLuma + 0.04);
                // Shadow/Highlight balance (exact original 0.48 at gelBal == 0.0)
                float hiSuppression = (gelBal >= 0.0) ? mix(0.48, 0.08, gelBal) : mix(0.48, 0.82, -gelBal);
                float midShadowReceptivity = (1.0 - hiSuppression * smoothstep(0.72, 0.98, gLuma)) * toeGuard;

                vec3 activeGelA = gelA * (zoneA * midShadowReceptivity + rimCatchA * 0.75);
                vec3 activeGelB = gelB * (zoneB * midShadowReceptivity + rimCatchB * 0.75);
                vec3 activeGelC = gelC * (zoneC * midShadowReceptivity);
                vec3 combinedGelTint = activeGelA + activeGelB + activeGelC;

                float dyeGain = (gelBal < 0.0) ? mix(0.54, 0.70, -gelBal) : mix(0.54, 0.36, gelBal);
                float bloomGain = (gelBal > 0.0) ? mix(0.56, 0.82, gelBal) : mix(0.56, 0.40, -gelBal);

                // Multiply dye absorption in shadows/midtones + volumetric screen glow in highlights/mist
                vec3 dyeTinted = mix(graded, graded * (vec3(0.58) + combinedGelTint * 0.68), clamp(gelMix * dyeGain, 0.0, 0.72));
                vec3 bloomGel = (bloomNear * 0.45 + bloomWide * 0.92 + vec3(gLuma * 0.28)) * combinedGelTint;
                vec3 gelScreen = 1.0 - (1.0 - dyeTinted) * (1.0 - clamp((combinedGelTint * 0.28 + bloomGel * bloomGain) * gelMix, vec3(0.0), vec3(0.86)));
                graded = clamp(mix(graded, gelScreen, clamp(gelMix * 0.88, 0.0, 0.92)), vec3(0.0), vec3(1.0));
            }

            // 3c. Y2K Spectral Cross — Independent Highlight & Shadow Studio Gel Split (Strictly gated: uSpectralCross.x > 0.002)
            // Tints highlights and shadows into independent neon/pastel studio gels while keeping natural dense blacks anchored.
            if (uSpectralCross.x > 0.002) {
                float scAmt = clamp(uSpectralCross.x, 0.0, 1.0);
                // Base anchors at 0.0 deg: Sakura Neon Pink (336 deg) in highlights + Electric Cobalt-Cyan (208 deg) in shadows
                float hiHue = fract((336.0 + uSpectralCross.y) / 360.0);
                float shHue = fract((208.0 + uSpectralCross.z) / 360.0);

                // Vibrant studio gel colors with perceptual luminance balance so yellows don't clip and blues stay luminous
                vec3 hiGelRaw = hslToRgb(vec3(hiHue, 0.90, 0.62));
                vec3 shGelRaw = hslToRgb(vec3(shHue, 0.92, 0.48));
                float hiGelLum = max(0.22, dot(hiGelRaw, vec3(0.2126, 0.7152, 0.0722)));
                float shGelLum = max(0.16, dot(shGelRaw, vec3(0.2126, 0.7152, 0.0722)));
                vec3 hiGel = clamp(hiGelRaw * (0.64 / hiGelLum), vec3(0.0), vec3(1.38));
                vec3 shGel = clamp(shGelRaw * (0.38 / shGelLum), vec3(0.0), vec3(1.25));

                float scLuma = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                // Preserve true velvety dense blacks (zero milky gray/neon black-floor lift below ~0.035 luma)
                float blackAnchor = smoothstep(0.022, 0.145, scLuma);
                // Smooth tonal cross-fade between shadow gel and highlight gel
                float shZone = (1.0 - smoothstep(0.18, 0.68, scLuma)) * blackAnchor;
                float hiZone = smoothstep(0.32, 0.86, scLuma);
                float specPreserve = 1.0 - 0.36 * smoothstep(0.90, 1.0, scLuma);

                // Luminance-preserving gel blend + subtle editorial studio dye response
                vec3 shadowGelCol = mix(graded, vec3(scLuma) * (vec3(0.16) + shGel * 1.18), 0.76) + shGel * (scLuma * 0.24);
                vec3 highGelCol   = mix(graded, mix(vec3(scLuma), hiGel, 0.72 * specPreserve) * (0.58 + 0.56 * scLuma), 0.74)
                                  + hiGel * (0.13 * hiZone * specPreserve * (1.0 - scLuma * 0.58));

                float splitMix = smoothstep(0.22, 0.78, scLuma);
                vec3 duoTarget = mix(shadowGelCol, highGelCol, splitMix);
                // Blend cleanly while honoring blackAnchor in deep toe and maintaining crisp dimensional luma contour
                float duoLuma = max(0.001, dot(duoTarget, vec3(0.2126, 0.7152, 0.0722)));
                // Subtle glossy S-curve on luma to maintain editorial punch under colored gels
                float targetLuma = mix(scLuma, scLuma * scLuma * (3.0 - 2.0 * scLuma), 0.16 * scAmt);
                vec3 lumaAnchored = duoTarget * mix(1.0, targetLuma / duoLuma, 0.62);
                vec3 finalGel = mix(graded, lumaAnchored, clamp((shZone + hiZone * 0.96 + 0.22 * blackAnchor), 0.0, 1.0));
                // Lock pure blacks strictly to original dark toe
                finalGel = mix(graded, finalGel, blackAnchor);
                graded = applySoftGamutProtection(mix(graded, finalGel, scAmt * 0.92));
            }

            // 4. Multi-Color Cinematic Halation + Multi-Stage Black Pro-Mist Bloom Composite
            float gradedLuma = dot(graded, vec3(0.2126, 0.7152, 0.0722));
            float haloBorderReceptivity = 1.0 - (0.72 - 0.25 * uHalationSmoothness) * smoothstep(0.66, 0.96, gradedLuma);
            float saveLightsNorm = clamp(uBloomSaveLights, 0.0, 1.0);
            // Soft highlight headroom keeps speculars unclipped while letting daytime highlights bloom generously
            float bloomHeadroom = 1.0 - mix(0.14, 0.44, saveLightsNorm) * smoothstep(0.72, 0.99, gradedLuma);
            // Black Pro-Mist shadow micro-anchor preserves deep black contrast away from bright light sources
            float bloomShadowAnchor = mix(0.76, 1.0, smoothstep(0.03, 0.22, gradedLuma));
            // Progressive optical intensity curve: gentle cinema mist at 20-30% (preset-safe), lush daytime bloom at 50-100%
            float bloomI = max(0.0, uBloomIntensity);
            float bloomDrive = bloomI * (0.98 + 0.92 * smoothstep(0.20, 0.95, bloomI));
            vec3 halationContribution = halationGlow * (uHalationIntensity * 1.68 * haloBorderReceptivity);
            vec3 bloomContribution = shapedBloom * (bloomDrive * bloomHeadroom * bloomShadowAnchor);

            // 4.0b Isolated Wide Diffuse Bloom & Contour Halation for Reference Chemistry Modes (> 1.45)
            if (uFilmChemistry > 1.45 && shiftMix > 0.005) {
                float chemOptScale = clamp(shiftMix, 0.0, 1.0);
                if (uFilmChemistry < 1.51) {
                    // 1.48 = Ночной Неон 800: Wide Electric-Blue Sign Diffusion + Ruby Curb Halation
                    vec3 wideNeonBlue = (bloomNear * 0.45 + bloomWide * 0.95) * vec3(0.12, 0.52, 1.42);
                    vec3 rubyCurbHalo = halationGlow * vec3(1.24, 0.12, 0.26) * smoothstep(0.35, 0.85, clampedUv.y);
                    bloomContribution += wideNeonBlue * (0.34 * chemOptScale * bloomHeadroom);
                    halationContribution += rubyCurbHalo * (0.42 * chemOptScale * haloBorderReceptivity);
                } else if (uFilmChemistry < 1.57) {
                    // 1.54 = Маджента Аура: Hot-Pink / Magenta Pseudo-Solarized Contour Rim Aura
                    float bNearL = dot(bloomNear, vec3(0.2126, 0.7152, 0.0722));
                    float bWideL = dot(bloomWide, vec3(0.2126, 0.7152, 0.0722));
                    float contourRim = smoothstep(0.012, 0.22, max(0.0, max(bNearL, bWideL * 1.06) - gradedLuma))
                                     * (1.0 - smoothstep(0.68, 0.94, gradedLuma));
                    vec3 magentaRimGlow = vec3(1.18, 0.08, 0.62) * (contourRim * 0.48 + dot(halationGlow, vec3(0.333)) * 0.36);
                    halationContribution += magentaRimGlow * (chemOptScale * haloBorderReceptivity);
                } else if (uFilmChemistry < 1.63) {
                    // 1.60 = Солнечный Блум: Powerful Wide Diffuse Golden-Amber Solar Backlight Pro-Mist
                    vec3 wideSolarMist = (bloomNear * 0.38 + bloomWide * 1.05) * vec3(1.26, 0.84, 0.34);
                    bloomContribution += wideSolarMist * (0.44 * chemOptScale * bloomHeadroom);
                }
            }
"""

    private const val COMPOSITE_GRAIN_FRAG_PART_3B = """
            // 4.0c Specialized Spectral Contour Corona & Dual-Neon Harbor Rim (Strictly gated: uEditorialOptics.y > 0.002)
            if (uEditorialOptics.y > 0.002) {
                float egAmt = clamp(uEditorialOptics.y, 0.0, 1.0);
                float egStyle = uEditorialOptics.z;
                float bNearEg = dot(bloomNear, vec3(0.2126, 0.7152, 0.0722));
                float bMidEg  = dot(bloomMid,  vec3(0.2126, 0.7152, 0.0722));
                float bWideEg = dot(bloomWide, vec3(0.2126, 0.7152, 0.0722));

                if (egStyle > 0.5 && egStyle < 1.5) {
                    // Style 1 = Phosphor Mint-Lavender Silhouette Corona (Ref 8 «Фосфор 3200»)
                    float outerSilhouette = smoothstep(0.010, 0.20, max(bNearEg, bMidEg * 1.12) - gradedLuma * 0.82);
                    float darkSurroundMask = 1.0 - smoothstep(0.32, 0.78, gradedLuma);
                    float branchRim = outerSilhouette * (0.35 + 0.65 * darkSurroundMask);
                    vec3 coronaColor = mix(vec3(0.68, 0.74, 0.96), vec3(0.66, 0.98, 0.72), smoothstep(0.04, 0.28, bNearEg));
                    bloomContribution += coronaColor * (branchRim * 0.62 + bWideEg * darkSurroundMask * 0.26) * egAmt * bloomHeadroom;
                } else if (egStyle >= 1.5 && egStyle < 2.5) {
                    // Style 2 = Dual Fuchsia / Glacial-Aqua Neon Harbor Rim (Ref 4 «Ночной Причал»)
                    float warmPeak = max(0.0, bloomNear.r * 0.85 - bloomNear.g * 0.25) + smoothstep(0.55, 0.95, bNearEg) * 0.35;
                    float coolPeak = max(0.0, max(bloomWide.g, bloomWide.b) - bloomWide.r * 0.45);
                    vec3 fuchsiaFlare = vec3(1.28, 0.16, 0.84) * (warmPeak * 0.68);
                    vec3 aquaScatter  = vec3(0.10, 0.96, 1.18) * (coolPeak * 0.56);
                    bloomContribution += (fuchsiaFlare + aquaScatter) * (egAmt * 0.64 * bloomHeadroom);
                } else if (egStyle >= 2.5 && egStyle < 3.5) {
                    // Style 3 = Warm Ruby-Amber Anti-Halation Silhouette Corona («Рубин»)
                    float edgeRim = smoothstep(0.012, 0.22, max(bNearEg * 1.10, bMidEg * 1.14) - gradedLuma * 0.84);
                    float darkField = 1.0 - smoothstep(0.28, 0.80, gradedLuma);
                    vec3 rubyTone = mix(vec3(1.24, 0.22, 0.14), vec3(1.18, 0.62, 0.20), smoothstep(0.08, 0.36, bNearEg));
                    bloomContribution += rubyTone * (edgeRim * (0.40 + 0.60 * darkField) * 0.66 + bWideEg * darkField * 0.22) * egAmt * bloomHeadroom;
                } else if (egStyle >= 3.5) {
                    // Style 4 = Cold Opal-Cyan & Violet Iridescent Contour Halo («Призма»)
                    float edgeRim = smoothstep(0.010, 0.21, max(bNearEg * 1.08, bMidEg * 1.15) - gradedLuma * 0.82);
                    float darkField = 1.0 - smoothstep(0.30, 0.82, gradedLuma);
                    vec3 opalRim = mix(vec3(0.76, 0.54, 1.24), vec3(0.24, 0.94, 1.18), smoothstep(0.05, 0.32, bNearEg));
                    bloomContribution += opalRim * (edgeRim * (0.38 + 0.62 * darkField) * 0.64 + bWideEg * darkField * 0.24) * egAmt * bloomHeadroom;
                }
            }

            // 4.1 2.39:1 Anamorphic Horizontal Lens Flare Streak
            float effAnamorphic = uAnamorphicStreak;
            if (effAnamorphic > 0.002) {
                vec3 streakAcc = vec3(0.0);
                float weights[6] = float[](0.22, 0.19, 0.15, 0.11, 0.08, 0.05);
                float offsets[6] = float[](6.0, 14.0, 26.0, 42.0, 62.0, 86.0);
                for (int i = 0; i < 6; i++) {
                    float dx = offsets[i] * frameNormTexel.x * (0.65 + 0.85 * effAnamorphic);
                    vec3 sL = texture(uBloomHalfTexture, uprightToSafeSourceUv(uprightUv - vec2(dx, 0.0))).rgb;
                    vec3 sR = texture(uBloomHalfTexture, uprightToSafeSourceUv(uprightUv + vec2(dx, 0.0))).rgb;
                    streakAcc += (sL + sR) * weights[i];
                }
                vec3 anamorphicTint = mix(vec3(0.16, 0.78, 1.00), uHalationColor, 0.25);
                bloomContribution += streakAcc * anamorphicTint * (effAnamorphic * 1.38 * bloomHeadroom);
            }

            // 4.1b Vertical Spectral Diffraction Plume (Strictly gated: uEditorialOptics.w > 0.002; zero cost otherwise)
            // Emulates a vertical diffraction grating prism flare rising from bright specular peaks (Ref 5 «Призма Тумана»).
            if (uEditorialOptics.w > 0.002) {
                float prismAmt = clamp(uEditorialOptics.w, 0.0, 1.0);
                vec3 prismPlume = vec3(0.0);
                float pOffsets[8] = float[](4.0, 10.0, 18.0, 29.0, 43.0, 60.0, 80.0, 104.0);
                float pWeights[8] = float[](0.26, 0.23, 0.19, 0.15, 0.11, 0.08, 0.055, 0.035);
                float plumeScale = 0.68 + 0.62 * prismAmt;

                for (int i = 0; i < 8; i++) {
                    float fi = float(i) / 7.0;
                    float dy = pOffsets[i] * frameNormTexel.y * plumeScale;
                    // Sample bright highlights below current fragment -> casts upward rainbow spire plume (+ asymmetric lower tail)
                    vec2 uvBelow = uprightToSafeSourceUv(uprightUv + vec2(0.0, dy));
                    vec2 uvAbove = uprightToSafeSourceUv(uprightUv - vec2(0.0, dy * 0.58));

                    vec3 srcUp = mix(
                        texture(uBloomHalfTexture, uvBelow).rgb,
                        texture(uBloomQuarterTexture, uvBelow).rgb,
                        0.32 + 0.42 * fi
                    );
                    vec3 srcDn = texture(uBloomHalfTexture, uvAbove).rgb;

                    float lUp = dot(srcUp, vec3(0.2126, 0.7152, 0.0722));
                    float lDn = dot(srcDn, vec3(0.2126, 0.7152, 0.0722));
                    float peakUp = smoothstep(0.26, 0.72, lUp) * lUp;
                    float peakDn = smoothstep(0.32, 0.78, lDn) * lDn * 0.44;

                    // Vertical grating dispersion spectrum: warm white-gold -> chartreuse-emerald -> cyan -> neon magenta-rose
                    vec3 gratingCol;
                    if (fi < 0.30) {
                        gratingCol = mix(vec3(1.18, 0.96, 0.86), vec3(0.42, 1.18, 0.68), fi / 0.30);
                    } else if (fi < 0.62) {
                        gratingCol = mix(vec3(0.42, 1.18, 0.68), vec3(0.30, 0.86, 1.24), (fi - 0.30) / 0.32);
                    } else {
                        gratingCol = mix(vec3(0.30, 0.86, 1.24), vec3(1.28, 0.28, 0.84), (fi - 0.62) / 0.38);
                    }
                    vec3 lowerCol = mix(vec3(1.22, 0.42, 0.88), vec3(0.38, 0.94, 1.16), fi);
                    prismPlume += (gratingCol * peakUp + lowerCol * peakDn) * pWeights[i];
                }
                bloomContribution += prismPlume * (prismAmt * 1.42 * bloomHeadroom);
            }

            // 4.1c Heavy Soft-Focus / Vaseline Atmospheric Highlight Wrap (Strictly gated: uDreamOptics.x > 0.002; zero cost otherwise)
            // Envelops bright sources and edges in a thick, velvety warm-foggy optical mist with soft micro-contrast falloff.
            if (uDreamOptics.x > 0.002) {
                float sfVeilAmt = clamp(uDreamOptics.x, 0.0, 1.0);
                float sfEdgeRad = smoothstep(0.10, 0.82, uprightRadialDist);
                vec3 denseOpticalHaze = bloomNear * 0.26 + bloomMid * 0.46 + bloomFar * 0.66;
                vec3 warmVeilTint = mix(vec3(1.14, 0.94, 0.72), uHalationColor * 0.55 + vec3(0.55), 0.35);
                // Soften micro-contrast gently beneath the foggy wrap so highlights melt into dark edges
                float veilLuma = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float midVeilEnv = smoothstep(0.04, 0.26, veilLuma) * (1.0 - 0.35 * smoothstep(0.76, 0.98, veilLuma));
                vec3 softenedBase = mix(graded, mix(graded, bloomMid * 0.82 + bloomFar * 0.32, 0.34), sfVeilAmt * (0.20 + 0.22 * sfEdgeRad) * midVeilEnv);
                graded = clamp(softenedBase, vec3(0.0), vec3(1.0));
                bloomContribution += denseOpticalHaze * warmVeilTint * (sfVeilAmt * (0.58 + 0.34 * sfEdgeRad) * bloomHeadroom);
            }

            // 4.1d Interactive Vaseline Airbrush Light Veil («Вазелин — Световая вуаль», strictly gated: uEditorialFringe.w > 0.002)
            // Wraps bright highlights in a silky, pearlescent airbrush veil while keeping deep obsidian shadows unmuddied.
            if (uEditorialFringe.w > 0.002) {
                float vVeil = clamp(uEditorialFringe.w, 0.0, 1.0);
                float vLuma = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                float vCleanDark = smoothstep(0.06, 0.30, vLuma);
                vec3 silkyGlow = bloomNear * 0.34 + bloomMid * 0.44 + bloomFar * 0.42;
                vec3 pearlTint = mix(vec3(1.02, 1.00, 1.04), vec3(1.06, 0.98, 0.94), smoothstep(0.35, 0.88, vLuma));
                vec3 airbrushMix = mix(graded, clamp(mix(graded, silkyGlow * 1.08, 0.38), vec3(0.0), vec3(1.0)), vVeil * 0.34 * vCleanDark);
                graded = clamp(airbrushMix, vec3(0.0), vec3(1.0));
                bloomContribution += silkyGlow * pearlTint * (vVeil * 0.76 * (0.28 + 0.72 * vCleanDark) * bloomHeadroom);
            }

            // 4.1e Silhouette-Preserving Chromatic Orton Spill («Ортон-ореол», strictly gated: uBatch11Optics.y > 0.002)
            // Melts bright paths, foliage canopies, and nocturnal streetlamps into wide tinted bloom while keeping dark trunks & silhouettes crisp.
            if (uBatch11Optics.y > 0.002) {
                float oAmt = clamp(uBatch11Optics.y, 0.0, 1.0);
                float oTone = clamp(uBatch11Optics.z, 0.0, 1.0);
                float oLuma = dot(graded, vec3(0.2126, 0.7152, 0.0722));
                // Contour protection: deep dark silhouettes stay crisp while mid-highs & bright sources bloom broadly
                float contourGuard = smoothstep(0.05, 0.34, oLuma);
                vec3 ortonField = bloomNear * 0.28 + bloomMid * 0.44 + bloomFar * 0.56;
                // 3-stop chromatic palette: 0.0 = Золотой Ортон, 0.5 = Кислотный Лайм, 1.0 = Розовый Неон
                vec3 toneGold = vec3(1.18, 0.92, 0.64);
                vec3 toneLime = vec3(0.96, 1.18, 0.42);
                vec3 toneRose = vec3(1.18, 0.52, 0.88);
                vec3 spillTint = (oTone < 0.5)
                    ? mix(toneGold, toneLime, oTone * 2.0)
                    : mix(toneLime, toneRose, (oTone - 0.5) * 2.0);
                // Soft Orton glow melt strictly on illuminated zones (zero milky black lift on tree trunks)
                vec3 ortonMelt = 1.0 - (1.0 - graded) * (1.0 - clamp(ortonField * spillTint * 0.58, vec3(0.0), vec3(0.72)));
                graded = clamp(mix(graded, ortonMelt, oAmt * 0.42 * contourGuard), vec3(0.0), vec3(1.0));
                // Wide atmospheric halo spill (also softly wraps around night lamps for Acid Push aesthetic)
                float nightWrap = mix(0.24, 0.42, smoothstep(0.25, 0.75, oTone));
                bloomContribution += ortonField * spillTint * (oAmt * 0.86 * (nightWrap + (1.0 - nightWrap) * contourGuard) * bloomHeadroom);
            }

            // 4.2 Continuous Optical Starburst Diffraction (Multi-Pass Directional Kawase FBO)
            float effStar = uStarburst;
            vec3 starburstContribution = vec3(0.0);
            if (effStar > 0.002) {
                vec3 rawStar = texture(uStarburstTexture, clampedUv).rgb;
                float modeGain = (uStarburstColorMode == 0) ? 2.25 : 2.45;
                float axisNorm = (uStarburstRays == 2) ? 1.25 : ((uStarburstRays == 4) ? 1.05 : ((uStarburstRays == 8) ? 0.84 : 0.94));
                starburstContribution = rawStar * (effStar * modeGain * axisNorm);
            }

            // Soft-shoulder optical blending (Black Pro-Mist highlight bloom + crisp subject detail preservation)
            vec3 totalGlow = halationContribution + bloomContribution;
            vec3 combined = graded;
            if (dot(totalGlow, vec3(1.0)) > 0.0005) {
                float compressionKnee = mix(0.28, 0.62, saveLightsNorm);
                vec3 softGlow = totalGlow / (vec3(1.0) + totalGlow * compressionKnee);
                vec3 screenHalation = 1.0 - (1.0 - graded) * (1.0 - clamp(softGlow, vec3(0.0), vec3(0.94)));
                float bloomRadiant = clamp(bloomI * 0.26, 0.0, 0.28);
                vec3 radiantBloom = min(vec3(0.995), screenHalation + softGlow * bloomRadiant * (1.0 - graded * 0.65));
                combined = applySoftGamutProtection(mix(graded, radiantBloom, 0.94));
                // Preserve local high-frequency edge detail inside the mist so the frame never looks blurred
                if (bloomI > 0.01) {
                    vec3 crispDetail = graded - mix(graded, bloomNear, 0.45);
                    float detailAmt = clamp(uBloomDetails, 0.0, 1.0) * min(bloomI, 1.0) * 0.14;
                    float detailMask = smoothstep(0.04, 0.20, gradedLuma) * (1.0 - smoothstep(0.84, 0.98, gradedLuma));
                    combined = clamp(combined + crispDetail * (detailAmt * detailMask), vec3(0.0), vec3(1.0));
                }
            }
            if (dot(starburstContribution, vec3(1.0)) > 0.0004) {
                vec3 softStar = starburstContribution / (vec3(1.0) + starburstContribution * 0.52);
                vec3 starScreen = 1.0 - (1.0 - combined) * (1.0 - clamp(softStar, vec3(0.0), vec3(0.92)));
                vec3 starAdd = clamp(combined + softStar * 0.26, vec3(0.0), vec3(1.0));
                combined = applySoftGamutProtection(mix(starScreen, starAdd, 0.24));
            }

            // 4.2b Vertical Glass Specular Micro-Streak (Strictly gated: uDreamOptics.z > 0.002; zero cost otherwise)
            // Emulates a razor-thin, delicate vertical glint shooting off pinpoint reflections on glass/metal rims (Ref 2 «Изумрудный Дым»).
            if (uDreamOptics.z > 0.002) {
                float streakAmt = clamp(uDreamOptics.z, 0.0, 1.0);
                vec3 glassGlint = vec3(0.0);
                float gOffsets[10] = float[](2.0, 5.0, 9.5, 15.5, 23.0, 32.0, 43.0, 56.0, 71.0, 88.0);
                float gWeights[10] = float[](0.25, 0.22, 0.19, 0.16, 0.13, 0.10, 0.075, 0.055, 0.038, 0.025);
                float gScale = 0.65 + 0.60 * streakAmt;
                vec2 flankX = vec2(frameNormTexel.x * 3.6, 0.0);

                for (int i = 0; i < 10; i++) {
                    float dy = gOffsets[i] * frameNormTexel.y * gScale;
                    // Asymmetric vertical trace: crisp longer upward spire + shorter downward reflection tail
                    vec2 posDnFrame = uprightUv + vec2(0.0, dy);
                    vec2 posUpFrame = uprightUv - vec2(0.0, dy * 0.62);
                    vec2 uvDn = uprightToSafeSourceUv(posDnFrame);
                    vec2 uvUp = uprightToSafeSourceUv(posUpFrame);

                    vec3 cDn = texture(uBaseTexture, uvDn).rgb;
                    float lDn = dot(cDn, vec3(0.2126, 0.7152, 0.0722));
                    float lDnFlank = 0.5 * dot(
                        texture(uBaseTexture, uprightToSafeSourceUv(posDnFrame - flankX)).rgb +
                        texture(uBaseTexture, uprightToSafeSourceUv(posDnFrame + flankX)).rgb,
                        vec3(0.2126, 0.7152, 0.0722)
                    );
                    float peakDn = smoothstep(0.68, 0.94, lDn) * smoothstep(0.05, 0.24, lDn - lDnFlank * 0.88);

                    vec3 cUp = texture(uBaseTexture, uvUp).rgb;
                    float lUp = dot(cUp, vec3(0.2126, 0.7152, 0.0722));
                    float lUpFlank = 0.5 * dot(
                        texture(uBaseTexture, uprightToSafeSourceUv(posUpFrame - flankX)).rgb +
                        texture(uBaseTexture, uprightToSafeSourceUv(posUpFrame + flankX)).rgb,
                        vec3(0.2126, 0.7152, 0.0722)
                    );
                    float peakUp = smoothstep(0.70, 0.95, lUp) * smoothstep(0.05, 0.24, lUp - lUpFlank * 0.88) * 0.72;

                    vec3 glintTintDn = mix(cDn, vec3(1.08, 0.99, 0.84), 0.52);
                    vec3 glintTintUp = mix(cUp, vec3(1.06, 0.97, 0.82), 0.52);
                    glassGlint += (glintTintDn * peakDn + glintTintUp * peakUp) * gWeights[i];
                }
                if (dot(glassGlint, vec3(1.0)) > 0.0004) {
                    vec3 scaledGlint = glassGlint * (streakAmt * 1.85);
                    vec3 softGlint = scaledGlint / (vec3(1.0) + scaledGlint * 0.45);
                    vec3 glintScreen = 1.0 - (1.0 - combined) * (1.0 - clamp(softGlint, vec3(0.0), vec3(0.90)));
                    combined = applySoftGamutProtection(mix(combined, glintScreen, 0.92));
                }
            }

            // 4.2c Sunlight Water-Glass Caustics & Crystal 4-Point Specular Glint (Strictly gated: uDreamOptics.w > 0.002; zero cost otherwise)
            // Emulates crisp sunlit aquarium/glass refraction ribbons across warm highlights + diamond 4-point crystal glints on glass rims.
            if (uDreamOptics.w > 0.002) {
                float caustAmt = clamp(uDreamOptics.w, 0.0, 1.0);
                // 1) Organic diagonal sunlight caustic refraction bands anchored strictly to sunlit highlights (shadows stay crystal-clean)
                vec2 aspectUv = vec2(uprightUv.x * frameAspect, uprightUv.y);
                vec2 caustRot = vec2(
                    aspectUv.x * 0.866 + aspectUv.y * 0.500,
                    -aspectUv.x * 0.500 + aspectUv.y * 0.866
                );
                float waveA = sin(caustRot.x * 24.0 + sin(caustRot.y * 9.5) * 1.45);
                float waveB = sin(caustRot.x * 37.0 - cos(caustRot.y * 13.0) * 1.15);
                float causticRidge = pow(clamp(0.5 + 0.5 * (waveA * 0.58 + waveB * 0.42), 0.0, 1.0), 4.2);
                float localSunLum = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                float bloomSunPresence = smoothstep(0.10, 0.46, dot(bloomNear + bloomMid * 0.65, vec3(0.333)));
                float sunBandMask = smoothstep(0.30, 0.76, localSunLum) * (1.0 - smoothstep(0.88, 0.99, localSunLum)) * (0.35 + 0.65 * bloomSunPresence);
                vec3 causticRibbon = vec3(1.06, 0.99, 0.85) * (causticRidge * sunBandMask * caustAmt * 0.22);

                // 2) Crisp 4-point tilted crystal diamond glints strictly on sharp glass/water specular peaks
                vec3 crystalGlint = vec3(0.0);
                vec2 dirA = vec2(0.970, 0.242);   // +14 deg crisp diamond axis
                vec2 dirB = vec2(-0.242, 0.970);  // +104 deg orthogonal crystal axis
                float cOffsets[6] = float[](2.5, 6.0, 11.5, 19.0, 29.0, 42.0);
                float cWeights[6] = float[](0.30, 0.24, 0.18, 0.12, 0.075, 0.042);
                float cScale = 0.68 + 0.52 * caustAmt;

                for (int i = 0; i < 6; i++) {
                    float stepLen = cOffsets[i] * cScale;
                    vec2 offA = dirA * frameNormTexel * stepLen;
                    vec2 offB = dirB * frameNormTexel * stepLen;
                    vec2 orthoA = dirB * frameNormTexel * 3.2;
                    vec2 orthoB = dirA * frameNormTexel * 3.2;

                    vec2 pf1 = uprightUv + offA;
                    vec2 pf2 = uprightUv - offA;
                    vec2 pf3 = uprightUv + offB;
                    vec2 pf4 = uprightUv - offB;

                    vec3 s1 = texture(uBaseTexture, uprightToSafeSourceUv(pf1)).rgb;
                    vec3 s2 = texture(uBaseTexture, uprightToSafeSourceUv(pf2)).rgb;
                    vec3 s3 = texture(uBaseTexture, uprightToSafeSourceUv(pf3)).rgb;
                    vec3 s4 = texture(uBaseTexture, uprightToSafeSourceUv(pf4)).rgb;

                    float l1 = dot(s1, vec3(0.2126, 0.7152, 0.0722));
                    float l2 = dot(s2, vec3(0.2126, 0.7152, 0.0722));
                    float l3 = dot(s3, vec3(0.2126, 0.7152, 0.0722));
                    float l4 = dot(s4, vec3(0.2126, 0.7152, 0.0722));

                    float f1 = dot(texture(uBaseTexture, uprightToSafeSourceUv(pf1 + orthoA)).rgb, vec3(0.2126, 0.7152, 0.0722));
                    float f2 = dot(texture(uBaseTexture, uprightToSafeSourceUv(pf2 - orthoA)).rgb, vec3(0.2126, 0.7152, 0.0722));
                    float f3 = dot(texture(uBaseTexture, uprightToSafeSourceUv(pf3 + orthoB)).rgb, vec3(0.2126, 0.7152, 0.0722));
                    float f4 = dot(texture(uBaseTexture, uprightToSafeSourceUv(pf4 - orthoB)).rgb, vec3(0.2126, 0.7152, 0.0722));

                    float pk1 = smoothstep(0.74, 0.96, l1) * smoothstep(0.06, 0.24, l1 - f1 * 0.90);
                    float pk2 = smoothstep(0.74, 0.96, l2) * smoothstep(0.06, 0.24, l2 - f2 * 0.90);
                    float pk3 = smoothstep(0.74, 0.96, l3) * smoothstep(0.06, 0.24, l3 - f3 * 0.90);
                    float pk4 = smoothstep(0.74, 0.96, l4) * smoothstep(0.06, 0.24, l4 - f4 * 0.90);

                    // Subtle glass prism dispersion at outer tips (warm champagne vs icy cyan edge)
                    float tipDisp = float(i) / 5.0;
                    vec3 prismWarm = mix(vec3(1.04, 1.03, 1.00), vec3(1.12, 1.00, 0.86), tipDisp * 0.55);
                    vec3 prismCool = mix(vec3(1.02, 1.04, 1.05), vec3(0.84, 1.08, 1.14), tipDisp * 0.55);
                    crystalGlint += ((s1 * pk1 + s2 * pk2) * prismWarm + (s3 * pk3 + s4 * pk4) * prismCool) * cWeights[i];
                }

                vec3 totalCaust = causticRibbon + crystalGlint * (caustAmt * 1.48);
                if (dot(totalCaust, vec3(1.0)) > 0.0004) {
                    vec3 softCaust = totalCaust / (vec3(1.0) + totalCaust * 0.42);
                    vec3 caustScreen = 1.0 - (1.0 - combined) * (1.0 - clamp(softCaust, vec3(0.0), vec3(0.92)));
                    combined = applySoftGamutProtection(mix(combined, caustScreen, 0.94));
                }
            }

            // 4.2d Porcelain / Nacre Gloss 2.0 («Перламутровый глянец», strictly gated: uPorcelainGloss.x > 0.002)
            // Expressive mother-of-pearl sheen: luminous pearlescent Bloom halo, sculpted wet-porcelain specular relief,
            // thin-film nacre iridescence across light contours, and 5 unmistakable pearl tints while preserving deep blacks.
            if (uPorcelainGloss.x > 0.002) {
                float glossAmt = clamp(uPorcelainGloss.x, 0.0, 1.0);
                float tintPos = clamp(uPorcelainGloss.y, 0.0, 1.0);

                float pLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                float pPeak = max(combined.r, max(combined.g, combined.b));
                float specSig = mix(pLuma, pPeak, 0.48);

                // Clean shadow protection while opening mid-highlights & skin planes to luminous pearlescent sheen
                float shadowGuard = smoothstep(0.10, 0.34, specSig);
                float midHiMask   = smoothstep(0.18, 0.66, specSig) * shadowGuard;
                float specCrest   = smoothstep(0.42, 0.88, specSig) * shadowGuard;

                // 4-tap local specular micro-relief + grazing contour gradient for thin-film iridescence
                vec2 gStep = frameNormTexel * 2.2;
                float lRaw0 = dot(texture(uBaseTexture, clampedUv).rgb, vec3(0.2126, 0.7152, 0.0722));
                float lRawN = dot(texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + vec2(0.0, gStep.y))).rgb, vec3(0.2126, 0.7152, 0.0722));
                float lRawS = dot(texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - vec2(0.0, gStep.y))).rgb, vec3(0.2126, 0.7152, 0.0722));
                float lRawE = dot(texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + vec2(gStep.x, 0.0))).rgb, vec3(0.2126, 0.7152, 0.0722));
                float lRawW = dot(texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - vec2(gStep.x, 0.0))).rgb, vec3(0.2126, 0.7152, 0.0722));
                float localMean = 0.25 * (lRawN + lRawS + lRawE + lRawW);
                float specDetail = clamp((lRaw0 - localMean) * 4.6, -0.20, 0.56);
                float gradMag = length(vec2(lRawE - lRawW, lRawN - lRawS));

                // 5-anchor expressive mother-of-pearl palette matching UI chips:
                // 0.00 Silver -> 0.28 Champagne Pearl -> 0.50 Rose Pink -> 0.76 Orchid Lavender -> 1.00 Glacial Sky Blue
                vec3 pearlSilver   = vec3(0.96, 0.99, 1.06);
                vec3 pearlCream    = vec3(1.10, 1.01, 0.92);
                vec3 pearlPink     = vec3(1.18, 0.74, 0.96);
                vec3 pearlLavender = vec3(0.92, 0.78, 1.18);
                vec3 pearlBlue     = vec3(0.70, 0.95, 1.18);
                vec3 basePearl;
                if (tintPos < 0.28) {
                    basePearl = mix(pearlSilver, pearlCream, tintPos / 0.28);
                } else if (tintPos < 0.50) {
                    basePearl = mix(pearlCream, pearlPink, (tintPos - 0.28) / 0.22);
                } else if (tintPos < 0.76) {
                    basePearl = mix(pearlPink, pearlLavender, (tintPos - 0.50) / 0.26);
                } else {
                    basePearl = mix(pearlLavender, pearlBlue, (tintPos - 0.76) / 0.24);
                }

                // Thin-film nacre interference wave: visible pearlescent color shimmer along highlights & light roll-offs
                float iridPhase = specSig * 3.8 + (uprightUv.x * 0.65 + uprightUv.y * 0.45) * 1.6 + gradMag * 4.5 + tintPos * 2.4;
                vec3 iridHarmonic = 0.84 + 0.26 * cos(6.28318 * (iridPhase * 0.35 + vec3(0.02, 0.33, 0.66)));
                vec3 nacreHue = mix(basePearl, basePearl * iridHarmonic, 0.38 + 0.30 * smoothstep(0.02, 0.22, gradMag + abs(specDetail)));

                // Layer 1: Velvety 3-tier pearlescent Bloom halo around highlights & luminous skin
                vec3 pearlBloom = bloomNear * 0.58 + bloomMid * 0.30 + bloomFar * 0.12;
                float bloomEnergy = dot(pearlBloom, vec3(0.3333));
                float haloShadowGuard = smoothstep(0.08, 0.34, max(specSig, bloomEnergy * 1.25));
                vec3 pearlHalo = pearlBloom * nacreHue * (glossAmt * 1.15 * haloShadowGuard * (1.0 - combined * 0.28));

                // Layer 2: Sculpted wet-porcelain specular micro-relief & luminous highlight crests
                float glossyPop = (max(0.0, specDetail) * (0.55 + 0.65 * specCrest) * 0.68 + pow(specCrest, 1.25) * 0.30) * midHiMask;
                vec3 specSheen = nacreHue * (glossyPop * glossAmt);

                // Layer 3: Satin mother-of-pearl iridescent glaze across mid-highlights (readable even on overcast frames)
                float glazeMask = midHiMask * (1.0 - smoothstep(0.84, 0.99, specSig) * 0.55);
                vec3 pearlGlaze = nacreHue * (glazeMask * glossAmt * 0.22);

                // Subtle wet-edge micro-contour darkens troughs immediately adjacent to specular peaks
                float specDip = min(0.0, specDetail) * midHiMask * glossAmt * 0.16;
                vec3 baseWithMicro = clamp(combined + vec3(specDip), vec3(0.0), vec3(1.0));
                vec3 totalPearlLight = clamp(pearlHalo + specSheen + pearlGlaze, vec3(0.0), vec3(0.90));
                vec3 glossScreen = 1.0 - (1.0 - baseWithMicro) * (1.0 - totalPearlLight);
                combined = applySoftGamutProtection(mix(combined, glossScreen, 0.96));
            }

            // 4.2e Cross-Screen Star Diffraction 2.0 («Звёздная дифракция», strictly gated: uStarDiffraction.x > 0.002)
            // Supports legacy 4/6-ray (shape=0), 2-ray Anamorphic Streak (shape=1), 8-ray f/16 Jewel Star (shape=2),
            // and silky 24-tap Bloom-pyramid Airy Chromatic Diffraction Ring (shape=3), plus Dispersion, Softness, and 4 Tones.
            if (uStarDiffraction.x > 0.002) {
                float sdAmt = clamp(uStarDiffraction.x, 0.0, 1.0);
                float sdLen = clamp(uStarDiffraction.y, 0.08, 1.0);
                float sdAngle = uStarDiffraction.z;
                float sdThresh = clamp(uStarDiffraction.w, 0.38, 0.985);

                int sdShape = int(floor(uStarDiffExt.x + 0.5)); // 0=legacy 4/6, 1=2-ray, 2=8-ray, 3=Airy Ring
                float sdDisp = clamp(uStarDiffExt.y, 0.0, 1.0); // 0.72 default
                float sdSoft = clamp(uStarDiffExt.z, 0.0, 1.0); // 0.0 default
                int sdTone = int(floor(uStarDiffExt.w + 0.5));  // 0=Spectrum, 1=Silver, 2=Blue Streak, 3=Amber Silk

                float ditherJitter = (ignNoise((gl_FragCoord.xy + uTileOrigin)) - 0.5) * 0.68;
                vec3 diffAccum = vec3(0.0);
                float bladeGain = 0.72;

                if (sdShape == 3) {
                    // Airy Diffraction Corona Ring 2.0: continuous 24-tap integration over pre-convolved Bloom pyramid
                    // Zero pixel jitter, zero dashed dots — silky smooth physical R/G/B wavelength-dispersed corona.
                    float ringRadiusPx = mix(18.0, 92.0, sdLen);
                    float dispSpread = mix(0.015, 0.26, sdDisp);
                    float softBlend = mix(0.12, 0.88, sdSoft);
                    float airyGateMin = mix(0.03, 0.40, clamp((sdThresh - 0.40) / 0.58, 0.0, 1.0));
                    float airyGateMax = airyGateMin + mix(0.24, 0.46, sdSoft);
                    vec3 toneTint = (sdTone == 1) ? vec3(0.97, 0.985, 1.00)
                                  : ((sdTone == 2) ? vec3(0.46, 0.80, 1.00)
                                  : ((sdTone == 3) ? vec3(1.00, 0.82, 0.46) : vec3(1.0)));

                    // Attenuate broad flat overcast wash so pinpoint/local lights form crisp glowing Airy rings
                    float localFlat = smoothstep(0.54, 0.92, dot(bloomFar, vec3(0.2126, 0.7152, 0.0722)));
                    float ringContrastEnv = 1.0 - 0.44 * localFlat;

                    vec3 ringSum = vec3(0.0);
                    float rR = ringRadiusPx * (1.0 + dispSpread);
                    float rG = ringRadiusPx;
                    float rB = ringRadiusPx * max(0.56, 1.0 - dispSpread);

                    for (int k = 0; k < 24; k++) {
                        float ang = sdAngle + float(k) * 0.2617994; // 15 deg uniform steps around 360 deg
                        vec2 dir = vec2(cos(ang), sin(ang));

                        vec2 uvR = uprightToSourceUv(uprightUv + dir * frameNormTexel * rR);
                        vec2 uvG = uprightToSourceUv(uprightUv + dir * frameNormTexel * rG);
                        vec2 uvB = uprightToSourceUv(uprightUv + dir * frameNormTexel * rB);

                        float gR = 0.0;
                        float gG = 0.0;
                        float gB = 0.0;

                        if (uvG.x > 0.002 && uvG.x < 0.998 && uvG.y > 0.002 && uvG.y < 0.998) {
                            vec3 bG = mix(texture(uBloomHalfTexture, uvG).rgb, texture(uBloomQuarterTexture, uvG).rgb, softBlend);
                            float eG = mix(dot(bG, vec3(0.2126, 0.7152, 0.0722)), max(bG.r, max(bG.g, bG.b)), 0.45);
                            gG = pow(smoothstep(airyGateMin, airyGateMax, eG), 1.32);
                        }
                        if (uvR.x > 0.002 && uvR.x < 0.998 && uvR.y > 0.002 && uvR.y < 0.998) {
                            vec3 bR = mix(texture(uBloomHalfTexture, uvR).rgb, texture(uBloomQuarterTexture, uvR).rgb, softBlend);
                            float eR = mix(dot(bR, vec3(0.2126, 0.7152, 0.0722)), max(bR.r, max(bR.g, bR.b)), 0.45);
                            gR = pow(smoothstep(airyGateMin, airyGateMax, eR), 1.32);
                        }
                        if (uvB.x > 0.002 && uvB.x < 0.998 && uvB.y > 0.002 && uvB.y < 0.998) {
                            vec3 bB = mix(texture(uBloomHalfTexture, uvB).rgb, texture(uBloomQuarterTexture, uvB).rgb, softBlend);
                            float eB = mix(dot(bB, vec3(0.2126, 0.7152, 0.0722)), max(bB.r, max(bB.g, bB.b)), 0.45);
                            gB = pow(smoothstep(airyGateMin, airyGateMax, eB), 1.32);
                        }

                        vec3 chromaticRing = vec3(gR * 1.16, gG * 1.02, gB * 1.20);
                        vec3 monoRing = vec3((gR + gG + gB) * 0.3333);
                        vec3 airyTap = (sdTone == 1)
                            ? mix(monoRing, chromaticRing, sdDisp * 0.22)
                            : mix(vec3(gG), chromaticRing, max(0.15, sdDisp));
                        ringSum += airyTap;
                    }

                    diffAccum = (ringSum * (1.0 / 24.0)) * toneTint * (mix(2.25, 3.15, sdSoft) * ringContrastEnv);

                    // Softness smoothly blooms a concentric 2nd-order outer Airy harmonic halo (12 smooth quarter-res taps)
                    if (sdSoft > 0.04) {
                        vec3 outerSum = vec3(0.0);
                        float outerRad = ringRadiusPx * 1.42;
                        for (int m = 0; m < 12; m++) {
                            float angO = sdAngle + float(m) * 0.5235988;
                            vec2 uvO = uprightToSourceUv(uprightUv + vec2(cos(angO), sin(angO)) * frameNormTexel * outerRad);
                            if (uvO.x > 0.002 && uvO.x < 0.998 && uvO.y > 0.002 && uvO.y < 0.998) {
                                vec3 bO = texture(uBloomQuarterTexture, uvO).rgb;
                                float eO = mix(dot(bO, vec3(0.2126, 0.7152, 0.0722)), max(bO.r, max(bO.g, bO.b)), 0.45);
                                float gO = pow(smoothstep(airyGateMin * 0.92, airyGateMax * 1.06, eO), 1.38);
                                vec3 outerRainbow = 0.80 + 0.28 * cos(6.28318 * (float(m) * 0.0833 + vec3(0.0, 0.33, 0.67)));
                                outerSum += mix(vec3(1.0), outerRainbow, (sdTone == 1) ? (sdDisp * 0.18) : (sdDisp * 0.72)) * gO;
                            }
                        }
                        diffAccum += (outerSum * (1.0 / 12.0)) * toneTint * (sdSoft * 1.15 * ringContrastEnv);
                    }
                    bladeGain = 1.28;
                } else {
                    int sdAxes = (sdShape == 1) ? 1 : ((sdShape == 2) ? 4 : ((uStarDiffRays >= 5.0) ? 3 : 2));
                    float sdAxisStepAng = (sdAxes == 4) ? 0.7853982 : ((sdAxes == 3) ? 1.0471975 : 1.5707963);
                    float sdBaseAngle = (sdAxes == 2) ? (sdAngle + 0.7853982) : sdAngle;

                    float reachMul = (sdAxes == 1) ? 1.48 : 1.0;
                    float maxReach = mix(22.0, 148.0, sdLen) * reachMul;

                    for (int ax = 0; ax < 4; ax++) {
                        if (ax >= sdAxes) break;
                        float ang = sdBaseAngle + float(ax) * sdAxisStepAng;
                        vec2 dir = vec2(cos(ang), sin(ang));
                        vec2 ortho = vec2(-dir.y, dir.x);
                        vec2 flankOff = ortho * frameNormTexel * 4.2;
                        vec2 softBeamOff = ortho * frameNormTexel * mix(1.5, 5.2, sdSoft);
                        float axisPhase = float(ax) * 0.27;

                        for (int k = 1; k <= 14; k++) {
                            float tNorm = clamp((float(k) + ditherJitter) / 14.0, 0.02, 1.0);
                            float distPx = maxReach * pow(tNorm, 1.48);
                            vec2 rayOff = dir * frameNormTexel * distPx;

                            float falloff = exp(-tNorm * ((sdAxes == 1) ? 2.45 : 3.05)) * (1.0 - smoothstep(0.72, 1.0, tNorm));
                            float tipFactor = smoothstep(0.24, 0.92, tNorm);
                            vec3 tipSpectrum = 0.76 + 0.36 * cos(6.28318 * (tNorm * 1.18 + axisPhase + vec3(0.00, 0.33, 0.67)));

                            vec3 rayColorMod;
                            if (sdTone == 0) {
                                // Classic Spectrum (exact legacy math when sdDisp = 0.72)
                                rayColorMod = mix(vec3(1.0), tipSpectrum, tipFactor * sdDisp);
                            } else if (sdTone == 1) {
                                // Pure f/16 Silver Aperture Blades
                                vec3 silverBase = vec3(0.97, 0.985, 1.00);
                                rayColorMod = mix(silverBase, tipSpectrum, tipFactor * sdDisp * 0.16);
                            } else if (sdTone == 2) {
                                // Cinema Cobalt-Cyan Anamorphic Streak
                                vec3 cobaltBeam = mix(vec3(0.84, 0.95, 1.00), vec3(0.24, 0.58, 1.00), smoothstep(0.08, 0.84, tNorm));
                                rayColorMod = mix(cobaltBeam, cobaltBeam * tipSpectrum, tipFactor * sdDisp * 0.45);
                            } else {
                                // Warm Champagne-Amber Editorial Silk
                                vec3 amberBeam = mix(vec3(1.00, 0.95, 0.84), vec3(1.00, 0.70, 0.28), smoothstep(0.08, 0.84, tNorm));
                                rayColorMod = mix(amberBeam, amberBeam * tipSpectrum, tipFactor * sdDisp * 0.45);
                            }

                            // Positive branch (+rayOff)
                            vec2 posFrameUv = uprightUv + rayOff;
                            vec2 uvPos = uprightToSourceUv(posFrameUv);
                            if (uvPos.x > 0.001 && uvPos.x < 0.999 && uvPos.y > 0.001 && uvPos.y < 0.999) {
                                vec3 sP = texture(uBaseTexture, uvPos).rgb;
                                if (sdSoft > 0.005) {
                                    vec3 sPa = texture(uBaseTexture, uprightToTightSourceUv(posFrameUv + softBeamOff)).rgb;
                                    vec3 sPb = texture(uBaseTexture, uprightToTightSourceUv(posFrameUv - softBeamOff)).rgb;
                                    sP = mix(sP, max(sP, max(sPa, sPb) * 0.82), sdSoft * 0.78);
                                }
                                float lP = dot(sP, vec3(0.2126, 0.7152, 0.0722));
                                float mP = max(sP.r, max(sP.g, sP.b));
                                float sigP = mix(lP, mP, 0.46);
                                if (sigP > sdThresh - 0.085) {
                                    float isoP;
                                    if (uPrintOptics.w > 0.001) {
                                        isoP = pointGate(posFrameUv, ortho * frameNormTexel * 6.0, dir * frameNormTexel * 6.0, sigP);
                                    } else {
                                        float fP = 0.5 * dot(
                                            texture(uBaseTexture, uprightToTightSourceUv(posFrameUv + flankOff)).rgb +
                                            texture(uBaseTexture, uprightToTightSourceUv(posFrameUv - flankOff)).rgb,
                                            vec3(0.2126, 0.7152, 0.0722)
                                        );
                                        isoP = max(smoothstep(0.02, 0.18, sigP - fP * 0.88), smoothstep(0.94, 0.992, sigP) * 0.68);
                                    }
                                    float gateP = smoothstep(sdThresh - 0.085, min(0.995, sdThresh + 0.04), sigP) * isoP;
                                    vec3 srcTintP = mix(sP / max(mP, 1e-4), vec3(1.0), (sdTone >= 2) ? 0.76 : 0.52);
                                    diffAccum += srcTintP * rayColorMod * (gateP * falloff);
                                }
                            }

                            // Negative branch (-rayOff)
                            vec2 negFrameUv = uprightUv - rayOff;
                            vec2 uvNeg = uprightToSourceUv(negFrameUv);
                            if (uvNeg.x > 0.001 && uvNeg.x < 0.999 && uvNeg.y > 0.001 && uvNeg.y < 0.999) {
                                vec3 sN = texture(uBaseTexture, uvNeg).rgb;
                                if (sdSoft > 0.005) {
                                    vec3 sNa = texture(uBaseTexture, uprightToTightSourceUv(negFrameUv + softBeamOff)).rgb;
                                    vec3 sNb = texture(uBaseTexture, uprightToTightSourceUv(negFrameUv - softBeamOff)).rgb;
                                    sN = mix(sN, max(sN, max(sNa, sNb) * 0.82), sdSoft * 0.78);
                                }
                                float lN = dot(sN, vec3(0.2126, 0.7152, 0.0722));
                                float mN = max(sN.r, max(sN.g, sN.b));
                                float sigN = mix(lN, mN, 0.46);
                                if (sigN > sdThresh - 0.085) {
                                    float isoN;
                                    if (uPrintOptics.w > 0.001) {
                                        isoN = pointGate(negFrameUv, ortho * frameNormTexel * 6.0, dir * frameNormTexel * 6.0, sigN);
                                    } else {
                                        float fN = 0.5 * dot(
                                            texture(uBaseTexture, uprightToTightSourceUv(negFrameUv + flankOff)).rgb +
                                            texture(uBaseTexture, uprightToTightSourceUv(negFrameUv - flankOff)).rgb,
                                            vec3(0.2126, 0.7152, 0.0722)
                                        );
                                        isoN = max(smoothstep(0.02, 0.18, sigN - fN * 0.88), smoothstep(0.94, 0.992, sigN) * 0.68);
                                    }
                                    float gateN = smoothstep(sdThresh - 0.085, min(0.995, sdThresh + 0.04), sigN) * isoN;
                                    vec3 srcTintN = mix(sN / max(mN, 1e-4), vec3(1.0), (sdTone >= 2) ? 0.76 : 0.52);
                                    diffAccum += srcTintN * rayColorMod * (gateN * falloff);
                                }
                            }
                        }
                    }
                    bladeGain = (sdAxes == 1) ? 0.92 : ((sdAxes == 4) ? 0.46 : ((sdAxes == 3) ? 0.56 : 0.72));
                }

                if (dot(diffAccum, vec3(1.0)) > 0.0004) {
                    vec3 scaledDiff = diffAccum * (sdAmt * bladeGain);
                    vec3 softDiff = scaledDiff / (vec3(1.0) + scaledDiff * 0.48);
                    vec3 diffScreen = 1.0 - (1.0 - combined) * (1.0 - clamp(softDiff, vec3(0.0), vec3(0.94)));
                    vec3 diffAdd = clamp(combined + softDiff * 0.22, vec3(0.0), vec3(1.0));
                    combined = applySoftGamutProtection(mix(diffScreen, diffAdd, 0.22));
                }
            }

            // 5.0b Telecine Print Scan Screen & Phosphor Micro-Etch («Оптика» -> «Телекино» — Reference 2 Woven Print Texture)
            if (uTelecineTexture > 0.002) {
                float tcMix = clamp(uTelecineTexture, 0.0, 1.0);
                float tcPitch = max(1.35, 2.65 * frameResScale);
                vec2 tcCoord = (uprightUv * effFrameRes) / tcPitch;
                // Fine diagonal + orthogonal woven scan screen lattice
                float weaveA = sin((tcCoord.x + tcCoord.y * 0.85) * 3.14159);
                float weaveB = sin((tcCoord.x * 0.85 - tcCoord.y) * 3.14159);
                float scanLine = sin(tcCoord.y * 3.14159 * 1.35);
                float wovenPattern = (weaveA * weaveB * 0.65 + scanLine * 0.35);

                float tcLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                // Strongest in shadows/midtones (like the blue backdrop in Ref 2), gentle in bright highlights
                float tcEnvelope = smoothstep(0.02, 0.16, tcLuma) * (1.0 - 0.55 * smoothstep(0.75, 0.98, tcLuma));
                vec3 subpixelTriad = vec3(
                    1.0 + 0.115 * wovenPattern * tcMix * tcEnvelope,
                    1.0 - 0.082 * wovenPattern * tcMix * tcEnvelope,
                    1.0 + 0.132 * weaveA * tcMix * tcEnvelope
                );
                combined = clamp(combined * subpixelTriad + vec3(wovenPattern * 0.062 * tcMix * tcEnvelope), vec3(0.0), vec3(1.0));
            }

            // 5.0c Autochrome Lumière 1907 («Оптика» -> «Автохром» — Microscopic Dyed Potato-Starch Pointillist Mosaic)
            if (uAutochromeStarch > 0.002) {
                float acMix = clamp(uAutochromeStarch, 0.0, 1.0);
                float starchPitch = max(1.35, 2.35 * frameResScale);
                vec2 starchUv = (uprightUv * effFrameRes) / starchPitch;
                vec2 cellId = floor(starchUv);
                vec2 cellFrac = fract(starchUv) - vec2(0.5);

                // Irregular organic starch granule clustering (avoids mechanical square pixel grid)
                float cellHash = hash12(cellId + vec2(13.7, 29.3));
                float clusterNoise = organicGrainCluster(starchUv * 0.62, 7.13);
                float granuleMask = 1.0 - smoothstep(0.18, 0.68, length(cellFrac));

                // 3 primary Lumière dyed potato-starch pigments: Orange-Vermilion, Emerald-Green, Violet-Ultramarine
                float wOrange = smoothstep(-0.35, 0.55, sin(cellHash * 6.28318 + clusterNoise * 1.4));
                float wGreen = smoothstep(-0.35, 0.55, sin(cellHash * 6.28318 + 2.09439 + clusterNoise * 1.4));
                float wViolet = smoothstep(-0.35, 0.55, sin(cellHash * 6.28318 + 4.18879 + clusterNoise * 1.4));
                vec3 starchWeights = vec3(wOrange, wGreen, wViolet) / max(wOrange + wGreen + wViolet, 1e-4);

                vec3 pigmentOrange = vec3(1.24, 0.78, 0.52);
                vec3 pigmentGreen  = vec3(0.68, 1.22, 0.76);
                vec3 pigmentViolet = vec3(0.76, 0.72, 1.28);
                vec3 starchTriad = pigmentOrange * starchWeights.x
                                 + pigmentGreen  * starchWeights.y
                                 + pigmentViolet * starchWeights.z;

                float acLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                // Starch mosaic is richest in shadows & midtones, softening gracefully in bright highlights
                float starchEnv = smoothstep(0.02, 0.16, acLuma) * (1.0 - 0.58 * smoothstep(0.72, 0.98, acLuma));
                // Soft pictorialist pastel diffusion from near-field bloom
                vec3 pastelBase = mix(combined, mix(combined, bloomNear, 0.24) * vec3(1.03, 0.99, 0.94), acMix * 0.42);
                vec3 starchModulated = pastelBase * mix(vec3(1.0), starchTriad, acMix * (0.22 + 0.16 * granuleMask) * starchEnv)
                                     + (starchTriad - vec3(1.0)) * (0.048 * acMix * starchEnv);
                combined = clamp(starchModulated, vec3(0.0), vec3(1.0));
            }
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_3C = """
            // 5.0d Analog Magnetic Tape Post-Stage: Soft CCD Highlight Knee, Non-Linear Shadow Toe & Fine Organic YUV Tape Noise
            // Resolution-independent UV scaling so preview and 4K export match 1:1 (zero synthetic scanline grid).
            // Strictly gated: zero overhead and zero effect when uVhsTape params are 0.0.
            if (uVhsTape.x > 0.001 || uVhsTape.y > 0.001) {
                float vhsChromaNoise = clamp(uVhsTape.x, 0.0, 1.0);
                float vhsTapeFloor = clamp(uVhsTape.y, 0.0, 1.0);
                float vhsFloorTint = clamp(uVhsTape.z, -1.0, 1.0);

                // (1) Soft CCD Camcorder Highlight Compression Knee + Non-Linear Magnetic Tape Shadow Toe
                if (vhsTapeFloor > 0.001) {
                    float ccdKnee = mix(0.84, 0.72, vhsTapeFloor);
                    vec3 ccdExcess = max(vec3(0.0), combined - vec3(ccdKnee));
                    float ccdSpan = max(0.10, 1.0 - ccdKnee);
                    vec3 ccdRolled = min(combined, vec3(ccdKnee))
                        + (ccdExcess * ccdSpan) / (ccdSpan + ccdExcess * (0.55 + 0.95 * vhsTapeFloor));
                    float hiLum = dot(ccdRolled, vec3(0.2990, 0.5870, 0.1140));
                    float hiDesatMask = smoothstep(ccdKnee, 0.98, hiLum);
                    combined = mix(ccdRolled, vec3(min(0.975, hiLum * 1.015)), hiDesatMask * (0.16 + 0.14 * vhsTapeFloor));

                    // Non-linear shadow lift: gently lifts deep blacks onto a tinted magnetic tape floor while preserving midtone punch
                    float postLum = dot(combined, vec3(0.2990, 0.5870, 0.1140));
                    float shadowToe = pow(clamp(1.0 - postLum, 0.0, 1.0), 2.75);
                    vec3 coolFloor = vec3(0.74, 1.03, 1.16);
                    vec3 neutralFloor = vec3(0.99, 1.00, 1.01);
                    vec3 warmFloor = vec3(1.14, 1.02, 0.86);
                    vec3 floorTone = (vhsFloorTint < 0.0)
                        ? mix(neutralFloor, coolFloor, -vhsFloorTint)
                        : mix(neutralFloor, warmFloor, vhsFloorTint);
                    float floorLift = mix(0.015, 0.066, vhsTapeFloor);
                    combined = clamp(combined + floorTone * (floorLift * shadowToe), vec3(0.0), vec3(1.0));
                }

                // (2) Organic Micro-Variative Analog Line & Shadow Chroma Noise (No regular grid / scanline stripes)
                if (vhsChromaNoise > 0.001) {
                    float tapeLuma = dot(combined, vec3(0.2990, 0.5870, 0.1140));
                    // Shadow-weighted magnetic chroma snow rolling off smoothly in midtones and clean highlights
                    float shadowWeight = mix(1.38, 0.34, smoothstep(0.06, 0.58, tapeLuma))
                                       * (1.0 - 0.78 * smoothstep(0.68, 0.96, tapeLuma));
                    float lumaNoiseWeight = mix(1.08, 0.52, smoothstep(0.14, 0.76, tapeLuma))
                                          * (1.0 - 0.70 * smoothstep(0.76, 0.98, tapeLuma));
                    float localGrad = (abs(dFdx(tapeLuma)) + abs(dFdy(tapeLuma))) * 16.0;
                    float flatSurfaceMask = mix(1.22, 0.68, smoothstep(0.02, 0.24, localGrad));

                    // Fine horizontally stretched per-line magnetic noise with independent per-line phase offsets
                    float rowTape = floor(uprightUv.y * 440.0);
                    float rowBand = floor(uprightUv.y * 215.0);
                    float phaseA = hash12(vec2(rowBand, uSeed + 13.7)) * 27.0;
                    float phaseB = hash12(vec2(rowTape, uSeed + 37.3)) * 41.0;
                    float phaseC = hash12(vec2(rowTape + 97.0, uSeed + 71.9)) * 59.0;

                    float chromaWideU = organicGrainCluster(vec2(uprightUv.x * 24.0 + phaseA, rowBand * 0.91), uSeed + 5.7)  - 0.5;
                    float chromaFineU = organicGrainCluster(vec2(uprightUv.x * 62.0 + phaseB, rowTape * 1.07), uSeed + 23.1) - 0.5;
                    float chromaWideV = organicGrainCluster(vec2(uprightUv.x * 19.0 + phaseA * 0.7, rowBand * 0.83), uSeed + 41.3) - 0.5;
                    float chromaFineV = organicGrainCluster(vec2(uprightUv.x * 54.0 + phaseC, rowTape * 1.13), uSeed + 63.4) - 0.5;
                    float fmLumaSnow  = organicGrainCluster(vec2(uprightUv.x * 96.0 + phaseB * 1.3, rowTape * 1.29), uSeed + 83.9) - 0.5;

                    // Subtle aperiodic per-line AGC brightness micro-variation (replaces synthetic periodic scanline bars)
                    float lineAgcDrift = (hash12(vec2(rowTape, uSeed + 19.1)) - 0.5) * 0.014 * vhsChromaNoise * lumaNoiseWeight;

                    float noiseU = chromaWideU * 0.62 + chromaFineU * 0.55;
                    float noiseV = chromaWideV * 0.68 + chromaFineV * 0.52;
                    float noiseY = fmLumaSnow * 0.72 + chromaFineU * 0.28;

                    float chromaEnv = vhsChromaNoise * shadowWeight * flatSurfaceMask;
                    float lumaEnv = vhsChromaNoise * lumaNoiseWeight * flatSurfaceMask;
                    vec3 yuvTape = rgbToYuv(combined);
                    yuvTape.x = clamp(yuvTape.x + noiseY * (0.038 * lumaEnv) + lineAgcDrift, 0.0, 1.0);
                    yuvTape.y += noiseU * (0.062 * chromaEnv);
                    yuvTape.z += noiseV * (0.078 * chromaEnv);
                    combined = clamp(yuvToRgb(yuvTape), vec3(0.0), vec3(1.0));

                    // Delicate hairline magnetic oxide flecks only on heavily worn tape
                    if (vhsChromaNoise > 0.72) {
                        float dropLine = hash12(vec2(rowTape, uSeed + 91.3));
                        float dropSeg = organicGrainCluster(vec2(uprightUv.x * 46.0 + phaseB * 0.4, rowTape * 0.5), uSeed + 109.7);
                        float dropMask = smoothstep(0.972, 0.996, dropLine) * smoothstep(0.80, 0.95, dropSeg);
                        float wornAmt = smoothstep(0.72, 1.0, vhsChromaNoise);
                        combined = mix(combined, vec3(0.84, 0.85, 0.87), dropMask * wornAmt * 0.30);
                    }
                }
            }

            // 5.0e Editorial Glossy Magazine Offset Halftone Print Screen (Ref 1 «Глянец 98»)
            // Resolution-normalized diagonal 45° key halftone weave + subtle 15°/75° CMYK rosette separation.
            // Adaptive uAnalogPrint.z (Scale) & uAnalogPrint.w (Shift/Contrast) are EXACT 1.0x identity at 0.50/0.50!
            // Strictly gated: zero cost and zero effect when uEditorialOptics.x == 0.0.
            if (uEditorialOptics.x > 0.002) {
                float htMix = clamp(uEditorialOptics.x, 0.0, 1.0);
                float htScaleNorm = clamp(uAnalogPrint.z, 0.0, 1.0);
                float htShiftNorm = clamp(uAnalogPrint.w, 0.0, 1.0);
                float htPitchMult = (htScaleNorm <= 0.5)
                    ? mix(0.55, 1.00, htScaleNorm * 2.0)
                    : mix(1.00, 1.95, (htScaleNorm - 0.5) * 2.0);
                float htContrastMult = (htShiftNorm <= 0.5)
                    ? mix(0.55, 1.00, htShiftNorm * 2.0)
                    : mix(1.00, 1.70, (htShiftNorm - 0.5) * 2.0);

                float htPitch = max(1.25, 2.85 * frameResScale * htPitchMult);
                vec2 pxPos = (uprightUv * effFrameRes) / htPitch;

                // 45° primary diagonal magazine halftone dot screen
                vec2 r45 = vec2(pxPos.x * 0.7071068 - pxPos.y * 0.7071068, pxPos.x * 0.7071068 + pxPos.y * 0.7071068);
                float dot45 = sin(r45.x * 3.1415926) * sin(r45.y * 3.1415926);

                // Subtle 15° (Cyan) and 75° (Magenta) CMYK offset plate sub-screens
                float rosetteOffset = max(0.0, htShiftNorm - 0.5) * 0.42;
                vec2 r15 = vec2(pxPos.x * 0.9659258 - pxPos.y * 0.2588190, pxPos.x * 0.2588190 + pxPos.y * 0.9659258) * 1.04 + vec2(rosetteOffset, -rosetteOffset * 0.5);
                vec2 r75 = vec2(pxPos.x * 0.2588190 - pxPos.y * 0.9659258, pxPos.x * 0.9659258 + pxPos.y * 0.2588190) * 1.04 - vec2(rosetteOffset * 0.6, rosetteOffset * 0.4);
                float dotC = sin(r15.x * 3.1415926) * sin(r15.y * 3.1415926);
                float dotM = sin(r75.x * 3.1415926) * sin(r75.y * 3.1415926);

                float htLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                // Tactile across dark shadows & midtones, softly fading in pure blown highlights
                float htEnv = smoothstep(0.015, 0.14, htLuma) * (1.0 - 0.76 * smoothstep(0.76, 0.97, htLuma));
                float keyScreen = dot45 * 0.72 + (dotC + dotM) * 0.14;
                float htGain = htMix * htEnv * htContrastMult;
                vec3 cmykMicro = vec3(
                    1.0 + (keyScreen * 0.145 + dotM * 0.052) * htGain,
                    1.0 + (keyScreen * 0.132 - dotM * 0.030) * htGain,
                    1.0 + (keyScreen * 0.145 + dotC * 0.056) * htGain
                );
                combined = clamp(combined * cmykMicro + vec3(keyScreen * 0.072 * htGain), vec3(0.0), vec3(1.0));
            }

            // 5.0e2 Retro Pixel & Ordered 4x4 Bayer / 1-Bit Dithering («Ретро-пиксель», strictly gated: uRetroPixel.x > 0.002)
            // Upright frame-space pixel cell quantization + 4x4 ordered Bayer threshold matrix + 5 iconic palettes.
            if (uRetroPixel.x > 0.002) {
                float rpAmt = clamp(uRetroPixel.x, 0.0, 1.0);
                float rpScale = clamp(uRetroPixel.y, 0.0, 1.0);
                float rpDither = clamp(uRetroPixel.z, 0.0, 1.0);
                int rpPal = int(floor(uRetroPixel.w + 0.5));

                float cellPitch = max(2.0, mix(3.2, 16.5, rpScale) * max(0.85, frameResScale));
                vec2 cellGrid = floor((uprightUv * effFrameRes) / cellPitch);
                vec2 cellFrac = fract((uprightUv * effFrameRes) / cellPitch);
                vec2 cellCenterUv = clamp(((cellGrid + vec2(0.5)) * cellPitch) / max(effFrameRes, vec2(1.0)), vec2(0.001), vec2(0.999));

                vec3 sBaseOrig = texture(uBaseTexture, clampedUv).rgb;
                vec3 sCellOrig = texture(uBaseTexture, uprightToSafeSourceUv(cellCenterUv)).rgb;
                vec3 cellRgb = clamp(combined + (sCellOrig - sBaseOrig) * (0.65 + 0.35 * rpAmt), vec3(0.0), vec3(1.0));

                int bx = int(mod(cellGrid.x, 4.0));
                int by = int(mod(cellGrid.y, 4.0));
                int bIdx = (by * 4) + bx;
                float bVal = 0.0;
                if (bIdx == 0) bVal = 0.0;
                else if (bIdx == 1) bVal = 8.0;
                else if (bIdx == 2) bVal = 2.0;
                else if (bIdx == 3) bVal = 10.0;
                else if (bIdx == 4) bVal = 12.0;
                else if (bIdx == 5) bVal = 4.0;
                else if (bIdx == 6) bVal = 14.0;
                else if (bIdx == 7) bVal = 6.0;
                else if (bIdx == 8) bVal = 3.0;
                else if (bIdx == 9) bVal = 11.0;
                else if (bIdx == 10) bVal = 1.0;
                else if (bIdx == 11) bVal = 9.0;
                else if (bIdx == 12) bVal = 15.0;
                else if (bIdx == 13) bVal = 7.0;
                else if (bIdx == 14) bVal = 13.0;
                else bVal = 5.0;
                float bayerShift = ((bVal + 0.5) / 16.0) - 0.5;

                float cellBevel = smoothstep(0.0, 0.16, cellFrac.x) * (1.0 - smoothstep(0.84, 1.0, cellFrac.x))
                                * smoothstep(0.0, 0.16, cellFrac.y) * (1.0 - smoothstep(0.84, 1.0, cellFrac.y));
                float gridGap = mix(1.0, 0.84 + 0.16 * cellBevel, smoothstep(0.18, 0.85, rpScale));

                vec3 retroOut = cellRgb;
                float cellLuma = dot(cellRgb, vec3(0.2126, 0.7152, 0.0722));
                if (rpPal == 0) {
                    // Palette 0: Original Photo Color with 6-level / 4-level Ordered Bayer Quantization
                    float levels = mix(12.0, 3.5, rpDither);
                    vec3 dithered = clamp(cellRgb + vec3(bayerShift * (0.85 / levels) * (0.35 + 0.65 * rpDither)), vec3(0.0), vec3(1.0));
                    retroOut = floor(dithered * levels + 0.5) / levels;
                } else if (rpPal == 1) {
                    // Palette 1: DMG-01 Game Boy 4-Shade Olive LCD
                    float gbTone = clamp(cellLuma + bayerShift * (0.24 + 0.22 * rpDither), 0.0, 1.0);
                    float qIdx = floor(clamp(gbTone * 3.99, 0.0, 3.0));
                    vec3 gb0 = vec3(0.059, 0.220, 0.059);
                    vec3 gb1 = vec3(0.188, 0.384, 0.188);
                    vec3 gb2 = vec3(0.545, 0.675, 0.059);
                    vec3 gb3 = vec3(0.608, 0.737, 0.059);
                    retroOut = (qIdx < 0.5) ? gb0 : ((qIdx < 1.5) ? gb1 : ((qIdx < 2.5) ? gb2 : gb3));
                } else if (rpPal == 2) {
                    // Palette 2: Crisp 1-Bit Macintosh / Atkinson-Bayer Monochrome Ink & Warm Ivory
                    float contrastTone = clamp((cellLuma - 0.48) * mix(1.15, 2.15, rpDither) + 0.50, 0.0, 1.0);
                    float bit = step(0.50, contrastTone + bayerShift * (0.42 + 0.48 * rpDither));
                    retroOut = mix(vec3(0.075, 0.078, 0.090), vec3(0.955, 0.942, 0.905), bit);
                } else if (rpPal == 3) {
                    // Palette 3: Y2K Cyber 4-Color Neon Dither (Deep Indigo -> Electric Cyan -> Hot Pink -> Ice White)
                    float cyTone = clamp(cellLuma + bayerShift * (0.26 + 0.24 * rpDither), 0.0, 1.0);
                    float qIdx = floor(clamp(cyTone * 3.99, 0.0, 3.0));
                    vec3 cy0 = vec3(0.075, 0.045, 0.205);
                    vec3 cy1 = vec3(0.080, 0.560, 0.880);
                    vec3 cy2 = vec3(0.960, 0.240, 0.720);
                    vec3 cy3 = vec3(0.930, 0.985, 1.000);
                    retroOut = (qIdx < 0.5) ? cy0 : ((qIdx < 1.5) ? cy1 : ((qIdx < 2.5) ? cy2 : cy3));
                } else {
                    // Palette 4: Amber Phosphor CRT Terminal 4-Shade Dither
                    float amTone = clamp(cellLuma + bayerShift * (0.25 + 0.22 * rpDither), 0.0, 1.0);
                    float qIdx = floor(clamp(amTone * 3.99, 0.0, 3.0));
                    vec3 am0 = vec3(0.075, 0.032, 0.008);
                    vec3 am1 = vec3(0.420, 0.175, 0.020);
                    vec3 am2 = vec3(0.865, 0.465, 0.055);
                    vec3 am3 = vec3(1.000, 0.785, 0.265);
                    retroOut = (qIdx < 0.5) ? am0 : ((qIdx < 1.5) ? am1 : ((qIdx < 2.5) ? am2 : am3));
                }
                retroOut *= gridGap;
                combined = clamp(mix(combined, retroOut, rpAmt), vec3(0.0), vec3(1.0));
            }

            // 5.0e3 CRT Monitor RGB Phosphor Grille & Scanlines («ЭЛТ / CRT», strictly gated: uCrtMonitor.x > 0.002)
            // Upright Trinitron / Shadow Mask RGB subpixel triads, Gaussian horizontal scanline beam & phosphor halation.
            if (uCrtMonitor.x > 0.002) {
                float crtAmt = clamp(uCrtMonitor.x, 0.0, 1.0);
                float crtPitchNorm = clamp(uCrtMonitor.y, 0.0, 1.0);
                float crtGlowAmt = clamp(uCrtMonitor.z, 0.0, 1.0);
                int crtStyle = int(floor(uCrtMonitor.w + 0.5));

                float pitchPx = max(2.2, mix(2.6, 7.8, crtPitchNorm) * max(0.85, frameResScale));
                vec2 crtCoord = (uprightUv * effFrameRes) / pitchPx;

                // Subtle phosphor RGB beam horizontal convergence offset
                float beamShift = frameNormTexel.x * (0.85 + 1.15 * crtPitchNorm) * crtAmt;
                vec3 sBaseCrt = texture(uBaseTexture, clampedUv).rgb;
                float rConv = clamp(combined.r + (texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + vec2(beamShift, 0.0))).r - sBaseCrt.r) * 0.68, 0.0, 1.0);
                float bConv = clamp(combined.b + (texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - vec2(beamShift, 0.0))).b - sBaseCrt.b) * 0.68, 0.0, 1.0);
                vec3 tubeSrc = vec3(rConv, combined.g, bConv);

                // Horizontal cathode scanline beam (brighter highlights widen the electron beam naturally)
                float localLum = dot(tubeSrc, vec3(0.2126, 0.7152, 0.0722));
                float scanWave = 0.5 + 0.5 * cos(crtCoord.y * 6.2831853);
                float beamWidth = mix(0.32, 0.78, localLum);
                float scanBeam = mix(0.60 + 0.40 * smoothstep(0.0, beamWidth, scanWave), 1.0, 0.26 * localLum);

                // RGB Phosphor triad mask: 0 = Trinitron vertical aperture grille, 1 = Staggered shadow mask, 2 = 90s curved slot mask
                float rowStagger = (crtStyle == 1) ? (mod(floor(crtCoord.y), 2.0) * 0.5) : 0.0;
                float phaseX = fract(crtCoord.x + rowStagger) * 3.0;
                vec3 triadMask = vec3(
                    0.58 + 0.66 * exp(-pow(phaseX - 0.5, 2.0) / 0.42),
                    0.58 + 0.66 * exp(-pow(phaseX - 1.5, 2.0) / 0.42),
                    0.58 + 0.66 * exp(-pow(phaseX - 2.5, 2.0) / 0.42)
                );
                if (crtStyle >= 1) {
                    float slotGap = 0.86 + 0.14 * sin(crtCoord.y * 3.1415926);
                    triadMask *= slotGap;
                }

                // Subtle 9300K CRT glass tint & corner curvature vignette in style 2
                vec3 glassTint = (crtStyle == 2) ? vec3(0.95, 1.01, 1.06) : vec3(0.98, 1.01, 1.03);
                float tubeVig = (crtStyle == 2) ? (1.0 - 0.24 * smoothstep(0.36, 0.76, uprightRadialDist)) : 1.0;

                vec3 crtPhosphor = tubeSrc * mix(vec3(1.0), triadMask, 0.62) * scanBeam * glassTint * tubeVig;
                // Add real pre-convolved Bloom phosphor halation so bright areas glow across adjacent triads
                vec3 phosphorHalo = (bloomNear * 0.65 + bloomMid * 0.55) * glassTint * (0.22 + 0.58 * crtGlowAmt);
                vec3 crtLit = 1.0 - (1.0 - clamp(crtPhosphor * 1.08, vec3(0.0), vec3(1.0))) * (1.0 - clamp(phosphorHalo, vec3(0.0), vec3(0.75)));
                combined = clamp(mix(combined, crtLit, crtAmt), vec3(0.0), vec3(1.0));
            }

            // 5.0e4 Y2K Early-2000s Digital Camera TFT LCD Matrix («ЖК Y2K», strictly gated: uY2kLcd.x > 0.002)
            // Upright TFT subpixel grid, subtle 6-bit panel quantization & off-angle cold CCFL backlight glare.
            if (uY2kLcd.x > 0.002) {
                float lcdAmt = clamp(uY2kLcd.x, 0.0, 1.0);
                float lcdScale = clamp(uY2kLcd.y, 0.0, 1.0);
                float lcdGlare = clamp(uY2kLcd.z, 0.0, 1.0);
                int lcdStyle = int(floor(uY2kLcd.w + 0.5));

                float lcdPitch = max(2.0, mix(2.4, 7.2, lcdScale) * max(0.85, frameResScale));
                vec2 lcdGrid = floor((uprightUv * effFrameRes) / lcdPitch);
                vec2 lcdFrac = fract((uprightUv * effFrameRes) / lcdPitch);
                vec2 lcdCenterUv = clamp(((lcdGrid + vec2(0.5)) * lcdPitch) / max(effFrameRes, vec2(1.0)), vec2(0.001), vec2(0.999));

                vec3 sBaseLcd = texture(uBaseTexture, clampedUv).rgb;
                vec3 sCellLcd = texture(uBaseTexture, uprightToSafeSourceUv(lcdCenterUv)).rgb;
                vec3 cellColor = clamp(combined + (sCellLcd - sBaseLcd) * 0.45, vec3(0.0), vec3(1.0));

                // Early 2003 1.5-inch TFT 6-bit tonal step quantization
                float qSteps = mix(36.0, 18.0, lcdGlare);
                cellColor = mix(cellColor, floor(cellColor * qSteps + 0.5) / qSteps, 0.45);

                // Crisp RGB vertical subpixel stripes + dark inter-pixel black matrix border
                float subX = lcdFrac.x * 3.0;
                vec3 subStripe = vec3(
                    0.66 + 0.54 * smoothstep(0.05, 0.25, subX) * (1.0 - smoothstep(0.75, 0.98, subX)),
                    0.66 + 0.54 * smoothstep(1.05, 1.25, subX) * (1.0 - smoothstep(1.75, 1.98, subX)),
                    0.66 + 0.54 * smoothstep(2.05, 2.25, subX) * (1.0 - smoothstep(2.75, 2.98, subX))
                );
                float cellBorder = smoothstep(0.0, 0.14, lcdFrac.x) * (1.0 - smoothstep(0.88, 1.0, lcdFrac.x))
                                 * smoothstep(0.0, 0.16, lcdFrac.y) * (1.0 - smoothstep(0.86, 1.0, lcdFrac.y));
                float matrixMesh = mix(0.78, 1.04, cellBorder);

                // CCFL cold backlight shadow lift & diagonal viewing-angle polarizer sheen
                vec3 backlightHue = (lcdStyle == 1) ? vec3(0.88, 0.97, 0.92)
                                  : ((lcdStyle == 2) ? vec3(0.84, 0.90, 1.06) : vec3(0.90, 0.96, 1.04));
                float angleSheen = clamp((1.0 - uprightUv.y) * 0.55 + uprightUv.x * 0.45, 0.0, 1.0);
                float cellLuma = dot(cellColor, vec3(0.2126, 0.7152, 0.0722));
                float shadowLift = (1.0 - smoothstep(0.0, 0.65, cellLuma)) * (0.04 + 0.14 * lcdGlare);

                vec3 lcdPanel = cellColor * mix(vec3(1.0), subStripe, 0.58) * matrixMesh * mix(vec3(1.0), backlightHue, 0.35 + 0.35 * lcdGlare);
                lcdPanel += backlightHue * (shadowLift * (0.65 + 0.55 * angleSheen));
                combined = clamp(mix(combined, lcdPanel, lcdAmt), vec3(0.0), vec3(1.0));
            }


            // 5.0f Extended Darkroom & Graphic Print Processes (Strictly gated: zero cost when uLabPrintExtra.xyz == 0)
            // (1) Physically-Based 3-Ink Soy Risograph Stencil Print (2-3 ink drums + mechanical misregistration + porous paper tooth)
            // (2) Sabattier Darkroom Solarization (partial upper-midtone reversal + silver Mackie-line edge sheen)
            // (3) Platinum-Palladium / Baryta Fine-Art Paper (extended velvety scale + ivory cotton fiber)
            if (uLabPrintExtra.x > 0.002 || uLabPrintExtra.y > 0.002 || uLabPrintExtra.z > 0.002) {
                float risoAmt = clamp(uLabPrintExtra.x, 0.0, 1.0);
                if (risoAmt > 0.002) {
                    float risoGrainNorm = clamp(uAnalogPrint.z, 0.0, 1.0);
                    float risoShiftNorm = clamp(uAnalogPrint.w, 0.0, 1.0);
                    int risoPal = int(floor(uLabPrintExtra.w + 0.5));

                    // Bold 2-drum mechanical misregistration: opposite diagonal plate offsets so ink shift reads clearly
                    float shiftMag = mix(0.0014, 0.0115, risoShiftNorm) * (0.50 + 0.50 * risoAmt);
                    vec2 deltaA = vec2(shiftMag, -shiftMag * 0.68);
                    vec2 deltaB = vec2(-shiftMag * 0.94, shiftMag * 0.78);

                    vec3 sBase = texture(uBaseTexture, clampedUv).rgb;
                    vec3 plateA = clamp(combined + (texture(uBaseTexture, uprightToTightSourceUv(uprightUv + deltaA)).rgb - sBase), vec3(0.0), vec3(1.0));
                    vec3 plateB = clamp(combined + (texture(uBaseTexture, uprightToTightSourceUv(uprightUv + deltaB)).rgb - sBase), vec3(0.0), vec3(1.0));

                    float lumA = dot(plateA, vec3(0.299, 0.587, 0.114));
                    float lumB = dot(plateB, vec3(0.299, 0.587, 0.114));

                    // Expressive 2-ink vibrant soy Risograph pairs (overprinting via Multiply creates rich 3rd shadow hue)
                    vec3 paperStock = vec3(0.980, 0.964, 0.926);
                    vec3 inkA = vec3(1.00, 0.14, 0.50); // Fluorescent Pink
                    vec3 inkB = vec3(0.00, 0.62, 0.74); // Vivid Teal / Turquoise
                    float covA = 0.0;
                    float covB = 0.0;

                    if (risoPal == 1) {
                        // Pair 1: Bright Fluorescent Orange + Deep Federal Indigo
                        paperStock = vec3(0.982, 0.964, 0.918);
                        inkA = vec3(1.00, 0.36, 0.06); // Fluo Orange
                        inkB = vec3(0.07, 0.17, 0.58); // Deep Indigo
                        float warmPull = clamp(0.55 * (1.0 - lumA) + max(0.0, plateA.r - plateA.b * 0.75) * 0.95 + 0.25 * smoothstep(0.18, 0.78, plateA.r), 0.0, 1.0);
                        float deepPull = clamp((1.0 - lumB) * 1.12 + max(0.0, plateB.b - plateB.r * 0.55) * 0.60, 0.0, 1.0);
                        covA = smoothstep(0.16, 0.80, warmPull);
                        covB = smoothstep(0.22, 0.88, deepPull);
                    } else if (risoPal == 2) {
                        // Pair 2: Bright Vermilion Red + Vivid Kelly Green
                        paperStock = vec3(0.978, 0.962, 0.920);
                        inkA = vec3(0.96, 0.13, 0.16); // Bright Red
                        inkB = vec3(0.05, 0.62, 0.30); // Kelly Green
                        float redPull = clamp(0.52 * (1.0 - lumA) + max(0.0, plateA.r - plateA.g * 0.68) * 1.10, 0.0, 1.0);
                        float grnPull = clamp((1.0 - lumB) * 1.05 + max(0.0, plateB.g * 0.75 + plateB.b * 0.35 - plateB.r * 0.60) * 0.95, 0.0, 1.0);
                        covA = smoothstep(0.15, 0.82, redPull);
                        covB = smoothstep(0.20, 0.88, grnPull);
                    } else {
                        // Pair 0 (Default): Fluorescent Pink + Vibrant Turquoise / Teal (Multiply overprint = Deep Violet-Indigo)
                        float pinkPull = clamp(0.56 * (1.0 - lumA) + max(0.0, plateA.r - plateA.g * 0.55) * 0.95 + 0.20 * (1.0 - plateA.g), 0.0, 1.0);
                        float tealPull = clamp((1.0 - lumB) * 1.08 + max(0.0, plateB.g * 0.55 + plateB.b * 0.65 - plateB.r * 0.70) * 0.95, 0.0, 1.0);
                        covA = smoothstep(0.14, 0.80, pinkPull);
                        covB = smoothstep(0.20, 0.88, tealPull);
                    }

                    // Gritty rice-bran ink drum grain + micro-stencil dot + uncoated paper fiber
                    float grainPitch = mix(1.00, 3.25, risoGrainNorm) * max(0.85, frameResScale);
                    vec2 risoPx = (uprightUv * effFrameRes) / grainPitch;
                    float stippleA = organicGrainCluster(risoPx, uSeed + 17.3);
                    float stippleB = organicGrainCluster(risoPx * 1.18 + vec2(13.7, 7.1), uSeed + 41.9);
                    float fineDot  = hash12(floor(risoPx * 1.35) + vec2(uSeed * 0.43, 29.1));
                    float paperFiber = (organicGrainCluster(vec2(risoPx.x * 0.58, risoPx.y * 1.24), uSeed + 73.1) - 0.5) * 0.075
                                     + (organicGrainCluster(risoPx * 2.2, uSeed + 97.4) - 0.5) * 0.055;
                    float toothAmt = mix(0.22, 0.58, risoGrainNorm);

                    // Ink density breaks into crisp stochastic grain across midtones and edges
                    float grainModA = mix(stippleA, fineDot, 0.35) - 0.5;
                    float grainModB = mix(stippleB, fineDot, 0.35) - 0.5;
                    covA = clamp(covA + grainModA * toothAmt * smoothstep(0.03, 0.24, covA), 0.0, 1.0);
                    covB = clamp(covB + grainModB * toothAmt * smoothstep(0.03, 0.24, covB), 0.0, 1.0);

                    // Subtractive soy-ink overprinting (Multiply over uncoated stock with vivid ink opacity)
                    vec3 risoPrint = paperStock + vec3(paperFiber * (0.55 + 0.65 * risoGrainNorm));
                    risoPrint *= mix(vec3(1.0), inkA, covA * 0.94);
                    risoPrint *= mix(vec3(1.0), inkB, covB * 0.95);
                    // Subtle matte paper black floor (uncoated soy print feels tactile, never harsh digital 0.0)
                    risoPrint = max(risoPrint, vec3(0.044, 0.036, 0.056) * (0.78 + 0.22 * stippleB));
                    combined = clamp(mix(combined, risoPrint, risoAmt), vec3(0.0), vec3(1.0));
                }

                float sabAmt = clamp(uLabPrintExtra.y, 0.0, 1.0);
                if (sabAmt > 0.002) {
                    // Authentic Sabattier darkroom secondary flash exposure:
                    // Smooth partial inversion above the midtone knee + luminous silver Mackie-line contour
                    float sabLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                    float foldCurve = 1.0 - abs(2.0 * clamp(sabLuma * 1.08, 0.0, 1.0) - 1.0);
                    // Preserve velvety dark blacks below 0.18 while creating smooth silver fold in upper mids/highs
                    float foldMask = smoothstep(0.18, 0.62, sabLuma);
                    float solarLuma = mix(sabLuma, mix(foldCurve * 0.92 + 0.06, 1.0 - sabLuma * 0.78, 0.28), foldMask);

                    // High-contrast Mackie-line silver boundary edge
                    float mackieGrad = (abs(dFdx(sabLuma)) + abs(dFdy(sabLuma))) * 14.0;
                    float mackieLine = smoothstep(0.04, 0.34, mackieGrad) * smoothstep(0.10, 0.58, sabLuma) * (1.0 - 0.35 * smoothstep(0.85, 1.0, sabLuma));

                    vec3 chromaDir = combined / max(sabLuma, 0.015);
                    vec3 pewterNeutral = vec3(0.94, 0.96, 1.01);
                    vec3 solarColor = mix(chromaDir * solarLuma, vec3(solarLuma) * pewterNeutral, 0.58 * sabAmt);
                    solarColor += vec3(0.92, 0.96, 1.02) * (mackieLine * 0.24 * sabAmt);
                    combined = clamp(mix(combined, solarColor, sabAmt * 0.88), vec3(0.0), vec3(1.0));
                }

                float platAmt = clamp(uLabPrintExtra.z, 0.0, 1.0);
                if (platAmt > 0.002) {
                    // Platinum-Palladium / Baryta fine-art cotton paper print:
                    // Extended silky midtone scale, warm ivory cotton highlights, selenium-brown deep shadows
                    float pLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                    float extLuma = pow(clamp(pLuma, 0.0, 1.0), mix(1.0, 0.93, platAmt));
                    extLuma = mix(extLuma, extLuma * extLuma * (3.0 - 2.0 * extLuma), 0.18 * platAmt);

                    // Noble restrained chroma patina (retains delicate color harmony while feeling hand-coated)
                    vec3 platBase = mix(combined, vec3(extLuma), platAmt * 0.42);
                    vec3 warmPaperHi = vec3(1.018, 0.992, 0.948);
                    vec3 seleniumSh  = vec3(0.975, 0.935, 0.905);
                    vec3 barytaTint = mix(seleniumSh, warmPaperHi, smoothstep(0.12, 0.86, extLuma));
                    platBase *= mix(vec3(1.0), barytaTint, platAmt * 0.85);

                    // Subtle matte cotton rag paper fiber weave (resolution-independent)
                    vec2 ragCoord = (uprightUv * effFrameRes) / max(1.2, 2.35 * frameResScale);
                    float ragFiber = (organicGrainCluster(vec2(ragCoord.x * 1.15, ragCoord.y * 0.72), uSeed + 31.7) - 0.5) * 0.055
                                   + (organicGrainCluster(vec2(ragCoord.x * 0.68, ragCoord.y * 1.22), uSeed + 67.3) - 0.5) * 0.045;
                    float ragEnv = smoothstep(0.04, 0.25, pLuma) * (1.0 - 0.30 * smoothstep(0.84, 1.0, pLuma));
                    // Gentle velvet paper black floor (no clipped digital ink)
                    platBase = mix(platBase, vec3(0.032, 0.026, 0.022) + platBase * 0.955, platAmt * 0.55);
                    combined = clamp(platBase + vec3(ragFiber * platAmt * ragEnv), vec3(0.0), vec3(1.0));
                }
            }

            // 5.0g Zine / Xerox Copy (Strictly gated: uAnalogPrint.x > 0.002; zero cost otherwise)
            // High-contrast analog photocopy with gritty toner, 4x4 ordered Bayer + stochastic stipple dithering in midtones,
            // subtle fuser density micro-variation, and raw newsprint paper fiber/dust.
            if (uAnalogPrint.x > 0.002) {
                float zineAmt = clamp(uAnalogPrint.x, 0.0, 1.0);
                float zineScale = clamp(uAnalogPrint.z, 0.0, 1.0);
                float zineContrast = clamp(uAnalogPrint.w, 0.0, 1.0);

                float zLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                // Xerox high-contrast exposure transfer curve (steep midtone knee, crushed toner blacks, bright paper highs)
                float contrastPow = mix(1.35, 2.55, zineContrast);
                float xeroxTone = clamp((zLuma - 0.48) * contrastPow + 0.50, 0.0, 1.0);
                xeroxTone = smoothstep(0.03, 0.97, xeroxTone);

                // Resolution-normalized 4x4 ordered Bayer matrix + organic stochastic stipple micro-dithering
                float ditherPitch = max(1.0, mix(1.10, 3.40, zineScale) * max(0.85, frameResScale));
                vec2 ditherPx = floor((uprightUv * effFrameRes) / ditherPitch);
                int bx = int(mod(ditherPx.x, 4.0));
                int by = int(mod(ditherPx.y, 4.0));
                int bIdx = (by * 4) + bx;
                float bayerVal = 0.0;
                if (bIdx == 0) bayerVal = 0.0;
                else if (bIdx == 1) bayerVal = 8.0;
                else if (bIdx == 2) bayerVal = 2.0;
                else if (bIdx == 3) bayerVal = 10.0;
                else if (bIdx == 4) bayerVal = 12.0;
                else if (bIdx == 5) bayerVal = 4.0;
                else if (bIdx == 6) bayerVal = 14.0;
                else if (bIdx == 7) bayerVal = 6.0;
                else if (bIdx == 8) bayerVal = 3.0;
                else if (bIdx == 9) bayerVal = 11.0;
                else if (bIdx == 10) bayerVal = 1.0;
                else if (bIdx == 11) bayerVal = 9.0;
                else if (bIdx == 12) bayerVal = 15.0;
                else if (bIdx == 13) bayerVal = 7.0;
                else if (bIdx == 14) bayerVal = 13.0;
                else bayerVal = 5.0;
                float bayerNorm = (bayerVal + 0.5) / 16.0;

                float stippleNoise = organicGrainCluster(ditherPx * 0.92 + vec2(4.1, 8.7), uSeed + 123.4);
                float tonerClump = organicGrainCluster(ditherPx * 1.85 + vec2(17.3, 2.9), uSeed + 149.7);
                float ditherThreshold = mix(bayerNorm, stippleNoise, 0.38);

                // Smooth micro-dither transition in midtones (preserves photocopy tonal legibility without harsh aliasing)
                float ditherSharp = mix(0.24, 0.09, zineContrast);
                float ditheredInk = smoothstep(ditherThreshold - ditherSharp, ditherThreshold + ditherSharp, xeroxTone);
                float midDitherEnv = smoothstep(0.04, 0.24, xeroxTone) * (1.0 - smoothstep(0.76, 0.96, xeroxTone));
                float photocopyTone = mix(xeroxTone, ditheredInk, 0.42 + 0.46 * midDitherEnv);

                // Gritty dry toner grain & subtle horizontal fuser roller density micro-variation
                float fuserWave = (organicGrainCluster(vec2(uprightUv.x * 3.0, uprightUv.y * 28.0), uSeed + 171.2) - 0.5) * 0.045;
                photocopyTone = clamp(photocopyTone + (tonerClump - 0.5) * (0.14 + 0.14 * zineScale) + fuserWave, 0.0, 1.0);

                // Recycled uncoated newsprint paper + dark charcoal toner + sparse dust flecks
                vec2 newsCoord = (uprightUv * effFrameRes) / max(1.15, 2.15 * frameResScale);
                float newsFiber = (organicGrainCluster(vec2(newsCoord.x * 1.25, newsCoord.y * 0.70), uSeed + 193.5) - 0.5) * 0.055;
                float dustHash = hash12(floor(newsCoord * 0.85) + vec2(uSeed * 0.37, 19.3));
                float darkSpeck = smoothstep(0.991, 0.9985, dustHash) * (0.45 + 0.45 * zineScale);
                float paperPinhole = smoothstep(0.993, 0.999, hash12(floor(newsCoord * 0.72) + vec2(53.1, uSeed * 0.51))) * (1.0 - photocopyTone) * 0.55;

                vec3 zineColor = vec3(0.0);
                int zMode = int(floor(uAnalogPrintModes.x + 0.5));
                if (zMode == 1) {
                    // Mode 1: «Только текстура» — preserves original photo colors while imposing Xerox toner grain, Bayer/stipple dithering & newsprint dust
                    float safeOrigLuma = max(zLuma, 0.035);
                    vec3 origChroma = combined / safeOrigLuma;
                    // Blend soft luminance modulation from photocopyTone so original colors remain rich and never clip harshly
                    float texTargetLuma = mix(zLuma, photocopyTone, 0.72);
                    vec3 coloredToner = clamp(origChroma * texTargetLuma, vec3(0.0), vec3(1.0));
                    // Subtle warm paper tint in bright highlights & gritty dry toner tooth in shadows
                    coloredToner = mix(coloredToner, coloredToner * vec3(1.01, 0.995, 0.965) + vec3(newsFiber * 0.85), smoothstep(0.35, 0.95, texTargetLuma));
                    coloredToner = clamp(coloredToner + vec3((tonerClump - 0.5) * 0.045), vec3(0.0), vec3(1.0));
                    coloredToner = mix(coloredToner, coloredToner * 0.25, darkSpeck * 0.55);
                    coloredToner = mix(coloredToner, mix(coloredToner, vec3(0.95, 0.93, 0.89), 0.70), paperPinhole * 0.65);
                    zineColor = coloredToner;
                } else {
                    vec3 tonerDark = vec3(0.078, 0.076, 0.084);
                    vec3 tonerMid  = vec3(0.46, 0.45, 0.44);
                    vec3 paperLite = vec3(0.924, 0.906, 0.864);
                    bool useThreeStop = false;

                    if (zMode == 2) {
                        // Mode 2: Cobalt Blue Toner on Warm Cream Zine Stock
                        tonerDark = vec3(0.045, 0.125, 0.465);
                        tonerMid  = vec3(0.145, 0.345, 0.785);
                        paperLite = vec3(0.966, 0.936, 0.852);
                        useThreeStop = true;
                    } else if (zMode == 3) {
                        // Mode 3: Fluorescent Pink / Magenta Zine Copy
                        tonerDark = vec3(0.480, 0.035, 0.265);
                        tonerMid  = vec3(0.950, 0.140, 0.540);
                        paperLite = vec3(0.984, 0.942, 0.916);
                        useThreeStop = true;
                    } else if (zMode == 4) {
                        // Mode 4: Acid Green / Emerald Underground Zine
                        tonerDark = vec3(0.040, 0.265, 0.125);
                        tonerMid  = vec3(0.185, 0.780, 0.275);
                        paperLite = vec3(0.938, 0.972, 0.862);
                        useThreeStop = true;
                    } else if (zMode == 5) {
                        // Mode 5: Warm Ochre / Archival Sepia Zine
                        tonerDark = vec3(0.225, 0.110, 0.048);
                        tonerMid  = vec3(0.685, 0.415, 0.165);
                        paperLite = vec3(0.956, 0.896, 0.778);
                        useThreeStop = true;
                    }

                    vec3 tonerInk = tonerDark + vec3((tonerClump - 0.5) * 0.034);
                    vec3 stockPaper = paperLite + vec3(newsFiber);
                    if (useThreeStop) {
                        float lowT = smoothstep(0.0, 0.52, photocopyTone);
                        float hiT  = smoothstep(0.42, 1.0, photocopyTone);
                        zineColor = mix(mix(tonerInk, tonerMid, lowT), stockPaper, hiT);
                    } else {
                        zineColor = mix(tonerInk, stockPaper, photocopyTone);
                    }
                    zineColor = mix(zineColor, tonerInk * 0.82, darkSpeck * 0.65);
                    zineColor = mix(zineColor, stockPaper, paperPinhole);
                }
                combined = clamp(mix(combined, zineColor, zineAmt), vec3(0.0), vec3(1.0));
            }

            // 5.0h Cyanotype & Warm Litho Analog Contact Print (Strictly gated: uAnalogPrint.y > 0.002; zero cost otherwise)
            // Mode 0: Noble Prussian-Blue Cyanotype (1842 iron-salt contact print with velvety deep indigo shadows & creamy paper highs)
            // Mode 1: Warm Olive-Sepia Lithograph / Infectious Lith Print (resinous umber-olive shadows, warm ochre mids, ivory stone highlights)
            if (uAnalogPrint.y > 0.002) {
                float lithoAmt = clamp(uAnalogPrint.y, 0.0, 1.0);
                float paperGrain = clamp(uAnalogPrint.z, 0.0, 1.0);
                float shadowDepth = clamp(uAnalogPrint.w, 0.0, 1.0);
                int lithoMode = int(floor(uAnalogPrintModes.y + 0.5));

                // 3-octave hand-coated cotton watercolor paper / lithographic stone texture
                float fiberPitch = max(1.05, mix(1.25, 3.60, paperGrain) * max(0.85, frameResScale));
                vec2 cotPx = (uprightUv * effFrameRes) / fiberPitch;
                float hCoarse = organicGrainCluster(cotPx * 0.44, uSeed + 211.3);
                float hWeave = 0.5 * organicGrainCluster(vec2(cotPx.x * 1.22, cotPx.y * 0.74), uSeed + 229.7)
                             + 0.5 * organicGrainCluster(vec2(cotPx.x * 0.72, cotPx.y * 1.24), uSeed + 241.1);
                float hFine = organicGrainCluster(cotPx * 2.25 + vec2(6.3, 9.1), uSeed + 263.9);
                float paperHeight = clamp(hCoarse * 0.44 + hWeave * 0.36 + hFine * 0.20, 0.0, 1.0);

                // Subtle directional paper grain relief
                float hRight = organicGrainCluster((cotPx + vec2(0.85, 0.0)) * 0.44, uSeed + 211.3) * 0.55
                             + organicGrainCluster((cotPx + vec2(0.85, 0.0)) * 1.12, uSeed + 229.7) * 0.45;
                float hDown  = organicGrainCluster((cotPx + vec2(0.0, 0.85)) * 0.44, uSeed + 211.3) * 0.55
                             + organicGrainCluster((cotPx + vec2(0.0, 0.85)) * 1.12, uSeed + 229.7) * 0.45;
                float reliefShade = clamp((paperHeight - hRight) * 0.65 + (paperHeight - hDown) * 0.65, -0.32, 0.32);

                // Authentic orthochromatic / UV-sensitive contact print luminance (warm tones render deeper & richer like real UV exposure)
                float uvLuma = dot(combined, vec3(0.24, 0.56, 0.20));
                float gammaDrive = mix(0.86, 1.42, shadowDepth);
                float contactTone = pow(clamp(uvLuma, 0.0, 1.0), gammaDrive);
                // Velvety contact-print S-curve with deep shadow shoulder & creamy paper toe
                contactTone = mix(contactTone, contactTone * contactTone * (3.0 - 2.0 * contactTone), 0.36 + 0.30 * shadowDepth);

                // Pigment pools deeper into cotton valleys (hand-sensitized emulsion texture)
                float valleyPool = (0.5 - paperHeight) * (0.12 + 0.22 * paperGrain) * (1.0 - smoothstep(0.18, 0.88, contactTone));
                float tVal = clamp(contactTone - valleyPool, 0.0, 1.0);

                // Subtle hand-brushed sensitizer edge vignette (organic darkroom brush falloff near outer corners)
                float brushEdge = smoothstep(0.46, 0.86, uprightRadialDist) * (0.04 + 0.06 * shadowDepth);
                tVal = clamp(tVal - brushEdge * (0.45 + 0.55 * (1.0 - paperHeight)), 0.0, 1.0);

                vec3 printColor = vec3(0.0);
                if (lithoMode == 1) {
                    // Mode 1: Warm Olive-Umber Lithograph / Infectious Lith Print
                    vec3 cDeep = vec3(0.062, 0.052, 0.032); // Resinous olive-umber velvet black
                    vec3 cShad = vec3(0.225, 0.188, 0.118); // Deep olive-bronze shadow
                    vec3 cMid  = vec3(0.585, 0.488, 0.338); // Warm litho ochre-olive midtone
                    vec3 cHigh = vec3(0.964, 0.928, 0.848); // Warm cream cotton highlight
                    // Infectious lith shadow grain grit
                    float lithGrit = (hFine - 0.5) * (0.06 + 0.10 * paperGrain) * (1.0 - smoothstep(0.08, 0.56, tVal));
                    float tLith = clamp(tVal + lithGrit, 0.0, 1.0);
                    vec3 lo = mix(cDeep, cShad, smoothstep(0.00, 0.34, tLith));
                    vec3 md = mix(lo, cMid, smoothstep(0.24, 0.68, tLith));
                    printColor = mix(md, cHigh, smoothstep(0.58, 0.98, tLith));
                } else {
                    // Mode 0 (Default): Noble Prussian Blue Cyanotype (1842 Contact Print)
                    vec3 cDeep = vec3(0.022, 0.078, 0.205); // Velvety deep Prussian indigo shadow
                    vec3 cShad = vec3(0.068, 0.215, 0.465); // Rich Berlin azure blue
                    vec3 cMid  = vec3(0.265, 0.515, 0.725); // Cerulean iron-salt watercolor wash
                    vec3 cHigh = vec3(0.968, 0.946, 0.888); // Warm unexposed cream cotton paper
                    vec3 lo = mix(cDeep, cShad, smoothstep(0.00, 0.36, tVal));
                    vec3 md = mix(lo, cMid, smoothstep(0.26, 0.70, tVal));
                    printColor = mix(md, cHigh, smoothstep(0.60, 0.98, tVal));
                }

                // Tactile cotton paper fiber relief & matte highlight sheen
                float reliefGain = mix(0.032, 0.095, paperGrain) * (0.35 + 0.65 * tVal);
                printColor += vec3(reliefShade * reliefGain);
                combined = clamp(mix(combined, printColor, lithoAmt), vec3(0.0), vec3(1.0));
            }
    """

    // Modular Stage 5.0i–5.0l: Y2K Glossy Editorial & Dreamy Film Optical Suite
    // Strictly gated (> 0.002) with zero runtime cost and 0.0f defaults so all 120 existing presets remain bit-identical.
    private const val COMPOSITE_GRAIN_FRAG_PART_3D = """
            // 5.0i Digicam 2003 Direct CCD Flash & Vertical Charge-Transfer Smear (Strictly gated: uCcdFlash.x/y > 0.002)
            if (uCcdFlash.x > 0.002 || uCcdFlash.y > 0.002) {
                float flashAmt = clamp(uCcdFlash.x, 0.0, 1.0);
                float smearAmt = clamp(uCcdFlash.y, 0.0, 1.0);
                float flashTone = clamp(uCcdFlash.z, -1.0, 1.0);

                // (1) On-axis direct compact-camera strobe falloff + crisp 2003 CCD micro-acutance
                if (flashAmt > 0.002) {
                    float aspect = frameAspect;
                    // Slightly elevated flash tube axis (above lens axis like a 2003 Cyber-shot / IXUS strobe)
                    vec2 fVec = (uprightUv - vec2(0.50, 0.45)) * vec2(max(0.75, aspect * 0.78), 1.0);
                    float fDistSq = dot(fVec, fVec);
                    float centerBeam = exp(-fDistSq * 2.35);
                    float edgeDrop = smoothstep(0.18, 0.88, length(fVec));

                    // Xenon blue-white (-1) <-> crisp neutral (0) <-> warm compact flash (+1)
                    vec3 coolXenon = vec3(0.93, 0.98, 1.08);
                    vec3 warmFlash = vec3(1.07, 0.98, 0.89);
                    vec3 strobeTint = (flashTone < 0.0)
                        ? mix(vec3(1.00, 1.00, 1.02), coolXenon, -flashTone)
                        : mix(vec3(1.00, 1.00, 1.02), warmFlash, flashTone);

                    // Direct strobe punch: luminous center boost + natural inverse-square corner falloff
                    float lumaPre = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                    float skinHighlightProtect = 1.0 - smoothstep(0.74, 0.98, lumaPre) * 0.62;
                    float flashGain = 1.0 + flashAmt * (0.44 * centerBeam * skinHighlightProtect - 0.34 * edgeDrop);

                    // Crisp 2003 CCD local micro-contrast pop on illuminated center subject
                    vec2 fStep = frameNormTexel * 1.45;
                    vec3 cN = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + vec2(0.0, fStep.y))).rgb;
                    vec3 cS = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - vec2(0.0, fStep.y))).rgb;
                    vec3 cE = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + vec2(fStep.x, 0.0))).rgb;
                    vec3 cW = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - vec2(fStep.x, 0.0))).rgb;
                    float sharpDetail = clamp(
                        dot(texture(uBaseTexture, clampedUv).rgb - 0.25 * (cN + cS + cE + cW), vec3(0.2126, 0.7152, 0.0722)),
                        -0.18,
                        0.26
                    );

                    vec3 lit = combined * max(0.45, flashGain) * mix(vec3(1.0), strobeTint, flashAmt * (0.35 + 0.55 * centerBeam));
                    // Subtle glossy flash specular sheen on skin/metal in center cone
                    float specPop = smoothstep(0.48, 0.88, lumaPre) * centerBeam * flashAmt * 0.14;
                    lit += strobeTint * specPop + vec3(sharpDetail * flashAmt * (0.28 + 0.36 * centerBeam));
                    combined = applySoftGamutProtection(lit);
                }

                // (2) Authentic interline-transfer CCD vertical smear columns from extreme specular peaks
                if (smearAmt > 0.002) {
                    float dither = (ignNoise((gl_FragCoord.xy + uTileOrigin)) - 0.5) * 0.72;
                    vec3 smearAccum = vec3(0.0);
                    float maxSpan = mix(65.0, 240.0, smearAmt);
                    vec2 flankX = vec2(frameNormTexel.x * 3.8, 0.0);

                    for (int k = 1; k <= 12; k++) {
                        float t = clamp((float(k) + dither) / 12.0, 0.02, 1.0);
                        float dy = frameNormTexel.y * maxSpan * pow(t, 1.42);
                        float falloff = exp(-t * 2.15) * (1.0 - smoothstep(0.76, 1.0, t));

                        // Sample above and below along exact upright sensor column
                        vec2 posUpFrame = vec2(uprightUv.x, uprightUv.y - dy);
                        vec2 uvUp = uprightToSourceUv(posUpFrame);
                        if (posUpFrame.y > 0.002 && posUpFrame.y < 0.998 && uvUp.x > 0.002 && uvUp.x < 0.998 && uvUp.y > 0.002 && uvUp.y < 0.998) {
                            vec3 sU = texture(uBaseTexture, uvUp).rgb;
                            float lU = dot(sU, vec3(0.2126, 0.7152, 0.0722));
                            float pkU = max(lU, max(sU.r, max(sU.g, sU.b)) * 0.92);
                            float flU = 0.5 * dot(
                                texture(uBaseTexture, uprightToSafeSourceUv(posUpFrame - flankX)).rgb +
                                texture(uBaseTexture, uprightToSafeSourceUv(posUpFrame + flankX)).rgb,
                                vec3(0.2126, 0.7152, 0.0722)
                            );
                            float colGateU = smoothstep(0.64, 0.92, pkU) * smoothstep(0.02, 0.18, lU - flU * 0.88);
                            vec3 ccdTint = mix(vec3(1.04, 1.02, 1.08), vec3(1.10, 0.88, 1.08), smoothstep(0.25, 0.90, t));
                            smearAccum += mix(sU, vec3(pkU), 0.45) * ccdTint * (colGateU * falloff);
                        }

                        vec2 posDnFrame = vec2(uprightUv.x, uprightUv.y + dy);
                        vec2 uvDn = uprightToSourceUv(posDnFrame);
                        if (posDnFrame.y > 0.002 && posDnFrame.y < 0.998 && uvDn.x > 0.002 && uvDn.x < 0.998 && uvDn.y > 0.002 && uvDn.y < 0.998) {
                            vec3 sD = texture(uBaseTexture, uvDn).rgb;
                            float lD = dot(sD, vec3(0.2126, 0.7152, 0.0722));
                            float pkD = max(lD, max(sD.r, max(sD.g, sD.b)) * 0.92);
                            float flD = 0.5 * dot(
                                texture(uBaseTexture, uprightToSafeSourceUv(posDnFrame - flankX)).rgb +
                                texture(uBaseTexture, uprightToSafeSourceUv(posDnFrame + flankX)).rgb,
                                vec3(0.2126, 0.7152, 0.0722)
                            );
                            float colGateD = smoothstep(0.64, 0.92, pkD) * smoothstep(0.02, 0.18, lD - flD * 0.88);
                            vec3 ccdTint = mix(vec3(1.04, 1.02, 1.08), vec3(0.88, 1.04, 1.12), smoothstep(0.25, 0.90, t));
                            smearAccum += mix(sD, vec3(pkD), 0.45) * ccdTint * (colGateD * falloff);
                        }
                    }

                    if (dot(smearAccum, vec3(1.0)) > 0.0005) {
                        vec3 smearBeam = smearAccum * (smearAmt * 0.62);
                        smearBeam = smearBeam / (vec3(1.0) + smearBeam * 0.52);
                        vec3 smearScreen = 1.0 - (1.0 - combined) * (1.0 - clamp(smearBeam, vec3(0.0), vec3(0.88)));
                        combined = applySoftGamutProtection(mix(combined, smearScreen, 0.94));
                    }
                }
            }

            // 5.0j Silk Net Diffusion 2.0 («Шёлковый фильтр», strictly gated: uSilkNet.x/y > 0.002)
            // Authentic 80s-90s cinema stocking net filter: creamy portrait highlight wrap, supple darkroom
            // shadow velvet lift, eye-detail preservation, and silky 0°/90° (+45° micro-mesh) woven diffraction.
            if (uSilkNet.x > 0.002 || uSilkNet.y > 0.002) {
                float veilAmt = clamp(uSilkNet.x, 0.0, 1.0);
                float gridAmt = clamp(uSilkNet.y, 0.0, 1.0);
                float silkWarm = clamp(uSilkNet.z, -1.0, 1.0);

                // Champagne-peach (warm) <-> neutral pearl silk <-> silvery moonlight (cool)
                vec3 coolSilk = vec3(0.89, 0.96, 1.12);
                vec3 warmSilk = vec3(1.13, 0.96, 0.80);
                vec3 silkTint = (silkWarm < 0.0)
                    ? mix(vec3(1.02, 0.99, 0.97), coolSilk, -silkWarm)
                    : mix(vec3(1.02, 0.99, 0.97), warmSilk, silkWarm);

                // Fast local 4-tap silky micro-blur + edge-preserving structure mask (keeps eyes/lashes razor sharp)
                vec2 sStep = frameNormTexel * 2.2;
                vec3 cU = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + vec2(0.0, sStep.y))).rgb;
                vec3 cD = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - vec2(0.0, sStep.y))).rgb;
                vec3 cR = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + vec2(sStep.x, 0.0))).rgb;
                vec3 cL = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - vec2(sStep.x, 0.0))).rgb;
                vec3 localSoft = (cU + cD + cR + cL) * 0.25;

                float l0 = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                float lSoft = dot(localSoft, vec3(0.2126, 0.7152, 0.0722));
                float microEdge = abs(dot(cU - cD, vec3(0.2126, 0.7152, 0.0722)))
                                + abs(dot(cR - cL, vec3(0.2126, 0.7152, 0.0722)));
                // Smooth skin/fabric gets full silk glow; fine high-contrast edges retain crisp acutance
                float skinSmoothMask = 1.0 - smoothstep(0.06, 0.30, microEdge) * 0.72;

                if (veilAmt > 0.002) {
                    // 1) Creamy portrait skin & mid-highlight optical soften (true net-over-lens halation)
                    vec3 silkSoftColor = mix(combined, localSoft, veilAmt * 0.42 * skinSmoothMask);
                    // 2) Multi-scale luminous silk halo (wraps highlights into shadows gracefully)
                    vec3 pyramidSilk = (bloomNear * 0.50 + bloomMid * 0.34 + bloomWide * 0.16) * silkTint;
                    float hlWrap = smoothstep(0.10, 0.72, l0);
                    vec3 veilLight = pyramidSilk * (veilAmt * (0.48 + 0.58 * hlWrap))
                                   + max(localSoft - vec3(0.28), vec3(0.0)) * silkTint * (veilAmt * 0.26 * skinSmoothMask);
                    vec3 veilScreen = 1.0 - (1.0 - silkSoftColor) * (1.0 - clamp(veilLight, vec3(0.0), vec3(0.84)));

                    // 3) Classic cinema black-stocking velvet shadow lift (adds tactile creamy depth without gray haze)
                    float shadowBand = (1.0 - smoothstep(0.05, 0.48, l0)) * smoothstep(0.008, 0.14, l0);
                    vec3 velvetResult = mix(silkSoftColor, veilScreen, 0.92) + silkTint * (shadowBand * veilAmt * 0.058);

                    // 4) Gentle micro-contrast highlight & eye crispness recovery so portrait never looks blurry
                    float crispDetail = clamp((l0 - lSoft) * 1.35, -0.05, 0.09) * (1.0 - skinSmoothMask);
                    combined = applySoftGamutProtection(velvetResult + vec3(crispDetail * veilAmt));
                }

                // Expressive 0°/90° + subtle 45° silk-stocking thread diffraction (IGN-jittered for silky speed)
                if (gridAmt > 0.002) {
                    float silkIgn = fract(52.9829189 * fract(dot((gl_FragCoord.xy + uTileOrigin), vec2(0.06711056, 0.00583715))));
                    float gReach = mix(0.75, 1.85, gridAmt);
                    vec3 netCross = vec3(0.0);
                    // 3 jittered rings × 4 cardinal directions (12 taps — 40% faster & creamier than 20 unjittered taps)
                    float baseR[3] = float[](5.5, 15.0, 29.0);
                    float ringW[3] = float[](0.44, 0.34, 0.22);
                    for (int i = 0; i < 3; i++) {
                        float stepPx = (baseR[i] + (silkIgn - 0.5) * 4.5) * gReach;
                        vec2 ox = vec2(frameNormTexel.x * stepPx, 0.0);
                        vec2 oy = vec2(0.0, frameNormTexel.y * stepPx);
                        vec3 sx1 = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + ox)).rgb;
                        vec3 sx2 = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - ox)).rgb;
                        vec3 sy1 = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + oy)).rgb;
                        vec3 sy2 = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - oy)).rgb;
                        // Natural trigger from 0.44 luma so portrait highlights, eyes & rim light produce unmistakable silk weave
                        float wx1 = smoothstep(0.44, 0.88, dot(sx1, vec3(0.2126, 0.7152, 0.0722)));
                        float wx2 = smoothstep(0.44, 0.88, dot(sx2, vec3(0.2126, 0.7152, 0.0722)));
                        float wy1 = smoothstep(0.44, 0.88, dot(sy1, vec3(0.2126, 0.7152, 0.0722)));
                        float wy2 = smoothstep(0.44, 0.88, dot(sy2, vec3(0.2126, 0.7152, 0.0722)));
                        netCross += (sx1 * wx1 + sx2 * wx2 + sy1 * wy1 + sy2 * wy2) * (ringW[i] * 0.25);
                    }
                    // Delicate 45° diagonal silk thread cross-shimmer
                    float diagPx = (11.5 + (silkIgn - 0.5) * 3.0) * gReach;
                    vec2 od1 = frameNormTexel * diagPx * 0.7071;
                    vec2 od2 = vec2(-od1.x, od1.y);
                    vec3 d1 = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + od1)).rgb;
                    vec3 d2 = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - od1)).rgb;
                    vec3 d3 = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + od2)).rgb;
                    vec3 d4 = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - od2)).rgb;
                    vec3 diagGlow = (d1 * smoothstep(0.50, 0.90, dot(d1, vec3(0.2126, 0.7152, 0.0722)))
                                   + d2 * smoothstep(0.50, 0.90, dot(d2, vec3(0.2126, 0.7152, 0.0722)))
                                   + d3 * smoothstep(0.50, 0.90, dot(d3, vec3(0.2126, 0.7152, 0.0722)))
                                   + d4 * smoothstep(0.50, 0.90, dot(d4, vec3(0.2126, 0.7152, 0.0722)))) * 0.12;

                    // Subtle microscopic silk-mesh sheen modulated by brightness
                    vec2 meshFreq = (gl_FragCoord.xy + uTileOrigin) * 0.62;
                    float weavePattern = 0.88 + 0.12 * (cos(meshFreq.x) * cos(meshFreq.y));
                    vec3 netHalo = (netCross + diagGlow) * silkTint * (gridAmt * 0.96 * weavePattern);
                    vec3 netScreen = 1.0 - (1.0 - combined) * (1.0 - clamp(netHalo, vec3(0.0), vec3(0.78)));
                    combined = applySoftGamutProtection(mix(combined, netScreen, 0.94));
                }
            }

            // 5.0k Y2K Holographic Dichroic Foil 2.2 («Голография», strictly gated: uHologram.x > 0.002)
            // Silky C-infinity thin-film interference + Gaussian optical rim glow across 12 curated palettes (holoPal 0..8).
            if (uHologram.x > 0.002) {
                float holoAmt = clamp(uHologram.x, 0.0, 1.0);
                float holoSpec = clamp(uHologram.y, 0.0, 1.0);
                float holoReach = clamp(uHologram.z, 0.15, 0.95);
                int holoPal = int(floor(uHologram.w + 0.5));

                float hLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                float hPeak = max(combined.r, max(combined.g, combined.b));
                float hSig = mix(hLuma, hPeak, 0.35);

                // Smooth pre-convolved Gaussian pyramid fields (completely immune to sensor grain & JPEG micro-blocks)
                float bloomNearLum = dot(bloomNear, vec3(0.2126, 0.7152, 0.0722));
                float bloomMidLum  = dot(bloomMid,  vec3(0.2126, 0.7152, 0.0722));
                float bloomFarLum  = dot(bloomFar,  vec3(0.2126, 0.7152, 0.0722));
                float smoothLightField = mix(bloomMidLum, bloomFarLum, 0.55);

                // Wide, silky highlight-to-midtone envelope driven by holoReach (no harsh threshold banding)
                float lowGate = mix(0.46, 0.08, holoReach);
                float hiGate  = mix(0.94, 0.62, holoReach);
                float shadowLock = smoothstep(0.06, 0.32, hSig);
                float bodyMask = smoothstep(lowGate, hiGate, hSig) * shadowLock;

                // Smooth optical Difference-of-Gaussians Fresnel rim (replaces noisy pixel-level Sobel edges)
                float contourRim = smoothstep(0.015, 0.28, max(0.0, bloomNearLum - bloomMidLum * 0.68) + bloomNearLum * 0.24) * shadowLock;

                // C-infinity liquid-foil spatial interference phase (aspect-corrected, buttery-smooth ribbons across any sky or portrait)
                float hAspect = frameAspect;
                vec2 centered = (uprightUv - vec2(0.5)) * vec2(hAspect, 1.0);
                float radialSweep = length(centered * vec2(0.95, 1.05));
                float liquidWave = dot(centered, vec2(1.15, 0.85))
                                 + 0.24 * sin(centered.x * 3.1 - centered.y * 2.4 + 0.4)
                                 + 0.16 * cos(centered.x * 2.0 + centered.y * 2.9 - 0.6)
                                 + 0.42 * radialSweep;
                // Gentle low-frequency tonal drift (zero sensor-noise amplification!)
                float waveFreq = (holoPal == 0) ? mix(0.46, 0.92, holoSpec) : 0.72;
                float lightFreq = (holoPal == 0) ? mix(0.26, 0.62, holoSpec) : 0.46;
                float sigFreq = (holoPal == 0) ? mix(0.14, 0.34, holoSpec) : 0.24;
                float phase = liquidWave * waveFreq
                            + smoothLightField * lightFreq
                            + smoothstep(0.08, 0.96, hSig) * sigFreq
                            + holoSpec * 1.15;

                vec3 foilColor;
                float paletteGlazeGain = 0.60;
                float paletteSheenGain = 1.00;
                if (holoPal == 0) {
                    // Classic 4-anchor continuous spectrum: 0.00..0.32 Опал | 0.32..0.64 Лаванда | 0.64..0.84 Циан | 0.84..1.00 Хром
                    vec3 opalPal = mix(vec3(0.84, 0.95, 1.02), vec3(1.02, 0.82, 0.96), 0.5 + 0.5 * cos(6.28318 * phase));
                    vec3 lavPal  = mix(vec3(0.84, 0.62, 1.04), vec3(1.04, 0.74, 0.90), 0.5 + 0.5 * cos(6.28318 * (phase + 0.18)));
                    vec3 cyanPal = mix(vec3(0.42, 0.92, 1.04), vec3(0.76, 0.58, 1.04), 0.5 + 0.5 * cos(6.28318 * (phase + 0.35)));
                    vec3 cdRainbow = 0.58 + 0.42 * cos(6.28318 * (phase + vec3(0.00, 0.33, 0.67)));
                    float rbLum = dot(cdRainbow, vec3(0.2126, 0.7152, 0.0722));
                    cdRainbow = clamp(mix(vec3(rbLum), cdRainbow, 1.18), vec3(0.16), vec3(1.04));

                    if (holoSpec < 0.36) {
                        foilColor = mix(opalPal, lavPal, smoothstep(0.04, 0.36, holoSpec));
                    } else if (holoSpec < 0.68) {
                        foilColor = mix(lavPal, cyanPal, smoothstep(0.36, 0.68, holoSpec));
                    } else {
                        foilColor = mix(cyanPal, cdRainbow, smoothstep(0.68, 0.96, holoSpec));
                    }
                    paletteGlazeGain = mix(0.44, 0.70, holoSpec);
                } else {
                    // 8 Bespoke 3-Stop Designer Holographic Palettes (smooth tri-harmonic waves, zero noise)
                    vec3 cA = vec3(0.84, 0.95, 1.02);
                    vec3 cB = vec3(1.02, 0.82, 0.96);
                    vec3 cC = vec3(0.76, 0.86, 1.04);
                    if (holoPal == 1) {
                        // Аврора: Northern Mint <-> Vivid Emerald <-> Electric Ultraviolet
                        cA = vec3(0.44, 1.02, 0.84);
                        cB = vec3(0.24, 0.94, 0.72);
                        cC = vec3(0.68, 0.48, 1.06);
                        paletteGlazeGain = 0.64;
                    } else if (holoPal == 2) {
                        // Персик: Warm Apricot Peach <-> Rose Gold <-> Champagne Pearl
                        cA = vec3(1.06, 0.76, 0.60);
                        cB = vec3(1.04, 0.64, 0.78);
                        cC = vec3(1.05, 0.94, 0.80);
                        paletteGlazeGain = 0.56;
                    } else if (holoPal == 3) {
                        // Нефть (Oil-Slick): Deep Petrol <-> Plum Magenta <-> Burnished Copper
                        cA = vec3(0.18, 0.82, 0.86);
                        cB = vec3(0.88, 0.32, 0.76);
                        cC = vec3(1.02, 0.64, 0.30);
                        paletteGlazeGain = 0.68;
                    } else if (holoPal == 4) {
                        // Закат: Radiant Tangerine <-> Hot Fuchsia <-> Neon Lilac
                        cA = vec3(1.06, 0.54, 0.34);
                        cB = vec3(1.04, 0.34, 0.74);
                        cC = vec3(0.72, 0.50, 1.06);
                        paletteGlazeGain = 0.66;
                    } else if (holoPal == 5) {
                        // Ртуть: Liquid Silver <-> Cold Steel Azure <-> Platinum Ice
                        cA = vec3(0.92, 0.95, 1.02);
                        cB = vec3(0.60, 0.82, 1.04);
                        cC = vec3(0.98, 0.98, 1.04);
                        paletteGlazeGain = 0.52;
                        paletteSheenGain = 1.24;
                    } else if (holoPal == 6) {
                        // Карамель: Strawberry Ice <-> Lemon Cream <-> Soft Mint
                        cA = vec3(1.06, 0.68, 0.84);
                        cB = vec3(1.05, 0.96, 0.64);
                        cC = vec3(0.62, 1.02, 0.88);
                        paletteGlazeGain = 0.58;
                    } else if (holoPal == 7) {
                        // Ультра: Electric Cobalt <-> Deep Indigo <-> Neon Magenta
                        cA = vec3(0.32, 0.54, 1.08);
                        cB = vec3(0.58, 0.34, 1.06);
                        cC = vec3(1.04, 0.40, 0.88);
                        paletteGlazeGain = 0.68;
                    } else {
                        // Рубин (holoPal == 8): Crimson Silk <-> Luminous Coral <-> Rose Gold
                        cA = vec3(1.06, 0.28, 0.44);
                        cB = vec3(1.06, 0.56, 0.48);
                        cC = vec3(1.04, 0.78, 0.86);
                        paletteGlazeGain = 0.62;
                    }
                    float w1 = 0.5 + 0.5 * cos(6.28318 * phase);
                    float w2 = 0.5 + 0.5 * cos(6.28318 * (phase + 0.3333));
                    foilColor = mix(mix(cA, cB, w1), cC, w2 * 0.68);
                }

                // 1) Silky luminance-preserving dichroic glaze (smoothly scales from 0% to 100% without clipping or grain amplification)
                float smoothAmt = holoAmt * (0.84 + 0.16 * holoAmt);
                float glazeWeight = clamp((bodyMask * 0.72 + contourRim * 0.26) * smoothAmt, 0.0, 0.84);
                // Normalize foilColor by its luminance so glazing transfers pure silky hue/iridescence while preserving underlying tonal smoothness
                float foilLum = max(0.25, dot(foilColor, vec3(0.2126, 0.7152, 0.0722)));
                vec3 dichroicLuminanceTint = clamp((foilColor / foilLum) * (hLuma * 0.96 + 0.05), vec3(0.0), vec3(1.08));
                vec3 glazed = mix(combined, dichroicLuminanceTint, glazeWeight * paletteGlazeGain);

                // 2) Soft Gaussian pearlescent highlight bloom wrap (zero harsh edges)
                vec3 holoBloom = mix(bloomNear, bloomMid, 0.56) * foilColor * shadowLock;
                float specPeak = smoothstep(0.58, 0.98, hSig) * (0.45 + 0.55 * contourRim);
                vec3 sheenAdd = (foilColor * (contourRim * 0.18 + specPeak * 0.24) * smoothAmt
                              + holoBloom * (smoothAmt * 0.38)) * paletteSheenGain;
                vec3 holoOut = 1.0 - (1.0 - glazed) * (1.0 - clamp(sheenAdd, vec3(0.0), vec3(0.66)));
                combined = applySoftGamutProtection(mix(combined, holoOut, 0.94));
            }

            // 5.0l Organic 35mm Film Light Leaks 2.0 (12 distinct shapes & spectral palettes, uFilmLeak.x > 0.002)
            // 0: Янтарь | 1: Рубин | 2: Закат | 3: Циан | 4: Радуга | 5: Маджента (dual band)
            // 6: Изумруд (corner) | 7: Солнце (solar burn) | 8: Призма (cross beams) | 9: Перфорация (35mm sprockets)
            // 10: Двойной луч (twin streaks) | 11: Угловой свет (medium-format corner halo)
            if (uFilmLeak.x > 0.002) {
                float leakAmt = clamp(uFilmLeak.x, 0.0, 1.0);
                float leakAng = uFilmLeak.y;
                float leakSoft = clamp(uFilmLeak.z, 0.05, 1.0);
                int leakPal = int(floor(uFilmLeak.w + 0.5));

                float ca = cos(leakAng);
                float sa = sin(leakAng);
                vec2 p = uprightUv - vec2(0.5);
                // Rotate into leak-local frame: along = +0.5 at active edge, -0.5 at opposite edge
                float along = p.x * ca + p.y * sa;
                float perp  = -p.x * sa + p.y * ca;

                float organicWave = 0.052 * sin(perp * 6.4 + 0.9) + 0.028 * cos(perp * 13.2 - 1.4);
                float edgeCoord = clamp(along + 0.5 + organicWave, 0.0, 1.25);

                float leakEnergy = 0.0;
                float coreWeight = 0.0;
                float hotCore = 0.0;

                if (leakPal == 5) {
                    // 5: Неон-маджента — twin vertical/rotated neon light-trap bands across the film plane
                    float b1 = exp(-pow((along - 0.24 + 0.05 * sin(perp * 5.0)) / 0.14, 2.0));
                    float b2 = exp(-pow((along + 0.18 - 0.06 * cos(perp * 4.2)) / 0.19, 2.0)) * 0.72;
                    float edgeWash = smoothstep(0.62, 1.04, edgeCoord) * 0.65;
                    leakEnergy = clamp(b1 * 0.92 + b2 * 0.76 + edgeWash, 0.0, 1.40);
                    hotCore = pow(clamp(b1 * 0.85 + edgeWash * 0.5, 0.0, 1.0), 1.8);
                    coreWeight = clamp(hotCore * 0.90 + b2 * 0.35, 0.0, 1.0);
                } else if (leakPal == 6) {
                    // 6: Изумруд — curved emerald-aquamarine corner flare + soft organic side bloom
                    vec2 cornerA = vec2(along - 0.42, perp - 0.36);
                    float cFlare = exp(-dot(cornerA * vec2(1.15, 0.95), cornerA * vec2(1.15, 0.95)) / 0.24);
                    vec2 cornerB = vec2(along - 0.18, perp - 0.08);
                    float midWash = exp(-dot(cornerB * vec2(1.45, 0.80), cornerB * vec2(1.45, 0.80)) / 0.28) * 0.56;
                    leakEnergy = clamp(cFlare * 1.12 + midWash, 0.0, 1.40);
                    hotCore = pow(clamp(cFlare, 0.0, 1.0), 1.9);
                    coreWeight = clamp(hotCore * 0.92 + midWash * 0.30, 0.0, 1.0);
                } else if (leakPal == 7) {
                    // 7: Солнечный ожог — intense hot side-gate solar burn with molten white-gold core
                    float edgeBurn = smoothstep(0.36, 1.02, edgeCoord);
                    float solarFlare = exp(-pow((perp - 0.06 * sin(along * 6.0)) / 0.44, 2.0)) * smoothstep(0.22, 0.96, edgeCoord);
                    hotCore = pow(smoothstep(0.64, 1.03, edgeCoord), 1.45) * (0.65 + 0.35 * solarFlare);
                    leakEnergy = clamp(edgeBurn * 0.95 + solarFlare * 0.68, 0.0, 1.45);
                    coreWeight = clamp(hotCore * 1.05, 0.0, 1.0);
                } else if (leakPal == 8) {
                    // 8: Призма — opposing diagonal spectral beams crossing cleanly from both frame edges
                    float diagA = exp(-pow((perp - along * 0.58 - 0.16) / 0.16, 2.0)) * smoothstep(-0.35, 0.55, along);
                    float diagB = exp(-pow((perp + along * 0.48 + 0.18) / 0.18, 2.0)) * smoothstep(-0.35, 0.55, -along);
                    float prismGlow = (diagA + diagB) * 0.94;
                    hotCore = pow(clamp(max(diagA, diagB), 0.0, 1.0), 1.75);
                    leakEnergy = clamp(prismGlow, 0.0, 1.40);
                    coreWeight = clamp(hotCore * 0.85, 0.0, 1.0);
                } else if (leakPal == 9) {
                    // 9: Перфорация 35 мм — rhythmic rounded-rect sprocket light bleeds along the active film edge
                    float edgeBand = smoothstep(0.58, 0.98, edgeCoord);
                    float sprockPeriod = fract((perp + 0.5) * 6.5);
                    float sprockCell = abs(sprockPeriod - 0.5);
                    // Rounded sprocket window shape bleeding inward into the emulsion
                    float holeY = 1.0 - smoothstep(0.18, 0.34, sprockCell);
                    float holeX = smoothstep(0.68, 0.90, edgeCoord) * (1.0 - smoothstep(0.95, 1.05, edgeCoord));
                    float holeGlow = holeY * smoothstep(0.56, 0.94, edgeCoord);
                    float bleedHalo = edgeBand * (0.42 + 0.58 * holeY);
                    hotCore = clamp(holeY * holeX * 1.25 + pow(edgeBand, 2.2) * 0.45, 0.0, 1.0);
                    leakEnergy = clamp(bleedHalo * 0.88 + holeGlow * 0.62, 0.0, 1.42);
                    coreWeight = clamp(hotCore * 0.95, 0.0, 1.0);
                } else if (leakPal == 10) {
                    // 10: Двойной луч — two parallel curved analog shutter-hinge streaks
                    float s1 = exp(-pow((perp - 0.24 - 0.06 * sin(along * 5.0)) / 0.11, 2.0));
                    float s2 = exp(-pow((perp + 0.20 + 0.05 * cos(along * 4.5)) / 0.14, 2.0)) * 0.82;
                    float lengthFade = smoothstep(-0.42, 0.48, along + 0.22);
                    float twin = (s1 + s2) * (0.38 + 0.62 * lengthFade);
                    hotCore = pow(clamp(max(s1, s2 * 0.85) * lengthFade, 0.0, 1.0), 1.65);
                    leakEnergy = clamp(twin * 0.96, 0.0, 1.40);
                    coreWeight = clamp(hotCore * 0.90, 0.0, 1.0);
                } else if (leakPal == 11) {
                    // 11: Угловой свет — sweeping dreamy medium-format corner pocket wash
                    vec2 pocket = vec2(along - 0.46, perp + 0.40);
                    float bigWash = exp(-dot(pocket * vec2(0.92, 0.86), pocket * vec2(0.92, 0.86)) / 0.34);
                    vec2 pocketCore = vec2(along - 0.50, perp + 0.44);
                    hotCore = exp(-dot(pocketCore, pocketCore) / 0.09);
                    leakEnergy = clamp(bigWash * 1.10, 0.0, 1.40);
                    coreWeight = clamp(hotCore * 0.95 + bigWash * 0.25, 0.0, 1.0);
                } else {
                    // 0..4: Classic organic multi-lobe 35mm camera-door light leaks (100% compatible with presets)
                    float widthPrimary = mix(0.14, 0.78, leakSoft);
                    float primaryEdge = smoothstep(1.0 - widthPrimary, 1.03, edgeCoord);
                    hotCore = pow(smoothstep(1.0 - widthPrimary * 0.52, 1.04, edgeCoord), 1.65);
                    vec2 lobePos = vec2(along - (0.34 - leakSoft * 0.14), perp - 0.16);
                    float lobeRadius = mix(0.24, 0.62, leakSoft);
                    float secondaryLobe = exp(-dot(lobePos * vec2(1.45, 0.88), lobePos * vec2(1.45, 0.88)) / max(0.03, lobeRadius * lobeRadius));
                    float ribbonCenter = -0.22 + 0.08 * sin(along * 4.5);
                    float ribbonMask = exp(-pow((perp - ribbonCenter) / mix(0.10, 0.34, leakSoft), 2.0))
                                     * smoothstep(0.18, 0.95, edgeCoord) * 0.52;
                    leakEnergy = clamp(primaryEdge * 0.82 + secondaryLobe * 0.52 + ribbonMask * 0.45, 0.0, 1.35);
                    coreWeight = clamp(hotCore * 0.88 + secondaryLobe * 0.32, 0.0, 1.0);
                }

                // 12 curated spectral palettes
                vec3 cOuter = vec3(0.96, 0.44, 0.08);
                vec3 cMid   = vec3(1.00, 0.64, 0.14);
                vec3 cCore  = vec3(1.00, 0.93, 0.72);
                if (leakPal == 1) {
                    cOuter = vec3(0.86, 0.10, 0.18);
                    cMid   = vec3(1.00, 0.28, 0.12);
                    cCore  = vec3(1.00, 0.82, 0.52);
                } else if (leakPal == 2) {
                    cOuter = vec3(0.76, 0.22, 0.68);
                    cMid   = vec3(1.00, 0.44, 0.62);
                    cCore  = vec3(1.00, 0.84, 0.74);
                } else if (leakPal == 3) {
                    cOuter = vec3(0.28, 0.42, 0.96);
                    cMid   = vec3(0.08, 0.84, 1.00);
                    cCore  = vec3(0.86, 0.98, 1.00);
                } else if (leakPal == 4 || leakPal == 8) {
                    float specT = (leakPal == 8) ? (along * 1.15 - perp * 0.85 + 0.22) : (perp * 0.95 + edgeCoord * 0.45);
                    vec3 prismBand = 0.58 + 0.42 * cos(6.28318 * (specT + vec3(0.00, 0.33, 0.67)));
                    cOuter = prismBand * vec3(0.92, 0.76, 1.08);
                    cMid   = clamp(prismBand * 1.22, vec3(0.0), vec3(1.0));
                    cCore  = mix(vec3(1.00, 0.96, 0.99), cMid, 0.32);
                } else if (leakPal == 5) {
                    cOuter = vec3(0.48, 0.14, 0.94);
                    cMid   = vec3(1.00, 0.16, 0.78);
                    cCore  = vec3(1.00, 0.82, 0.96);
                } else if (leakPal == 6) {
                    cOuter = vec3(0.04, 0.58, 0.56);
                    cMid   = vec3(0.14, 0.94, 0.62);
                    cCore  = vec3(0.82, 1.00, 0.92);
                } else if (leakPal == 7) {
                    cOuter = vec3(0.96, 0.22, 0.04);
                    cMid   = vec3(1.00, 0.58, 0.08);
                    cCore  = vec3(1.00, 0.98, 0.84);
                } else if (leakPal == 9) {
                    cOuter = vec3(0.88, 0.16, 0.08);
                    cMid   = vec3(1.00, 0.46, 0.10);
                    cCore  = vec3(1.00, 0.90, 0.58);
                } else if (leakPal == 10) {
                    cOuter = vec3(0.92, 0.18, 0.16);
                    cMid   = vec3(1.00, 0.56, 0.16);
                    cCore  = vec3(1.00, 0.92, 0.68);
                } else if (leakPal == 11) {
                    cOuter = vec3(0.84, 0.24, 0.48);
                    cMid   = vec3(1.00, 0.52, 0.26);
                    cCore  = vec3(1.00, 0.88, 0.68);
                }

                vec3 leakTint = mix(cOuter, cMid, smoothstep(0.10, 0.72, leakEnergy));
                leakTint = mix(leakTint, cCore, smoothstep(0.25, 0.95, coreWeight));

                vec3 leakLight = leakTint * (leakEnergy * leakAmt * 0.88);
                vec3 leakScreen = 1.0 - (1.0 - combined) * (1.0 - clamp(leakLight, vec3(0.0), vec3(0.95)));
                vec3 leakLift = combined + leakTint * (hotCore * leakAmt * 0.18);
                combined = applySoftGamutProtection(mix(combined, mix(leakScreen, leakLift, 0.22), 0.95));
            }
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_3D2 = """
            // 5.0m Dreamcore 2.0 Silky Window Prism Caustics & Lush Ethereal Aura (Strictly gated by uDreamcoreOptics.x / .z > 0.002)
            if (uDreamcoreOptics.x > 0.002 || uDreamcoreOptics.z > 0.002) {
                float dcPrismAmt = clamp(uDreamcoreOptics.x, 0.0, 1.0);
                float dcPrismAngle = uDreamcoreOptics.y;
                float dcAuraAmt = clamp(uDreamcoreOptics.z, 0.0, 1.0);
                int dcAuraStyle = int(floor(uDreamcoreOptics.w + 0.5));
                float dcLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                float dcAspect = frameAspect;
                vec2 dcCentered = uprightUv - vec2(0.5);
                vec2 dcAspectPos = vec2(dcCentered.x * dcAspect, dcCentered.y);

                float bloomNearLum = dot(bloomNear, vec3(0.2126, 0.7152, 0.0722));
                float bloomMidLum  = dot(bloomMid,  vec3(0.2126, 0.7152, 0.0722));
                float bloomFarLum  = dot(bloomFar,  vec3(0.2126, 0.7152, 0.0722));

                // (A) Silky Sunlit Rainbow Window Prism Caustic Beams (Zero pixel noise — pure C-infinity optics + Gaussian pyramid)
                if (dcPrismAmt > 0.002) {
                    vec2 pDir = vec2(cos(dcPrismAngle), sin(dcPrismAngle));
                    vec2 pOrtho = vec2(-pDir.y, pDir.x);
                    float along = dot(dcAspectPos, pDir);
                    float across = dot(dcAspectPos, pOrtho);

                    // Crisp-yet-silky diagonal slatted window sunbeams wrapping naturally over lit surfaces
                    float slatPrimary = 0.50 + 0.50 * sin(across * 9.2 + sin(along * 2.8) * 0.42);
                    float slatHarmonic = 0.50 + 0.50 * cos(across * 4.6 - along * 1.4);
                    float slatBeam = smoothstep(0.18, 0.92, slatPrimary * 0.72 + slatHarmonic * 0.28);
                    float beamEnvelope = smoothstep(-0.68, 0.22, along + 0.22) * (0.26 + 0.74 * slatBeam);

                    // Smooth light-receptive mask (lights up walls, fabrics & highlights without muddying deep shadows)
                    float litSurface = smoothstep(0.12, 0.76, max(dcLuma, bloomMidLum * 0.85));
                    float opticalEdge = smoothstep(0.01, 0.26, max(0.0, bloomNearLum - bloomMidLum * 0.65));
                    float causticMask = clamp(beamEnvelope * (0.38 + 0.62 * litSurface + 0.28 * opticalEdge), 0.0, 1.0);

                    // Vivid glass-prism spectrum: cobalt -> cyan -> lime -> solar gold -> rose-orchid
                    float phase = along * 1.75 + across * 0.95 + bloomFarLum * 0.35;
                    vec3 prismSpec = vec3(
                        0.54 + 0.46 * cos(6.28318 * (phase + 0.02)),
                        0.54 + 0.46 * cos(6.28318 * (phase + 0.34)),
                        0.56 + 0.44 * cos(6.28318 * (phase + 0.66))
                    );
                    float pLum = dot(prismSpec, vec3(0.2126, 0.7152, 0.0722));
                    prismSpec = clamp(mix(vec3(pLum), prismSpec, 1.24), vec3(0.08), vec3(1.0));

                    if (uSpectralProfile == 85) {
                        // A single diagonal fan broken into soft window-light slats.
                        float span = smoothstep(-0.53, -0.28, across) * (1.0 - smoothstep(0.27, 0.48, across));
                        float slats = smoothstep(0.22, 0.76, 0.5 + 0.5 * cos(across * 44.0));
                        float spread = smoothstep(-0.45, 0.32, along + across * 0.21);
                        float surface = smoothstep(0.035, 0.27, dcLuma) * (1.0 - 0.50 * smoothstep(0.73, 0.99, dcLuma));
                        causticMask = span * slats * spread * surface;
                        float band = clamp(0.52 + across * 1.25 - along * 0.36, 0.0, 1.0);
                        prismSpec = mix(vec3(0.13, 0.58, 1.0), vec3(0.92, 0.15, 0.73), smoothstep(0.15, 0.56, band));
                        prismSpec = mix(prismSpec, vec3(1.0, 0.73, 0.15), smoothstep(0.54, 0.93, band));
                    }

                    if (uSpectralProfile == 98) {
                        // Broad diagonal window footprint and feathered divisions between individual panes.
                        float footprint = smoothstep(-0.57, -0.39, across) * (1.0 - smoothstep(0.34, 0.47, across));
                        float panes = smoothstep(0.23, 0.52, 0.5 + 0.5 * cos(across * 33.0));
                        float throwLight = smoothstep(-0.64, -0.27, along + across * 0.24)
                                         * (1.0 - smoothstep(0.39, 0.79, along));
                        float surface = smoothstep(0.025, 0.23, dcLuma) * (1.0 - 0.63 * smoothstep(0.76, 1.0, dcLuma));
                        causticMask = footprint * panes * throwLight * surface;
                        float band = clamp(0.50 + across * 1.46 - along * 0.52, 0.0, 1.0);
                        prismSpec = mix(vec3(0.10, 0.38, 1.0), vec3(0.10, 0.98, 0.73), smoothstep(0.06, 0.33, band));
                        prismSpec = mix(prismSpec, vec3(0.99, 0.72, 0.08), smoothstep(0.28, 0.55, band));
                        prismSpec = mix(prismSpec, vec3(1.0, 0.12, 0.51), smoothstep(0.55, 0.78, band));
                        prismSpec = mix(prismSpec, vec3(0.38, 0.14, 1.0), smoothstep(0.77, 0.99, band));
                    }

                    float prismGain = uSpectralProfile == 98 ? 1.06 : 0.74;
                    vec3 prismLight = prismSpec * (causticMask * dcPrismAmt * prismGain);
                    vec3 prismScreened = 1.0 - (1.0 - combined) * (1.0 - clamp(prismLight, vec3(0.0), vec3(0.84)));
                    combined = applySoftGamutProtection(mix(combined, prismScreened, clamp(0.55 + 0.42 * dcPrismAmt, 0.0, 0.95)));
                }

                // (B) Dreamcore 2.0 Lush Ethereal Aura & Colored Mist (0=Crimson Veil, 1=Scarlet Radar Offset, 2=Ether Dream Mist)
                if (dcAuraAmt > 0.002) {
                    if (dcAuraStyle == 2 && uSpectralProfile == 113) {
                        // Colored defocus follows the actual light sources in the bloom pyramid.
                        // Subtract the local core to keep large, evenly lit surfaces free of haze.
                        vec3 spill = max(bloomMid - bloomNear, vec3(0.0));
                        vec3 fringe = max(bloomFar - bloomMid, vec3(0.0));
                        vec3 light = spill * 1.60 + fringe * 1.05;
                        float warm = smoothstep(-0.025, 0.23, light.r - light.b);
                        float pink = smoothstep(0.005, 0.15, min(light.r, light.b) - light.g);
                        float core = smoothstep(0.05, 0.32, bloomNearLum);
                        vec3 tint = mix(vec3(0.23, 0.63, 1.0), vec3(1.0, 0.60, 0.18), warm);
                        tint = mix(tint, vec3(1.0, 0.28, 0.55), pink * 0.85);
                        float scattered = dot(light, vec3(0.2126, 0.7152, 0.0722));
                        float amount = smoothstep(0.018, 0.27, scattered)
                                     * (1.0 - core * 0.75)
                                     * (1.0 - smoothstep(0.66, 0.95, dcLuma))
                                     * dcAuraAmt * 0.46;
                        combined += (1.0 - combined) * tint * amount;
                    } else if (dcAuraStyle == 0) {
                        // Style 0 = Алая вуаль (Dramatic Crimson-Scarlet Silhouette Halo bleeding into darks + Icy Porcelain-Mint Core Bloom)
                        float wideBleed = clamp(bloomFarLum * 1.55 + bloomMidLum * 0.72 - dcLuma * 0.55, 0.0, 1.0);
                        float darkReceptor = 1.0 - smoothstep(0.18, 0.76, dcLuma);
                        vec3 crimsonHalo = vec3(1.00, 0.09, 0.11) * ((wideBleed * 1.35 + bloomFarLum * 0.42) * darkReceptor * dcAuraAmt);

                        // Luminous icy porcelain-aqua dream mist wrapping highlights
                        float coreMask = smoothstep(0.42, 0.92, dcLuma);
                        vec3 icyCore = vec3(0.76, 1.00, 0.97) * ((bloomNearLum * 0.58 + bloomMidLum * 0.42) * coreMask * dcAuraAmt * 0.62);

                        // Soft peripheral crimson edge veil for gothic portrait drama
                        float edgeVeil = smoothstep(0.30, 0.88, length(dcAspectPos)) * darkReceptor;
                        vec3 rimVeil = vec3(0.88, 0.06, 0.10) * (edgeVeil * dcAuraAmt * 0.24);

                        vec3 auraBlend = 1.0 - (1.0 - combined) * (1.0 - clamp(crimsonHalo + icyCore + rimVeil, vec3(0.0), vec3(0.92)));
                        combined = applySoftGamutProtection(mix(combined, auraBlend, clamp(0.62 + 0.34 * dcAuraAmt, 0.0, 0.96)));
                    } else if (dcAuraStyle == 1) {
                        // Style 1 = Алый радар (80s Matte Offset Paper Airbrush Gradient: Azure-Steel -> Lilac + Glowing Scarlet CRT Radar Bloom + Fine Offset Stipple)
                        float gradT = clamp(uprightUv.x * 0.78 + (1.0 - uprightUv.y) * 0.34, 0.0, 1.0);
                        vec3 offsetAirbrush = mix(vec3(0.22, 0.72, 0.98), vec3(0.76, 0.38, 0.86), smoothstep(0.16, 0.86, gradT));
                        float midHiMask = smoothstep(0.10, 0.80, dcLuma) * (1.0 - smoothstep(0.88, 1.0, dcLuma) * 0.30);
                        vec3 airbrushScreen = 1.0 - (1.0 - combined) * (1.0 - offsetAirbrush * (midHiMask * dcAuraAmt * 0.34));

                        // Unmistakable scarlet-vermilion CRT radar glow on warm accents & right-quadrant specular bloom
                        float redEnergy = clamp((bloomNear.r - max(bloomNear.g, bloomNear.b) * 0.78) * 2.8 + (bloomMid.r - bloomMid.b * 0.80) * 1.8, 0.0, 1.0);
                        float radarCorner = smoothstep(0.46, 0.96, uprightUv.x) * smoothstep(0.18, 0.78, bloomMidLum + bloomFarLum * 0.75);
                        vec3 radarGlow = vec3(1.00, 0.24, 0.10) * ((redEnergy * 0.88 + radarCorner * 0.56) * dcAuraAmt);
                        vec3 radarMerged = 1.0 - (1.0 - airbrushScreen) * (1.0 - clamp(radarGlow, vec3(0.0), vec3(0.88)));

                        // Fine tactile 80s matte paperback offset stipple grain
                        vec2 stippleCoord = (uprightUv * effFrameRes) / max(0.75, 1.10 * (min(effFrameRes.x, effFrameRes.y) / 1080.0));
                        float stipple = (organicGrainCluster(stippleCoord, uSeed + 71.3) - 0.5) * 2.0;
                        float stippleMask = smoothstep(0.04, 0.26, dcLuma) * (1.0 - smoothstep(0.84, 0.99, dcLuma) * 0.42);
                        radarMerged += vec3(stipple * dcAuraAmt * stippleMask * 0.046);

                        combined = applySoftGamutProtection(clamp(radarMerged, vec3(0.0), vec3(1.0)));
                    } else {
                        // Style 2 = Эфир (Lush Dreamcore Colored Mist + Smooth Peripheral Cobalt/Orchid/Gold Atmospheric Glow)
                        float dcRadialDist = length(dcAspectPos);
                        float periphMask = smoothstep(0.14, 0.82, dcRadialDist);
                        float softGlow = clamp(bloomFarLum * 0.92 + bloomMidLum * 0.68, 0.0, 1.0);

                        float sideMix = smoothstep(-0.52, 0.52, dcCentered.x - dcCentered.y * 0.30);
                        vec3 etherTint = mix(vec3(0.24, 0.56, 1.00), vec3(0.98, 0.46, 0.86), sideMix);
                        vec3 etherGold = vec3(1.00, 0.80, 0.34) * smoothstep(0.32, 0.92, bloomMidLum + bloomNearLum * 0.45);

                        vec3 etherHalo = (etherTint * (periphMask * 0.42 + softGlow * 0.54) + etherGold * 0.38) * (dcAuraAmt * 0.72);
                        vec3 etherScreen = 1.0 - (1.0 - combined) * (1.0 - clamp(etherHalo, vec3(0.0), vec3(0.84)));
                        combined = applySoftGamutProtection(mix(combined, etherScreen, clamp(0.54 + 0.42 * dcAuraAmt, 0.0, 0.94)));
                    }
                }
            }

            // 5.0m2 Bi-Color Ethereal Silhouette Aura Halo («Аура-гало», strictly gated: uAuraHalo.x > 0.002)
            // Inner luminous core hugs bright contours while outer color bleeds smoothly into darker background, anchoring far pitch-black voids.
            if (uAuraHalo.x > 0.002) {
                float auraI = clamp(uAuraHalo.x, 0.0, 1.0);
                float auraRad = clamp(uAuraHalo.y, 0.0, 1.0);
                float auraSoft = clamp(uAuraHalo.z, 0.0, 1.0);
                int auraPal = int(floor(uAuraHalo.w + 0.5));

                vec3 innerCol = vec3(0.76, 0.98, 1.08); // 0 = ICE_RUBY (Лёд / Рубин)
                vec3 outerCol = vec3(1.00, 0.09, 0.16);
                if (auraPal == 1) {
                    // 1 = COBALT_CARMINE (Кобальт / Кармин)
                    innerCol = vec3(0.24, 0.56, 1.12);
                    outerCol = vec3(1.00, 0.10, 0.34);
                } else if (auraPal == 2) {
                    // 2 = CYAN_LIME (Циан / Лайм)
                    innerCol = vec3(0.18, 0.96, 1.10);
                    outerCol = vec3(0.68, 1.08, 0.24);
                } else if (auraPal == 3) {
                    // 3 = SAKURA_LAVENDER (Сакура / Лаванда)
                    innerCol = vec3(1.06, 0.66, 0.88);
                    outerCol = vec3(0.68, 0.48, 1.08);
                } else if (auraPal == 4) {
                    // 4 = AMBER_VIOLET (Янтарь / Фиолет)
                    innerCol = vec3(1.08, 0.74, 0.30);
                    outerCol = vec3(0.56, 0.24, 1.08);
                } else if (auraPal == 5) {
                    // 5 = PASTEL_RAINBOW (Пастель Радуга)
                    innerCol = vec3(0.66, 0.96, 1.08);
                    outerCol = mix(vec3(1.00, 0.56, 0.82), vec3(1.04, 0.78, 0.54), clamp(uprightUv.x * 0.75 + uprightUv.y * 0.25, 0.0, 1.0));
                }

                float aLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                float aNearL = dot(bloomNear, vec3(0.2126, 0.7152, 0.0722));
                float aMidL  = dot(bloomMid,  vec3(0.2126, 0.7152, 0.0722));
                float aFarL  = dot(bloomFar,  vec3(0.2126, 0.7152, 0.0722));

                // Inner luminous halo around bright contours & skin highlights
                float coreField = mix(aNearL, aMidL, 0.28 + 0.52 * auraSoft);
                float innerMask = smoothstep(0.24, 0.92, max(aLuma, aNearL * 0.92));
                vec3 innerGlow = innerCol * (coreField * (0.48 + 0.42 * auraSoft) * innerMask * auraI);

                // Outer silhouette bleed expanding into dark background while keeping distant pitch-black voids anchored
                float outerField = mix(aMidL, aFarL, 0.32 + 0.58 * auraRad);
                float outerBleed = clamp(outerField * (1.28 + 0.96 * auraRad) - aLuma * mix(0.62, 0.36, auraSoft), 0.0, 1.0);
                float darkReceptor = 1.0 - smoothstep(0.20, 0.78, aLuma);
                float silhouetteProx = smoothstep(0.012, 0.15, aFarL + aMidL * 0.55);
                vec3 outerGlow = outerCol * (outerBleed * darkReceptor * silhouetteProx * (0.95 + 0.55 * auraRad) * auraI);

                // Gentle transitional chromatic kiss right along the silhouette boundary
                float rimBoundary = clamp(abs(aNearL - aFarL) * 1.65, 0.0, 1.0) * smoothstep(0.06, 0.58, aMidL);
                vec3 rimMixCol = mix(outerCol, innerCol, 0.45) * (rimBoundary * (0.24 + 0.20 * auraSoft) * auraI);

                vec3 totalAura = clamp(innerGlow + outerGlow + rimMixCol, vec3(0.0), vec3(0.94));
                vec3 auraScreen = 1.0 - (1.0 - combined) * (1.0 - totalAura);
                combined = applySoftGamutProtection(mix(combined, auraScreen, clamp(0.62 + 0.34 * auraI, 0.0, 0.96)));
            }

            // 5.0m3 5-Band Painterly Spectral Edge Dispersion («Кайма спектра», strictly gated: uEditorialFringe.x > 0.002)
            // Softly fans high-contrast silhouettes & highlights into crimson, amber, lime, cyan & cobalt-violet bands along the chosen angle.
            if (uEditorialFringe.x > 0.002) {
                float frI = clamp(uEditorialFringe.x, 0.0, 1.0);
                float frAng = uEditorialFringe.y;
                float frSpread = clamp(uEditorialFringe.z, 0.0, 1.0);

                vec2 frDir = vec2(cos(frAng), sin(frAng));
                float frStep = (0.004 + 0.018 * frSpread) * (0.45 + 0.55 * frI);

                // Measure local contrast edge & luminous contour energy so flat regions stay crisp
                float cLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                vec3 tapP1 = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + frDir * frStep * 0.65)).rgb;
                vec3 tapP2 = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + frDir * frStep * 1.35)).rgb;
                vec3 tapM1 = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - frDir * frStep * 0.65)).rgb;
                vec3 tapM2 = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - frDir * frStep * 1.35)).rgb;

                float lP1 = dot(tapP1, vec3(0.2126, 0.7152, 0.0722));
                float lP2 = dot(tapP2, vec3(0.2126, 0.7152, 0.0722));
                float lM1 = dot(tapM1, vec3(0.2126, 0.7152, 0.0722));
                float lM2 = dot(tapM2, vec3(0.2126, 0.7152, 0.0722));

                float edgeWarm = clamp((lP2 - cLuma) * 1.85 + (lP1 - cLuma) * 1.15, 0.0, 1.0);
                float edgeCool = clamp((lM2 - cLuma) * 1.85 + (lM1 - cLuma) * 1.15, 0.0, 1.0);
                float edgeMid  = clamp(abs(lP1 - lM1) * 1.45, 0.0, 1.0);

                // Pair sharp edge contrast with soft bloom halo so the dispersion feels painterly rather than digital RGB shift
                vec3 bloomP = texture(uBloomHalfTexture, uprightToSafeSourceUv(uprightUv + frDir * frStep * 1.6)).rgb;
                vec3 bloomM = texture(uBloomHalfTexture, uprightToSafeSourceUv(uprightUv - frDir * frStep * 1.6)).rgb;
                float bPL = dot(bloomP, vec3(0.2126, 0.7152, 0.0722));
                float bML = dot(bloomM, vec3(0.2126, 0.7152, 0.0722));

                vec3 bandRed    = vec3(1.00, 0.14, 0.22) * (edgeWarm * 0.72 + bPL * 0.34);
                vec3 bandGold   = vec3(1.00, 0.74, 0.16) * (edgeMid * 0.56 + bPL * 0.22);
                vec3 bandLime   = vec3(0.56, 0.98, 0.24) * (edgeMid * 0.38);
                vec3 bandCyan   = vec3(0.10, 0.86, 1.00) * (edgeCool * 0.68 + bML * 0.32);
                vec3 bandCobalt = vec3(0.28, 0.22, 1.00) * (edgeCool * 0.62 + bML * 0.36);

                float edgeGate = smoothstep(0.03, 0.38, edgeWarm + edgeCool + edgeMid + max(bPL, bML) * 0.45);
                vec3 rainbowFringe = (bandRed + bandGold + bandLime + bandCyan + bandCobalt) * (edgeGate * frI * (0.48 + 0.38 * frSpread));
                vec3 fringeScreen = 1.0 - (1.0 - combined) * (1.0 - clamp(rainbowFringe, vec3(0.0), vec3(0.82)));
                combined = applySoftGamutProtection(mix(combined, fringeScreen, clamp(0.58 + 0.36 * frI, 0.0, 0.94)));
            }

            // 5.0m4 Risograph Ink Plate Misregistration & Paper Tooth («Ризо-сдвиг», strictly gated: uBatch11Optics.w > 0.002)
            // Separates warm vermilion-amber and cool cyan ink drums by subtle physical offset + organic fibrous print tooth.
            if (uBatch11Optics.w > 0.002) {
                float risoAmt = clamp(uBatch11Optics.w, 0.0, 1.0);
                vec2 plateShift = vec2(1.65, -1.15) * (1.25 + 2.85 * risoAmt) * frameNormTexel;
                vec3 warmPlate = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + plateShift)).rgb;
                vec3 coolPlate = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - plateShift)).rgb;

                float cL = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                float wL = dot(warmPlate, vec3(0.2126, 0.7152, 0.0722));
                float kL = dot(coolPlate, vec3(0.2126, 0.7152, 0.0722));
                float warmEdge = clamp((wL - cL) * 2.1, 0.0, 1.0);
                float coolEdge = clamp((kL - cL) * 2.1, 0.0, 1.0);

                // Tactile fibrous print paper tooth (subtle warm-cream grain in mid-highlights)
                vec2 toothCoord = (uprightUv * effFrameRes) / max(1.1, 1.75 * frameResScale);
                float paperTooth = (organicGrainCluster(toothCoord, uSeed + 71.3) - 0.5) * 0.095 * risoAmt;
                vec3 risoShifted = combined;
                risoShifted.r = clamp(mix(risoShifted.r, max(risoShifted.r, warmPlate.r * 0.94), risoAmt * 0.34) + warmEdge * 0.24 * risoAmt, 0.0, 1.0);
                risoShifted.g = clamp(risoShifted.g + coolEdge * 0.14 * risoAmt - warmEdge * 0.06 * risoAmt, 0.0, 1.0);
                risoShifted.b = clamp(mix(risoShifted.b, max(risoShifted.b, coolPlate.b * 0.92), risoAmt * 0.34) + coolEdge * 0.22 * risoAmt, 0.0, 1.0);
                risoShifted = clamp(risoShifted + vec3(paperTooth * (0.35 + 0.65 * smoothstep(0.08, 0.75, cL))), vec3(0.0), vec3(1.0));
                combined = applySoftGamutProtection(mix(combined, risoShifted, clamp(0.25 + risoAmt * 0.75, 0.0, 0.96)));
            }

            // 5.0m5 Direct Macro Flash Falloff & Violet Rim Fringe («Провал фона», strictly gated: uFlashFalloff > 0.002)
            // Inverse-square shadow crush to pitch-velvet obsidian + crisp foreground micro-acutance + delicate purple chromatic web/rim fringe.
            if (uFlashFalloff > 0.002) {
                float flAmt = clamp(uFlashFalloff, 0.0, 1.0);
                float flLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                // Rapid inverse-square dark background falloff while keeping bright flash-lit foreground vivid
                float darkDrop = 1.0 - smoothstep(0.04, 0.34, flLuma);
                float fgLit = smoothstep(0.22, 0.72, flLuma);
                vec3 crushed = combined * mix(1.0, 1.0 - flAmt * 0.74, darkDrop);
                // Whisper of ultra-dark smoky plum-indigo floor so deep flash blacks look photochemical, not clipped zero
                crushed += vec3(0.012, 0.008, 0.018) * (flAmt * darkDrop * 0.65);

                // Crisp foreground micro-contrast + delicate violet-magenta chromatic edge fringe on thin bright filaments
                vec2 flStep = frameNormTexel * 1.35;
                vec3 nPosX = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + vec2(flStep.x, 0.0))).rgb;
                vec3 nNegX = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - vec2(flStep.x, 0.0))).rgb;
                vec3 nPosY = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv + vec2(0.0, flStep.y))).rgb;
                vec3 nNegY = texture(uBaseTexture, uprightToSafeSourceUv(uprightUv - vec2(0.0, flStep.y))).rgb;
                float lCenter = dot(texture(uBaseTexture, clampedUv).rgb, vec3(0.2126, 0.7152, 0.0722));
                float lAvg = dot((nPosX + nNegX + nPosY + nNegY) * 0.25, vec3(0.2126, 0.7152, 0.0722));
                float microDetail = clamp(lCenter - lAvg, -0.35, 0.35);
                crushed = clamp(crushed + vec3(microDetail * flAmt * 0.38 * fgLit), vec3(0.0), vec3(1.0));

                float thinRim = clamp(abs(lCenter - lAvg) * 3.6, 0.0, 1.0) * smoothstep(0.16, 0.68, max(lCenter, lAvg));
                vec3 violetFringe = vec3(0.76, 0.24, 1.00) * (thinRim * flAmt * 0.34);
                crushed = 1.0 - (1.0 - crushed) * (1.0 - clamp(violetFringe, vec3(0.0), vec3(0.45)));
                combined = applySoftGamutProtection(clamp(crushed, vec3(0.0), vec3(1.0)));
            }

            // 5.0n Rainy Mist Glass Atmospheric Condensation Veil & Window Light Glow (Strictly gated: uRainyGlass.x > 0.002; zero drops)
            if (uRainyGlass.x > 0.002) {
                float rainAmt = clamp(uRainyGlass.x, 0.0, 1.0);
                float rainClear = clamp(uRainyGlass.y, 0.0, 1.0);
                float rainGlow = clamp(uRainyGlass.z, 0.0, 1.0);
                int rainTone = int(floor(uRainyGlass.w + 0.5));

                float rAspect = frameAspect;
                vec2 rPos = vec2((uprightUv.x - 0.5) * rAspect, uprightUv.y - 0.5);
                float rDist = length(rPos * vec2(0.92, 1.02));
                float mistBreath = 0.50 + 0.28 * sin(rPos.x * 3.2 + rPos.y * 2.1 + 0.7)
                                 + 0.22 * cos(rPos.x * 2.1 - rPos.y * 3.4 - 0.5);
                float wipeRadius = mix(0.0, 0.52, rainClear);
                float edgeCondensation = smoothstep(wipeRadius * 0.45, wipeRadius + 0.46, rDist + (mistBreath - 0.5) * 0.14);
                float rainMask = mix(0.84 + 0.16 * mistBreath, edgeCondensation, smoothstep(0.02, 0.35, rainClear));

                vec3 steamVeilCol;
                vec3 lightScatterTint;
                if (rainTone == 1) {
                    // Ночной дождь: прохладная сизо-лазурная дымка окна + тёплое янтарное свечение ночных фонарей
                    steamVeilCol = vec3(0.46, 0.62, 0.84);
                    lightScatterTint = vec3(1.08, 0.86, 0.62);
                } else if (rainTone == 2) {
                    // Тёплое окно: уютный кремово-медовый пар кафе + мягкий золотистый ореол
                    steamVeilCol = vec3(0.94, 0.84, 0.70);
                    lightScatterTint = vec3(1.08, 0.88, 0.66);
                } else {
                    // Чистый пар: нейтральный молочно-жемчужный конденсат + чистое мягкое свечение
                    steamVeilCol = vec3(0.86, 0.90, 0.95);
                    lightScatterTint = vec3(1.02, 1.01, 1.00);
                }

                // Silky milky moisture veil gently softens shadow contrast inside the fogged zone
                float rLuma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                float veilAmt = rainAmt * rainMask * (0.24 + 0.16 * mistBreath);
                vec3 fogged = mix(combined, mix(combined, steamVeilCol, 0.48), veilAmt * (1.0 - 0.35 * smoothstep(0.55, 0.98, rLuma)));
                // Subtle shadow-floor moisture bounce (authentic scattered skylight inside condensation)
                fogged += steamVeilCol * (rainAmt * rainMask * 0.055 * (1.0 - smoothstep(0.0, 0.55, rLuma)));

                // Luminous multi-tier bloom of lights shining through wet condensation (zero harsh rings)
                vec3 rainBloomField = (bloomNear * 0.24 + bloomMid * 0.42 + bloomFar * 0.52) * lightScatterTint;
                float glowBoost = (0.18 + 0.95 * rainGlow) * rainAmt * (0.42 + 0.58 * rainMask);
                vec3 rainHalo = clamp(rainBloomField * glowBoost, vec3(0.0), vec3(0.76));
                vec3 rainScreen = 1.0 - (1.0 - clamp(fogged, vec3(0.0), vec3(1.0))) * (1.0 - rainHalo);
                combined = applySoftGamutProtection(mix(combined, rainScreen, clamp(0.15 + rainAmt * 0.85, 0.0, 0.96)));
            }

            // 5.0o Liquid Glass / Chrome Lens Specular, Fresnel & Environment Reflections (Strictly gated: uLiquidChrome.x > 0.002)
            // Pure C-infinity analytical surface normals + smooth bloom-pyramid environment mapping (silky at any intensity)
            if (uLiquidChrome.x > 0.002) {
                float lcAmt = clamp(uLiquidChrome.x, 0.0, 1.0);
                float lcScale = clamp(uLiquidChrome.y, 0.0, 1.0);
                float lcMetal = clamp(uLiquidChrome.z, 0.0, 1.0);
                int lcStyle = int(floor(uLiquidChrome.w + 0.5));

                float lcAspect = frameAspect;
                vec2 lcPos = vec2((uprightUv.x - 0.5) * lcAspect, uprightUv.y - 0.5);
                vec3 lcField = evalLiquidChromeField(lcPos, lcScale, lcStyle);
                float lcH = lcField.x;
                vec2 lcGrad = lcField.yz;
                float gradMag = length(lcGrad);

                // Smooth analytical 3D normal on the liquid glass / chrome surface
                float slopeBoost = (lcStyle == 2) ? 1.55 : ((lcStyle == 1) ? 1.35 : 1.15);
                vec3 N = normalize(vec3(-lcGrad * slopeBoost, 1.0));
                float ndv = clamp(N.z, 0.0, 1.0);
                float fresnel = pow(1.0 - ndv, 2.35);

                // Soft studio key + rim specular lights
                vec3 L1 = normalize(vec3(-0.46, 0.58, 0.67));
                vec3 L2 = normalize(vec3(0.55, -0.44, 0.71));
                vec3 H1 = normalize(L1 + vec3(0.0, 0.0, 1.0));
                vec3 H2 = normalize(L2 + vec3(0.0, 0.0, 1.0));
                float specPower = mix(22.0, 44.0, lcMetal);
                float spec1 = pow(max(0.0, dot(N, H1)), specPower);
                float spec2 = pow(max(0.0, dot(N, H2)), specPower * 0.65) * 0.55;

                // Environment-mapped reflection sampled smoothly from pre-convolved bloom pyramid (zero pixel noise)
                vec2 envUv = clamp(uprightToSourceUv(uprightUv + N.xy * (0.09 + 0.06 * lcAmt) * vec2(1.0 / max(0.55, lcAspect), 1.0)), vec2(0.005), vec2(0.995));
                vec3 envMid = texture(uBloomQuarterTexture, envUv).rgb;
                vec3 envNear = texture(uBloomHalfTexture, envUv).rgb;
                vec3 envRefl = mix(envMid, envNear, 0.42);
                float envLum = dot(envRefl, vec3(0.2126, 0.7152, 0.0722));
                // Cool platinum/mercury metallic tone curve for chrome mode
                float chromeCurve = smoothstep(0.08, 0.92, envLum * 1.15 + fresnel * 0.38);
                vec3 mercuryTone = mix(vec3(0.18, 0.22, 0.28), vec3(0.96, 0.98, 1.02), chromeCurve)
                                 * mix(vec3(1.0), envRefl / max(0.20, envLum), 0.28);

                // Style-specific optical mask & artistic accents
                float domeMask = (lcStyle == 2) ? smoothstep(0.08, 0.36, lcH) : 1.0;
                float rimMask = (lcStyle == 2) ? smoothstep(0.08, 0.30, lcH) * (1.0 - smoothstep(0.45, 0.85, lcH)) : fresnel;

                // Subtle prismatic glass dispersion on transparent edges + wave caustics on Wave style
                vec3 glassPrism = vec3(0.84, 0.94, 1.04)
                                + 0.16 * cos(6.28318 * (lcH * 1.2 + gradMag * 0.4 + vec3(0.0, 0.33, 0.67)));
                float waveCaustic = (lcStyle == 3) ? pow(clamp(1.0 - abs(lcH - 0.54) * 3.2, 0.0, 1.0), 2.4) * 0.36 : 0.0;

                // Soft under-meniscus contact depth on droplets so drops feel tactile and 3D without dark outlines
                float dropUnderShade = (lcStyle == 2) ? clamp(-N.y, 0.0, 1.0) * domeMask * 0.22 * lcAmt : 0.0;
                vec3 glassBase = combined * (1.0 - dropUnderShade);

                // Blend transparent crystal glass reflection vs liquid mercury chrome reflection
                float metalBlend = lcMetal * ((lcStyle == 1) ? 0.68 : ((lcStyle == 2) ? 0.56 : 0.44)) * lcAmt * domeMask;
                float reflWeight = clamp((0.18 + 0.62 * fresnel + 0.20 * rimMask) * metalBlend, 0.0, 0.78);
                vec3 metalGlaze = mix(glassBase, mercuryTone, reflWeight);

                // Crisp silky specular & rim glow (Screen-blended for zero clipping)
                vec3 specCol = mix(glassPrism, vec3(0.96, 0.98, 1.03), lcMetal);
                vec3 sheen = specCol * ((spec1 * (0.48 + 0.38 * lcMetal) + spec2 * 0.28 + fresnel * (0.24 + 0.22 * lcMetal) + waveCaustic) * lcAmt * domeMask)
                           + envRefl * (fresnel * (0.22 + 0.20 * lcMetal) * lcAmt * domeMask);
                vec3 lcOut = 1.0 - (1.0 - clamp(metalGlaze, vec3(0.0), vec3(1.0))) * (1.0 - clamp(sheen, vec3(0.0), vec3(0.76)));
                combined = applySoftGamutProtection(mix(combined, lcOut, clamp(0.18 + lcAmt * 0.82, 0.0, 0.96)));
            }
    """

    private const val COMPOSITE_GRAIN_FRAG_PART_3E = """
            // 4b. Custom User 3D LUT (.cube) via Hardware GL_TEXTURE_3D Trilinear Interpolation
            // Strictly gated: zero execution and 100% identical output for all built-in presets when uCustomLutIntensity == 0.0
            if (uCustomLutIntensity > 0.001 && uCustomLutSize >= 2.0) {
                vec3 lutDomMin = uCustomLutDomainMin;
                vec3 lutDomSpan = max(uCustomLutDomainMax - lutDomMin, vec3(1e-5));
                vec3 lutNorm = clamp((combined - lutDomMin) / lutDomSpan, vec3(0.0), vec3(1.0));
                float lutScale = (uCustomLutSize - 1.0) / uCustomLutSize;
                float lutOffset = 0.5 / uCustomLutSize;
                vec3 lutCoord = lutNorm * lutScale + vec3(lutOffset);
                vec3 lutRgb = texture(uCustomLut3D, lutCoord).rgb;
                combined = mix(combined, clamp(lutRgb, vec3(0.0), vec3(1.0)), clamp(uCustomLutIntensity, 0.0, 1.0));
            }

            if (uBandA.w + uBandB.w > 0.0) {
                combined = spectralTint(clamp(combined,0.0,1.0),clamp(baseColor,0.0,1.0));
            }
            if (uLab[0].x+uLab[2].x+uLab[4].x+uLab[20].x>0.)
                combined=labColor(clamp(combined,0.,1.),rawOriginalColor,safeUv);
            if (uLab[6].x+uLab[8].x+uLab[10].x+uLab[22].x>0.)
                combined=labOptics(combined,rawOriginalColor,uprightUv,effFrameRes);
            if (uFluor.w > 0.0) {
                combined = fluoresce(combined,texture(uBaseTexture,stage1Uv).rgb,stage1FrameUv,
                    vec2(1.0)/max(effFrameRes,vec2(1.0)) * (max(effFrameRes.x,effFrameRes.y)/1800.0));
            }
            if (uBath.x + uBath.z > 0.0) {
                combined = chemicalBath(combined,uprightUv,effFrameRes);
            }
            if (uPrintOptics.x > 0.001) {
                combined = wetEmulsion(combined, uprightUv, effFrameRes, uPrintOptics.x);
            }

            // 5. Organic Silver-Halide Emulsion Film Grain (Decoupled Size vs. Sharpness & Natural Tonal Roll-Off)
            float effectiveGrain = clamp(uGrainAmount, 0.0, 1.0) + max(0.0, uPushProcess) * 0.04;
            if (effectiveGrain > 0.001 && uGrainAmount > 0.001) {
                float luma = dot(combined, vec3(0.2126, 0.7152, 0.0722));
                // Physical silver-halide D-logE tonal envelope:
                // Smooth attenuation in deep blacks (no static) and blown highlights (clean specular whites)
                float deepShadowFade = smoothstep(0.025, 0.17, luma);
                float blownHighlightFade = 1.0 - smoothstep(0.80, 0.985, luma);
                float shZone = clamp(1.0 - smoothstep(0.08, 0.52, luma), 0.0, 1.0) * deepShadowFade;
                float midZone = 4.0 * luma * (1.0 - luma);
                float hiZone = clamp(smoothstep(0.46, 0.94, luma), 0.0, 1.0) * blownHighlightFade;

                float emulsionResponse = shZone * (0.14 + uGrainShadows * 0.92)
                                       + midZone * (0.16 + uGrainMidtones * 0.92)
                                       + hiZone * (0.04 + uGrainHighlights * 0.72);
                emulsionResponse = clamp(emulsionResponse, 0.0, 1.35) * deepShadowFade * (0.14 + 0.86 * blownHighlightFade);

                // (A) SIZE ONLY: uGrainSize exclusively controls grain particle scale (never affects contrast)
                float sizeNorm = clamp(uGrainSize, 0.0, 1.0);
                float sizeCurve = sizeNorm * (0.86 + 0.14 * sizeNorm);
                float grainPitch = mix(0.90, 4.10, sizeCurve) * frameResScale;
                vec2 grainCoord = (uprightUv * effFrameRes) / max(0.45, grainPitch);

                // Organic domain-warped dual-lattice coordinates (eliminates regular grid artifacts)
                vec2 warpCoord = grainCoord * 0.53 + vec2(11.7, 23.1);
                vec2 grainWarp = vec2(
                    organicGrainCluster(warpCoord, uSeed + 19.3) - 0.5,
                    organicGrainCluster(warpCoord + vec2(37.2, 14.9), uSeed + 41.7) - 0.5
                ) * 0.42;
                mat2 rot37 = mat2(0.7986355, -0.6018150, 0.6018150, 0.7986355);
                vec2 pA = grainCoord + grainWarp;
                vec2 pB = rot37 * (grainCoord * 1.08 - grainWarp * 0.65) + vec2(29.4, 13.8);

                // (B) SHARPNESS & MICRO-CONTRAST ONLY: uGrainResolution exclusively controls edge crispness
                //     and micro-contrast of the exact same clusters (never changes grain size!)
                float grainSharp = clamp(uGrainResolution, 0.0, 1.0);
                float edgeSteep = smoothstep(0.25, 1.0, grainSharp);

                float gCoreA = grainCellField(pA, uSeed, edgeSteep) - 0.5;
                float gCoreB = grainCellField(pB, uSeed + 53.1, edgeSteep) - 0.5;
                float gCore = (gCoreA * 0.58 + gCoreB * 0.42) * 1.38;

                // Isotropic low-pass on the exact same grain coordinates for soft blur (0%) & edge acutance (100%)
                float gBlurA = (
                    grainCellField(pA + vec2( 0.46,  0.19), uSeed, 0.0) +
                    grainCellField(pA + vec2(-0.46, -0.19), uSeed, 0.0) +
                    grainCellField(pA + vec2(-0.19,  0.46), uSeed, 0.0) +
                    grainCellField(pA + vec2( 0.19, -0.46), uSeed, 0.0)
                ) * 0.25 - 0.5;
                float gBlurB = (
                    grainCellField(pB + vec2( 0.42, -0.22), uSeed + 53.1, 0.0) +
                    grainCellField(pB + vec2(-0.42,  0.22), uSeed + 53.1, 0.0)
                ) * 0.50 - 0.5;
                float gBlur = (gBlurA * 0.58 + gBlurB * 0.42) * 1.38;

                float gSoft = mix(gBlur, gCore, 0.28);
                float gCrisp = gCore + (gCore - gBlur) * 0.78;
                float gShaped = (grainSharp < 0.5)
                    ? mix(gSoft, gCore, grainSharp * 2.0)
                    : mix(gCore, gCrisp, (grainSharp - 0.5) * 2.0);

                // Irregular organic emulsion clumping envelope + roughness
                float clumpEnvelope = organicGrainCluster(grainCoord * 0.43 + vec2(17.3, 9.1), uSeed * 1.37);
                float crystalRough = clamp(uGrainRoughness + max(0.0, uPushProcess) * 0.12, 0.0, 1.0);
                float clumpMod = 1.0 + (clumpEnvelope-.5)*mix(.16,.92,crystalRough);
                float roughBoost = mix(1.0, 1.26, crystalRough);

                float microGain = mix(0.62, 1.48, grainSharp);
                float absG = min(abs(gShaped) * 1.65, 1.4);
                float microShaped = (absG > 0.0001)
                    ? sign(gShaped) * pow(absG, mix(1.18, 0.82, grainSharp)) * 0.78
                    : 0.0;
                float silverSignal = mix(gShaped, microShaped, 0.52) * clumpMod * roughBoost * microGain * 1.72;

                // Subtle color dye-cloud decorrelation locked strictly to the same grain scale & sharpness
                float rDye = (grainCellField(pA + vec2(3.1, 7.4), uSeed + 11.0, edgeSteep * 0.5) - 0.5) * 0.16 * microGain;
                float gDye = (grainCellField(pB + vec2(5.9, 4.2), uSeed + 23.5, edgeSteep * 0.5) - 0.5) * 0.10 * microGain;
                float bDye = (grainCellField(pA + vec2(8.7, 1.9), uSeed + 37.0, edgeSteep * 0.5) - 0.5) * 0.16 * microGain;

                // Multiplicative silver density + subtractive dye cloud transmittance (zero coupling to uGrainSize)
                vec3 grainSignal = vec3(silverSignal) + vec3(rDye, gDye, bDye);
                float densityMod = effectiveGrain * 0.155 * emulsionResponse;
                // High-ISO Chroma Film Grain («Цветное зерно», strictly gated: uBatch11Optics.x > 0.002; zero change when 0.0)
                if (uBatch11Optics.x > 0.002) {
                    float gChroma = clamp(uBatch11Optics.x, 0.0, 1.0);
                    float rIso = (grainCellField(pA * 1.06 + vec2(13.7, 4.3), uSeed + 17.2, edgeSteep) - 0.5) * 2.0;
                    float gIso = (grainCellField(pB * 1.04 + vec2(7.1, 19.8), uSeed + 41.9, edgeSteep) - 0.5) * 2.0;
                    float bIso = (grainCellField(pA * 1.08 + vec2(21.4, 9.5), uSeed + 67.3, edgeSteep) - 0.5) * 2.0;
                    // Zero-mean chroma speckle weighted into shadows & low-midtones (ISO 3200 / 6400 night emulsion physics)
                    vec3 isoRgb = vec3(rIso, gIso, bIso);
                    isoRgb -= vec3(dot(isoRgb, vec3(.2126,.7152,.0722)));
                    float isoShadowWeight = smoothstep(0.008, 0.10, luma + 0.03) * (1.0 - 0.52 * smoothstep(0.42, 0.92, luma));
                    float chromaAmp = gChroma * effectiveGrain * (0.145 + 0.085 * crystalRough) * isoShadowWeight;
                    combined = clamp(combined + isoRgb * chromaAmp, vec3(0.0), vec3(1.0));
                }
                // Compress only the tail of the grain distribution near the channel limits.
                vec3 grainDelta = grainSignal * densityMod * (.48 + .66 * combined);
                vec3 room = max(vec3(0.), mix(combined, 1.-combined, step(vec3(0.),grainDelta)));
                combined += grainDelta * room / (max(room,vec3(.0001)) + abs(grainDelta));
            }

            // 6. Final Stage: Dehancer Optical Vignette (Exposure, Size, Aspect Ratio, Feather)
            float effVig = clamp(uVignette, -1.0, 1.0);
            if (abs(effVig) > 0.002) {
                float aspectScaleX = 1.0 + max(0.0, -uVignetteAspectRatio) * 0.85;
                float aspectScaleY = 1.0 + max(0.0,  uVignetteAspectRatio) * 0.85;
                vec2 vigVec = uprightCenterVec * vec2(aspectScaleX, aspectScaleY) * 2.0;
                float vigDist = length(vigVec);

                float innerRadius = clamp(uVignetteSize * 1.08, 0.08, 1.15);
                float featherSpan = max(0.08, uVignetteFeather * 0.95);
                float vigMask = smoothstep(innerRadius - featherSpan * 0.45, innerRadius + featherSpan * 0.75, vigDist);

                if (effVig < 0.0) {
                    // Optical exposure stop falloff (natural lens cos^4 law emulation)
                    float evDrop = exp2(effVig * 2.15 * vigMask);
                    combined *= clamp(evDrop, 0.06, 1.0);
                } else {
                    // Positive Exposure vignette (translucent optical edge lift)
                    vec3 dreamyEdge = vec3(0.97, 0.96, 1.00);
                    combined = mix(combined, 1.0 - (1.0 - combined) * (1.0 - dreamyEdge * 0.66), vigMask * effVig * 0.78);
                }
            }

            // 7. Interactive Before / After Split-Screen Wipe & Hold-to-Compare Original
            if (uSplitEnabled == 1) {
                if (uSplitPosition >= 0.995 || vTexCoord.x < uSplitPosition) {
                    fragColor = vec4(rawOriginalColor, 1.0);
                    return;
                }
            }

            fragColor = vec4(combined, 1.0);
        }
    """

    // Keep historic profiles available to saved looks without compiling all
    // 83 branches for standard editing. Each variant has its own binary cache key.
    internal val STANDARD_FRAG: String by lazy {
        val start = COMPOSITE_GRAIN_FRAG.indexOf("#ifdef LEGACY_DYES")
        val end = COMPOSITE_GRAIN_FRAG.indexOf("#endif", start)
        COMPOSITE_GRAIN_FRAG.removeRange(start, end + "#endif".length)
            .replace("#define LEGACY_DYES", "")
    }

    val COMPOSITE_GRAIN_FRAG: String = listOf(
        COMPOSITE_GRAIN_FRAG_PART_1,
        COMPOSITE_GRAIN_FRAG_PART_1A,
        COMPOSITE_GRAIN_FRAG_PART_PRINT_DYES,
        COMPOSITE_GRAIN_FRAG_PART_REFERENCE_REGRADE,
        COMPOSITE_GRAIN_FRAG_PART_FABLES,
        COMPOSITE_GRAIN_FRAG_PART_LOOKING_GLASS,
        COMPOSITE_GRAIN_FRAG_PART_MYTH,
        COMPOSITE_LAB,
        COMPOSITE_GRAIN_FRAG_PART_1B,
        COMPOSITE_GRAIN_FRAG_PART_2A,
        COMPOSITE_GRAIN_FRAG_PART_2A2,
        COMPOSITE_GRAIN_FRAG_PART_2B,
        COMPOSITE_GRAIN_FRAG_PART_2C,
        COMPOSITE_GRAIN_FRAG_PART_2C2,
        COMPOSITE_GRAIN_FRAG_PART_2C3,
        COMPOSITE_GRAIN_FRAG_PART_3A,
        COMPOSITE_GRAIN_FRAG_PART_3B,
        COMPOSITE_GRAIN_FRAG_PART_3C,
        COMPOSITE_GRAIN_FRAG_PART_3D,
        COMPOSITE_GRAIN_FRAG_PART_3D2,
        COMPOSITE_GRAIN_FRAG_PART_3E
    ).joinToString("")

    /**
     * Procedural gallery matte & markings-free analog film carrier background shader.
     * Style codes:
     *   0 = Solid matte (White / Black — 100% pure flat matte)
     *   1 = Archival warm baryta paper fiber + soft edge shading
     */
    const val SOLID_MATTE_FRAG = """#version 300 es
        precision highp float;

        in vec2 vTexCoord;

        uniform vec3 uMatteColor;
        uniform int uFrameStyle;
        uniform vec4 uInnerRect;   // (left, top, right, bottom) in 0..1 top-down space
        uniform vec2 uCanvasSize;  // (canvasWidth, canvasHeight) in pixels

        out vec4 fragColor;

        float frameHash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float frameNoise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            vec2 u = f * f * (3.0 - 2.0 * f);
            float a = frameHash21(i);
            float b = frameHash21(i + vec2(1.0, 0.0));
            float c = frameHash21(i + vec2(0.0, 1.0));
            float d = frameHash21(i + vec2(1.0, 1.0));
            return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
        }

        void main() {
            if (uFrameStyle == 0) {
                fragColor = vec4(uMatteColor, 1.0);
                return;
            }

            vec2 px = vTexCoord * uCanvasSize;
            float minSide = max(1.0, min(uCanvasSize.x, uCanvasSize.y));
            vec2 iso = px / minSide;

            float microGrain = (frameNoise(iso * 210.0) - 0.5) * 0.022
                             + (frameNoise(iso * 520.0) - 0.5) * 0.012;
            float broadFiber = (frameNoise(iso * 26.0) - 0.5) * 0.016;

            // uFrameStyle == 1: Archival warm baryta gallery paper
            float edgeDist = min(min(vTexCoord.x, 1.0 - vTexCoord.x), min(vTexCoord.y, 1.0 - vTexCoord.y));
            float outerShade = smoothstep(0.0, 0.09, edgeDist);
            vec3 paper = uMatteColor + vec3(microGrain * 0.85 + broadFiber * 0.75);
            paper *= mix(0.968, 1.0, outerShade);
            fragColor = vec4(clamp(paper, 0.0, 1.0), 1.0);
        }
    """

    /**
     * Alpha-blended seam overlay pass drawn AFTER the photo pipeline ONLY when an archival
     * baryta paper frame is active. Preserves 100% of calibrated photo color across the interior.
     */
    const val GALLERY_FRAME_OVERLAY_FRAG = """#version 300 es
        precision highp float;

        in vec2 vTexCoord;

        uniform int uFrameStyle;
        uniform vec4 uInnerRect;   // (left, top, right, bottom) in 0..1 top-down space
        uniform vec2 uCanvasSize;

        out vec4 fragColor;

        void main() {
            if (uFrameStyle != 1) {
                fragColor = vec4(0.0);
                return;
            }
            vec2 innerMin = uInnerRect.xy * uCanvasSize;
            vec2 innerMax = uInnerRect.zw * uCanvasSize;
            vec2 px = vTexCoord * uCanvasSize;
            if (px.x < innerMin.x - 1.5 || px.x > innerMax.x + 1.5 ||
                px.y < innerMin.y - 1.5 || px.y > innerMax.y + 1.5) {
                fragColor = vec4(0.0);
                return;
            }

            vec2 innerSpan = max(vec2(1.0), innerMax - innerMin);
            float minInner = min(innerSpan.x, innerSpan.y);

            // Archival baryta: ultra-delicate debossed 1.5px inner hairline shadow
            float dLeft = px.x - innerMin.x;
            float dTop = px.y - innerMin.y;
            float dRight = innerMax.x - px.x;
            float dBottom = innerMax.y - px.y;
            float dMin = min(min(dLeft, dRight), min(dTop, dBottom));
            float hairline = 1.0 - smoothstep(0.0, max(1.6, minInner * 0.0024), dMin);
            fragColor = vec4(0.18, 0.16, 0.14, hairline * 0.24);
        }
    """

    /**
     * Pass 0A: True Physical Optical Fisheye Lens Shader (Pre-Emulsion).
     *
     * Operates in true isotropic square-pixel space around the active cropped frame center
     * so 8mm Circular Fisheye renders a mathematically perfect circle on every aspect ratio,
     * while 16mm Diagonal (Equidistant) and Stereographic Cinema projections wrap lines smoothly
     * with radial R/G/B glass dispersion and cos^4(theta) optical illumination falloff.
     *
     * Running before the film pipeline ensures 35mm silver grain stays uniform and crisp
     * instead of stretching into smears at the corners, and curved highlights emit real Halation.
     */
    const val FISHEYE_OPTICS_FRAG = """#version 300 es
        precision highp float;

        in vec2 vTexCoord;

        uniform sampler2D uSourceTex;
        uniform vec2 uTexSize;
        uniform vec2 uCenterUv;
        uniform vec2 uHalfSpanPx;
        uniform float uStrength;
        uniform int uLensType;
        uniform float uZoom;
        uniform float uChroma;
        uniform float uVignette;

        out vec4 fragColor;

        vec2 mapFisheyeSourceUv(vec2 dir, float rnInput, float minHalf, float diagHalf, float strength, float zoom) {
            float rSrcPx = 0.0;
            if (uLensType == 1) {
                // 8mm Circular 180° Fisheye (Equidistant dome projection inscribed inside active frame)
                float thetaMax = mix(0.18, 1.38, strength);
                float rnClamped = clamp(rnInput, 0.0, 1.06);
                float tanMax = max(1e-4, tan(thetaMax));
                float rSrcNorm = tan(clamp(rnClamped * thetaMax, 0.0, 1.50)) / tanMax;
                rSrcPx = rSrcNorm * minHalf;
            } else if (uLensType == 2) {
                // Conformal Stereographic Cinema Fisheye: preserves local circular shapes near frame edges
                float k = mix(0.04, 0.80, strength);
                float rn = min(rnInput / zoom, 1.35);
                float k2 = k * k;
                float denom = max(0.08, 1.0 - k2 * rn * rn);
                float rSrcNorm = (rn * (1.0 - k2)) / denom;
                rSrcPx = rSrcNorm * diagHalf;
            } else {
                // 16mm Diagonal Full-Frame Fisheye (Equidistant: 100% corner-to-corner coverage at zoom=1.0)
                float thetaMax = mix(0.04, 1.30, strength);
                float rn = min(rnInput / zoom, 1.35);
                float tanMax = max(1e-4, tan(thetaMax));
                float rSrcNorm = tan(clamp(rn * thetaMax, 0.0, 1.50)) / tanMax;
                rSrcPx = rSrcNorm * diagHalf;
            }
            vec2 offsetPx = dir * rSrcPx;
            return uCenterUv + (offsetPx / max(uTexSize, vec2(1.0)));
        }

        vec3 sampleCrisp(vec2 uv, vec2 invTexSize, float sharpenAmt) {
            vec3 c = texture(uSourceTex, uv).rgb;
            if (sharpenAmt <= 0.001) return c;
            vec3 n = texture(uSourceTex, uv + vec2(0.0, invTexSize.y)).rgb;
            vec3 s = texture(uSourceTex, uv - vec2(0.0, invTexSize.y)).rgb;
            vec3 e = texture(uSourceTex, uv + vec2(invTexSize.x, 0.0)).rgb;
            vec3 w = texture(uSourceTex, uv - vec2(invTexSize.x, 0.0)).rgb;
            vec3 blur = (n + s + e + w) * 0.25;
            return clamp(c + (c - blur) * sharpenAmt, vec3(0.0), vec3(1.0));
        }

        float boundsMask(vec2 uv, vec2 invTexSize) {
            vec2 edge = min(uv, vec2(1.0) - uv) / max(invTexSize * 1.5, vec2(1e-4));
            return clamp(min(edge.x, edge.y), 0.0, 1.0);
        }

        void main() {
            float strength = clamp(uStrength, 0.0, 1.0);
            if (strength <= 0.001) {
                fragColor = texture(uSourceTex, vTexCoord);
                return;
            }

            vec2 safeTexSize = max(uTexSize, vec2(1.0));
            vec2 invTexSize = 1.0 / safeTexSize;
            vec2 deltaPx = (vTexCoord - uCenterUv) * safeTexSize;
            float rPx = length(deltaPx);
            vec2 dir = (rPx > 1e-4) ? (deltaPx / rPx) : vec2(0.0);

            float minHalf = max(8.0, min(uHalfSpanPx.x, uHalfSpanPx.y));
            float diagHalf = max(8.0, length(uHalfSpanPx));
            float zoom = clamp(uZoom, 0.70, 1.40);

            float barrelMask = 1.0;
            float rnBase = 0.0;
            float rnOptical = 0.0;

            if (uLensType == 1) {
                // True circular image circle with organic optical barrel rim
                float rCircle = max(8.0, minHalf * 0.96 * zoom);
                rnBase = rPx / rCircle;
                rnOptical = clamp(rnBase, 0.0, 1.0);
                float edgeSoft = mix(0.010, 0.048, clamp(uVignette, 0.0, 1.0));
                barrelMask = 1.0 - smoothstep(1.0 - edgeSoft, 1.0 + edgeSoft * 0.35, rnBase);
                if (barrelMask <= 0.0005) {
                    fragColor = vec4(0.012, 0.012, 0.016, 1.0);
                    return;
                }
            } else {
                rnBase = rPx / diagHalf;
                rnOptical = clamp(rnBase / zoom, 0.0, 1.30);
            }

            // Authentic lateral R/G/B refractive dispersion growing smoothly toward lens rim
            float chromaShift = clamp(uChroma, 0.0, 1.0) * 0.024 * pow(rnOptical, 1.65) * (0.30 + 0.70 * strength);
            float crispAmt = 0.24 * strength * smoothstep(0.15, 0.85, rnOptical);

            vec2 uvG = mapFisheyeSourceUv(dir, rnBase, minHalf, diagHalf, strength, zoom);
            vec2 uvR = mapFisheyeSourceUv(dir, rnBase * (1.0 - chromaShift), minHalf, diagHalf, strength, zoom);
            vec2 uvB = mapFisheyeSourceUv(dir, rnBase * (1.0 + chromaShift), minHalf, diagHalf, strength, zoom);

            float mR = boundsMask(uvR, invTexSize);
            float mG = boundsMask(uvG, invTexSize);
            float mB = boundsMask(uvB, invTexSize);

            vec3 safeG = sampleCrisp(clamp(uvG, vec2(0.0), vec2(1.0)), invTexSize, crispAmt);
            float chR = texture(uSourceTex, clamp(uvR, vec2(0.0), vec2(1.0))).r;
            float chB = texture(uSourceTex, clamp(uvB, vec2(0.0), vec2(1.0))).b;

            vec3 rgb = vec3(
                mix(safeG.r, chR, step(0.0005, chromaShift)) * mR,
                safeG.g * mG,
                mix(safeG.b, chB, step(0.0005, chromaShift)) * mB
            );

            // Physical cosine-fourth (cos^4 theta) optical illumination falloff
            float thetaVig = clamp(rnOptical * mix(0.32, 1.12, strength), 0.0, 1.46);
            float cosT = cos(thetaVig);
            float cos4 = cosT * cosT * cosT * cosT;
            float vigGain = mix(1.0, mix(0.16, 1.0, cos4), clamp(uVignette, 0.0, 1.0) * (0.35 + 0.65 * strength));

            vec3 outRgb = mix(vec3(0.012, 0.012, 0.016), rgb * vigGain, barrelMask);
            fragColor = vec4(outRgb, 1.0);
        }
    """
}
