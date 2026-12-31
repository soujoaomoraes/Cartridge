/*
 *     Copyright (C) 2026  Cartridge (soujoaomoraes)
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.swordfish.lemuroid.ext.feature.savesync

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.IntentSender
import android.os.Bundle
import android.widget.Toast
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.swordfish.lemuroid.ext.R
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber

/**
 * Cartridge (spec 0015): ligar e desligar o Google Drive (Configurações › Sincronização de saves).
 * Tela invisível: mostra só o seletor de conta do Google, ou a pergunta para desligar.
 */
class CartridgeDriveActivity : Activity() {
    private val scope = MainScope()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return

        when {
            !CartridgeDrive.hasPlayServices(this) -> finishWith(getString(R.string.cartridge_drive_missing_services))
            CartridgeDrive.isConnected(this) -> askToDisconnect()
            else -> connect()
        }
    }

    private fun connect() {
        Identity.getAuthorizationClient(this)
            .authorize(CartridgeDrive.request())
            .addOnSuccessListener { result ->
                val pending = result.pendingIntent
                if (result.hasResolution() && pending != null) {
                    try {
                        startIntentSenderForResult(pending.intentSender, REQUEST_AUTHORIZE, null, 0, 0, 0)
                    } catch (e: IntentSender.SendIntentException) {
                        fail(e)
                    }
                } else {
                    connected(result)
                }
            }.addOnFailureListener { fail(it) }
    }

    @Deprecated("Activity sem AndroidX: o resultado volta por aqui.")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_AUTHORIZE) return
        if (resultCode != RESULT_OK) {
            finishWith(getString(R.string.cartridge_drive_cancelled))
            return
        }
        runCatching { Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(data) }
            .onSuccess { connected(it) }
            .onFailure { fail(it) }
    }

    private fun connected(result: AuthorizationResult) {
        val token = result.accessToken
        if (token == null) {
            finishWith(getString(R.string.cartridge_drive_cancelled))
            return
        }
        scope.launch {
            val email =
                runCatching { result.toGoogleSignInAccount()?.email }.getOrNull()
                    ?: withTimeoutOrNull(EMAIL_TIMEOUT_MS) { CartridgeDrive.fetchEmail(token) }
            CartridgeDrive.markConnected(this@CartridgeDriveActivity, email)
            CartridgeDrive.notifyApp(this@CartridgeDriveActivity, CartridgeDrive.ACTION_CONNECTED)
            val message =
                if (email != null) {
                    getString(R.string.cartridge_drive_connected, email)
                } else {
                    getString(R.string.cartridge_drive_connected_no_email)
                }
            finishWith(message)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun askToDisconnect() {
        AlertDialog.Builder(this)
            .setTitle(R.string.cartridge_drive_disconnect_title)
            .setMessage(R.string.cartridge_drive_disconnect_message)
            .setPositiveButton(R.string.cartridge_drive_disconnect) { _, _ ->
                CartridgeDrive.disconnect(this)
                finishWith(getString(R.string.cartridge_drive_disconnected))
            }.setNegativeButton(android.R.string.cancel) { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun fail(error: Throwable) {
        Timber.e(error, "Cartridge: não conectou ao Google Drive")
        finishWith(getString(R.string.cartridge_drive_failed, error.message ?: error.javaClass.simpleName))
    }

    private fun finishWith(message: String) {
        Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
        finish()
    }

    companion object {
        private const val REQUEST_AUTHORIZE = 7015
        private const val EMAIL_TIMEOUT_MS = 5_000L
    }
}
