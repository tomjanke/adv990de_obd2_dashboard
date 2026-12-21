package de.adv990de.obd2.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.adv990de.obd2.ui.welcome.AndroidInstallInfo
import de.adv990de.obd2.ui.welcome.InstallInfo

/**
 * Die Naht zu `PackageInfo` fuer den Willkommensbildschirm. Eigenes Modul, weil `AppModule` in den Instrumentation-Tests durch `TestAppModule` ersetzt wird — diese Bindung
 * gilt dort unveraendert (wie bei `ReportModule`); ein Test ersetzt sie mit `@UninstallModules(OnboardingModule::class)`.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class OnboardingModule {

    @Binds
    abstract fun bindInstallInfo(impl: AndroidInstallInfo): InstallInfo
}
