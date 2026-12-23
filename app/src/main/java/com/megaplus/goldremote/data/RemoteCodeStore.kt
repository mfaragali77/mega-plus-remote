package com.megaplus.goldremote.data

import android.content.Context
import com.megaplus.goldremote.ir.IrCommand
import com.megaplus.goldremote.ir.IrProtocol
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists all 42 Mega Plus Gold remote button IR mappings in SharedPreferences.
 *
 * IMPORTANT NOTE:
 * Exact factory IR hex codes for the "Mega Plus Gold" receiver are not published publicly.
 * The app ships with editable placeholder NEC command bytes under a configurable address
 * so users can immediately test common receiver addresses or enter exact captured codes
 * (by long-pressing any button) and export/import them as JSON.
 */
class RemoteCodeStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "mega_plus_gold_ir_prefs"
        private const val KEY_COMMANDS_JSON = "commands_json"
        private const val KEY_GLOBAL_ADDRESS = "global_nec_address"

        val COMMON_RECEIVER_ADDRESSES = listOf(
            "FF00", "00FF", "807F", "40BF", "02FD", "20DF", "7F80", "EF00", "08F7", "FB04"
        )

        val DEFAULT_BUTTONS: List<Pair<String, Pair<String, String>>> = listOf(
            // id to (label, placeholder NEC command byte)
            "btn_power" to ("Power (تشغيل/إيقاف)" to "01"),
            "btn_mute" to ("MUTE (كتم)" to "02"),

            "btn_red" to ("أحمر (Red)" to "10"),
            "btn_green" to ("أخضر (Green)" to "11"),
            "btn_yellow" to ("أصفر (Yellow)" to "12"),
            "btn_radio" to ("RADIO (أزرق/راديو)" to "13"),

            "btn_rewind" to ("ترجيع (<<)" to "20"),
            "btn_ff" to ("تقديم (>>)" to "21"),
            "btn_kodi" to ("KODI" to "22"),
            "btn_youtube" to ("YouTube" to "23"),

            "btn_play_pause" to ("تشغيل/إيقاف مؤقت" to "24"),
            "btn_stop" to ("إيقاف (■)" to "25"),
            "btn_record" to ("تسجيل (●)" to "26"),
            "btn_pvr" to ("PVR" to "27"),

            "btn_epg" to ("EPG (دليل البرامج)" to "30"),
            "btn_info" to ("INFO (معلومات)" to "31"),
            "btn_subt" to ("SUBT (الترجمة)" to "32"),
            "btn_audio" to ("AUDIO (الصوت)" to "33"),

            "btn_android" to ("Android (الصفحة الرئيسية)" to "40"),
            "btn_dvb" to ("DVB" to "41"),
            "btn_up" to ("PR+ (أعلى)" to "42"),
            "btn_down" to ("PR- (أسفل)" to "43"),
            "btn_left" to ("يسار (◄)" to "44"),
            "btn_right" to ("يمين (►)" to "45"),
            "btn_ok" to ("OK (موافق)" to "46"),
            "btn_menu" to ("MENU (القائمة)" to "47"),
            "btn_exit" to ("EXIT (خروج)" to "48"),

            "btn_vol_up" to ("VOL+" to "50"),
            "btn_vol_down" to ("VOL-" to "51"),
            "btn_apps" to ("APPS (التطبيقات)" to "52"),
            "btn_mouse" to ("Mouse (الفأرة)" to "53"),
            "btn_page_up" to ("PAGE+" to "54"),
            "btn_page_down" to ("PAGE-" to "55"),

            "btn_1" to ("1 @.." to "61"),
            "btn_2" to ("2 ABC" to "62"),
            "btn_3" to ("3 DEF" to "63"),
            "btn_4" to ("4 GHI" to "64"),
            "btn_5" to ("5 JKL" to "65"),
            "btn_6" to ("6 MNO" to "66"),
            "btn_7" to ("7 PQRS" to "67"),
            "btn_8" to ("8 TUV" to "68"),
            "btn_9" to ("9 WXYZ" to "69"),
            "btn_fav" to ("FAV (المفضلة)" to "6A"),
            "btn_0" to ("0" to "60"),
            "btn_google" to ("Google" to "6B")
        )
    }

    fun getGlobalAddress(): String = prefs.getString(KEY_GLOBAL_ADDRESS, "FF00") ?: "FF00"

    fun setGlobalAddress(addressHex: String) {
        val clean = addressHex.removePrefix("0x").removePrefix("0X").trim().uppercase()
        prefs.edit().putString(KEY_GLOBAL_ADDRESS, clean).apply()
    }

    fun applyGlobalAddressToAll(addressHex: String) {
        val clean = addressHex.removePrefix("0x").removePrefix("0X").trim().uppercase()
        setGlobalAddress(clean)
        val map = loadAll().toMutableMap()
        map.forEach { (id, cmd) ->
            if (cmd.protocol == IrProtocol.NEC_ADDR_CMD) {
                map[id] = cmd.copy(addressHex = clean)
            }
        }
        saveAll(map)
    }

    fun loadAll(): Map<String, IrCommand> {
        val defaults = DEFAULT_BUTTONS.associate { (id, pair) ->
            val (label, cmdHex) = pair
            id to IrCommand(
                buttonId = id,
                label = label,
                protocol = IrProtocol.NEC_ADDR_CMD,
                addressHex = getGlobalAddress(),
                commandHex = cmdHex
            )
        }.toMutableMap()

        val jsonStr = prefs.getString(KEY_COMMANDS_JSON, null) ?: return defaults
        return try {
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("buttonId")
                val protocol = try {
                    IrProtocol.valueOf(obj.optString("protocol", IrProtocol.NEC_ADDR_CMD.name))
                } catch (_: Exception) {
                    IrProtocol.NEC_ADDR_CMD
                }
                defaults[id] = IrCommand(
                    buttonId = id,
                    label = obj.optString("label", defaults[id]?.label ?: id),
                    protocol = protocol,
                    addressHex = obj.optString("addressHex", getGlobalAddress()),
                    commandHex = obj.optString("commandHex", "00"),
                    fullHex = obj.optString("fullHex", ""),
                    rawPulses = obj.optString("rawPulses", ""),
                    carrierHz = obj.optInt("carrierHz", 38000)
                )
            }
            defaults
        } catch (_: Exception) {
            defaults
        }
    }

    fun getCommand(buttonId: String): IrCommand {
        return loadAll()[buttonId] ?: IrCommand(buttonId = buttonId, label = buttonId)
    }

    fun saveCommand(command: IrCommand) {
        val map = loadAll().toMutableMap()
        map[command.buttonId] = command
        saveAll(map)
    }

    private fun saveAll(map: Map<String, IrCommand>) {
        val arr = JSONArray()
        map.values.forEach { cmd ->
            val obj = JSONObject()
            obj.put("buttonId", cmd.buttonId)
            obj.put("label", cmd.label)
            obj.put("protocol", cmd.protocol.name)
            obj.put("addressHex", cmd.addressHex)
            obj.put("commandHex", cmd.commandHex)
            obj.put("fullHex", cmd.fullHex)
            obj.put("rawPulses", cmd.rawPulses)
            obj.put("carrierHz", cmd.carrierHz)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_COMMANDS_JSON, arr.toString()).apply()
    }

    fun exportJson(): String {
        val map = loadAll()
        val root = JSONObject()
        root.put("remoteName", "Mega Plus Gold")
        root.put("globalAddress", getGlobalAddress())
        val arr = JSONArray()
        map.values.forEach { cmd ->
            val obj = JSONObject()
            obj.put("buttonId", cmd.buttonId)
            obj.put("label", cmd.label)
            obj.put("protocol", cmd.protocol.name)
            obj.put("addressHex", cmd.addressHex)
            obj.put("commandHex", cmd.commandHex)
            obj.put("fullHex", cmd.fullHex)
            obj.put("rawPulses", cmd.rawPulses)
            obj.put("carrierHz", cmd.carrierHz)
            arr.put(obj)
        }
        root.put("buttons", arr)
        return root.toString(2)
    }

    fun importJson(jsonText: String): Result<Int> {
        return try {
            val root = JSONObject(jsonText)
            val globalAddr = root.optString("globalAddress", getGlobalAddress())
            setGlobalAddress(globalAddr)
            val arr = root.getJSONArray("buttons")
            val map = loadAll().toMutableMap()
            var count = 0
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("buttonId")
                val protocol = try {
                    IrProtocol.valueOf(obj.optString("protocol", IrProtocol.NEC_ADDR_CMD.name))
                } catch (_: Exception) {
                    IrProtocol.NEC_ADDR_CMD
                }
                map[id] = IrCommand(
                    buttonId = id,
                    label = obj.optString("label", map[id]?.label ?: id),
                    protocol = protocol,
                    addressHex = obj.optString("addressHex", globalAddr),
                    commandHex = obj.optString("commandHex", "00"),
                    fullHex = obj.optString("fullHex", ""),
                    rawPulses = obj.optString("rawPulses", ""),
                    carrierHz = obj.optInt("carrierHz", 38000)
                )
                count++
            }
            saveAll(map)
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
