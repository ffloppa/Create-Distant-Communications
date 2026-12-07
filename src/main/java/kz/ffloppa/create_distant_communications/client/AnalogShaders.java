package kz.ffloppa.create_distant_communications.client;

import com.mojang.blaze3d.shaders.Uniform;
import net.minecraft.client.renderer.ShaderInstance;
import org.jetbrains.annotations.Nullable;

public final class AnalogShaders {
    @Nullable
    public static ShaderInstance analogInterference;

    private AnalogShaders() {
    }

    @Nullable
    public static ShaderInstance getAnalogInterferenceShader() {
        return analogInterference;
    }

    public static void prepareUniforms(float gameTime, float rainLevel, float thunderLevel,
                                      float signalQuality, float lightningFlash) {
        ShaderInstance shader = analogInterference;
        if (shader == null) {
            return;
        }
        setFloat(shader, "GameTime", gameTime);
        setFloat(shader, "RainLevel", rainLevel);
        setFloat(shader, "ThunderLevel", thunderLevel);
        setFloat(shader, "SignalQuality", signalQuality);
        setFloat(shader, "LightningFlash", lightningFlash);
    }

    private static void setFloat(ShaderInstance shader, String name, float value) {
        Uniform u = shader.getUniform(name);
        if (u != null) {
            u.set(value);
        }
    }
}
