package pl.slaszu.stockanalyzer.infrastructure.chart

import org.springframework.aot.hint.*
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.ImportRuntimeHints

@Configuration
@ImportRuntimeHints(LetsPlotRuntimeHints::class, LinuxFontRuntimeHints::class)
class ChartConfiguration

class LetsPlotRuntimeHints : RuntimeHintsRegistrar {
    override fun registerHints(hints: RuntimeHints, classLoader: ClassLoader?) {
        // lets-plot-kotlin-jvm reads version metadata from this resource.
        // Kandy 0.8.x / lets-plot-image-export 4.7.3 renders via AWT/plot-raster (no Batik).
        hints.resources().registerPattern("letsPlotKotlinAPI/.*")
    }
}

/** JNI metadata required by JDK 25 AWT / Linux font manager used by lets-plot's PNG renderer. */
class LinuxFontRuntimeHints : RuntimeHintsRegistrar {
    override fun registerHints(hints: RuntimeHints, classLoader: ClassLoader?) {
        val jniMembers = arrayOf(
            MemberCategory.ACCESS_DECLARED_FIELDS,
            MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
            MemberCategory.INVOKE_DECLARED_METHODS,
        )

        // libawt JNI_OnLoad, AWT image/Java2D initIDs(), GraphicsPrimitiveMgr.initIDs(),
        // and SpanClipRenderer.initIDs() perform JNI lookups for these types.
        listOf(
            "java.awt.AlphaComposite",
            "java.awt.Color",
            "java.awt.Font",
            "java.awt.FontMetrics",
            "java.awt.GraphicsEnvironment",
            "java.awt.geom.AffineTransform",
            "java.awt.geom.Path2D",
            "java.awt.geom.Path2D\$Float",
            "java.awt.image.BufferedImage",
            "java.awt.image.ColorModel",
            "java.awt.image.ComponentColorModel",
            "java.awt.image.DirectColorModel",
            "java.awt.image.IndexColorModel",
            "java.awt.image.PackedColorModel",
            "java.awt.image.Raster",
            "java.awt.image.SampleModel",
            "java.awt.image.SinglePixelPackedSampleModel",
            "sun.awt.FontDescriptor",
            "sun.awt.PlatformFont",
            "sun.awt.SunHints",
            "sun.awt.image.BufImgSurfaceData",
            "sun.awt.image.BufImgSurfaceData\$ICMColorData",
            "sun.awt.image.ByteComponentRaster",
            "sun.awt.image.BytePackedRaster",
            "sun.awt.image.IntegerComponentRaster",
            "sun.awt.image.ShortComponentRaster",
            "sun.awt.image.SunWritableRaster",
            "sun.java2d.Disposer",
            "sun.java2d.InvalidPipeException",
            "sun.java2d.NullSurfaceData",
            "sun.java2d.SunGraphics2D",
            "sun.java2d.SurfaceData",
            "sun.java2d.loops.Blit",
            "sun.java2d.loops.BlitBg",
            "sun.java2d.loops.CompositeType",
            "sun.java2d.loops.DrawGlyphList",
            "sun.java2d.loops.DrawGlyphListAA",
            "sun.java2d.loops.DrawGlyphListLCD",
            "sun.java2d.loops.DrawLine",
            "sun.java2d.loops.DrawParallelogram",
            "sun.java2d.loops.DrawPath",
            "sun.java2d.loops.DrawPolygons",
            "sun.java2d.loops.DrawRect",
            "sun.java2d.loops.FillParallelogram",
            "sun.java2d.loops.FillPath",
            "sun.java2d.loops.FillRect",
            "sun.java2d.loops.FillSpans",
            "sun.java2d.loops.GraphicsPrimitive",
            "sun.java2d.loops.GraphicsPrimitiveMgr",
            "sun.java2d.loops.MaskBlit",
            "sun.java2d.loops.MaskFill",
            "sun.java2d.loops.ScaledBlit",
            "sun.java2d.loops.SurfaceType",
            "sun.java2d.loops.TransformHelper",
            "sun.java2d.loops.XORComposite",
            "sun.java2d.pipe.Region",
            "sun.java2d.pipe.RegionIterator",
            "sun.java2d.pipe.ShapeSpanIterator",
            "sun.java2d.pipe.SpanClipRenderer",
        ).forEach { className ->
            hints.jni().registerType(TypeReference.of(className), *jniMembers)
        }

        // SunFontManager.initIDs(), FreetypeFontScaler.initIDs(), FontConfigManager.getFontConfig(),
        // and the font scaler dependencies perform JNI lookups for these types. Register each superclass
        // too, since GetMethodID can resolve inherited methods such as FontStrike.getGlyphMetrics(int).
        listOf(
            "sun.font.TrueTypeFont",
            "sun.font.Type1Font",
            "sun.font.FreetypeFontScaler",
            "sun.font.StrikeMetrics",
            "sun.font.GlyphList",
            "sun.font.GlyphLayout\$GVData",
            "sun.font.FontUtilities",
            "sun.font.Font2D",
            "sun.font.CharToGlyphMapper",
            "sun.font.FontStrike",
            "sun.font.PhysicalStrike",
            "sun.font.PhysicalFont",
            "sun.font.FileFont",
            "sun.font.SunFontManager",
            "sun.font.FontManagerFactory",
            "sun.font.FontConfigManager",
            "sun.font.FontConfigManager\$FcCompFont",
            "sun.font.FontConfigManager\$FontConfigFont",
            "sun.font.FontConfigManager\$FontConfigInfo",
            "java.awt.geom.Point2D\$Float",
            "java.awt.geom.Rectangle2D\$Float",
            "java.awt.geom.GeneralPath",
        ).forEach { className ->
            hints.jni().registerType(TypeReference.of(className), *jniMembers)
        }

        // Keep the JNI signatures explicit for members looked up by initIDs().
        hints.jni().registerType(TypeReference.of("sun.font.FontStrike")) {
            it.withMethod(
                "getGlyphMetrics",
                listOf(TypeReference.of("int")),
                ExecutableMode.INVOKE,
            )
        }
        hints.jni().registerType(TypeReference.of("sun.font.PhysicalStrike")) {
            it.withMethod(
                "getGlyphPoint",
                listOf(TypeReference.of("int"), TypeReference.of("int")),
                ExecutableMode.INVOKE,
            ).withMethod(
                "adjustPoint",
                listOf(TypeReference.of("java.awt.geom.Point2D\$Float")),
                ExecutableMode.INVOKE,
            ).withField("pScalerContext")
        }

    }
}
