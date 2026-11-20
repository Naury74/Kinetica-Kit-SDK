package com.naury.kinetica.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * 밝은 판과 어두운 판을 짝지은 표면. `KineticaTheme(surface = KAdaptiveSurfaces.Clean)`처럼 넘기면 테마의 `darkTheme`에 맞는 쪽을 쓴다.
 * 단색과 톤 표면은 스스로 다크 모드를 따라가지 않으므로, 다크 모드를 지원하는 앱은 [SurfaceStyle] 하나 대신 이 짝을 넘긴다.
 *
 * 컴포넌트 하나나 [KineticaScaffold]에 줄 때는 `surface = KAdaptiveSurfaces.Clean.current`처럼 지금 테마 밝기로 고른 값을 넘긴다.
 *
 * @property light 밝은 테마에서 쓸 표면
 * @property dark 다크 테마에서 쓸 표면
 */
@Immutable
public class KAdaptiveSurface(public val light: SurfaceStyle, public val dark: SurfaceStyle) {
    /** [darkTheme]에 맞는 표면 */
    public fun pick(darkTheme: Boolean): SurfaceStyle = if (darkTheme) dark else light

    /** 지금 테마 밝기([KineticaTheme.isDarkTheme])에 맞는 표면 */
    public val current: SurfaceStyle
        @Composable
        @ReadOnlyComposable
        get() = pick(KineticaTheme.isDarkTheme)

    override fun equals(other: Any?): Boolean = other is KAdaptiveSurface && light == other.light && dark == other.dark

    override fun hashCode(): Int = light.hashCode() * 31 + dark.hashCode()

    override fun toString(): String = "KAdaptiveSurface(light=$light, dark=$dark)"
}

/**
 * 밝기에 따라 바뀌는 표면 프리셋. 각 값은 [SurfaceStyles]의 같은 이름 밝은 판과 `Dark` 판을 짝지은 것이다.
 *
 * ```kotlin
 * KineticaTheme(surface = KAdaptiveSurfaces.Clean) { App() }
 * ```
 */
public object KAdaptiveSurfaces {
    /** [SurfaceStyles.CleanLight]와 [SurfaceStyles.CleanDark] */
    @JvmField public val Clean: KAdaptiveSurface = KAdaptiveSurface(SurfaceStyles.CleanLight, SurfaceStyles.CleanDark)

    /** [SurfaceStyles.OneUi]와 [SurfaceStyles.OneUiDark] */
    @JvmField public val OneUi: KAdaptiveSurface = KAdaptiveSurface(SurfaceStyles.OneUi, SurfaceStyles.OneUiDark)

    /** [SurfaceStyles.Material]과 [SurfaceStyles.MaterialDark]. 호스트 색 체계를 따르려면 `SurfaceStyles.material(colorScheme)`을 쓴다. */
    @JvmField public val Material: KAdaptiveSurface = KAdaptiveSurface(SurfaceStyles.Material, SurfaceStyles.MaterialDark)

    /** [SurfaceStyles.LiteGlass]와 [SurfaceStyles.LiteGlassDark] */
    @JvmField public val LiteGlass: KAdaptiveSurface = KAdaptiveSurface(SurfaceStyles.LiteGlass, SurfaceStyles.LiteGlassDark)

    /** [SurfaceStyles.Tonal]과 [SurfaceStyles.TonalDark] */
    @JvmField public val Tonal: KAdaptiveSurface = KAdaptiveSurface(SurfaceStyles.Tonal, SurfaceStyles.TonalDark)

    /** [SurfaceStyles.Liquid]와 [SurfaceStyles.LiquidDark]. [KineticaTheme]의 기본 표면과 같다. */
    @JvmField public val Liquid: KAdaptiveSurface = KAdaptiveSurface(SurfaceStyles.Liquid, SurfaceStyles.LiquidDark)

    /** [SurfaceStyles.Acrylic]과 [SurfaceStyles.AcrylicDark] */
    @JvmField public val Acrylic: KAdaptiveSurface = KAdaptiveSurface(SurfaceStyles.Acrylic, SurfaceStyles.AcrylicDark)

    /** [SurfaceStyles.OneUiGlass]와 [SurfaceStyles.OneUiGlassDark] */
    @JvmField public val OneUiGlass: KAdaptiveSurface = KAdaptiveSurface(SurfaceStyles.OneUiGlass, SurfaceStyles.OneUiGlassDark)

    /** [SurfaceStyles.Mica]와 [SurfaceStyles.MicaDark] */
    @JvmField public val Mica: KAdaptiveSurface = KAdaptiveSurface(SurfaceStyles.Mica, SurfaceStyles.MicaDark)

    /** [SurfaceStyles.MaterialGlass]와 [SurfaceStyles.MaterialGlassDark] */
    @JvmField public val MaterialGlass: KAdaptiveSurface = KAdaptiveSurface(SurfaceStyles.MaterialGlass, SurfaceStyles.MaterialGlassDark)

    /** [SurfaceStyles.BarGlass]와 [SurfaceStyles.BarGlassDark] */
    @JvmField public val BarGlass: KAdaptiveSurface = KAdaptiveSurface(SurfaceStyles.BarGlass, SurfaceStyles.BarGlassDark)

    /** [accent]를 섞은 밝은 톤 표면과 어두운 톤 표면 */
    @JvmStatic
    public fun tonal(accent: Color): KAdaptiveSurface =
        KAdaptiveSurface(SurfaceStyles.tonal(accent), SurfaceStyles.tonal(accent, dark = true))
}
