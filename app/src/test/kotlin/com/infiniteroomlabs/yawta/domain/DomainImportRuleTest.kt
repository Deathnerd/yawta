package com.infiniteroomlabs.yawta.domain

import com.infiniteroomlabs.yawta.AppContainer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.File
import java.util.zip.ZipFile

/**
 * Spec section 9: `domain` imports neither `android.*` nor `androidx.*`. The
 * rule reads the compiled classes, so a fully qualified reference without an
 * import is caught too.
 */
class DomainImportRuleTest {
    @Test
    fun happy_domain_classes_reference_neither_android_nor_androidx() {
        val classes = compiledDomainClasses()

        val violations =
            classes.flatMap { (name, bytes) ->
                constantPoolStrings(bytes)
                    .filter { namesAndroidType(it) && it !in COMPILER_INSERTED }
                    .map { "$name -> $it" }
            }

        assertEquals("domain must not use android.* or androidx.*", emptyList<String>(), violations)
    }

    /** Every class file under the domain package of the app's main output. */
    private fun compiledDomainClasses(): List<Pair<String, ByteArray>> {
        // Any main class locates the main output; AppContainer is one.
        val codeSource = AppContainer::class.java.protectionDomain?.codeSource
        val location = requireNotNull(codeSource?.location) { "the main classes have no code source" }
        val root = File(location.toURI())
        assertTrue("main classes not found at $root", root.exists())
        return if (root.isDirectory) {
            val domain = root.resolve(DOMAIN_PATH)
            domain
                .walkTopDown()
                .filter { it.isFile && it.extension == "class" }
                .map { it.relativeTo(root).invariantSeparatorsPath to it.readBytes() }
                .toList()
        } else {
            ZipFile(root).use { jar ->
                jar
                    .entries()
                    .asSequence()
                    .filter { it.name.startsWith("$DOMAIN_PATH/") && it.name.endsWith(".class") }
                    .map { entry -> entry.name to jar.getInputStream(entry).use { it.readBytes() } }
                    .toList()
            }
        }
    }

    /** The UTF-8 entries of a class file's constant pool (JVMS 4.4). */
    private fun constantPoolStrings(bytes: ByteArray): List<String> {
        val input = DataInputStream(ByteArrayInputStream(bytes))
        check(input.readInt() == CLASS_MAGIC) { "not a class file" }
        input.skipBytes(4) // minor and major version
        val count = input.readUnsignedShort()
        val strings = mutableListOf<String>()
        var index = 1
        while (index < count) {
            when (val tag = input.readUnsignedByte()) {
                1 -> {
                    strings += input.readUTF()
                }

                3, 4 -> {
                    input.skipBytes(4)
                }

                5, 6 -> {
                    input.skipBytes(8)
                    index++ // long and double take two slots
                }

                7, 8, 16, 19, 20 -> {
                    input.skipBytes(2)
                }

                15 -> {
                    input.skipBytes(3)
                }

                9, 10, 11, 12, 17, 18 -> {
                    input.skipBytes(4)
                }

                else -> {
                    error("unknown constant pool tag $tag")
                }
            }
            index++
        }
        return strings
    }

    /** True for an internal class name or a descriptor that names an Android type. */
    private fun namesAndroidType(entry: String): Boolean = ANDROID_TYPE.containsMatchIn(entry)

    private companion object {
        const val DOMAIN_PATH = "com/infiniteroomlabs/yawta/domain"
        const val CLASS_MAGIC = 0xCAFEBABE.toInt()
        val ANDROID_TYPE = Regex("""(^|[L\[(;])androidx?/""")

        // The Compose compiler plugin runs on the whole module and marks every
        // class with this class-file-only annotation. The source never names
        // it, and nothing loads it at run time.
        val COMPILER_INSERTED = setOf("Landroidx/compose/runtime/internal/StabilityInferred;")
    }
}
