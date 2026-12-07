#version 150

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float GameTime;
uniform float RainLevel;
uniform float ThunderLevel;
uniform float SignalQuality;
uniform float LightningFlash;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

float hash11(float p) {
    p = fract(p * 0.1031);
    p *= p + 33.33;
    p *= p + p;
    return fract(p);
}

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

void main() {
    float t = GameTime * 1200.0;
    float rain = clamp(RainLevel, 0.0, 1.0);
    float thunder = clamp(ThunderLevel, 0.0, 1.0);
    float quality = clamp(SignalQuality, 0.0, 1.0);
    float flash = clamp(LightningFlash, 0.0, 1.0);

    vec2 uv = texCoord0;

    // Brief TV vertical sync roll during lightning EMP surge
    if (flash > 0.01) {
        uv.y = fract(uv.y + flash * 0.18 * sin(t * 0.7));
    }

    // Classic analog TV horizontal scanline wobble / sync tear (no color split)
    float scanRow = floor(uv.y * 120.0);
    float rainWobble = rain * 0.0028 * sin(uv.y * 130.0 + t * 20.0);
    float tearTrigger = step(0.66 - thunder * 0.32, hash11(floor(t * 11.0) + floor(uv.y * 30.0) * 0.41));
    float thunderTear = (thunder * 0.032 + flash * 0.065) * tearTrigger * (hash11(scanRow + floor(t * 27.0)) * 2.0 - 1.0);
    float weakWobble = (1.0 - quality) * 0.008 * sin(uv.y * 24.0 + t * 12.0);

    uv.x = clamp(uv.x + rainWobble + thunderTear + weakWobble, 0.0, 1.0);

    vec4 texSample = texture(Sampler0, uv);
    vec3 color = texSample.rgb;

    // Subtle analog CRT scanlines
    float scanline = 0.96 + 0.04 * sin(texCoord0.y * 180.0 * 3.14159265);
    color *= scanline;

    // Translucent rolling AC hum interference bars during rain/thunder
    float humWave = sin(texCoord0.y * 12.0 - t * 2.6) * 0.5 + 0.5;
    float humStrength = rain * 0.13 + thunder * 0.22;
    color *= 1.0 - humStrength * pow(humWave, 3.0);

    // Gentle atmospheric contrast/saturation softening during rain & thunder
    float luma = dot(color, vec3(0.299, 0.587, 0.114));
    color = mix(color, vec3(luma), rain * 0.22 + thunder * 0.28);

    // Rolling horizontal TV snow tear band in thunder
    float bandPos = fract(t * 0.21);
    float bandMask = thunder * smoothstep(0.065, 0.0, abs(texCoord0.y - bandPos));

    // Horizontal white/black snow streak lines triggered on tear rows
    float streakNoise = hash12(vec2(floor(texCoord0.x * 90.0) + t * 19.0, scanRow + floor(t * 17.0)));
    float streakMask = (thunder * 0.55 + rain * 0.18) * tearTrigger;

    // Monochrome grayscale TV static snow
    float snow = hash12(floor(texCoord0 * vec2(160.0, 120.0)) + vec2(t * 19.7, t * 37.3));
    float snowAlpha = clamp(
        rain * 0.16 +
        thunder * 0.28 +
        bandMask * 0.72 +
        flash * 0.65 +
        (1.0 - smoothstep(0.0, 0.30, quality)) * 0.95,
        0.0,
        1.0
    );

    vec3 tvStatic = vec3(snow);
    if (flash > 0.05) {
        tvStatic = mix(tvStatic, vec3(0.88), flash * 0.45);
    }

    color = mix(color, vec3(streakNoise), clamp(streakMask * 0.65, 0.0, 0.75));
    color = mix(color, tvStatic, snowAlpha);

    fragColor = vec4(color, texSample.a) * vertexColor * ColorModulator;
}
