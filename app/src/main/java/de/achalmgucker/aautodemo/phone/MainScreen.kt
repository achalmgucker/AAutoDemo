package de.achalmgucker.aautodemo.phone

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.achalmgucker.aautodemo.R
import de.achalmgucker.aautodemo.car.CarSensorCollector
import de.achalmgucker.aautodemo.data.SensorReading
import de.achalmgucker.aautodemo.data.SensorRepository
import de.achalmgucker.aautodemo.data.isProjectionConnected
import de.achalmgucker.aautodemo.ui.ValueFormatter

/**
 * Laufzeitberechtigungen: Schrittzähler (Smartphone) sowie Standort und Fahrzeugdaten
 * (Geschwindigkeit, Kilometerstand, Energiestand) für Android Auto.
 */
private val RUNTIME_PERMISSIONS =
    listOf(Manifest.permission.ACTIVITY_RECOGNITION) + CarSensorCollector.RUNTIME_PERMISSIONS

private fun missingPermissions(context: Context): List<String> =
    RUNTIME_PERMISSIONS.filter {
        ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(onPermissionsChanged: () -> Unit) {
    val context = LocalContext.current
    val connectionType by SensorRepository.connectionType.collectAsStateWithLifecycle()
    val connected = isProjectionConnected(connectionType)
    val carSessionActive by SensorRepository.carSessionActive.collectAsStateWithLifecycle()
    val readings by (if (connected) SensorRepository.carReadings else SensorRepository.phoneReadings)
        .collectAsStateWithLifecycle()

    var missing by remember { mutableStateOf(missingPermissions(context)) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        missing = missingPermissions(context)
        onPermissionsChanged()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(if (connected) R.string.title_car_sensors else R.string.title_phone_sensors)
                    )
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                StatusCard(
                    connected = connected,
                    carSessionActive = carSessionActive,
                    total = readings.size,
                    withValue = readings.count { it.available && it.hasValue },
                )
            }
            if (missing.isNotEmpty()) {
                item {
                    PermissionCard(onRequest = { launcher.launch(missing.toTypedArray()) })
                }
            }
            if (readings.isEmpty() && !(connected && !carSessionActive)) {
                item { Text(stringResource(R.string.empty_list)) }
            }
            items(readings, key = { it.key }) { reading ->
                SensorCard(reading)
            }
        }
    }
}

@Composable
private fun StatusCard(connected: Boolean, carSessionActive: Boolean, total: Int, withValue: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (connected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(if (connected) R.string.status_connected else R.string.status_not_connected),
                style = MaterialTheme.typography.titleMedium,
            )
            if (connected && !carSessionActive) {
                Text(stringResource(R.string.car_session_hint), style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                pluralStringResource(R.plurals.sensor_count, total, total, withValue) + " · " +
                    stringResource(R.string.update_interval_hint),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun PermissionCard(onRequest: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.permission_hint), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onRequest) { Text(stringResource(R.string.permission_button)) }
        }
    }
}

@Composable
private fun SensorCard(reading: SensorReading) {
    val value = ValueFormatter.format(reading) ?: stringResource(
        if (reading.available) R.string.no_value_yet else R.string.not_available
    )
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(reading.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.label_type, reading.type), style = MaterialTheme.typography.bodySmall)
            reading.vendor?.let {
                Text(stringResource(R.string.label_vendor, it), style = MaterialTheme.typography.bodySmall)
            }
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                color = if (reading.available) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.error,
            )
        }
    }
}
