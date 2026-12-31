package com.ronnyapps.ronnybrowser.download

import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

data class EmbeddedRonnyLinks(
    val sourcePageUrl: String? = null,
    val downloadUrl: String? = null
)

/**
 * Pure-Kotlin lossless ISO BMFF (`mp4` / `m4v` / `m4a`) metadata embedder/reader and streaming SHA-256 helper.
 * Embeds `ronny_source_url` & `ronny_download_url` inside `moov/udta/rnny` without re-encoding a single frame.
 * When `moov` sits before `mdat`, safely patches all `stco` / `co64` chunk offsets by +delta so playback stays flawless.
 */
object Mp4MetadataHelper {
    private const val BOX_TYPE_FTYP = "ftyp"
    private const val BOX_TYPE_MOOV = "moov"
    private const val BOX_TYPE_UDTA = "udta"
    private const val BOX_TYPE_RNNY = "rnny"
    private const val BOX_TYPE_STCO = "stco"
    private const val BOX_TYPE_CO64 = "co64"
    private const val MAX_MOOV_IN_MEMORY = 24L * 1024L * 1024L
    private const val HASH_BUFFER_SIZE = 64 * 1024

    private val SUPPORTED_EXTENSIONS = setOf("mp4", "m4v", "m4a")

    private val CONTAINER_BOXES = setOf("moov", "trak", "mdia", "minf", "stbl", "udta", "edts", "dinf")

    fun supportsEmbedding(fileNameOrExt: String): Boolean {
        val ext = fileNameOrExt.substringAfterLast('.', fileNameOrExt).lowercase()
        return ext in SUPPORTED_EXTENSIONS
    }

    fun computeSha256(file: File): String? {
        if (!file.exists() || !file.isFile || file.length() <= 0L) return null
        return runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(HASH_BUFFER_SIZE)
            BufferedInputStream(FileInputStream(file), HASH_BUFFER_SIZE).use { inp ->
                while (true) {
                    val r = inp.read(buf)
                    if (r == -1) break
                    md.update(buf, 0, r)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }

    fun readRonnyMetadata(file: File): EmbeddedRonnyLinks? {
        if (!file.exists() || file.length() < 16L) return null
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val fileSize = raf.length()
                val moov = findTopLevelBox(raf, fileSize, BOX_TYPE_MOOV) ?: return@use null
                if (moov.size <= 8L || moov.size > MAX_MOOV_IN_MEMORY) return@use null
                val moovBytes = ByteArray(moov.size.toInt())
                raf.seek(moov.offset)
                raf.readFully(moovBytes)
                extractRnnyFromMoov(moovBytes)
            }
        }.getOrNull()
    }

    /**
     * Losslessly embeds `ronny_source_url` & `ronny_download_url` into `moov/udta/rnny`.
     * Returns true if embedded successfully, false if container isn't a supported/safe MP4.
     */
    fun embedRonnyMetadata(
        file: File,
        sourcePageUrl: String?,
        downloadUrl: String?
    ): Boolean {
        if (sourcePageUrl.isNullOrBlank() && downloadUrl.isNullOrBlank()) return false
        if (!file.exists() || file.length() < 16L) return false
        if (!supportsEmbedding(file.name)) return false

        return runCatching {
            val payloadJson = JSONObject().apply {
                if (!sourcePageUrl.isNullOrBlank()) put("ronny_source_url", sourcePageUrl)
                if (!downloadUrl.isNullOrBlank()) put("ronny_download_url", downloadUrl)
            }.toString().toByteArray(Charsets.UTF_8)

            // Guard against absurd payloads
            if (payloadJson.size > 16 * 1024) return false

            var moovOffset = -1L
            var moovSize = -1L
            var moovHeaderSize = 8
            var fileSize = 0L
            var hasFtyp = false
            var oldMoovBytes: ByteArray? = null

            RandomAccessFile(file, "r").use { raf ->
                fileSize = raf.length()
                val ftyp = findTopLevelBox(raf, fileSize, BOX_TYPE_FTYP)
                hasFtyp = ftyp != null
                if (!hasFtyp) return false

                val moov = findTopLevelBox(raf, fileSize, BOX_TYPE_MOOV) ?: return false
                if (moov.headerSize != 8 || moov.size <= 8L || moov.size > MAX_MOOV_IN_MEMORY) return false
                moovOffset = moov.offset
                moovSize = moov.size
                moovHeaderSize = moov.headerSize
                oldMoovBytes = ByteArray(moovSize.toInt()).also {
                    raf.seek(moovOffset)
                    raf.readFully(it)
                }
            }

            val origMoov = oldMoovBytes ?: return false
            val newRnnyBox = buildBox(BOX_TYPE_RNNY, payloadJson)
            val newMoov = rebuildMoovWithRnny(origMoov, moovHeaderSize, newRnnyBox) ?: return false
            val delta = newMoov.size.toLong() - moovSize

            val isTrailingMoov = (moovOffset + moovSize) == fileSize
            if (isTrailingMoov) {
                // Fast path: moov is at EOF — zero chunk offsets change, finishes in milliseconds!
                RandomAccessFile(file, "rw").use { raf ->
                    raf.seek(moovOffset)
                    raf.write(newMoov)
                    raf.setLength(moovOffset + newMoov.size.toLong())
                }
                true
            } else {
                // Faststart MP4: moov sits before mdat — patch all stco/co64 offsets by +delta
                if (!patchChunkOffsets(newMoov, 8, newMoov.size, moovOffset + moovSize, delta)) {
                    return false
                }
                val tmpFile = File(file.parentFile, "${file.name}.rnny_tmp")
                try {
                    RandomAccessFile(file, "r").use { src ->
                        FileOutputStream(tmpFile).use { out ->
                            val srcCh = src.channel
                            val outCh = out.channel
                            if (moovOffset > 0L) {
                                transferFully(srcCh, 0L, moovOffset, outCh)
                            }
                            out.write(newMoov)
                            val tailStart = moovOffset + moovSize
                            val tailLen = fileSize - tailStart
                            if (tailLen > 0L) {
                                transferFully(srcCh, tailStart, tailLen, outCh)
                            }
                            out.fd.sync()
                        }
                    }
                    if (tmpFile.length() != fileSize + delta) {
                        tmpFile.delete()
                        return false
                    }
                    if (!tmpFile.renameTo(file)) {
                        tmpFile.copyTo(file, overwrite = true)
                        tmpFile.delete()
                    }
                    true
                } catch (_: Exception) {
                    tmpFile.delete()
                    false
                }
            }
        }.getOrDefault(false)
    }

