package com.megaplus.goldremote

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.megaplus.goldremote.data.RemoteCodeStore
import com.megaplus.goldremote.databinding.ActivityMainBinding
import com.megaplus.goldremote.ir.IrCommand
import com.megaplus.goldremote.ir.IrProtocol
import com.megaplus.goldremote.ir.IrTransmitter

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var irTransmitter: IrTransmitter
    private lateinit var codeStore: RemoteCodeStore

    private val buttonIdMap: Map<String, View> by lazy {
        mapOf(
            "btn_power" to binding.btnPower,
            "btn_mute" to binding.btnMute,
            "btn_red" to binding.btnRed,
            "btn_green" to binding.btnGreen,
            "btn_yellow" to binding.btnYellow,
            "btn_radio" to binding.btnRadio,
            "btn_rewind" to binding.btnRewind,
            "btn_ff" to binding.btnFf,
            "btn_kodi" to binding.btnKodi,
            "btn_youtube" to binding.btnYoutube,
            "btn_play_pause" to binding.btnPlayPause,
            "btn_stop" to binding.btnStop,
            "btn_record" to binding.btnRecord,
            "btn_pvr" to binding.btnPvr,
            "btn_epg" to binding.btnEpg,
            "btn_info" to binding.btnInfo,
            "btn_subt" to binding.btnSubt,
            "btn_audio" to binding.btnAudio,
            "btn_android" to binding.btnAndroid,
            "btn_dvb" to binding.btnDvb,
            "btn_up" to binding.btnUp,
            "btn_down" to binding.btnDown,
            "btn_left" to binding.btnLeft,
            "btn_right" to binding.btnRight,
            "btn_ok" to binding.btnOk,
            "btn_menu" to binding.btnMenu,
            "btn_exit" to binding.btnExit,
            "btn_vol_up" to binding.btnVolUp,
            "btn_vol_down" to binding.btnVolDown,
            "btn_apps" to binding.btnApps,
            "btn_mouse" to binding.btnMouse,
            "btn_page_up" to binding.btnPageUp,
            "btn_page_down" to binding.btnPageDown,
            "btn_1" to binding.btn1,
            "btn_2" to binding.btn2,
            "btn_3" to binding.btn3,
            "btn_4" to binding.btn4,
            "btn_5" to binding.btn5,
            "btn_6" to binding.btn6,
            "btn_7" to binding.btn7,
            "btn_8" to binding.btn8,
            "btn_9" to binding.btn9,
            "btn_fav" to binding.btnFav,
            "btn_0" to binding.btn0,
            "btn_google" to binding.btnGoogle
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        irTransmitter = IrTransmitter(this)
        codeStore = RemoteCodeStore(this)

        updateIrStatusBadge()
        wireAllRemoteButtons()

        binding.btnSettings.setOnClickListener { showSettingsDialog() }
    }

    private fun updateIrStatusBadge() {
        if (irTransmitter.hasIrEmitter()) {
            binding.tvIrStatus.text = "IR جاهز • ريدمي (${irTransmitter.getSupportedFrequencySummary()})"
            binding.irLedDot.setBackgroundResource(R.drawable.bg_led_green)
        } else {
            binding.tvIrStatus.text = "وضع المعاينة (لا يوجد IR)"
            binding.irLedDot.setBackgroundResource(R.drawable.bg_led_amber)
        }
    }

    private fun wireAllRemoteButtons() {
        buttonIdMap.forEach { (id, view) ->
            view.setOnClickListener { v ->
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                triggerVibration()
                blinkIrLed()
                val cmd = codeStore.getCommand(id)
                sendIrCommand(cmd)
            }
            view.setOnLongClickListener {
                showEditCodeDialog(codeStore.getCommand(id))
                true
            }
        }
    }

    private fun sendIrCommand(cmd: IrCommand) {
        if (!irTransmitter.hasIrEmitter()) {
            binding.tvLastAction.text = "محاكاة: ${cmd.label}"
            return
        }
        val result = irTransmitter.transmit(cmd)
        if (result.isSuccess) {
            binding.tvLastAction.text = "تم الإرسال: ${cmd.label}"
        } else {
            val msg = result.exceptionOrNull()?.message ?: "تعذر إرسال الإشارة"
            binding.tvLastAction.text = msg
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun blinkIrLed() {
        binding.irLedDot.animate().alpha(0.2f).scaleX(1.35f).scaleY(1.35f).setDuration(70)
            .withEndAction {
                binding.irLedDot.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(110).start()
            }.start()
    }

    private fun triggerVibration() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(25)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun showEditCodeDialog(cmd: IrCommand) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_code, null)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tvDialogButtonLabel)
        val spProtocol = dialogView.findViewById<Spinner>(R.id.spProtocol)
        val etAddr = dialogView.findViewById<EditText>(R.id.etAddressHex)
        val etCmd = dialogView.findViewById<EditText>(R.id.etCommandHex)
        val etFullHex = dialogView.findViewById<EditText>(R.id.etFullHex)
        val etRaw = dialogView.findViewById<EditText>(R.id.etRawPulses)

        tvTitle.text = cmd.label
        val protocols = IrProtocol.values().map { it.name }
        spProtocol.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, protocols)
        spProtocol.setSelection(cmd.protocol.ordinal)

        etAddr.setText(cmd.addressHex)
        etCmd.setText(cmd.commandHex)
        etFullHex.setText(cmd.fullHex)
        etRaw.setText(cmd.rawPulses)

        AlertDialog.Builder(this)
            .setTitle("تعديل كود الأشعة تحت الحمراء")
            .setView(dialogView)
            .setPositiveButton("حفظ") { _, _ ->
                val updated = cmd.copy(
                    protocol = IrProtocol.values()[spProtocol.selectedItemPosition],
                    addressHex = etAddr.text.toString().trim().uppercase(),
                    commandHex = etCmd.text.toString().trim().uppercase(),
                    fullHex = etFullHex.text.toString().trim().uppercase(),
                    rawPulses = etRaw.text.toString().trim()
                )
                codeStore.saveCommand(updated)
                Toast.makeText(this, "تم حفظ كود ${cmd.label}", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("اختبار") { _, _ ->
                val temp = cmd.copy(
                    protocol = IrProtocol.values()[spProtocol.selectedItemPosition],
                    addressHex = etAddr.text.toString().trim().uppercase(),
                    commandHex = etCmd.text.toString().trim().uppercase(),
                    fullHex = etFullHex.text.toString().trim().uppercase(),
                    rawPulses = etRaw.text.toString().trim()
                )
                sendIrCommand(temp)
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun showSettingsDialog() {
        val options = arrayOf(
            "تغيير عنوان NEC لجميع الأزرار (الحالي: 0x${codeStore.getGlobalAddress()})",
            "تجربة عناوين NEC الشائعة (زر Power)",
            "تصدير الأكواد (نسخ JSON)",
            "استيراد الأكواد (لصق JSON)"
        )
        AlertDialog.Builder(this)
            .setTitle("إعدادات ريموت ميجا بلس جولد")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showGlobalAddressDialog()
                    1 -> showAddressScannerDialog()
                    2 -> exportCodesToClipboard()
                    3 -> showImportJsonDialog()
                }
            }
            .setNegativeButton("إغلاق", null)
            .show()
    }

    private fun showGlobalAddressDialog() {
        val input = EditText(this).apply {
            hint = "مثال: FF00 أو 00FF"
            setText(codeStore.getGlobalAddress())
        }
        AlertDialog.Builder(this)
            .setTitle("عنوان NEC الموحّد")
            .setMessage("سيتم تطبيق هذا العنوان على جميع الأزرار المضبوطة على وضع NEC_ADDR_CMD.")
            .setView(input)
            .setPositiveButton("تطبيق") { _, _ ->
                val addr = input.text.toString().trim()
                if (addr.isNotEmpty()) {
                    codeStore.applyGlobalAddressToAll(addr)
                    Toast.makeText(this, "تم التحديث إلى 0x$addr", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun showAddressScannerDialog() {
        val addresses = RemoteCodeStore.COMMON_RECEIVER_ADDRESSES.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("اختر عنواناً لتجربة زر التشغيل Power")
            .setItems(addresses) { _, index ->
                val addr = addresses[index]
                val testCmd = codeStore.getCommand("btn_power").copy(
                    protocol = IrProtocol.NEC_ADDR_CMD,
                    addressHex = addr
                )
                sendIrCommand(testCmd)
                Toast.makeText(this, "تم إرسال Power على العنوان 0x$addr", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("إغلاق", null)
            .show()
    }

    private fun exportCodesToClipboard() {
        val json = codeStore.exportJson()
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("MegaPlusGoldIR", json))
        Toast.makeText(this, "تم نسخ ملف الأكواد JSON إلى الحافظة", Toast.LENGTH_LONG).show()
    }

    private fun showImportJsonDialog() {
        val input = EditText(this).apply {
            hint = "الصق نص JSON هنا..."
            minLines = 5
        }
        AlertDialog.Builder(this)
            .setTitle("استيراد أكواد JSON")
            .setView(input)
            .setPositiveButton("استيراد") { _, _ ->
                val res = codeStore.importJson(input.text.toString())
                if (res.isSuccess) {
                    Toast.makeText(this, "تم استيراد ${res.getOrNull()} زر بنجاح", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "خطأ في صيغة JSON", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }
}
