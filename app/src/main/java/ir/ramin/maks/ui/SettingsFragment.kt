package ir.ramin.maks.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import ir.ramin.maks.BuildConfig
import ir.ramin.maks.R
import ir.ramin.maks.core.PersianFormat
import ir.ramin.maks.data.Prefs

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    private lateinit var prefs: Prefs

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        prefs = Prefs(requireContext())

        setupChips(
            view.findViewById(R.id.chips_pause),
            Prefs.PAUSE_OPTIONS.map { it to (PersianFormat.num(it) + " ثانیه") },
            prefs.pauseSeconds
        ) { prefs.pauseSeconds = it }

        setupChips(
            view.findViewById(R.id.chips_session),
            Prefs.SESSION_OPTIONS.map { it to (if (it == 0) "تا خروج از اپ" else PersianFormat.num(it) + " دقیقه") },
            prefs.sessionMinutes
        ) { prefs.sessionMinutes = it }

        val til = view.findViewById<TextInputLayout>(R.id.til_message)
        val et = view.findViewById<EditText>(R.id.et_message)
        view.findViewById<View>(R.id.btn_add_message).setOnClickListener {
            val text = et.text?.toString()?.trim().orEmpty()
            if (text.isEmpty()) {
                til.error = "اول پیامت رو بنویس"
                return@setOnClickListener
            }
            til.error = null
            prefs.customMessages = prefs.customMessages + text
            prefs.messageBag = null
            et.setText("")
            renderCustom(view)
            Toast.makeText(requireContext(), "پیام اضافه شد", Toast.LENGTH_SHORT).show()
        }
        renderCustom(view)

        view.findViewById<View>(R.id.btn_reset).setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("پاک کردن آمار مقاومت")
                .setMessage("همه شمارنده‌های «مقاومت موفق» و «دفعات ورود» صفر می‌شن. مطمئنی؟")
                .setNegativeButton("انصراف", null)
                .setPositiveButton("پاک کن") { _, _ ->
                    prefs.clearResistStats()
                    Toast.makeText(requireContext(), "آمار مقاومت پاک شد", Toast.LENGTH_SHORT).show()
                }
                .show()
        }

        view.findViewById<TextView>(R.id.tv_version).text =
            "مکث • نسخه " + PersianFormat.digits(BuildConfig.VERSION_NAME) + " • متن‌باز (MIT)"
    }

    private fun setupChips(group: ChipGroup, options: List<Pair<Int, String>>, selected: Int, onSelect: (Int) -> Unit) {
        group.setOnCheckedStateChangeListener(null)
        group.removeAllViews()
        val inflater = LayoutInflater.from(group.context)
        for ((value, label) in options) {
            val chip = inflater.inflate(R.layout.item_choice_chip, group, false) as Chip
            chip.id = View.generateViewId()
            chip.text = label
            chip.tag = value
            group.addView(chip)
            if (value == selected) group.check(chip.id)
        }
        group.setOnCheckedStateChangeListener { g, ids ->
            val id = ids.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val v = g.findViewById<Chip>(id)?.tag as? Int ?: return@setOnCheckedStateChangeListener
            onSelect(v)
        }
    }

    private fun renderCustom(root: View) {
        val list = root.findViewById<LinearLayout>(R.id.custom_list)
        list.removeAllViews()
        val msgs = prefs.customMessages
        root.findViewById<View>(R.id.tv_no_custom).visibility = if (msgs.isEmpty()) View.VISIBLE else View.GONE
        msgs.forEachIndexed { index, text ->
            val row = layoutInflater.inflate(R.layout.item_custom_message, list, false)
            row.findViewById<TextView>(R.id.tv_text).text = text
            row.findViewById<View>(R.id.btn_delete).setOnClickListener {
                prefs.customMessages = prefs.customMessages.filterIndexed { i, _ -> i != index }
                prefs.messageBag = null
                renderCustom(root)
            }
            list.addView(row)
        }
    }
}
