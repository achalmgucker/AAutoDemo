package de.achalmgucker.aautodemo.car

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

        val actions = if (collector.missingPermissions().isEmpty()) emptyList() else listOf(permissionAction())
        return listTemplate(carContext.getString(R.string.car_title), list, Action.APP_ICON, actions)
    }

    /** Fordert alle fehlenden Berechtigungen an (der Dialog erscheint auf dem Smartphone). */
    private fun permissionAction(): Action =
        Action.Builder()
            .setTitle(carContext.getString(R.string.car_permissions))
            .setIcon(icon(R.drawable.ic_permission))
            .setOnClickListener {
                carContext.requestPermissions(collector.missingPermissions()) { _, rejected ->
                    collector.refreshPermissions()
                    if (rejected.isNotEmpty()) {
                        CarToast.makeText(carContext, R.string.car_permissions_rejected, CarToast.LENGTH_LONG).show()
                    }
                    invalidate()
                }
            }
            .build()
}
