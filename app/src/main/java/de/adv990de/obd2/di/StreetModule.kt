package de.adv990de.obd2.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.adv990de.obd2.data.TrackMapStreetSource
import de.adv990de.obd2.track.StreetSource

/** [de.adv990de.obd2.track.FollowSession] kennt nur [StreetSource]; Hilt liefert die Karten-Quelle (eigenes Modul wie `FuelModule`, gilt auch in den Instrumentation-Tests). */
@Module
@InstallIn(SingletonComponent::class)
abstract class StreetModule {
    @Binds
    abstract fun bindStreetSource(impl: TrackMapStreetSource): StreetSource
}
