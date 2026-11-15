package de.achalmgucker.aautodemo.car

import android.Manifest
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import de.achalmgucker.aautodemo.R
import de.achalmgucker.aautodemo.data.CarSensorGroup

/**
 * Startseite auf dem Fahrzeugdisplay: eine Zeile pro Sensorgruppe mit der Anzahl
 * verfügbarer Werte. Ein Tipp öffnet die Gruppe.
 */
class SensorGroupListScreen(
    carContext: CarContext,
    private val collector: CarSensorCollector,
) : RefreshingScreen(carContext) {

    override fun onGetTemplate(): Template {
        val groups = CarSensorGroup.entries.take(listLimit())
        val list = ItemList.Builder().apply {
            groups.forEach { group ->
                val inGroup = readings.filter { it.group == group }
                addItem(
                    Row.Builder()
                        .setTitle(carContext.getString(group.titleRes))
                        .addText(
                            carContext.getString(
                                R.string.car_group_summary,
                                inGroup.count { it.available },
                                inGroup.size,
                            )
                        )
                        .setImage(sensorIcon())
                        .setBrowsable(true)
                        .setOnClickListener {
                            screenManager.push(SensorGroupScreen(carContext, group, page = 0))
                        }
                        .build()
                )
            }
        }.build()

        val actions = if (collector.hasLocationPermission()) emptyList() else listOf(locationPermissionAction())
        return listTemplate(carContext.getString(R.string.car_title), list, Action.APP_ICON, actions)
    }

    /** Fordert die Standortberechtigung an (der Dialog erscheint auf dem Smartphone). */
    private fun locationPermissionAction(): Action =
        Action.Builder()
            .setTitle(carContext.getString(R.string.car_location_permission))
            .setOnClickListener {
                carContext.requestPermissions(
                    listOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    )
                ) { granted, _ ->
                    if (Manifest.permission.ACCESS_FINE_LOCATION in granted) {
                        collector.startLocation()
                    } else {
                        CarToast.makeText(carContext, R.string.not_available, CarToast.LENGTH_SHORT).show()
                    }
                    invalidate()
                }
            }
            .build()
}
