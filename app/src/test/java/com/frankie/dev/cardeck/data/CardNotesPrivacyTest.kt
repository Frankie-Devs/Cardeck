// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardNotesPrivacyTest {

    @Test
    fun `notas bloqueadas se excluyen al compartir pero si entran en la busqueda local`() {
        val publicNote = CardNote(
            id = "n1",
            content = "Descuento corporativo 10%",
            isLocked = false
        )
        val privateNote = CardNote(
            id = "n2",
            content = "Clave interna secreta 9988",
            isLocked = true
        )

        val card = BusinessCardEntity(
            id = 7L,
            groupId = 1L,
            fullName = "Optica JL"
        ).withUpdatedNotes(listOf(publicNote, privateNote))

        assertEquals(2, card.noteItems.size)
        assertEquals(1, card.shareableNoteItems.size)
        assertEquals("Descuento corporativo 10%", card.shareableNoteItems.first().content)
        assertEquals("Descuento corporativo 10%", card.shareableNotesText)

        // Texto plano para compartir excluye notas bloqueadas
        val plain = card.toPlainContactText()
        assertTrue(plain.contains("Descuento corporativo 10%"))
        assertFalse(plain.contains("Clave interna secreta 9988"))

        // Busqueda local incluye tanto notas publicas como bloqueadas
        val searchText = card.allNotesSearchText.lowercase()
        assertTrue(searchText.contains("descuento corporativo"))
        assertTrue(searchText.contains("clave interna secreta"))
    }

    @Test
    fun `compatibilidad con campo legacy notes cuando notesJson esta vacio`() {
        val legacyCard = BusinessCardEntity(
            id = 3L,
            groupId = 1L,
            fullName = "Contacto Antiguo",
            notes = "Llamar solo en las mañanas",
            notesJson = "[]"
        )

        assertEquals(1, legacyCard.noteItems.size)
        assertFalse(legacyCard.noteItems.first().isLocked)
        assertEquals("Llamar solo en las mañanas", legacyCard.shareableNotesText)
        assertTrue(legacyCard.allNotesSearchText.contains("mañanas"))
    }

    @Test
    fun `al actualizar tarjeta compartida se conservan las notas bloqueadas locales`() {
        val localNotes = listOf(
            CardNote(id = "loc1", content = "Nota privada bloqueada", isLocked = true),
            CardNote(id = "loc2", content = "Horario de atencion 9am", isLocked = false)
        )
        val incomingFromPeer = CardShareManager.resolveIncomingSharedNotes(
            noteItems = listOf(
                CardNote(id = "rem1", content = "Horario de atencion 9am", isLocked = false),
                CardNote(id = "rem2", content = "Nueva sucursal en Miraflores", isLocked = false),
                CardNote(id = "rem3", content = "No deberia entrar si vino bloqueada", isLocked = true)
            ),
            legacyNotes = ""
        )

        assertEquals(2, incomingFromPeer.size)
        assertFalse(incomingFromPeer.any { it.content.contains("No deberia entrar") })

        val merged = CardShareManager.mergeLocalAndIncomingNotes(localNotes, incomingFromPeer)
        assertEquals(3, merged.size)
        assertTrue(merged.any { it.content == "Nota privada bloqueada" && it.isLocked })
        assertTrue(merged.any { it.content == "Horario de atencion 9am" })
        assertTrue(merged.any { it.content == "Nueva sucursal en Miraflores" && !it.isLocked })
    }
}
