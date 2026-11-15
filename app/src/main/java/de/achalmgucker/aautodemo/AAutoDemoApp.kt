package de.achalmgucker.aautodemo

import android.app.Application
import androidx.car.app.connection.CarConnection
import de.achalmgucker.aautodemo.data.SensorRepository

class AAutoDemoApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Verbindungsstatus zu Android Auto prozessweit beobachten und im Repository ablegen.
        CarConnection(this).type.observeForever { type ->
            SensorRepository.setConnectionType(type)
        }
    }
}
