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

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.Scope
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport
import com.google.api.client.http.HttpRequestInitializer
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * Cartridge (spec 0015): a conexão com o Google Drive.
 *
 * Usa o `AuthorizationClient` dos serviços do Google, que pede só a permissão `drive.file` (o app vê
 * apenas as pastas e arquivos que ele mesmo criou no Drive), no lugar do `GoogleSignIn` do Lemuroid, que o Google descontinuou.
 * O app é reconhecido pelo pacote e pela assinatura (clientes Android do projeto "Cartridge" no
 * Google Cloud, ver `docs/referencias/google-drive.md`): não há chave nem senha no código.
 */
object CartridgeDrive {
    /** Avisa o app (processo principal) para enviar os saves: ao sair do jogo, ao ir para o fundo. */
    const val ACTION_SYNC = "com.soujoaomoraes.cartridge.DRIVE_SYNC"

    /** Avisa o app que a conta acabou de ser ligada: liga as opções e faz a primeira sincronização. */
    const val ACTION_CONNECTED = "com.soujoaomoraes.cartridge.DRIVE_CONNECTED"

    private const val KEY_CONNECTED = "cartridge_drive_connected"
    private const val KEY_EMAIL = "cartridge_drive_email"

    // Lembra com que permissão a conta foi ligada: se ela mudar (a 1ª versão de teste usava a pasta
    // escondida, `drive.appdata`), a pessoa liga de novo em vez de o envio falhar calado.
    private const val KEY_SCOPE = "cartridge_drive_scope"

    // Criado só quando usado: assim o objeto carrega nos testes de JVM, sem o Play Services.
    private val scope by lazy { Scope(DriveScopes.DRIVE_FILE) }

    fun request(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(listOf(scope))
            .build()

    fun hasPlayServices(context: Context): Boolean =
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

    fun isConnected(context: Context): Boolean =
        prefs(context).getBoolean(KEY_CONNECTED, false) &&
            prefs(context).getString(KEY_SCOPE, null) == DriveScopes.DRIVE_FILE

    fun email(context: Context): String? = prefs(context).getString(KEY_EMAIL, null)

    fun markConnected(
        context: Context,
        email: String?,
    ) {
        val prefs = prefs(context)
        // Conta nova (ou desconhecida) conta como primeira sincronização: o que já está no Drive vence.
        // A mesma conta de antes (desligou e ligou de novo) segue a regra normal: o mais recente vence,
        // para não trocar o save novo do celular pelo antigo do Drive.
        val restart =
            isNewAccount(prefs.getString(KEY_EMAIL, null), email) ||
                prefs.getString(KEY_SCOPE, null) != DriveScopes.DRIVE_FILE
        val editor =
            prefs.edit()
                .putBoolean(KEY_CONNECTED, true)
                .putString(KEY_EMAIL, email)
                .putString(KEY_SCOPE, DriveScopes.DRIVE_FILE)
        if (restart) editor.remove(lastSyncKey(context))
        editor.apply()
    }

    /** Desliga. Guarda a conta e a última sincronização: ligar de novo a mesma conta não recomeça do zero. */
    fun disconnect(context: Context) {
        prefs(context).edit().remove(KEY_CONNECTED).apply()
    }

    /** Se a conta que acabou de ligar não é a mesma de antes (sem e-mail, não dá para saber: conta como nova). */
    fun isNewAccount(
        previousEmail: String?,
        newEmail: String?,
    ): Boolean = previousEmail == null || newEmail == null || !previousEmail.equals(newEmail, ignoreCase = true)

    private fun lastSyncKey(context: Context) = context.getString(com.swordfish.lemuroid.lib.R.string.pref_key_last_save_sync)

    /** Manda um dos avisos acima ao processo principal (funciona também do processo do jogo). */
    fun notifyApp(
        context: Context,
        action: String,
    ) {
        context.sendBroadcast(Intent(action).setPackage(context.packageName))
    }

    /**
     * O cliente do Drive, ou null se a conta não está ligada, se a permissão foi retirada (aí só a
     * pessoa pode ligar de novo, pelas Configurações) ou se os serviços do Google não respondem.
     */
    suspend fun create(context: Context): Drive? {
        if (!isConnected(context)) return null
        val token =
            runCatching {
                val result = Identity.getAuthorizationClient(context.applicationContext).authorize(request()).await()
                if (result.hasResolution()) null else result.accessToken
            }.onFailure { Timber.e(it, "Cartridge: Google Drive sem autorização") }
                .getOrNull() ?: return null

        return build(token)
    }

    /**
     * O e-mail da conta, perguntado ao próprio Drive: com só a permissão `drive.file` o Google
     * costuma não mandar o e-mail junto do login. Serve para reconhecer a mesma conta ao religar.
     */
    suspend fun fetchEmail(token: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                build(token).about().get().setFields("user(emailAddress)").execute().user?.emailAddress
            }.onFailure { Timber.e(it, "Cartridge: não leu o e-mail da conta do Drive") }
                .getOrNull()
        }

    private fun build(token: String): Drive {
        val initializer =
            HttpRequestInitializer { request ->
                request.headers.authorization = "Bearer $token"
                request.connectTimeout = 20_000
                request.readTimeout = 60_000
            }
        return Drive
            .Builder(GoogleNetHttpTransport.newTrustedTransport(), GsonFactory.getDefaultInstance(), initializer)
            .setApplicationName("Cartridge")
            .build()
    }

    private fun prefs(context: Context) = SharedPreferencesHelper.getSharedPreferences(context.applicationContext)
}
