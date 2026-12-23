package com.megaplus.goldremote.ir

import android.content.Context
import android.hardware.ConsumerIrManager

enum class IrProtocol {
    NEC_HEX,
    NEC_ADDR_CMD,
    RAW
}

data class IrCommand(
    val buttonId: String,
    val label: String,
    val protocol: IrProtocol = IrProtocol.NEC_ADDR_CMD,
    val addressHex: String = "FF00",
    val commandHex: String = "00",
    val fullHex: String = "",
    val rawPulses: String = "",
    val carrierHz: Int = NecEncoder.CARRIER_HZ
)

/**
 * Hardware wrapper for Android ConsumerIrManager (Xiaomi / Redmi / Poco IR blasters).
 */
class IrTransmitter(context: Context) {
    private val irManager: ConsumerIrManager? =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun hasIrEmitter(): Boolean {
        return try {
            irManager?.hasIrEmitter() == true
        } catch (_: Exception) {
            false
        }
    }

    fun getSupportedFrequencySummary(): String {
        val ranges = try {
            irManager?.carrierFrequencies
        } catch (_: Exception) {
            null
        } ?: return "غير متاح"
        if (ranges.isEmpty()) return "غير متاح"
        return ranges.joinToString(", ") { "${it.minFrequency / 1000}–${it.maxFrequency / 1000} kHz" }
    }

    fun transmit(command: IrCommand): Result<Unit> {
        if (!hasIrEmitter()) {
            return Result.failure(IllegalStateException("لا يوجد منفذ أشعة تحت حمراء (IR) في هذا الجهاز"))
        }

        val pattern: IntArray = when (command.protocol) {
            IrProtocol.RAW -> {
                NecEncoder.parseRaw(command.rawPulses)
                    ?: return Result.failure(IllegalArgumentException("صيغة نبضات RAW غير صالحة"))
            }
            IrProtocol.NEC_HEX -> {
                val cleaned = command.fullHex.removePrefix("0x").removePrefix("0X").trim()
                val hexVal = cleaned.toLongOrNull(16)
                    ?: return Result.failure(IllegalArgumentException("كود HEX غير صالح"))
                NecEncoder.encode32Bit(hexVal, msbFirst = true)
            }
            IrProtocol.NEC_ADDR_CMD -> {
                val addr = command.addressHex.removePrefix("0x").removePrefix("0X").trim().toIntOrNull(16)
                    ?: return Result.failure(IllegalArgumentException("عنوان NEC (Address) غير صالح"))
                val cmd = command.commandHex.removePrefix("0x").removePrefix("0X").trim().toIntOrNull(16)
                    ?: return Result.failure(IllegalArgumentException("أمر الزر (Command) غير صالح"))
                NecEncoder.encodeAddressCommand(addr, cmd)
            }
        }

        return try {
            irManager?.transmit(command.carrierHz, pattern)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
