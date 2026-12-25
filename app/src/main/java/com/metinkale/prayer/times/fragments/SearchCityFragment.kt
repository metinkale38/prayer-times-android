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
package com.metinkale.prayer.times.fragments

import android.app.Activity
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.PorterDuff
import android.location.Criteria
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.AdapterView.OnItemClickListener
import android.widget.ArrayAdapter
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.core.view.MenuItemCompat
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.metinkale.prayer.App
import com.metinkale.prayer.BaseActivity
import com.metinkale.prayer.CrashReporter
import com.metinkale.prayer.R
import com.metinkale.prayer.times.calc.PrayTimesConfigurationFragment
import com.metinkale.prayer.times.times.Source
import com.metinkale.prayer.times.times.Times
import com.metinkale.prayer.times.tracker
import com.metinkale.prayer.utils.PermissionUtils
import com.metinkale.prayer.utils.UUID
import dev.metinkale.openprayertimes.City
import dev.metinkale.openprayertimes.OpenPrayerTimes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.round

class SearchCityFragment : BaseActivity.MainFragment(), OnItemClickListener,
    SearchView.OnQueryTextListener, LocationListener, View.OnClickListener,
    CompoundButton.OnCheckedChangeListener, Observer<List<City>> {
    private lateinit var adapter: MyAdapter
    private lateinit var fab: FloatingActionButton
    private lateinit var searchItem: MenuItem
    private lateinit var autoLocation: SwitchCompat
    private var location: Location? = null
    private var lastAutoLocationKey: String? = null
    private var lastAutoLocationTime: Long = 0L
    private var querySubmitted = false
    private var searchJob: Job? = null
    private val entries = MutableLiveData<List<City>>()

    // prevent duplicate permission request
    private var askedForPermission = false
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val v = inflater.inflate(R.layout.vakit_searchcity, container, false)
        autoLocation = v.findViewById(R.id.autoLocation)
        autoLocation.setOnCheckedChangeListener(this)
        var trackStates = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(
                ContextCompat.getColor(requireContext(), R.color.white),
                ContextCompat.getColor(requireContext(), R.color.backgroundSecondary)
            )
        )
        autoLocation.thumbTintList = trackStates
        autoLocation.thumbTintMode = PorterDuff.Mode.MULTIPLY
        trackStates = ColorStateList(
            arrayOf(intArrayOf()), intArrayOf(
                ContextCompat.getColor(requireContext(), R.color.colorPrimaryDark)
            )
        )
        autoLocation.trackTintList = trackStates
        autoLocation.trackTintMode = PorterDuff.Mode.MULTIPLY
        fab = v.findViewById(R.id.search)
        fab.setOnClickListener(this)
        val listView = v.findViewById<ListView>(R.id.listView)
        listView.isFastScrollEnabled = true
        listView.onItemClickListener = this
        val csv = View.inflate(activity, R.layout.vakit_searchcity_addcsv, null)
        csv.setOnClickListener { addFromCSV() }
        listView.addFooterView(csv)
        adapter = MyAdapter(requireContext())
        listView.adapter = adapter


        v.findViewById<View>(R.id.chooseByList)
            .setOnClickListener { moveToFrag(ListCityFragment.create()) }

        entries.observe(viewLifecycleOwner, this)
        return v
    }

    override fun onResume() {
        super.onResume()
        checkLocation()
    }

    override fun onPause() {
        if (PermissionUtils.get(requireActivity()).pLocation) {
            val lm = requireActivity().getSystemService(Context.LOCATION_SERVICE) as LocationManager
            lm.removeUpdates(this)
        }
        super.onPause()
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (PermissionUtils.get(requireActivity()).pLocation) {
            checkLocation()
        }
    }

    private fun checkLocation() {

        if (PermissionUtils.get(requireActivity()).pLocation) {
            val lm = requireActivity().getSystemService(Context.LOCATION_SERVICE) as LocationManager
            var loc: Location? = null
            val providers = lm.getProviders(true)
            for (provider in providers) {
                val last = lm.getLastKnownLocation(provider!!)
                // one hour==1meter in accuracy
                if (last != null && (loc == null || last.accuracy - last.time / (1000 * 60 * 60).toFloat() < loc.accuracy - loc.time / (1000 * 60 * 60).toFloat())) {
                    loc = last
                }
            }
            loc?.let { onLocationChanged(it) }
            val criteria = Criteria()
            criteria.accuracy = Criteria.ACCURACY_COARSE
            criteria.isAltitudeRequired = false
            criteria.isBearingRequired = false
            criteria.isCostAllowed = false
            criteria.isSpeedRequired = true
            val provider = lm.getBestProvider(criteria, true)
            if (provider != null) {
                lm.requestSingleUpdate(provider, this, null)
            }
        } else if (!askedForPermission) {
            askedForPermission = true
            PermissionUtils.get(requireActivity()).needLocation(requireActivity())
        }
    }

    override fun onClick(view: View) {
        if (view === fab) {
            MenuItemCompat.collapseActionView(searchItem)
            MenuItemCompat.expandActionView(searchItem)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.times_search, menu)
        searchItem = menu.findItem(R.id.menu_search)
        val searchView = MenuItemCompat.getActionView(searchItem) as SearchView
        searchView.performClick()
        searchView.setOnQueryTextListener(this)
    }

    override fun onItemClick(arg0: AdapterView<*>?, arg1: View, pos: Int, index: Long) {
        adapter.getItem(pos)?.let {
            val source = Source.fromName(it.provider) ?: return@let
            if (source != Source.Calc) {
                Times.add(
                    Times(
                        id = UUID.asInt(),
                        source = source,
                        name = it.names.last(),
                        lat = it.lat?.toDouble() ?: 0.0,
                        lng = it.lng?.toDouble() ?: 0.0,
                        key = it.id,
                        sortId = (Times.current.maxOfOrNull { it.sortId } ?: 0) + 1,
                        autoLocation = autoLocation.isChecked
                    )
                )
                back()
            } else {
                moveToFrag(
                    PrayTimesConfigurationFragment.from(
                        Times(
                            id = UUID.asInt(),
                            source = Source.Calc,
                            name = it.names.last(),
                            lat = it.lat?.toDouble() ?: 0.0,
                            lng = it.lng?.toDouble() ?: 0.0,
                            key = it.id,
                            sortId = (Times.current.maxOfOrNull { it.sortId } ?: 0) + 1,
                            autoLocation = autoLocation.isChecked
                        )
                    )
                )
            }
        }
    }

    override fun onQueryTextSubmit(query: String?): Boolean {
        querySubmitted = true
        autoLocation.isChecked = false
        // Drop stale location/previous-query results so the user cannot tap an
        // entry that is about to be replaced by the new search response.
        searchJob?.cancel()
        entries.postValue(emptyList())
        searchJob = lifecycleScope.launch {
            val result = try {
                tracker {
                    query?.let { OpenPrayerTimes.search(it) } ?: emptyList()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CrashReporter.recordException(e)
                emptyList<City>()
            }
            entries.postValue(result)
        }

        return true
    }

    override fun onQueryTextChange(newText: String): Boolean {
        return false
    }

    override fun onLocationChanged(loc: Location) {
        val location = loc
        this.location = location
        if (querySubmitted) return
        if (adapter.count <= 1) {
            autoLocation()
        }

        if (PermissionUtils.get(requireContext()).pLocation) {
            autoLocation.isChecked = true
        }
    }

    private fun autoLocation() {
        val location = location
        if (location == null) {
            adapter.clear()
            adapter.notifyDataSetChanged()
            return
        }

        val lat = round(location.latitude * 10000.0) / 10000.0
        val lng = round(location.longitude * 10000.0) / 10000.0
        val key = "$lat,$lng"
        val now = System.currentTimeMillis()
        if (key == lastAutoLocationKey && now - lastAutoLocationTime < 60_000L) return
        lastAutoLocationKey = key
        lastAutoLocationTime = now

        querySubmitted = false
        searchJob?.cancel()
        adapter.clear()
        searchJob = lifecycleScope.launch {
            val result = try {
                tracker { OpenPrayerTimes.search(lat, lng) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CrashReporter.recordException(e)
                emptyList<City>()
            }
            entries.postValue(result)
        }
    }

    override fun onStatusChanged(provider: String, status: Int, extras: Bundle) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}

    private val csvResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.also { uri ->
                    val contentResolver = App.get().contentResolver

                    val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    contentResolver.takePersistableUriPermission(uri, takeFlags)

                    Times.add(
                        Times(
                            source = Source.CSV,
                            name = "CSV",
                            key = uri.toString()
                        )
                    )
                    back()
                }
            }
        }

    private fun addFromCSV() {
        val builder = AlertDialog.Builder(
            requireActivity()
        )
        builder.setTitle(R.string.addFromCSV)
            .setItems(R.array.addFromCSV) { _: DialogInterface?, which: Int ->
                if (which == 0) {

                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                        putExtra(
                            Intent.EXTRA_MIME_TYPES,
                            arrayOf("text/csv", "text/comma-separated-values")
                        )
                    }

                    csvResult.launch(intent)


                } else {
                    val alert = AlertDialog.Builder(
                        requireActivity()
                    )
                    val editText = EditText(activity)
                    editText.hint = "http(s)://example.com/prayertimes.csv"
                    alert.setView(editText)
                    alert.setTitle(R.string.csvFromURL)
                    alert.setPositiveButton(R.string.ok) { _: DialogInterface?, _: Int ->
                        val url = editText.text.toString()
                        var name = url.substring(url.lastIndexOf("/") + 1)
                        if (name.contains(".")) name = name.substring(0, name.lastIndexOf("."))
                        Times.add(Times(source = Source.CSV, name = name, key = url))
                        back()
                    }
                    alert.setNegativeButton(R.string.cancel, null)
                    alert.show()
                }
            }
        builder.show()
    }

    override fun onCheckedChanged(compoundButton: CompoundButton, b: Boolean) {
        if (PermissionUtils.get(requireContext()).pLocation) {
            if (b) {
                querySubmitted = false
                autoLocation()
            }
            adapter.notifyDataSetChanged()
        } else {
            autoLocation.isChecked = false
            PermissionUtils.get(requireContext()).needLocation(requireActivity())
        }
    }


    override fun onChanged(value: List<City>) {
        adapter.clear()
        adapter.addAll(value.filter { Source.fromName(it.provider) != null })
        adapter.notifyDataSetChanged()
    }

    private inner class MyAdapter(context: Context) :
        ArrayAdapter<City>(context, 0, 0) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            var convertView = convertView
            val vh: ViewHolder
            if (convertView == null) {
                convertView = View.inflate(parent.context, R.layout.vakit_searchcity_row, null)
                vh = ViewHolder(convertView)
                convertView.tag = vh
            } else {
                vh = convertView.tag as ViewHolder
            }
            val i = getItem(position)!!
            vh.city.text = i.names.last()
            vh.country.text = Locale("", i.country).displayCountry
            val source = Source.fromName(i.provider)
            if (source == null) {
                vh.sourcetxt.text = ""
                vh.source.visibility = View.INVISIBLE
            } else {
                vh.sourcetxt.text = source.fullName
                if (source.drawableId == null) {
                    vh.source.visibility = View.INVISIBLE
                } else {
                    vh.source.setImageResource(source.drawableId)
                    vh.source.visibility = View.VISIBLE
                }
            }
            if (autoLocation.isChecked) vh.gpsIcon.visibility =
                View.VISIBLE else vh.gpsIcon.visibility = View.GONE
            return convertView!!
        }
    }

    data class ViewHolder(
        val country: TextView,
        val city: TextView,
        val sourcetxt: TextView,
        val source: ImageView,
        val gpsIcon: ImageView
    ) {
        constructor(v: View) : this(
            v.findViewById(R.id.country),
            v.findViewById(R.id.city),
            v.findViewById(R.id.sourcetext),
            v.findViewById(R.id.source),
            v.findViewById(R.id.gps)
        )
    }
}