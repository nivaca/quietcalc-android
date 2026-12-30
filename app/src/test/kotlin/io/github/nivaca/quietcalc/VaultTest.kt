// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas de las reglas de la bóveda, con un teléfono de mentira: guarda la
 * lista en memoria y oculta las apps en un conjunto. Puede negarse a ocultar
 * alguna, como Android cuando la app no se deja (o no existe).
 */
package io.github.nivaca.quietcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VaultTest {
    /** A phone in memory. Apps in REFUSED cannot be hidden. */
    private class FakeBackend(val refused: Set<String> = emptySet()) : Backend {
        var apps: Map<String, String> = emptyMap()
        val hidden = mutableSetOf<String>()
        // What the vault stored at the moment each app was hidden
        val storedWhenHidden = mutableMapOf<String, Boolean>()

        override fun load() = apps
        // No space left: the list changes in memory, but not on the disk
        var full = false
        // Las que no se dejan mostrar, y las desinstaladas por fuera
        val stuck = mutableSetOf<String>()
        val gone = mutableSetOf<String>()
        override fun store(apps: Map<String, String>): Boolean { this.apps = apps; return !full }
        override fun setHidden(pkg: String, hidden: Boolean) {
            if (hidden) storedWhenHidden[pkg] = pkg in apps
            if (pkg in refused) return
            if (hidden) this.hidden += pkg else if (pkg !in stuck) this.hidden -= pkg
        }
        override fun isHidden(pkg: String) = pkg in hidden || pkg in gone
        override fun isInstalled(pkg: String) = pkg !in gone
    }

    @Test
    fun addHidesAndKeeps() {
        val phone = FakeBackend()
        val vault = VaultCore(phone)
        assertTrue(vault.add("com.bank", "Bank"))
        assertTrue(phone.isHidden("com.bank"))
        assertTrue(vault.contains("com.bank"))
        assertEquals("Bank", vault.label("com.bank"))
        // Se anotó antes de ocultarla
        assertEquals(true, phone.storedWhenHidden["com.bank"])
    }

    @Test
    fun addRefusedIsForgotten() {
        val phone = FakeBackend(refused = setOf("com.stubborn"))
        val vault = VaultCore(phone)
        assertFalse(vault.add("com.stubborn", "Stubborn"))
        assertFalse(vault.contains("com.stubborn"))
        assertTrue(vault.entries().isEmpty())
    }

    @Test
    fun entriesByName() {
        val vault = VaultCore(FakeBackend())
        vault.add("c", "zeta")
        vault.add("a", "Alfa")
        vault.add("b", "beta")
        // Sorted by label, whatever the case
        assertEquals(listOf("Alfa", "beta", "zeta"), vault.entries().map { it.label })
    }

    @Test
    fun removeShowsAndForgets() {
        val phone = FakeBackend()
        val vault = VaultCore(phone)
        vault.add("com.chat", "Chat")
        vault.remove("com.chat")
        assertFalse(phone.isHidden("com.chat"))
        assertFalse(vault.contains("com.chat"))
        // Sin nombre guardado, el paquete mismo
        assertEquals("com.chat", vault.label("com.chat"))
    }

    @Test
    fun showOneLeavesTheOthersOpen() {
        val phone = FakeBackend()
        val vault = VaultCore(phone)
        vault.add("a", "A"); vault.add("b", "B"); vault.add("c", "C")
        assertTrue(vault.show("b"))
        assertEquals(setOf("a", "c"), phone.hidden)
        // Another one: the first stays open, and both close together
        assertTrue(vault.show("c"))
        assertEquals(setOf("a"), phone.hidden)
        assertEquals(0, vault.lockAll())
        assertEquals(setOf("a", "b", "c"), phone.hidden)
    }

    @Test
    fun lockAllCountsFailures() {
        val phone = FakeBackend()
        val vault = VaultCore(phone)
        vault.add("a", "A"); vault.add("b", "B")
        vault.show("a")
        assertEquals(0, vault.lockAll())
        assertEquals(setOf("a", "b"), phone.hidden)
        // Una app que ya no se deja ocultar cuenta como fallo
        val stubborn = FakeBackend(refused = setOf("b"))
        stubborn.apps = mapOf("a" to "A", "b" to "B")
        assertEquals(1, VaultCore(stubborn).lockAll())
    }

    @Test
    fun showAllKeepsTheList() {
        val phone = FakeBackend()
        val vault = VaultCore(phone)
        vault.add("a", "A"); vault.add("b", "B")
        assertEquals(0, vault.showAll())
        assertTrue(phone.hidden.isEmpty())
        // Siguen en la bóveda, para ocultarlas de nuevo al cerrar
        assertEquals(listOf("A", "B"), vault.entries().map { it.label })
        assertEquals(0, vault.lockAll())
        assertEquals(setOf("a", "b"), phone.hidden)
    }

    @Test
    fun anAppThatCannotBeNotedIsNotHidden() {
        val phone = FakeBackend()
        phone.full = true
        assertFalse(VaultCore(phone).add("com.bank", "Bank"))
        // Ni se ocultó ni quedó en la lista
        assertTrue(phone.storedWhenHidden.isEmpty())
        assertTrue(phone.hidden.isEmpty())
        assertTrue(phone.apps.isEmpty())
    }

    @Test
    fun releaseAllKeepsWhatIsStillHidden() {
        val phone = FakeBackend()
        val vault = VaultCore(phone)
        vault.add("a", "A"); vault.add("b", "B"); vault.add("c", "C")
        phone.stuck += "b"
        // Una desinstalada por fuera no impide dejar de ser propietaria
        phone.gone += "c"
        assertEquals(1, vault.releaseAll())
        assertEquals(listOf("B"), vault.entries().map { it.label })
    }

    @Test
    fun theDecoyVaultIsEmptyAndDoesNothing() {
        val decoy = VaultCore(DecoyBackend)
        // Añadir dice que no se pudo, y nada queda en la lista
        assertFalse(decoy.add("com.bank", "Bank"))
        assertTrue(decoy.entries().isEmpty())
        assertFalse(decoy.contains("com.bank"))
        // Nothing to show or to hide, and so nothing that fails
        assertEquals(0, decoy.showAll())
        assertEquals(0, decoy.lockAll())
    }

    @Test
    fun theVaultScreenUsesOneVault() {
        // La pantalla no llama a la bóveda de verdad si no es tocando una app de su lista
        val screen = File("src/main/kotlin/io/github/nivaca/quietcalc/VaultActivity.kt").readText()
        val calls = Regex("""\bVault\.(\w+)\(""").findAll(screen).map { it.groupValues[1] }.toSet()
        assertEquals(setOf("of", "open", "uninstall"), calls)
    }

    @Test
    fun releaseAllShowsEverything() {
        val phone = FakeBackend()
        val vault = VaultCore(phone)
        vault.add("a", "A"); vault.add("b", "B")
        assertEquals(0, vault.releaseAll())
        assertTrue(phone.hidden.isEmpty())
        assertTrue(vault.entries().isEmpty())
        assertNull(phone.apps["a"])
    }
}
