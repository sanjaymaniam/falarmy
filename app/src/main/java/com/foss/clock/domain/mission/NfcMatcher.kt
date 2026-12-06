package com.foss.clock.domain.mission

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.nfc.NfcAdapter

/**
 * Hardware UID matcher and Reader Mode helper for physical NFC tags.
 */
object NfcMatcher {

    const val READER_FLAGS =
        NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V or
            NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS

    fun bytesToHex(bytes: ByteArray): String =
        bytes.joinToString(separator = "") { byte -> "%02X".format(byte) }

    fun matches(uidHex: String, config: MissionConfig.Nfc): Boolean {
        val normalized = uidHex.uppercase()
        return config.allowedTagUids.any { it.uppercase() == normalized }
    }

    fun isNfcAvailable(context: Context): Boolean =
        NfcAdapter.getDefaultAdapter(context) != null

    fun enableReaderMode(activity: Activity, onTagScanned: (String) -> Unit): Boolean {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return false
        adapter.enableReaderMode(
            activity,
            { tag ->
                val uid = bytesToHex(tag.id)
                activity.runOnUiThread { onTagScanned(uid) }
            },
            READER_FLAGS,
            null
        )
        return true
    }

    fun disableReaderMode(activity: Activity) {
        NfcAdapter.getDefaultAdapter(activity)?.disableReaderMode(activity)
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
