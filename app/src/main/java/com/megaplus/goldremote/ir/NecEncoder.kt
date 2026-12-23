package com.megaplus.goldremote.ir

/**
 * Standard NEC 38 kHz Infrared Protocol Encoder.
 * Generates microsecond mark/space duration arrays compatible with
 * Android's ConsumerIrManager (used by Redmi / Xiaomi IR blasters).
 */
object NecEncoder {
    const val CARRIER_HZ = 38000

    private const val LEADER_MARK_US = 9000
    private const val LEADER_SPACE_US = 4500
    private const val BIT_MARK_US = 560
    private const val ONE_SPACE_US = 1690
    private const val ZERO_SPACE_US = 560
    private const val STOP_MARK_US = 560

    /**
     * Encodes a 32-bit NEC hex code (e.g. 0x00FF0AF5 or 0x02FD807F).
     * Assumes standard MSB-first representation where each byte is sent LSB-first
     * or sends the 32 bits directly based on [msbFirst].
     */
    fun encode32Bit(code: Long, msbFirst: Boolean = true): IntArray {
        val pulses = ArrayList<Int>(68)
        pulses.add(LEADER_MARK_US)
        pulses.add(LEADER_SPACE_US)

        for (i in 0 until 32) {
            val bitIndex = if (msbFirst) (31 - i) else i
            val isOne = ((code shr bitIndex) and 1L) == 1L
            pulses.add(BIT_MARK_US)
            pulses.add(if (isOne) ONE_SPACE_US else ZERO_SPACE_US)
        }
        pulses.add(STOP_MARK_US)
        return pulses.toIntArray()
    }

    /**
     * Encodes a 16-bit NEC customer address and 8-bit command into a standard NEC frame:
     * [addressLow, addressHigh, command, ~command] sent LSB-first per byte.
     */
    fun encodeAddressCommand(address: Int, command: Int): IntArray {
        val addrLow = address and 0xFF
        val addrHigh = (address shr 8) and 0xFF
        val cmd = command and 0xFF
        val cmdInv = cmd.inv() and 0xFF

        val pulses = ArrayList<Int>(68)
        pulses.add(LEADER_MARK_US)
        pulses.add(LEADER_SPACE_US)

        val bytes = intArrayOf(addrLow, addrHigh, cmd, cmdInv)
        for (b in bytes) {
            for (bit in 0 until 8) {
                val isOne = ((b shr bit) and 1) == 1
                pulses.add(BIT_MARK_US)
                pulses.add(if (isOne) ONE_SPACE_US else ZERO_SPACE_US)
            }
        }
        pulses.add(STOP_MARK_US)
        return pulses.toIntArray()
    }

    /**
     * Parses a comma- or space-separated RAW pulse array in microseconds.
     */
    fun parseRaw(raw: String): IntArray? {
        val tokens = raw.trim().split(Regex("[,\\s]+")).filter { it.isNotEmpty() }
        if (tokens.size < 4) return null
        return try {
            tokens.map { it.toInt() }.toIntArray()
        } catch (_: NumberFormatException) {
            null
        }
    }
}
