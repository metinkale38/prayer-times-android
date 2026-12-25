/*
 * Copyright (c) 2013-2026 Metin Kale
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.metinkale.prayer.dhikr

import android.annotation.SuppressLint
import android.content.Context
import android.content.DialogInterface
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.os.Vibrator
import android.text.Editable
import android.text.InputFilter
import android.text.InputFilter.LengthFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.View.OnLongClickListener
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.SpinnerAdapter
import androidx.appcompat.app.AlertDialog
import androidx.core.view.MenuItemCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.preference.PreferenceManager
import com.metinkale.prayer.BaseActivity
import com.metinkale.prayer.CrashReporter.recordException
import com.metinkale.prayer.R
import com.metinkale.prayer.dhikr.VibrationModeView.PrefsFunctions
import com.metinkale.prayer.dhikr.data.Dhikr
import com.metinkale.prayer.dhikr.data.DhikrViewModel
import com.metinkale.prayer.wear.scheduleDhikrSync
import java.util.UUID

@Suppress("deprecation")
class DhikrFragment : BaseActivity.MainFragment(), View.OnClickListener, OnLongClickListener,
    AdapterView.OnItemSelectedListener, Observer<List<Dhikr>?> {
    private lateinit var viewModel: DhikrViewModel
    private lateinit var prefs: SharedPreferences
    private lateinit var dhikrView: DhikrView
    private lateinit var title: EditText
    private lateinit var vibrator: Vibrator
    private lateinit var reset: ImageView
    private var spinner: Spinner? = null
    private var dhikrs: List<Dhikr> = listOf()
    private var vibrate: Int = 0
    private var createdViews: Boolean = false
    private var bindingTitle: Boolean = false

    private fun markChanged(dhikr: Dhikr) {
        dhikr.updatedAt = System.currentTimeMillis()
        viewModel.saveDhikr(dhikr)
        scheduleDhikrSync(requireContext())
    }
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        val v = inflater.inflate(R.layout.dhikr_main, container, false)
        prefs = requireActivity().getSharedPreferences("zikr", 0)
        dhikrView = v.findViewById(R.id.zikr)
        title = v.findViewById(R.id.title)
        dhikrView.setOnClickListener(this)
        dhikrView.setOnLongClickListener(this)
        vibrator = requireActivity().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        reset = v.findViewById(R.id.reset)
        reset.setOnClickListener(this)
        vibrate = PreferenceManager.getDefaultSharedPreferences(requireContext()).getInt("zikrvibrate2", 0)
        (v.findViewById<View>(R.id.vibration) as VibrationModeView).setPrefFunctions(object :
            PrefsFunctions {
            override fun getValue(): Int {
                return vibrate
            }

            override fun setValue(obj: Int) {
                PreferenceManager.getDefaultSharedPreferences(requireContext()).edit()
                    .putInt("zikrvibrate2", obj).apply()
                vibrate = obj
            }
        })
        val colorlist = View.OnClickListener { v: View -> changeColor(v) }
        v.findViewById<View>(R.id.color1).setOnClickListener(colorlist)
        v.findViewById<View>(R.id.color2).setOnClickListener(colorlist)
        v.findViewById<View>(R.id.color3).setOnClickListener(colorlist)
        v.findViewById<View>(R.id.color4).setOnClickListener(colorlist)
        v.findViewById<View>(R.id.color5).setOnClickListener(colorlist)
        v.findViewById<View>(R.id.color6).setOnClickListener(colorlist)
        v.findViewById<View>(R.id.color7).setOnClickListener(colorlist)
        v.findViewById<View>(R.id.color8).setOnClickListener(colorlist)
        viewModel = ViewModelProvider(this).get(DhikrViewModel::class.java)
        viewModel.dhikrs.observe(viewLifecycleOwner, this)
        title.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                if (bindingTitle) return
                if (dhikrs.isNotEmpty()) {
                    val dhikr = dhikrs[0]
                    dhikr.title = s.toString()
                    markChanged(dhikr)
                }
            }

            override fun afterTextChanged(s: Editable) {}
        })
        createdViews = true
        return v
    }

    override fun onPause() {
        super.onPause()
    }

    fun changeColor(v: View) {
        val c = Color.parseColor(v.tag as String)
        val dhikr = dhikrs.firstOrNull() ?: return
        dhikr.color = c
        markChanged(dhikr)
        dhikrView.invalidate()
    }

    @SuppressLint("MissingPermission")
    override fun onClick(v: View) {
        if (v === dhikrView) {
            val dhikr = dhikrs.firstOrNull() ?: return
            dhikr.value = dhikr.value + 1
            markChanged(dhikr)
            if (dhikr.value % dhikr.max == 0) {
                if (vibrate != -1) {
                    vibrator.vibrate(longArrayOf(0, 100, 100, 100, 100, 100), -1)
                }
            } else if (vibrate == 0) {
                vibrator.vibrate(10)
            }
            dhikrView.invalidate()
        } else if (v === reset) {
            val current = dhikrs.firstOrNull() ?: return
            val dialog = AlertDialog.Builder(
                requireActivity()
            ).create()
            dialog.setTitle(R.string.dhikr)
            dialog.setMessage(getString(R.string.resetConfirmDhikr, current.title))
            dialog.setCancelable(false)
            dialog.setButton(
                DialogInterface.BUTTON_POSITIVE, getString(R.string.yes)
            ) { dialogInterface: DialogInterface?, i: Int ->
                val dhikr = dhikrs.firstOrNull() ?: return@setButton
                dhikr.value = 0
                markChanged(dhikr)
                dhikrView.invalidate()
            }
            dialog.setButton(
                DialogInterface.BUTTON_NEGATIVE, getString(R.string.no)
            ) { dialogInterface: DialogInterface?, i: Int -> }
            dialog.show()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.dhikr, menu)
        val item = menu.findItem(R.id.menu_spinner)
        spinner = MenuItemCompat.getActionView(item) as Spinner
        onChanged(viewModel.dhikrs.value)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        dhikrs = viewModel.dhikrs.value ?: listOf()
        val i = item.itemId
        if (i == R.id.add) {
            addNewDhikr()
            return true
        } else if (i == R.id.del) {
            deleteDhikr()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun deleteDhikr() {
        val current = dhikrs.firstOrNull() ?: return
        val dialog = AlertDialog.Builder(requireActivity()).create()
        dialog.setTitle(R.string.delete)
        dialog.setMessage(getString(R.string.delConfirmDhikr, current.title))
        dialog.setCancelable(false)
        dialog.setButton(
            DialogInterface.BUTTON_POSITIVE, getString(R.string.yes)
        ) { _: DialogInterface?, i: Int ->
            val dhikr = dhikrs.firstOrNull() ?: return@setButton
            dhikr.isDeleted = true
            markChanged(dhikr)
        }
        dialog.setButton(
            DialogInterface.BUTTON_NEGATIVE,
            getString(R.string.no)
        ) { _: DialogInterface?, i: Int -> }
        dialog.show()
    }

    private fun addNewDhikr() {
        val builder = AlertDialog.Builder(
            requireActivity()
        )
        builder.setTitle(R.string.dhikr)
        val input = EditText(activity)
        input.setText(getString(R.string.newDhikr))
        input.setSelection(input.text.length)
        input.filters = arrayOf<InputFilter>(LengthFilter(20))
        builder.setView(input)
        builder.setPositiveButton(R.string.ok) { dialogInterface: DialogInterface?, i: Int ->
            val title = input.text.toString()
            val builder1 = AlertDialog.Builder(
                requireActivity()
            )
            builder1.setTitle(R.string.dhikrCount)
            val input1 = EditText(activity)
            input1.inputType = InputType.TYPE_CLASS_NUMBER
            input1.setText(33.toString())
            input1.setSelection(input1.text.length)
            builder1.setView(input1)
            builder1.setPositiveButton(R.string.ok) { dialogInterface1: DialogInterface?, i12: Int ->
                val count = input1.text.toString().toIntOrNull()?.coerceAtLeast(1) ?: 33
                dhikrs.firstOrNull()?.let { markChanged(it) }
                val model = Dhikr()
                model.syncId = UUID.randomUUID().toString()
                model.updatedAt = System.currentTimeMillis()
                model.title = title
                model.max = count
                model.position = (dhikrs.maxOfOrNull { it.position } ?: -1) + 1
                viewModel.addDhikr(model)
                scheduleDhikrSync(requireContext())
            }
            builder1.setNegativeButton(R.string.cancel) { dialog: DialogInterface, i1: Int -> dialog.cancel() }
            builder1.show()
        }
        builder.setNegativeButton(R.string.cancel) { dialog: DialogInterface, i: Int -> dialog.cancel() }
        builder.show()
    }

    override fun onLongClick(arg0: View): Boolean {
        val current = dhikrs.firstOrNull() ?: return false
        if (current.id == 0) {
            return false
        }
        val builder = AlertDialog.Builder(
            requireActivity()
        )
        builder.setTitle(R.string.dhikrCount)
        val input = EditText(activity)
        input.inputType = InputType.TYPE_CLASS_NUMBER
        input.setText(current.max.toString())
        builder.setView(input)

        // Set up the buttons
        builder.setPositiveButton(R.string.ok) { dialogInterface: DialogInterface?, i: Int ->
            try {
                val dhikr = dhikrs.firstOrNull() ?: return@setPositiveButton
                dhikr.max = input.text.toString().toInt()
                markChanged(dhikr)
                dhikrView.invalidate()
            } catch (e: Exception) {
                recordException(e)
            }
        }
        builder.setNegativeButton(R.string.cancel) { dialog: DialogInterface, i: Int -> dialog.cancel() }
        builder.show()
        return false
    }

    override fun onItemSelected(adapterView: AdapterView<*>?, view: View?, pos: Int, l: Long) {
        if (pos == 0) return
        dhikrs = viewModel.dhikrs.value ?: listOf()
        val now = System.currentTimeMillis()
        for (i in dhikrs.indices) {
            val model = dhikrs[i]
            model.updatedAt = now
            if (i == pos) {
                model.position = 0
            } else if (i < pos) {
                model.position = i + 1
            } else {
                model.position = i
            }
        }
        viewModel.saveDhikr(*dhikrs.toTypedArray())
        scheduleDhikrSync(requireContext())
    }

    override fun onNothingSelected(adapterView: AdapterView<*>?) {}
    override fun onChanged(dhikrs: List<Dhikr>?) {
        if (dhikrs == null || !createdViews) return

        this.dhikrs = dhikrs
        val itemList = ArrayList<String>()
        for (dhikr in dhikrs) {
            itemList.add(dhikr.title)
        }
        if (dhikrs.isEmpty()) {
            val model = Dhikr()
            model.syncId = UUID.randomUUID().toString()
            model.updatedAt = System.currentTimeMillis()
            model.title = getString(R.string.tasbih)
            model.max = 33
            model.position = 0
            viewModel.addDhikr(model)
            scheduleDhikrSync(requireContext())
        } else {
            val model = dhikrs[0]
            bindingTitle = true
            title.setText(model.title)
            title.setSelection(title.text.length)
            bindingTitle = false
            dhikrView.dhikr = model
            dhikrView.invalidate()
        }
        val c: Context = ContextThemeWrapper(activity, R.style.ToolbarTheme)
        val adap: SpinnerAdapter =
            ArrayAdapter(c, android.R.layout.simple_list_item_1, android.R.id.text1, itemList)

        spinner?.let {
            it.adapter = adap
            it.onItemSelectedListener = this
        }
    }
}