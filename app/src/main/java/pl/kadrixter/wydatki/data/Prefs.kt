package pl.kadrixter.wydatki.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/** Proste ustawienia w SharedPreferences, z podglądem zmian jako Flow. */
class Prefs(context: Context) {
    val sp: SharedPreferences = context.getSharedPreferences("wydatki", Context.MODE_PRIVATE)

    var onboardingDone: Boolean
        get() = sp.getBoolean(K_ONBOARDING, false)
        set(v) = sp.edit().putBoolean(K_ONBOARDING, v).apply()

    /** Do kiedy (ms) listener zapisuje powiadomienia z WSZYSTKICH apek (do sprawdzenia nazw pakietów). */
    var recordAllUntil: Long
        get() = sp.getLong(K_RECORD_ALL, 0L)
        set(v) = sp.edit().putLong(K_RECORD_ALL, v).apply()

    /** Czy listener jest w tej chwili podłączony przez system. */
    var listenerConnected: Boolean
        get() = sp.getBoolean(K_CONNECTED, false)
        set(v) = sp.edit().putBoolean(K_CONNECTED, v).apply()

    var listenerConnectedAt: Long
        get() = sp.getLong(K_CONNECTED_AT, 0L)
        set(v) = sp.edit().putLong(K_CONNECTED_AT, v).apply()

    /** Okno deduplikacji w minutach. */
    var dedupWindowMin: Int
        get() = sp.getInt(K_DEDUP, 5)
        set(v) = sp.edit().putInt(K_DEDUP, v).apply()

    var decorKind: String
        get() = sp.getString(K_DECOR, "AUTO") ?: "AUTO"
        set(v) = sp.edit().putString(K_DECOR, v).apply()
    var decorCount: Float
        get() = sp.getFloat(K_DECOR_COUNT, 1f)
        set(v) = sp.edit().putFloat(K_DECOR_COUNT, v).apply()
    var decorSize: Float
        get() = sp.getFloat(K_DECOR_SIZE, 1f)
        set(v) = sp.edit().putFloat(K_DECOR_SIZE, v).apply()
    var decorSpeed: Float
        get() = sp.getFloat(K_DECOR_SPEED, 1f)
        set(v) = sp.edit().putFloat(K_DECOR_SPEED, v).apply()
    var decorWind: Float
        get() = sp.getFloat(K_DECOR_WIND, 1f)
        set(v) = sp.edit().putFloat(K_DECOR_WIND, v).apply()

    /** Emituje nazwę klucza przy każdej zmianie (i null na start). */
    fun changes(): Flow<String?> = callbackFlow {
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> trySend(key) }
        trySend(null)
        sp.registerOnSharedPreferenceChangeListener(l)
        awaitClose { sp.unregisterOnSharedPreferenceChangeListener(l) }
    }.conflate()

    companion object {
        const val K_ONBOARDING = "onboardingDone"
        const val K_RECORD_ALL = "recordAllUntil"
        const val K_CONNECTED = "listenerConnected"
        const val K_CONNECTED_AT = "listenerConnectedAt"
        const val K_DEDUP = "dedupWindowMin"
        const val K_DECOR = "decorKind"
        const val K_DECOR_COUNT = "decorCount"
        const val K_DECOR_SIZE = "decorSize"
        const val K_DECOR_SPEED = "decorSpeed"
        const val K_DECOR_WIND = "decorWind"
    }
}
