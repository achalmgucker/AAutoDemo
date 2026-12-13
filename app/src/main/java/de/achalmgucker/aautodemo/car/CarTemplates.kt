package de.achalmgucker.aautodemo.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Header
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Template
import androidx.car.app.versioning.CarAppApiLevels
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import de.achalmgucker.aautodemo.R
import de.achalmgucker.aautodemo.data.SensorReading
import de.achalmgucker.aautodemo.data.SensorRepository
import de.achalmgucker.aautodemo.ui.ValueFormatter
import kotlinx.coroutines.launch

/**
 * Basis für Screens, die alle 3 s neu gezeichnet werden.
 *
 * Die Screens beobachten [SensorRepository.carReadings] (3-s-Ticker) und rufen bei jeder
 * Änderung [invalidate] auf. Template-Typ und Zeilenanzahl bleiben gleich, damit der Host
 * das als Refresh wertet und nicht auf das Step-Limit anrechnet.
 */
abstract class RefreshingScreen(carContext: CarContext) : Screen(carContext) {

    protected var readings: List<SensorReading> = SensorRepository.carCache.snapshot()
        private set

    init {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                SensorRepository.carReadings.collect {
                    if (it != readings) {
                        readings = it
                        invalidate()
                    }
                }
            }
        }
    }

    /** Maximale Zeilenzahl einer Liste laut Host. */
    protected fun listLimit(): Int =
        carContext.getCarService(ConstraintManager::class.java)
            .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)

    protected fun sensorIcon(): CarIcon = icon(R.drawable.ic_sensor)

    protected fun valueText(reading: SensorReading): String =
        ValueFormatter.format(reading) ?: carContext.getString(R.string.not_available)

    /**
     * Baut ein [ListTemplate]. Ab Car API 7 mit [Header], darunter mit den älteren
     * Titel-/Header-Action-APIs. Zusatzaktionen (max. 2, mit Icon) landen ab Car API 7 als
     * End-Actions im Header – eine ActionStrip zeigt der Host neben einem Header nicht an –,
     * darunter in der ActionStrip.
     */
    @Suppress("DEPRECATION")
    protected fun listTemplate(
        title: String,
        list: ItemList,
        startAction: Action,
        actions: List<Action> = emptyList(),
    ): Template {
        val builder = ListTemplate.Builder().setSingleList(list)
        if (carContext.carAppApiLevel >= CarAppApiLevels.LEVEL_7) {
            val header = Header.Builder().setTitle(title).setStartHeaderAction(startAction)
            actions.forEach { header.addEndHeaderAction(it) }
            builder.setHeader(header.build())
        } else {
            builder.setTitle(title).setHeaderAction(startAction)
            if (actions.isNotEmpty()) {
                builder.setActionStrip(ActionStrip.Builder().apply { actions.forEach { addAction(it) } }.build())
            }
        }
        return builder.build()
    }

    /** Einfarbiges Symbol; der Host färbt es passend zum Tag-/Nachtmodus ein. */
    protected fun icon(resId: Int): CarIcon =
        CarIcon.Builder(IconCompat.createWithResource(carContext, resId))
            .setTint(CarColor.DEFAULT)
            .build()
}

/** Seitenaufteilung einer Liste, wenn das Listenlimit des Hosts überschritten wird. */
object Paging {

    /**
     * Anzahl Werte pro Seite. Passt alles auf eine Seite, wird das ganze Limit genutzt,
     * sonst bleibt eine Zeile für „Weitere Werte“ frei.
     */
    fun pageSize(total: Int, limit: Int): Int {
        val safeLimit = limit.coerceAtLeast(2)
        return if (total <= safeLimit) safeLimit else safeLimit - 1
    }

    fun pageCount(total: Int, limit: Int): Int {
        if (total <= 0) return 1
        val size = pageSize(total, limit)
        return (total + size - 1) / size
    }

    fun <T> page(items: List<T>, page: Int, limit: Int): List<T> {
        val size = pageSize(items.size, limit)
        val from = (page * size).coerceIn(0, items.size)
        val to = (from + size).coerceAtMost(items.size)
        return items.subList(from, to)
    }
}
