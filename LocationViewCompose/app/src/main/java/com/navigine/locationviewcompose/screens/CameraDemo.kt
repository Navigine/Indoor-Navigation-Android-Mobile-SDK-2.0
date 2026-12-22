package com.navigine.locationviewcompose.screens

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.navigine.idl.java.AnimationType
import com.navigine.idl.java.Camera
import com.navigine.idl.java.GlobalPoint
import com.navigine.locationview.NavigineLocation
import com.navigine.locationview.camera.rememberNavCameraPositionState
import com.navigine.locationview.settings.LocationProperties
import com.navigine.locationview.settings.LocationUiSettings
import com.navigine.locationviewcompose.Utils.SUBLOC_ID
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "CamDemo"
private const val MAX_EVENTS = 8

// Two nearby points inside the location; camera commands alternate between them.
private val POINT_A = GlobalPoint(40.7763886344111, -73.9539031816238)
private val POINT_B = GlobalPoint(40.7766000000000, -73.9535000000000)

/**
 * Manual test bench for [com.navigine.locationview.camera.NavCameraPositionState].
 *
 * Checks: attach before onWindowReady, pending commands ("newest wins"), onFinished delivered
 * exactly once, no optimistic position updates, isAttached, detach during a flight.
 */
@Composable
fun MapCameraDemo(modifier: Modifier = Modifier) {
    // Lives outside the map, so it survives hiding/showing the map (detach -> attach).
    val cam = rememberNavCameraPositionState()
    var showMap by remember { mutableStateOf(true) }
    var useB by remember { mutableStateOf(false) }
    val events = remember { mutableStateListOf<String>() }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.US) }

    fun log(msg: String) {
        Log.d(TAG, msg)
        events.add(0, "${timeFmt.format(Date())}  $msg")
        if (events.size > MAX_EVENTS) events.removeAt(events.lastIndex)
    }

    fun nextTarget(): GlobalPoint {
        useB = !useB
        return if (useB) POINT_B else POINT_A
    }

    fun fly(label: String) {
        cam.flyTo(Camera(nextTarget(), 8f, 0f, 0f), durationMs = 1000) { finished ->
            log("$label finished=$finished pos=${cam.position.short()}")
        }
        // position must still be the old one here: no optimistic updates.
        log("$label issued attached=${cam.isAttached} pos=${cam.position.short()}")
    }

    Column(modifier) {
        if (showMap) {
            NavigineLocation(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                cameraPositionState = cam,
                onWindowReady = {
                    // Must print attached=true: the state is bound before this callback.
                    log("onWindowReady attached=${cam.isAttached}")
                    fly("ready-fly")
                },
                properties = LocationProperties(sublocationId = SUBLOC_ID),
                uiSettings = LocationUiSettings(is3dEnabled = true),
            )
        } else {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Map hidden: commands are queued")
            }
        }

        Text(
            text = "attached=${cam.isAttached}  moving=${cam.isMoving}\npos=${cam.position.short()}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(onClick = { fly("fly") }) { Text("Fly") }

            Button(onClick = {
                cam.animateTo(
                    Camera(nextTarget(), 10f, 0f, 0f),
                    durationMs = 800,
                    type = AnimationType.QUINT,
                ) { finished ->
                    log("animate finished=$finished pos=${cam.position.short()}")
                }
                log("animate issued pos=${cam.position.short()}")
            }) { Text("Animate") }

            Button(onClick = {
                cam.move(Camera(nextTarget(), 8f, 0f, 0f))
                log("move issued pos=${cam.position.short()}")
            }) { Text("Move") }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            // Attached: the first flight is cancelled by the second. Hidden: the first is replaced in the queue.
            Button(onClick = { fly("first"); fly("second") }) { Text("Fly×2") }

            Button(onClick = { cam.moveZoomTo((cam.zoomFactor ?: 9f) + 1f) }) { Text("Z+") }
            Button(onClick = { cam.moveZoomTo((cam.zoomFactor ?: 9f) - 1f) }) { Text("Z−") }

            Button(onClick = {
                showMap = !showMap
                log(if (showMap) "map shown" else "map hidden")
            }) { Text(if (showMap) "Hide" else "Show") }
        }

        Column(Modifier.padding(8.dp)) {
            events.forEach {
                Text(it, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

private fun Camera?.short(): String =
    this?.let { "%.5f, %.5f z=%.1f".format(Locale.US, it.point.latitude, it.point.longitude, it.zoom) }
        ?: "null"