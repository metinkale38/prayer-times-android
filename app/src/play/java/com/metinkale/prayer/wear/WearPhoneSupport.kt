package com.metinkale.prayer.wear

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.wear.remote.interactions.RemoteActivityHelper
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Wearable
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

object WearPhoneSupport {
    private const val CAPABILITY = "prayer_times_watch"
    private const val QUERY_TIMEOUT_SECONDS = 5L
    private const val DETECTION_ATTEMPTS = 3
    private const val DETECTION_RETRY_DELAY_MS = 500L
    private const val PLAY_STORE_URL =
        "https://play.google.com/store/apps/details?id=com.metinkale.prayer"

    suspend fun watchWithoutAppNodeId(context: Context): String? = withContext(Dispatchers.IO) {
        runCatching {
            val appContext = context.applicationContext
            val nodes = Tasks.await(
                Wearable.getNodeClient(appContext).connectedNodes,
                5,
                TimeUnit.SECONDS
            )
            if (nodes.isEmpty()) return@runCatching null

            val capability = Tasks.await(
                Wearable.getCapabilityClient(appContext).getCapability(
                    CAPABILITY,
                    CapabilityClient.FILTER_REACHABLE
                ),
                5,
                TimeUnit.SECONDS
            )
            val installedNodeIds = capability.nodes.map { it.id }.toSet()
            nodes.firstOrNull { it.id !in installedNodeIds }?.id
        }.getOrNull()
    }

    suspend fun isWatchSyncAvailable(context: Context): Boolean = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val installed = detectWatchApp(
            attempts = DETECTION_ATTEMPTS,
            retryDelayMs = DETECTION_RETRY_DELAY_MS,
            hasCapabilityNode = {
                runCatching {
                    Tasks.await(
                        Wearable.getCapabilityClient(appContext).getCapability(
                            CAPABILITY,
                            CapabilityClient.FILTER_ALL
                        ),
                        QUERY_TIMEOUT_SECONDS,
                        TimeUnit.SECONDS
                    ).nodes.isNotEmpty()
                }.getOrElse {
                    Log.d("WearTimesSync", "watch capability query failed", it)
                    false
                }
            },
            hasConnectedNode = {
                runCatching {
                    Tasks.await(
                        Wearable.getNodeClient(appContext).connectedNodes,
                        QUERY_TIMEOUT_SECONDS,
                        TimeUnit.SECONDS
                    ).isNotEmpty()
                }.getOrElse {
                    Log.d("WearTimesSync", "watch node query failed", it)
                    false
                }
            }
        )
        Log.d("WearTimesSync", "watch sync target available=$installed")
        installed
    }

    fun openInstallOnWatch(context: Context, nodeId: String) {
        val targetIntent = Intent(Intent.ACTION_VIEW)
            .setData(Uri.parse(PLAY_STORE_URL))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val helper = RemoteActivityHelper(context.applicationContext)
        val future = runCatching {
            helper.startRemoteActivity(targetIntent, nodeId)
        }.getOrNull() ?: return

        future.addListener({
            runCatching { future.get() }.onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_URL))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }
}

/**
 * Detects a watch sync target robustly: capability advertisements can be
 * missing transiently (Play Services cache, watch app not opened yet), so retry
 * a few times and also accept a connected Wear node, which can already receive
 * the sync payload once the watch app is installed.
 */
internal suspend fun detectWatchApp(
    hasCapabilityNode: suspend () -> Boolean,
    hasConnectedNode: suspend () -> Boolean,
    attempts: Int = 3,
    retryDelayMs: Long = 500L
): Boolean {
    repeat(attempts.coerceAtLeast(1)) { attempt ->
        if (runCatching { hasCapabilityNode() }.getOrDefault(false)) return true
        if (runCatching { hasConnectedNode() }.getOrDefault(false)) return true
        if (attempt < attempts - 1 && retryDelayMs > 0) delay(retryDelayMs)
    }
    return false
}

/**
 * True when the Wearable API is not available on this device at all (e.g. a
 * phone without Wear OS / Play Services wearable support). Retrying such a
 * failure can never succeed and caused an endless WorkManager retry loop.
 */
internal fun Throwable.isWearApiUnavailable(): Boolean {
    val seen = mutableSetOf<Throwable>()
    var current: Throwable? = this
    while (current != null && seen.add(current)) {
        if (current is ApiException &&
            current.statusCode == CommonStatusCodes.API_NOT_CONNECTED &&
            current.message?.contains("Wearable.API is not available") == true
        ) {
            return true
        }
        current = current.cause
    }
    return false
}
