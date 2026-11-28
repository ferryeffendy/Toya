package com.example.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.toyaPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "toya_app_preferences"
)

/**
 * Pilihan lebar kertas printer thermal (58mm = 32 kolom, 80mm = 48 kolom).
 */
enum class ReceiptPaperWidth(val columns: Int) {
    PAPER_58MM(32),
    PAPER_80MM(48);

    companion object {
        fun fromStorage(raw: String?): ReceiptPaperWidth {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PAPER_58MM
        }
    }
}

/**
 * Pilihan mode tema tampilan aplikasi (Ikuti Sistem, Terang, atau Gelap).
 */
enum class ToyaThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromStorage(raw: String?): ToyaThemeMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LIGHT
        }
    }
}

/**
 * Ringkasan preferensi perangkat lokal untuk printer thermal Bluetooth dan tampilan tema.
 */
@Immutable
data class AppPreferencesState(
    val printerAddress: String? = null,
    val printerName: String? = null,
    val paperWidth: ReceiptPaperWidth = ReceiptPaperWidth.PAPER_58MM,
    val themeMode: ToyaThemeMode = ToyaThemeMode.LIGHT
) {
    fun hasCustomPrinter(): Boolean = !printerAddress.isNullOrBlank()

    companion object {
        const val DEFAULT_PAYMENT_CASH = "Cash"
    }
}

/**
 * Repository penyimpanan preferensi perangkat lokal berbasis Jetpack Preferences DataStore
 * untuk konfigurasi printer thermal Bluetooth dan mode tema aplikasi.
 */
class AppPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.applicationContext.toyaPreferencesDataStore)

    val preferencesFlow: Flow<AppPreferencesState> = dataStore.data
        .catch { err ->
            if (err is IOException) {
                emit(emptyPreferences())
            } else {
                throw err
            }
        }
        .map { prefs ->
            AppPreferencesState(
                printerAddress = prefs[KEY_PRINTER_ADDRESS]?.takeIf { it.isNotBlank() },
                printerName = prefs[KEY_PRINTER_NAME]?.takeIf { it.isNotBlank() },
                paperWidth = ReceiptPaperWidth.fromStorage(prefs[KEY_PAPER_WIDTH]),
                themeMode = ToyaThemeMode.fromStorage(prefs[KEY_THEME_MODE])
            )
        }

    suspend fun setPrinter(address: String?, name: String?) {
        dataStore.edit { prefs ->
            val cleanAddress = address?.trim().orEmpty()
            val cleanName = name?.trim().orEmpty()
            if (cleanAddress.isBlank()) {
                prefs.remove(KEY_PRINTER_ADDRESS)
                prefs.remove(KEY_PRINTER_NAME)
            } else {
                prefs[KEY_PRINTER_ADDRESS] = cleanAddress
                prefs[KEY_PRINTER_NAME] = cleanName.ifBlank { cleanAddress }
            }
        }
    }

    suspend fun setPaperWidth(width: ReceiptPaperWidth) {
        dataStore.edit { prefs ->
            prefs[KEY_PAPER_WIDTH] = width.name
        }
    }

    suspend fun setThemeMode(mode: ToyaThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    companion object {
        private val KEY_PRINTER_ADDRESS = stringPreferencesKey("printer_address")
        private val KEY_PRINTER_NAME = stringPreferencesKey("printer_name")
        private val KEY_PAPER_WIDTH = stringPreferencesKey("paper_width")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    }
}
