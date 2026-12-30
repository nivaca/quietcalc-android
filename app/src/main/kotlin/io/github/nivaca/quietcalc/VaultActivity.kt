// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La bóveda: la lista de las apps ocultas. Tocar una la muestra y
 * la abre, sin cerrar las que ya lo estén; mantenerla pulsada la saca de la bóveda o la desinstala. El
 * menú añade apps, cierra la bóveda, las muestra todas para actualizarlas,
 * cambia el PIN o el código de
 * recuperación, o renuncia a ser propietaria del dispositivo.
 * Se cierra sola en cuanto deja de verse, así que para volver hace falta el PIN.
 * Abierta con el PIN señuelo, se ve vacía; su menú es el mismo, pero cada
 * opción solo finge: nada cambia la bóveda de verdad, sus PIN ni sus ajustes.
 */
package io.github.nivaca.quietcalc

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast

class VaultActivity : Activity() {

    // En Android 12, el idioma elegido en el menú; después lo pone el sistema
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(Language.wrap(newBase))

    companion object {
        /** Set when the vault was opened with the recovery code, not the PIN. */
        const val EXTRA_RECOVERED = "recovered"
        /** Set when the vault was opened with the decoy PIN: it shows nothing. */
        const val EXTRA_DECOY = "decoy"
    }

    // Opened with the decoy PIN: an empty vault, whose menu only pretends
    private val decoy by lazy { intent.getBooleanExtra(EXTRA_DECOY, false) }

    // La bóveda de verdad o, con el señuelo, una vacía que no toca nada: toda
    // esta pantalla pasa por aquí
    private val vault by lazy { Vault.of(this, decoy) }

    private fun entries() = vault.entries()

