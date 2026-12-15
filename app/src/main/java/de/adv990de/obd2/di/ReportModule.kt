package de.adv990de.obd2.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.adv990de.obd2.report.AndroidReportContextProvider
import de.adv990de.obd2.report.ReportContextProvider

/**
 * Der Verbindungsbericht kennt nur [ReportContextProvider]; Hilt liefert die Android-Umsetzung. Eigenes Modul, weil `AppModule` in den Instrumentation-Tests
 * durch `TestAppModule` ersetzt wird — diese Bindung gilt dort unveraendert (wie bei `AlarmModule` und `MaintenanceReminderModule`).
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ReportModule {

    @Binds
    abstract fun bindReportContextProvider(impl: AndroidReportContextProvider): ReportContextProvider
}
