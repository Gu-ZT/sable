package dev.ryanhcode.sable.render.sky_light_shadow;

public class SableSkyLightShadows {

    public static final float SHADOW_VOLUME_SIZE = 256f / 2f;

    private static boolean isRenderingShadowMap = false;
    private static boolean isEnabled = false;

    public static boolean isEnabled() {
        return isEnabled;
    }

    public static void setIsEnabled(final boolean isEnabled) {
        SableSkyLightShadows.isEnabled = isEnabled;
    }

    public static boolean renderingShadowMap() {
        return isRenderingShadowMap;
    }
}
