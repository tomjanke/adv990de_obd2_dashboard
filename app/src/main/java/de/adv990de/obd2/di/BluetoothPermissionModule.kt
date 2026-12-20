package de.adv990de.obd2.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.adv990de.obd2.bluetooth.AndroidBluetoothPermissionChecker
import de.adv990de.obd2.bluetooth.BluetoothPermissionChecker

/**
 * Die Bluetooth-Berechtigungspruefung des Koordinators. Eigenes Modul, weil `AppModule` in den Instrumentation-Tests durch `TestAppModule` ersetzt wird — diese Bindung
 * gilt dort unveraendert (wie bei `ReportModule`).
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class BluetoothPermissionModule {

    @Binds
    abstract fun bindBluetoothPermissionChecker(impl: AndroidBluetoothPermissionChecker): BluetoothPermissionChecker
}
