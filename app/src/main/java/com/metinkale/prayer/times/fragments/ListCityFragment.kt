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

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import com.metinkale.prayer.BaseActivity
import com.metinkale.prayer.CrashReporter
import com.metinkale.prayer.R
import com.metinkale.prayer.times.times.Source
import dev.metinkale.openprayertimes.Provider
import com.metinkale.prayer.times.times.Times
import com.metinkale.prayer.utils.UUID
import dev.metinkale.openprayertimes.City
import dev.metinkale.openprayertimes.OpenPrayerTimes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale


class ListCityFragment : BaseActivity.MainFragment(), Observer<Pair<List<String>?, City?>> {

    private lateinit var listView: ListView
    private val listdata = MutableLiveData<Pair<List<String>?, City?>>()
    private lateinit var path: List<String>


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        path = arguments?.getStringArray("path")?.toList() ?: emptyList()

        val v = inflater.inflate(R.layout.vakit_listcity, container, false)
        listView = v.findViewById(R.id.listView)

        lifecycleScope.launch {
            val data = try {
                OpenPrayerTimes.list(path)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                CrashReporter.recordException(e)
                emptyList<String>() to null
            }
            listdata.postValue(data)
        }

        listdata.observe(viewLifecycleOwner, this)
        return v
    }

    override fun onChanged(value: Pair<List<String>?, City?>) {

        val entries = value.first?.mapNotNull { item ->
            when {
                path.isEmpty() -> Source.fromName(item)?.let { item to it.fullName }
                path.size == 1 -> item to Locale("", if (item == "EN") "GB" else item).displayCountry
                else -> item to item
            }
        }

        if (entries != null) {
            listView.adapter = ArrayAdapter(
                requireActivity(), android.R.layout.simple_list_item_1,
                android.R.id.text1, entries.map { it.second }
            )

            listView.onItemClickListener = AdapterView.OnItemClickListener { _, _, pos, _ ->
                moveToFrag(create(path + entries[pos].first))
            }
            return
        }

        value.second?.let { entry ->
            val source = Source.fromName(entry.provider) ?: return
            Times.add(
                Times(
                    id = UUID.asInt(),
                    source = source,
                    name = entry.names.last(),
                    lat = entry.lat?.toDouble() ?: 0.0,
                    lng = entry.lng?.toDouble() ?: 0.0,
                    key = entry.id,
                    sortId = (Times.current.maxOfOrNull { it.sortId } ?: 0) + 1,
                    autoLocation = false
                )
            )
            backToMain()
        }
    }


    companion object {
        @JvmStatic
        fun create(path: List<String> = emptyList()): ListCityFragment {
            val bdl = Bundle()
            bdl.putStringArray("path", path.toTypedArray())
            val frag = ListCityFragment()
            frag.arguments = bdl
            return frag
        }
    }
}