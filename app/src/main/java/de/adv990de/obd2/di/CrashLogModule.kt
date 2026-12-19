package de.adv990de.obd2.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.adv990de.obd2.crash.CrashLogStore
import de.adv990de.obd2.crash.crashLogDir
import javax.inject.Singleton

/**
 * Der Speicher der Absturzberichte, derselbe Ordner, in den der Handler (`installCrashLogHandler`) schreibt. Eigenes Modul, weil `AppModule` in den
 * Instrumentation-Tests durch `TestAppModule` ersetzt wird — die Bindung gilt dort unveraendert (wie bei `ReportModule`).
 */
@Module
@InstallIn(SingletonComponent::class)
object CrashLogModule {

    @Provides
    @Singleton
    fun provideCrashLogStore(@ApplicationContext context: Context): CrashLogStore =
        CrashLogStore(crashLogDir(context)) { System.currentTimeMillis() }
}