    private fun transferFully(
        src: java.nio.channels.FileChannel,
        start: Long,
        count: Long,
        dst: java.nio.channels.FileChannel
    ) {
        var pos = start
        var remaining = count
        while (remaining > 0L) {
            val sent = src.transferTo(pos, remaining, dst)
            if (sent <= 0L) error("Zero-copy transfer stalled")
            pos += sent
            remaining -= sent
        }
    }

    private data class BoxInfo(val offset: Long, val size: Long, val headerSize: Int, val type: String)

    private fun findTopLevelBox(raf: RandomAccessFile, fileSize: Long, targetType: String): BoxInfo? {
        var pos = 0L
        val hdr = ByteArray(8)
        val ext = ByteArray(8)
        while (pos + 8L <= fileSize) {
            raf.seek(pos)
            raf.readFully(hdr)
            var size = readUInt32(hdr, 0)
            val type = String(hdr, 4, 4, Charsets.ISO_8859_1)
            var headerSize = 8
            if (size == 1L) {
                if (pos + 16L > fileSize) return null
                raf.readFully(ext)
                size = ByteBuffer.wrap(ext).order(ByteOrder.BIG_ENDIAN).long
                headerSize = 16
            } else if (size == 0L) {
                size = fileSize - pos
            }
            if (size < headerSize.toLong() || pos + size > fileSize) return null
            if (type == targetType) return BoxInfo(pos, size, headerSize, type)
            pos += size
        }
        return null
    }

    private fun extractRnnyFromMoov(moov: ByteArray): EmbeddedRonnyLinks? {
        var pos = 8
        while (pos + 8 <= moov.size) {
            val size = readUInt32(moov, pos).toInt()
            val type = String(moov, pos + 4, 4, Charsets.ISO_8859_1)
            if (size < 8 || pos + size > moov.size) return null
            if (type == BOX_TYPE_UDTA) {
                var uPos = pos + 8
                val uEnd = pos + size
                while (uPos + 8 <= uEnd) {
                    val cSize = readUInt32(moov, uPos).toInt()
                    val cType = String(moov, uPos + 4, 4, Charsets.ISO_8859_1)
                    if (cSize < 8 || uPos + cSize > uEnd) break
                    if (cType == BOX_TYPE_RNNY) {
                        val jsonStr = String(moov, uPos + 8, cSize - 8, Charsets.UTF_8)
                        val obj = JSONObject(jsonStr)
                        val src = obj.optString("ronny_source_url").ifBlank { null }
                        val dl = obj.optString("ronny_download_url").ifBlank { null }
                        if (src != null || dl != null) {
                            return EmbeddedRonnyLinks(sourcePageUrl = src, downloadUrl = dl)
                        }
                    }
                    uPos += cSize
                }
            }
            pos += size
        }
        return null
    }

