package de.achalmgucker.aautodemo.car

import androidx.car.app.CarContext
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import de.achalmgucker.aautodemo.R
import de.achalmgucker.aautodemo.data.CarSensorGroup

/**
 * Zeigt die Werte einer [CarSensorGroup]. Überschreitet die Gruppe das Listenlimit des Hosts,
 * führt die letzte Zeile auf die nächste Seite.
 */
class SensorGroupScreen(
    carContext: CarContext,
    private val group: CarSensorGroup,
    private val page: Int,
) : RefreshingScreen(carContext) {

    override fun onGetTemplate(): Template {
        val limit = listLimit()
        val inGroup = readings.filter { it.group == group }
        val pageCount = Paging.pageCount(inGroup.size, limit)

        val list = ItemList.Builder().apply {
            Paging.page(inGroup, page, limit).forEach { reading ->
                addItem(
                    Row.Builder()
                        .setTitle(reading.name)
                        .addText(valueText(reading))
                        .addText(reading.type)
                        .build()
                )
            }
            if (page < pageCount - 1) {
                addItem(
                    Row.Builder()
                        .setTitle(carContext.getString(R.string.car_next_page))
                        .addText(carContext.getString(R.string.car_next_page_summary, page + 2, pageCount))
                        .setBrowsable(true)
                        .setOnClickListener {
                            screenManager.push(SensorGroupScreen(carContext, group, page + 1))
                        }
                        .build()
                )
            }
            setNoItemsMessage(carContext.getString(R.string.not_available))
        }.build()

        val groupTitle = carContext.getString(group.titleRes)
        val title = if (pageCount > 1) {
            carContext.getString(R.string.car_group_title_paged, groupTitle, page + 1, pageCount)
        } else {
            groupTitle
        }
        return listTemplate(title, list, Action.BACK)
    }
}
