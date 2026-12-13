package de.adv990de.obd2.ui.settings

/**
 * Zeigt die Zeile der Wartungserinnerung den Hinweis „Ohne Benachrichtigungen …“? Nur bei eingeschaltetem Schalter und gesperrten Benachrichtigungen (`areNotificationsEnabled()` falsch, auch
 * ohne die Berechtigung `POST_NOTIFICATIONS`): ist der Schalter aus, gibt es nichts zu melden, und der Hinweis wäre Lärm — dasselbe Muster wie [alarmNotificationHint]. Der Schalter selbst fragt
 * die Berechtigung nicht an (wie die Alarm-Schalter): der Hinweis führt in die App-Einstellungen. Rein, JVM-getestet.
 */
internal fun maintenanceReminderHint(enabled: Boolean, notificationsEnabled: Boolean): Boolean = enabled && !notificationsEnabled