    private fun rebuildMoovWithRnny(origMoov: ByteArray, headerSize: Int, rnnyBox: ByteArray): ByteArray? {
        if (headerSize != 8) return null
        val childrenOut = ByteArrayOutputStream(origMoov.size + rnnyBox.size + 16)
        var pos = 8
        var foundUdta = false

        while (pos + 8 <= origMoov.size) {
            val size = readUInt32(origMoov, pos).toInt()
            val type = String(origMoov, pos + 4, 4, Charsets.ISO_8859_1)
            if (size < 8 || pos + size > origMoov.size) return null

            if (type == BOX_TYPE_UDTA && !foundUdta) {
                foundUdta = true
                // Rebuild udta stripping any previous rnny box, appending the new rnny box
                val udtaChildren = ByteArrayOutputStream(size + rnnyBox.size)
                var uPos = pos + 8
                val uEnd = pos + size
                while (uPos + 8 <= uEnd) {
                    val cSize = readUInt32(origMoov, uPos).toInt()
                    val cType = String(origMoov, uPos + 4, 4, Charsets.ISO_8859_1)
                    if (cSize < 8 || uPos + cSize > uEnd) return null
                    if (cType != BOX_TYPE_RNNY) {
                        udtaChildren.write(origMoov, uPos, cSize)
                    }
                    uPos += cSize
                }
                udtaChildren.write(rnnyBox)
                childrenOut.write(buildBox(BOX_TYPE_UDTA, udtaChildren.toByteArray()))
            } else {
                childrenOut.write(origMoov, pos, size)
            }
            pos += size
        }

        if (!foundUdta) {
            childrenOut.write(buildBox(BOX_TYPE_UDTA, rnnyBox))
        }

        return buildBox(BOX_TYPE_MOOV, childrenOut.toByteArray())
    }

    private fun patchChunkOffsets(
        data: ByteArray,
        start: Int,
        end: Int,
        minShiftOffset: Long,
        delta: Long
    ): Boolean {
        var pos = start
        while (pos + 8 <= end) {
            val rawSize = readUInt32(data, pos)
            val type = String(data, pos + 4, 4, Charsets.ISO_8859_1)
            val boxSize = if (rawSize == 0L) (end - pos).toLong() else rawSize
            if (boxSize < 8L || pos + boxSize > end) return false
            val boxEnd = (pos + boxSize).toInt()

            when {
                type == BOX_TYPE_STCO -> {
                    if (pos + 16 > boxEnd) return false
                    val entryCount = readUInt32(data, pos + 12).toInt()
                    var entryPos = pos + 16
                    if (entryPos + entryCount.toLong() * 4L > boxEnd) return false
                    for (i in 0 until entryCount) {
                        val oldOff = readUInt32(data, entryPos)
                        if (oldOff >= minShiftOffset) {
                            val newOff = oldOff + delta
                            if (newOff < 0L || newOff > 0xFFFFFFFFL) return false
                            writeUInt32(data, entryPos, newOff)
                        }
                        entryPos += 4
                    }
                }
                type == BOX_TYPE_CO64 -> {
                    if (pos + 16 > boxEnd) return false
                    val entryCount = readUInt32(data, pos + 12).toInt()
                    var entryPos = pos + 16
                    if (entryPos + entryCount.toLong() * 8L > boxEnd) return false
                    for (i in 0 until entryCount) {
                        val oldOff = ByteBuffer.wrap(data, entryPos, 8).order(ByteOrder.BIG_ENDIAN).long
                        if (oldOff >= minShiftOffset) {
                            ByteBuffer.wrap(data, entryPos, 8).order(ByteOrder.BIG_ENDIAN).putLong(oldOff + delta)
                        }
                        entryPos += 8
                    }
                }
                type in CONTAINER_BOXES -> {
                    if (!patchChunkOffsets(data, pos + 8, boxEnd, minShiftOffset, delta)) return false
                }
            }
            pos = boxEnd
        }
        return true
    }

    private fun buildBox(type: String, payload: ByteArray): ByteArray {
        val total = 8 + payload.size
        val out = ByteArray(total)
        writeUInt32(out, 0, total.toLong())
        val typeBytes = type.toByteArray(Charsets.ISO_8859_1)
        System.arraycopy(typeBytes, 0, out, 4, 4)
        System.arraycopy(payload, 0, out, 8, payload.size)
        return out
    }

    private fun readUInt32(buf: ByteArray, offset: Int): Long {
        return ((buf[offset].toLong() and 0xFFL) shl 24) or
            ((buf[offset + 1].toLong() and 0xFFL) shl 16) or
            ((buf[offset + 2].toLong() and 0xFFL) shl 8) or
            (buf[offset + 3].toLong() and 0xFFL)
    }

    private fun writeUInt32(buf: ByteArray, offset: Int, value: Long) {
        buf[offset] = ((value ushr 24) and 0xFFL).toByte()
        buf[offset + 1] = ((value ushr 16) and 0xFFL).toByte()
        buf[offset + 2] = ((value ushr 8) and 0xFFL).toByte()
        buf[offset + 3] = (value and 0xFFL).toByte()
    }
}
