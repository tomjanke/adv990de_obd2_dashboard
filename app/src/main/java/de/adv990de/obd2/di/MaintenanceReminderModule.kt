package de.adv990de.obd2.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.adv990de.obd2.logbook.AndroidMaintenanceNotifier
import de.adv990de.obd2.logbook.MaintenanceNotifier
import de.adv990de.obd2.logbook.MaintenanceReminderScheduler
import de.adv990de.obd2.logbook.WorkManagerReminderScheduler

/**
 * Die Wartungserinnerung kennt nur [MaintenanceNotifier] und [MaintenanceReminderScheduler]; Hilt liefert die Android-Umsetzungen. Eigenes Modul, weil `AppModule` in den Instrumentation-Tests
 * durch `TestAppModule` ersetzt wird — diese Bindungen gelten dort unverändert (wie bei `AlarmModule`).
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class MaintenanceReminderModule {

    @Binds
    abstract fun bindMaintenanceNotifier(impl: AndroidMaintenanceNotifier): MaintenanceNotifier

    @Binds
    abstract fun bindMaintenanceReminderScheduler(impl: WorkManagerReminderScheduler): MaintenanceReminderScheduler
}
