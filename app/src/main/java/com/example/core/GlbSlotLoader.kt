package com.example.core

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val GLB_MAGIC_GLTF = 0x46546C67 // "glTF" little-endian
private const val GLB_HEADER_BYTES = 12
private const val MAX_SINGLE_SLOT_BYTES = 16 * 1024 * 1024 // 16 MB low-RAM guard

/**
 * Disposable in-memory holder for a single loaded .glb buffer.
 * Calling [dispose] immediately nulls out the backing byte array so RAM can be reclaimed.
 */
class GlbBufferResource(
    override val label: String,
    val sourcePath: String,
    val byteSize: Int,
    val gltfVersion: Int,
    val isValidGlbHeader: Boolean,
    private var backingBytes: ByteArray?,
) : DisposableResource {

    val isReleased: Boolean
        get() = backingBytes == null

    override fun dispose() {
        backingBytes = null
    }
}

sealed interface GlbLoadResult {
    /** Slot has no .glb path configured; mounts clean empty placeholder stage. */
    data object EmptyPlaceholder : GlbLoadResult

    /** Single .glb payload read into a disposable memory resource on demand. */
    data class Loaded(
        val resource: GlbBufferResource,
        val sourceType: String,
    ) : GlbLoadResult

    /** Path configured, but file/asset not found or exceeded safety limit. */
    data class FallbackPlaceholder(
        val attemptedPath: String,
        val reason: String,
    ) : GlbLoadResult
}

/**
 * Lightweight on-demand loader for a single local or bundled-asset `.glb` file.
 * Zero caching, zero background polling, zero multi-model preloading.
 */
object GlbSlotLoader {

    suspend fun loadSingleSlot(
        context: Context,
        slot: ModelSlot,
    ): GlbLoadResult = withContext(Dispatchers.IO) {
        val rawPath = slot.modelPath.trim()
        if (rawPath.isEmpty()) return@withContext GlbLoadResult.EmptyPlaceholder

        try {
            val (sourceType, stream) = openStreamForPath(context, rawPath)
                ?: return@withContext GlbLoadResult.FallbackPlaceholder(
                    attemptedPath = rawPath,
                    reason = "No .glb found at \"$rawPath\" (mounted empty placeholder)",
                )

            stream.use { input ->
                val bytes = readBounded(input, MAX_SINGLE_SLOT_BYTES)
                    ?: return@withContext GlbLoadResult.FallbackPlaceholder(
                        attemptedPath = rawPath,
                        reason = "File exceeds 16 MB low-RAM guard (mounted empty placeholder)",
                    )

                val header = inspectGlbHeader(bytes)
                val resource = GlbBufferResource(
                    label = "${slot.id}.glb",
                    sourcePath = rawPath,
                    byteSize = bytes.size,
                    gltfVersion = header.version,
                    isValidGlbHeader = header.isValidMagic,
                    backingBytes = bytes,
                )
                GlbLoadResult.Loaded(
                    resource = resource,
                    sourceType = sourceType,
                )
            }
        } catch (err: Exception) {
            GlbLoadResult.FallbackPlaceholder(
                attemptedPath = rawPath,
                reason = err.message ?: "Unable to read \"$rawPath\"",
            )
        }
    }

    private fun openStreamForPath(context: Context, rawPath: String): Pair<String, InputStream>? {
        return when {
            rawPath.startsWith("content://") -> {
                val uri = Uri.parse(rawPath)
                val stream = context.contentResolver.openInputStream(uri) ?: return null
                "Content URI" to stream
            }

            rawPath.startsWith("file://") -> {
                val path = Uri.parse(rawPath).path ?: return null
                val file = File(path)
                if (!file.exists() || !file.isFile) return null
                "Local File" to file.inputStream()
            }

            rawPath.startsWith("/") -> {
                val file = File(rawPath)
                if (!file.exists() || !file.isFile) return null
                "Local File" to file.inputStream()
            }

            else -> {
                val normalized = rawPath.removePrefix("assets/").removePrefix("./")
                runCatching { "Bundled Asset" to context.assets.open(normalized) }.getOrNull()
            }
        }
    }

    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    data class GlbHeaderInfo(
        val isValidMagic: Boolean,
        val version: Int,
        val declaredLength: Int,
    )

    fun inspectGlbHeader(bytes: ByteArray): GlbHeaderInfo {
        if (bytes.size < GLB_HEADER_BYTES) {
            return GlbHeaderInfo(isValidMagic = false, version = 0, declaredLength = bytes.size)
        }
        val buffer = ByteBuffer.wrap(bytes, 0, GLB_HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buffer.int
        val version = buffer.int
        val declaredLength = buffer.int
        return GlbHeaderInfo(
            isValidMagic = magic == GLB_MAGIC_GLTF,
            version = version,
            declaredLength = declaredLength,
        )
    }
}
