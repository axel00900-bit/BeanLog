package com.example.beanlog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScaleProtocolsTest {
    @Test
    fun decodesStandardWeightInKilogramsAsGrams() {
        assertEquals(1000.0, ScaleProtocols.decodeStandardWeight(byteArrayOf(0, 1, 0))!!, 0.001)
    }

    @Test
    fun decodesStandardWeightInPoundsAsGrams() {
        assertEquals(453.59237, ScaleProtocols.decodeStandardWeight(byteArrayOf(1, 1, 0))!!, 0.001)
    }

    @Test
    fun rejectsReservedSfloatValues() {
        // 0x07FF is the IEEE-11073 SFLOAT NaN encoding.
        assertNull(ScaleProtocols.decodeStandardWeight(byteArrayOf(0, 0xFF.toByte(), 0x07)))
        // 0x0800 is the not-at-this-resolution encoding.
        assertNull(ScaleProtocols.decodeStandardWeight(byteArrayOf(0, 0, 0x08)))
    }

    @Test
    fun rejectsShortStandardMeasurements() {
        assertNull(ScaleProtocols.decodeStandardWeight(byteArrayOf(0, 1)))
    }

    @Test
    fun encodesTareCommandWithTimemoreCrcByteOrder() {
        val expected = byteArrayOf(
            0xA5.toByte(), 0x5A, 0x03, 0x0D, 0, 0, 0x64, 0xD1.toByte()
        )
        assertEquals(expected.toList(), ScaleProtocols.encodeTimemoreCommand(0x0D).toList())
    }

    @Test
    fun encodesTimerReadRequest() {
        val expected = byteArrayOf(0xA5.toByte(), 0x5A, 0x02, 0x02, 0, 0, 0x9B.toByte(), 0xE0.toByte())
        assertEquals(expected.toList(), ScaleProtocols.encodeTimemoreRead(0x02).toList())
    }

    @Test
    fun decodesTimerAndBatteryReadResponses() {
        val decoder = ScaleProtocols.TimemoreDecoder()
        val timer = timemoreFrame(0x02, 0x02, byteArrayOf(1))
        val battery = timemoreFrame(0x02, 0x05, byteArrayOf(3, 100))
        val ack = timemoreFrame(0x03, 0x06, byteArrayOf(1))
        assertEquals(listOf(ScaleProtocols.TimemoreEvent.TimerState(1)), decoder.accept(timer))
        assertEquals(listOf(ScaleProtocols.TimemoreEvent.Battery(100)), decoder.accept(battery))
        assertEquals(listOf(ScaleProtocols.TimemoreEvent.CommandResult(0x06, true)), decoder.accept(ack))
    }

    @Test
    fun timemoreDecoderHandlesFragmentedFrames() {
        val decoder = ScaleProtocols.TimemoreDecoder()
        val frame = timemoreWeightFrame(1234, 56, 42)
        assertEquals(emptyList<ScaleProtocols.TimemoreEvent>(), decoder.accept(frame.copyOfRange(0, 5)))
        val events = decoder.accept(frame.copyOfRange(5, frame.size))
        assertEquals(
            listOf(ScaleProtocols.TimemoreEvent.Weight(123.4, 5.6, 42, false)),
            events
        )
    }

    @Test
    fun timemoreDecoderHandlesMultipleFramesInOneNotification() {
        val decoder = ScaleProtocols.TimemoreDecoder()
        val frames = timemoreWeightFrame(100, 0, 1) + timemoreWeightFrame(200, 10, 2)
        assertEquals(
            listOf(
                ScaleProtocols.TimemoreEvent.Weight(10.0, 0.0, 1, false),
                ScaleProtocols.TimemoreEvent.Weight(20.0, 1.0, 2, false)
            ),
            decoder.accept(frames)
        )
    }

    @Test
    fun timemoreDecoderReadsOverloadFlag() {
        val decoder = ScaleProtocols.TimemoreDecoder()
        assertEquals(
            listOf(ScaleProtocols.TimemoreEvent.Weight(12.3, 0.0, 0, true)),
            decoder.accept(timemoreWeightFrame(123, 0, 0, overloaded = true))
        )
    }

    private fun timemoreWeightFrame(weight: Int, flow: Int, seconds: Int, overloaded: Boolean = false): ByteArray {
        val payload = byteArrayOf(
            (weight shr 24).toByte(), (weight shr 16).toByte(),
            (weight shr 8).toByte(), weight.toByte(),
            (flow shr 8).toByte(), flow.toByte(),
            (seconds shr 8).toByte(), seconds.toByte(),
            if (overloaded) 1 else 0
        )
        return timemoreFrame(0x01, 0x01, payload)
    }

    private fun timemoreFrame(opcode: Int, command: Int, payload: ByteArray): ByteArray =
        byteArrayOf(
            0xA5.toByte(), 0x5A, opcode.toByte(), command.toByte(),
            (payload.size shr 8).toByte(), payload.size.toByte()
        ) + payload + byteArrayOf(0, 0)
}
