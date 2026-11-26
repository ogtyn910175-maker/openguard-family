package org.openguard.family.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.openguard.domain.model.DeviceRole
import org.openguard.domain.security.PinSecurity
import org.openguard.domain.security.SaltedPinHash

/**
 * Hardware-backed encrypted storage for Parent PIN hashes, role state, and family ID.
 * Never stores plaintext PINs or sensitive credentials.
 */
class EncryptedPrefsStore(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context.applicationContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun getRole(): DeviceRole {
        val raw = prefs.getString(KEY_ROLE, DeviceRole.UNSET.name) ?: DeviceRole.UNSET.name
        return runCatching { DeviceRole.valueOf(raw) }.getOrDefault(DeviceRole.UNSET)
    }

    fun setRole(role: DeviceRole) {
        prefs.edit().putString(KEY_ROLE, role.name).apply()
    }

    fun getFamilyId(): String? = prefs.getString(KEY_FAMILY_ID, null)

    fun setFamilyId(familyId: String?) {
        prefs.edit().putString(KEY_FAMILY_ID, familyId).apply()
    }

    fun hasParentPin(): Boolean =
        !prefs.getString(KEY_PIN_SALT, null).isNullOrEmpty() &&
            !prefs.getString(KEY_PIN_HASH, null).isNullOrEmpty()

    fun saveParentPin(pin: String) {
        val hashed = PinSecurity.hashPin(pin)
        prefs.edit()
            .putString(KEY_PIN_SALT, hashed.saltHex)
            .putString(KEY_PIN_HASH, hashed.hashHex)
            .apply()
    }

    fun verifyParentPin(candidatePin: String): Boolean {
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val hash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return PinSecurity.verifyPin(candidatePin, SaltedPinHash(salt, hash))
    }

    fun wipeAllData() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "openguard_secure_prefs"
        const val KEY_ROLE = "device_role"
        const val KEY_FAMILY_ID = "family_id"
        const val KEY_PIN_SALT = "parent_pin_salt"
        const val KEY_PIN_HASH = "parent_pin_hash"
    }
}
