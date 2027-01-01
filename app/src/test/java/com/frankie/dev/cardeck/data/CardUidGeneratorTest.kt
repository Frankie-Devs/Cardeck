// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardUidGeneratorTest {

    @Test
    fun `dos primeros telefonos generan el mismo ID sin importar orden ni prefijo +51`() {
        val uidA = CardUidGenerator.generate(listOf("+51 980 528 726", "960-779-360", "958 498 109"))
        val uidB = CardUidGenerator.generate(listOf("960 779 360", "980-528-726"))

        assertTrue(uidA.startsWith("CD-P2-"))
        assertEquals(uidA, uidB)
    }

    @Test
    fun `un solo telefono genera ID determinista CD-P1`() {
        val uidA = CardUidGenerator.generate(listOf("+51 958-498-109"))
        val uidB = CardUidGenerator.generate(listOf("958 498 109"))

        assertTrue(uidA.startsWith("CD-P1-"))
        assertEquals(uidA, uidB)
    }

    @Test
    fun `sin telefonos conserva ID aleatorio existente`() {
        val generated = CardUidGenerator.generate(emptyList())
        assertTrue(generated.startsWith("CD-R-"))

        val preserved = CardUidGenerator.generate(emptyList(), existingUid = generated)
        assertEquals(generated, preserved)
    }

    @Test
    fun `detecta coincidencia por ID exacto, por 2 telefonos y puente 1 a 2 telefonos`() {
        val cardTwoPhones = BusinessCardEntity(
            id = 1L,
            cardUid = CardUidGenerator.generate(listOf("980528726", "960779360")),
            groupId = 1L,
            fullName = "Patricia Izaguirre",
            phonesJson = BusinessCardEntity.encodeStringList(listOf("980 528 726", "960 779 360"))
        )
        val cardNoPhones = BusinessCardEntity(
            id = 2L,
            cardUid = "CD-R-ABCDEF123456",
            groupId = 1L,
            fullName = "Tarjeta Sin Telefono"
        )
        val existing = listOf(cardTwoPhones, cardNoPhones)

        // Coincidencia por mismos 2 teléfonos (aunque el archivo entrante no traiga cardUid)
        val matchByPhones = CardUidGenerator.findMatchingCard(
            incomingUid = "",
            incomingPhones = listOf("+51 960779360", "980-528-726"),
            existingCards = existing
        )
        assertNotNull(matchByPhones)
        assertEquals(1L, matchByPhones?.id)

        // Coincidencia puente cuando el entrante tiene solo 1 teléfono y la local tiene 2
        val matchSingleToDouble = CardUidGenerator.findMatchingCard(
            incomingUid = CardUidGenerator.generate(listOf("980528726")),
            incomingPhones = listOf("980 528 726"),
            existingCards = existing
        )
        assertNotNull(matchSingleToDouble)
        assertEquals(1L, matchSingleToDouble?.id)

        // Coincidencia por ID aleatorio persistente sin teléfonos
        val matchRandom = CardUidGenerator.findMatchingCard(
            incomingUid = "CD-R-ABCDEF123456",
            incomingPhones = emptyList(),
            existingCards = existing
        )
        assertNotNull(matchRandom)
        assertEquals(2L, matchRandom?.id)

        // Sin coincidencia para otro número
        val noMatch = CardUidGenerator.findMatchingCard(
            incomingUid = CardUidGenerator.generate(listOf("999111222")),
            incomingPhones = listOf("999 111 222"),
            existingCards = existing
        )
        assertNull(noMatch)
    }
}
