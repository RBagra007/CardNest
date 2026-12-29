package com.cardnest.vault.tile

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.cardnest.vault.MainActivity
import com.cardnest.vault.ui.navigation.CardNestRoutes

/**
 * Android Quick Settings Tile that opens CardNest directly to the encrypted vault
 * (respecting biometric lock). Zero internet, zero sensitive data exposed on tile.
 */
class CardNestTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            label = "CardNest"
            contentDescription = "Open CardNest Vault"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(CardNestRoutes.EXTRA_SHORTCUT_ACTION, CardNestRoutes.SHORTCUT_UPCOMING_BILLS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                901,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
