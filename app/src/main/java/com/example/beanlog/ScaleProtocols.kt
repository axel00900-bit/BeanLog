package com.example.beanlog

import java.util.UUID

/** Protocol adapters for vendor-specific and Bluetooth SIG weight scales. */
internal object ScaleProtocols {
    val TIMEMORE_SERVICE = UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb")
    val TIMEMORE_NOTIFY = UUID.fromString("0000fff1-0000-1000-8000-00805f9b34fb")
    val TIMEMORE_WRITE = UUID.fromString("0000fff2-0000-1000-8000-00805f9b34fb")
    val CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    val STANDARD_WEIGHT_SERVICE = UUID.fromString("0000181d-0000-1000-8000-00805f9b34fb")
    val STANDARD_WEIGHT_MEASUREMENT = UUID.fromString("00002a9d-0000-1000-8000-00805f9b34fb")

    /** Encodes a Timemore app-to-scale write command. CRC bytes are sent high byte first. */
    fun encodeTimemoreCommand(cmd: Int, payload: ByteArray = byteArrayOf()): ByteArray =
        encodeTimemoreFrame(0x03, cmd, payload)

    /** Encodes a Timemore app-to-scale read request. */
    fun encodeTimemoreRead(cmd: Int): ByteArray = encodeTimemoreFrame(0x02, cmd, byteArrayOf())

    private fun encodeTimemoreFrame(opcode: Int, cmd: Int, payload: ByteArray): ByteArray {
        val frame = byteArrayOf(
            0xA5.toByte(), 0x5A, opcode.toByte(), cmd.toByte(),
            (payload.size shr 8).toByte(), payload.size.toByte()
        ) + payload
        var crc = 0xFFFF
        frame.forEach { byte ->
            crc = crc xor (byte.toInt() and 0xFF)
            repeat(8) { crc = if ((crc and 1) != 0) (crc ushr 1) xor 0xA001 else crc ushr 1 }
        }
        return frame + byteArrayOf((crc shr 8).toByte(), crc.toByte())
    }

    sealed class TimemoreEvent {
        data class Weight(val grams: Double, val flowGramsPerSecond: Double, val seconds: Int, val overloaded: Boolean) : TimemoreEvent()
        data class Battery(val percent: Int) : TimemoreEvent()
        data class TimerState(val state: Int) : TimemoreEvent()
        data class CommandResult(val command: Int, val succeeded: Boolean) : TimemoreEvent()
    }

    /** Handles fragmented and coalesced notifications from the Dot byte stream. */
    class TimemoreDecoder {
        private var pending = ByteArray(0)
        fun reset() { pending = ByteArray(0) }

        fun accept(chunk: ByteArray): List<TimemoreEvent> {
            if (chunk.isEmpty()) return emptyList()
            pending += chunk
            if (pending.size > 512) pending = pending.copyOfRange(pending.size - 128, pending.size)
            val events = mutableListOf<TimemoreEvent>()
            while (true) {
                var start = -1
                for (i in 0 until pending.size - 1) {
                    if (pending[i] == 0xA5.toByte() && pending[i + 1] == 0x5A.toByte()) { start = i; break }
                }
                if (start < 0) {
                    pending = if (pending.lastOrNull() == 0xA5.toByte()) byteArrayOf(0xA5.toByte()) else ByteArray(0)
                    break
                }
                if (start > 0) pending = pending.copyOfRange(start, pending.size)
                if (pending.size < 6) break
                val payloadLength = ((pending[4].toInt() and 255) shl 8) or (pending[5].toInt() and 255)
                if (payloadLength > 64) { pending = pending.copyOfRange(1, pending.size); continue }
                val frameLength = 8 + payloadLength
                if (pending.size < frameLength) break
                val frame = pending.copyOfRange(0, frameLength)
                pending = pending.copyOfRange(frameLength, pending.size)
                val opcode = frame[2].toInt() and 255
                if (opcode !in 0x01..0x03) continue
                val p = frame.copyOfRange(6, 6 + payloadLength)
                when (frame[3].toInt() and 255) {
                    0x01 -> if (opcode == 0x01 && p.size >= 9) {
                        val rawWeight = ((p[0].toInt() and 255) shl 24) or ((p[1].toInt() and 255) shl 16) or
                            ((p[2].toInt() and 255) shl 8) or (p[3].toInt() and 255)
                        val rawFlow = (((p[4].toInt() and 255) shl 8) or (p[5].toInt() and 255)).toShort().toInt()
                        val timer = ((p[6].toInt() and 255) shl 8) or (p[7].toInt() and 255)
                        val overloaded = p[8].toInt() != 0
                        events += TimemoreEvent.Weight(rawWeight / 10.0, rawFlow / 10.0, timer, overloaded)
                    }
                    0x02 -> if (p.isNotEmpty()) {
                        if (opcode == 0x03) events += TimemoreEvent.CommandResult(0x02, p[0].toInt() == 1)
                        else events += TimemoreEvent.TimerState(p[0].toInt() and 255)
                    }
                    0x05 -> if (p.size >= 2) events += TimemoreEvent.Battery((p[1].toInt() and 255).coerceIn(0, 100))
                    0x06, 0x0D -> if (opcode == 0x03 && p.isNotEmpty()) {
                        events += TimemoreEvent.CommandResult(frame[3].toInt() and 255, p[0].toInt() == 1)
                    }
                }
            }
            return events
        }
    }

    /** Bluetooth SIG Weight Measurement (0x2A9D), encoded as IEEE-11073 SFLOAT. */
    fun decodeStandardWeight(data: ByteArray): Double? {
        if (data.size < 3) return null
        val flags = data[0].toInt() and 255
        val raw = (data[1].toInt() and 255) or ((data[2].toInt() and 255) shl 8)
        var mantissa = raw and 0x0fff
        if (mantissa >= 0x0800) mantissa -= 0x1000
        var exponent = (raw shr 12) and 0x0f
        if (exponent >= 0x08) exponent -= 0x10
        // IEEE-11073 SFLOAT reserves these mantissa encodings for NaN,
        // not-at-this-resolution, infinities and reserved values.
        if (mantissa == 0x07FE || mantissa == 0x07FF ||
            mantissa == -0x0800 || mantissa == -0x07FF || mantissa == -0x07FE) {
            return null
        }
        val value = mantissa * Math.pow(10.0, exponent.toDouble())
        val grams = if ((flags and 1) == 0) value * 1000.0 else value * 453.59237
        return grams.takeIf { it.isFinite() && it >= 0.0 && it <= 200_000.0 }
    }
}