    private lateinit var list: ListView
    private lateinit var message: TextView
    private lateinit var menuButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Only right after the PIN (or when Android recreates it, after a rotation)
        if (savedInstanceState == null && !MainActivity.unlocked) {
            finish()
            return
        }
        MainActivity.unlocked = false
        // Sin capturas de pantalla, y en blanco entre las apps recientes
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            padForSystemBars(dp(16))
        }
        // The title, with the menu button (⋮) at its end
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        header.addView(
            titleView(getString(R.string.vault_title)),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        menuButton = Button(this, null, android.R.attr.borderlessButtonStyle).apply {
            text = "⋮"
            textSize = 22f
            setOnClickListener { showMenu(it) }
        }
        header.addView(menuButton)
        message = TextView(this).apply {
            setPadding(0, 0, 0, dp(12))
            textSize = 15f
            setTextIsSelectable(true)
        }
        list = ListView(this)
        root.addView(header)
        root.addView(message)
        root.addView(list, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)

        list.setOnItemClickListener { _, _, position, _ -> open(entries()[position]) }
        list.setOnItemLongClickListener { _, _, position, _ ->
            entryActions(entries()[position])
            true
        }

        // The service's notification (Tap to lock) needs this from Android 13 on
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        refresh()
        when {
            // El señuelo no pregunta nada
            decoy -> {}
            // Opened with the recovery code: a new PIN, now
            savedInstanceState == null && intent.getBooleanExtra(EXTRA_RECOVERED, false) ->
                AlertDialog.Builder(this)
                    .setMessage(R.string.recovered_text)
                    .setPositiveButton(R.string.vault_change_pin) { _, _ ->
                        startActivity(Intent(this, SetupActivity::class.java))
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .showSecure()
            // De la 1.1 o antes: aún no hay código, se ofrece uno
            savedInstanceState == null && !Recovery.isSet(this) ->
                AlertDialog.Builder(this)
                    .setMessage(R.string.recovery_offer)
                    .setPositiveButton(R.string.yes) { _, _ -> newRecoveryCode() }
                    .setNegativeButton(R.string.no, null)
                    .showSecure()
        }
    }

    // UninstallReceiver avisa cuando cambia la lista
    private val changed = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh()
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(changed, IntentFilter(UninstallReceiver.ACTION_CHANGED), Context.RECEIVER_NOT_EXPORTED)
    }

    // Al salir de la vista, la bóveda se cierra: volver exige el PIN otra vez
    override fun onStop() {
        unregisterReceiver(changed)
        super.onStop()
        if (!isChangingConfigurations) finish()
    }

    private fun refresh() {
        val entries = entries()
        message.text = when {
            !Owner.isOwner(this) -> getString(R.string.vault_not_owner, Owner.adbCommand(this))
            entries.isEmpty() -> getString(R.string.vault_empty)
            else -> getString(R.string.vault_hint)
        }
        list.adapter = AppAdapter(entries.map { it.pkg to it.label })
    }

    // ----- Menu -----

    // Sin ser propietaria, solo se puede cambiar el PIN
    private fun showMenu(anchor: View) {
        val owner = Owner.isOwner(this)
        val popup = PopupMenu(this, anchor)
        popup.menu.add(0, 1, 0, R.string.vault_add).isEnabled = owner
        popup.menu.add(0, 2, 1, R.string.vault_lock).isEnabled = owner
        popup.menu.add(0, 8, 2, R.string.vault_update).isEnabled = owner && entries().isNotEmpty()
        popup.menu.add(0, 3, 2, R.string.vault_change_pin)
        popup.menu.add(0, 5, 3, R.string.vault_fingerprint).apply {
            isCheckable = true
            isChecked = Fingerprint.isOn(this@VaultActivity)
        }
        popup.menu.add(0, 7, 4, R.string.vault_timer).isEnabled = owner
        popup.menu.add(0, 6, 5, R.string.vault_recovery)
        popup.menu.add(0, 9, 5, R.string.vault_decoy)
        popup.menu.add(0, 4, 6, R.string.vault_release).isEnabled = owner
        popup.menu.add(0, 10, 7, R.string.help_title)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> chooseApp()
                2 -> lockNow()
                3 -> startActivity(Intent(this, SetupActivity::class.java).putExtra(SetupActivity.EXTRA_PRETEND, decoy))
                4 -> confirmRelease()
                5 -> toggleFingerprint()
                6 -> confirmRecoveryCode()
                7 -> chooseTimer()
                8 -> confirmShowAll()
                9 -> decoyPin()
                // La ayuda es la misma en la bóveda del señuelo
                10 -> showLongText(R.string.help_title, R.string.help_text, R.string.close)
            }
            true
        }
        popup.show()
    }

    // ----- Actions -----

    // Encenderla pide la huella una vez, para saber que funciona; apagarla, no.
    private fun toggleFingerprint() {
        // In the decoy, the same answers, but nothing is saved
        if (decoy) {
            when {
                Fingerprint.isOn(this) -> Toast.makeText(this, R.string.fingerprint_off, Toast.LENGTH_SHORT).show()
                !Fingerprint.enrolled(this) ->
                    Toast.makeText(this, R.string.fingerprint_none, Toast.LENGTH_LONG).show()
                else -> Fingerprint.ask(this) { given ->
                    if (given) Toast.makeText(this, R.string.fingerprint_on, Toast.LENGTH_SHORT).show()
                }
            }
            return
        }
        when {
            Fingerprint.isOn(this) -> {
                Fingerprint.set(this, false)
                Toast.makeText(this, R.string.fingerprint_off, Toast.LENGTH_SHORT).show()
            }
            !Fingerprint.enrolled(this) ->
                Toast.makeText(this, R.string.fingerprint_none, Toast.LENGTH_LONG).show()
            else -> Fingerprint.ask(this) { given ->
                if (given) {
                    Fingerprint.set(this, true)
                    Toast.makeText(this, R.string.fingerprint_on, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Cuándo se cierra la bóveda: con la pantalla, tras unos minutos o solo a mano.
    private fun chooseTimer() {
        val choices = VaultService.TIMER_CHOICES
        val names = choices.map {
            when (it) {
                Session.SCREEN_OFF -> getString(R.string.timer_screen)
                Session.BY_HAND -> getString(R.string.timer_by_hand)
                else -> resources.getQuantityString(R.plurals.timer_minutes, it, it)
            }
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.vault_timer)
            .setSingleChoiceItems(names, choices.indexOf(VaultService.timerMinutes(this))) { dialog, which ->
                // Counts from the next app opened; the decoy keeps nothing
                if (!decoy) VaultService.setTimerMinutes(this, choices[which])
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .showSecure()
    }

    // A new code makes the old one useless: ask first, if there is one.
    private fun confirmRecoveryCode() {
        if (!Recovery.isSet(this)) { newRecoveryCode(); return }
        AlertDialog.Builder(this)
            .setMessage(R.string.recovery_new_confirm)
            .setPositiveButton(R.string.recovery_new) { _, _ -> newRecoveryCode() }
            .setNegativeButton(R.string.cancel, null)
            .showSecure()
    }

    // PBKDF2 tarda: el código se hace fuera del hilo de la ventana.
    private fun newRecoveryCode() {
        // El señuelo enseña un código al azar que no se guarda: el de verdad sigue
        if (decoy) { showRecoveryCode(Recovery.random()); return }
        Thread {
            val new = Recovery.create()
            // Si ya se salió, no se muestra ni se guarda: vale el de antes
            runOnUiThread { if (!isFinishing && !isDestroyed) showAndKeep(new) }
        }.start()
    }

    private fun open(entry: VaultCore.Entry) {
        val intent = Vault.open(this, entry.pkg)
        if (intent == null) {
            Toast.makeText(this, getString(R.string.open_failed, entry.label), Toast.LENGTH_LONG).show()
            return
        }
        // El servicio la volverá a ocultar cuando toque (Session)
        VaultService.start(this)
        startActivity(intent)
        finish()
    }

    // Sin señuelo, se elige uno; con él, se cambia o se quita.
    private fun decoyPin() {
        val choose = Intent(this, SetupActivity::class.java)
            .putExtra(SetupActivity.EXTRA_DECOY, true)
            .putExtra(SetupActivity.EXTRA_PRETEND, decoy)
        // Desde el señuelo, como si aún no hubiera ninguno
        if (decoy || !Pin.isSet(this, decoy = true)) { startActivity(choose); return }
        AlertDialog.Builder(this)
            .setTitle(R.string.decoy_title)
            .setMessage(R.string.decoy_set_text)
            .setPositiveButton(R.string.decoy_change) { _, _ -> startActivity(choose) }
            .setNeutralButton(R.string.decoy_remove) { _, _ ->
                Pin.removeDecoy(this)
                Toast.makeText(this, R.string.decoy_removed, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .showSecure()
    }

    // Todas a la vista hasta que se apague la pantalla, para que la tienda las actualice.
    private fun confirmShowAll() {
        AlertDialog.Builder(this)
            .setTitle(R.string.vault_update)
            .setMessage(R.string.update_text)
            .setPositiveButton(R.string.update_show) { _, _ ->
                val failed = vault.showAll()
                VaultService.start(this, updating = true)
                val text = if (failed == 0) getString(R.string.update_shown)
                else getString(R.string.update_failed, failed)
                Toast.makeText(this, text, Toast.LENGTH_LONG).show()
                // The vault itself closes: the store comes next
                finish()
            }
            .setNegativeButton(R.string.cancel, null)
            .showSecure()
    }

    private fun lockNow() {
        val failed = vault.lockAll()
        VaultService.lock(this)
        val text = if (failed == 0) getString(R.string.locked) else getString(R.string.lock_failed, failed)
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    private fun chooseApp() {
        val candidates = candidates()
        if (candidates.isEmpty()) {
            Toast.makeText(this, R.string.add_none, Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.add_title)
            .setAdapter(AppAdapter(candidates)) { _, which ->
                val (pkg, label) = candidates[which]
                confirmAdd(pkg, label)
            }
            .setNegativeButton(R.string.cancel, null)
            .showSecure()
    }

    // Launcher apps that may be hidden: not this one, not the launcher, not Settings.
    private fun candidates(): List<Pair<String, String>> {
        val pm = packageManager
        val home = pm.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY
        )?.activityInfo?.packageName
        val excluded = setOf(packageName, home, "com.android.settings")
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .distinctBy { it.first }
            .filter { it.first !in excluded && !vault.contains(it.first) }
            .sortedBy { it.second.lowercase() }
    }

    private fun confirmAdd(pkg: String, label: String) {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.add_confirm, label))
            .setPositiveButton(R.string.hide) { _, _ ->
                // El señuelo no oculta nada: dice que no pudo
                if (!vault.add(pkg, label)) {
                    Toast.makeText(this, getString(R.string.add_failed, label), Toast.LENGTH_LONG).show()
                }
                refresh()
            }
            .setNegativeButton(R.string.cancel, null)
            .showSecure()
    }

    // Mantener pulsada una app: sacarla de la bóveda o desinstalarla.
    private fun entryActions(entry: VaultCore.Entry) {
        AlertDialog.Builder(this)
            .setTitle(entry.label)
            .setMessage(R.string.entry_actions)
            .setPositiveButton(R.string.remove) { _, _ ->
                vault.remove(entry.pkg)
                refresh()
            }
            .setNeutralButton(R.string.uninstall) { _, _ -> confirmUninstall(entry) }
            .setNegativeButton(R.string.cancel, null)
            .showSecure()
    }

    // Deleting the data cannot be undone: ask once more.
    private fun confirmUninstall(entry: VaultCore.Entry) {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.uninstall_confirm, entry.label))
            .setPositiveButton(R.string.uninstall) { _, _ -> Vault.uninstall(this, entry.pkg) }
            .setNegativeButton(R.string.cancel, null)
            .showSecure()
    }

    private fun confirmRelease() {
        AlertDialog.Builder(this)
            .setMessage(R.string.release_text)
            .setPositiveButton(R.string.vault_release) { _, _ ->
                // The decoy must not show the hidden apps: it says it failed
                if (decoy) {
                    Toast.makeText(this, R.string.release_failed, Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                // Primero se muestran las apps: sin propietaria ya no se podría
                val left = vault.releaseAll()
                if (left > 0) {
                    // Una quedó oculta: se sigue siendo propietaria, para poder mostrarla
                    Toast.makeText(this, getString(R.string.release_left, left), Toast.LENGTH_LONG).show()
                    refresh()
                    return@setPositiveButton
                }
                VaultService.lock(this)
                Owner.release(this)
                Toast.makeText(this, R.string.release_done, Toast.LENGTH_LONG).show()
                refresh()
            }
            .setNegativeButton(R.string.cancel, null)
            .showSecure()
    }

    // ----- One row per app: its icon and its name -----

    private inner class AppAdapter(val apps: List<Pair<String, String>>) : BaseAdapter() {
        override fun getCount() = apps.size
        override fun getItem(position: Int) = apps[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val (pkg, label) = apps[position]
            val row = (convertView as? TextView) ?: TextView(this@VaultActivity).apply {
                textSize = 17f
                compoundDrawablePadding = dp(16)
                setPadding(0, dp(10), 0, dp(10))
            }
            row.text = label
            val icon = icon(pkg)
            val size = dp(40)
            icon?.setBounds(0, 0, size, size)
            row.setCompoundDrawablesRelative(icon, null, null, null)
            return row
        }
    }

    // A hidden app counts as not installed: its icon is found among the "uninstalled" ones.
    private fun icon(pkg: String): Drawable? = try {
        val info = packageManager.getApplicationInfo(pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES)
        packageManager.getApplicationIcon(info)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}
