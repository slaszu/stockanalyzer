package pl.slaszu.stockanalyzer.infrastructure.chart

import org.springframework.aot.hint.*
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.ImportRuntimeHints

@Configuration
@ImportRuntimeHints(BatikRuntimeHints::class, LinuxFontRuntimeHints::class)
class ChartConfiguration

class BatikRuntimeHints : RuntimeHintsRegistrar {
    override fun registerHints(hints: RuntimeHints, classLoader: ClassLoader?) {
        // Batik resources (XMLResourceDescriptor.properties, UserAgentStyleSheet.css, DTDs, etc.)
        hints.resources().registerPattern("org/apache/batik/.*")
        hints.resources().registerPattern("META-INF/services/org.apache.batik.*")
        hints.resources().registerPattern("META-INF/imports/script.txt")
        hints.resources().registerPattern("letsPlotKotlinAPI/.*")

        // Batik i18n ResourceBundles
        listOf(
            "org.apache.batik.anim.resources.Messages",
            "org.apache.batik.ext.awt.image.spi.resources.Messages",
            "org.apache.batik.ext.swing.resources.Messages",
            "org.apache.batik.bridge.resources.Messages",
            "org.apache.batik.css.engine.resources.Messages",
            "org.apache.batik.css.engine.value.resources.Messages",
            "org.apache.batik.css.parser.resources.Messages",
            "org.apache.batik.dom.resources.Messages",
            "org.apache.batik.parser.resources.Messages",
            "org.apache.batik.parser.style.resources.Messages",
            "org.apache.batik.script.rhino.resources.messages",
            "org.apache.batik.dom.svg.resources.Messages",
            "org.apache.batik.svggen.font.resources.Messages",
            "org.apache.batik.transcoder.image.resources.Messages",
            "org.apache.batik.util.io.resources.Messages",
            "org.apache.batik.util.resources.Messages",
            "org.apache.batik.xml.scanner.resources.Messages",
        ).forEach { bundle ->
            hints.resources().registerResourceBundle(bundle)
        }

        // Batik classes instantiated dynamically via Class.forName / META-INF/services
        listOf(
            "org.apache.batik.css.parser.Parser",
            "org.apache.batik.ext.awt.image.GraphicsUtil",
            "org.apache.batik.bridge.RhinoInterpreterFactory",
            "org.apache.batik.ext.awt.image.codec.imageio.ImageIOPNGImageWriter",
            "org.apache.batik.ext.awt.image.codec.imageio.ImageIOTIFFImageWriter",
            "org.apache.batik.ext.awt.image.codec.imageio.ImageIOJPEGImageWriter",
            "org.apache.batik.ext.awt.image.codec.png.PNGRegistryEntry",
            "org.apache.batik.ext.awt.image.codec.imageio.ImageIOJPEGRegistryEntry",
            "org.apache.batik.ext.awt.image.codec.imageio.ImageIOPNGRegistryEntry",
            "org.apache.batik.ext.awt.image.codec.imageio.ImageIOTIFFRegistryEntry",
            "org.apache.batik.ext.awt.image.codec.png.PNGTranscoderInternalCodecWriteAdapter",
            "org.apache.batik.transcoder.image.PNGTranscoderImageIOWriteAdapter",
            "org.apache.batik.ext.awt.image.codec.imageio.TIFFTranscoderImageIOWriteAdapter",
        ).forEach { className ->
            hints.reflection().registerType(
                TypeReference.of(className),
                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                MemberCategory.INVOKE_DECLARED_METHODS,
            )
        }

    }
}

/** JNI metadata required by the JDK 25 Linux font manager used by Batik's SVG renderer. */
class LinuxFontRuntimeHints : RuntimeHintsRegistrar {
    override fun registerHints(hints: RuntimeHints, classLoader: ClassLoader?) {
        val jniMembers = arrayOf(
            MemberCategory.ACCESS_DECLARED_FIELDS,
            MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
            MemberCategory.INVOKE_DECLARED_METHODS,
        )

        // SunFontManager.initIDs(), FontConfigManager.getFontConfig(), and the font scaler
        // dependencies perform JNI lookups for these types. Register each superclass too,
        // since GetMethodID can resolve inherited methods such as FontStrike.getGlyphMetrics(int).
        listOf(
            "sun.font.TrueTypeFont",
            "sun.font.Type1Font",
            "sun.font.StrikeMetrics",
            "sun.font.GlyphList",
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
