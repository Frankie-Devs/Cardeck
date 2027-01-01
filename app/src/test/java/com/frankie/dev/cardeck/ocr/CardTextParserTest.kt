// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardTextParserTest {

    @Test
    fun `detecta cuenta bancaria de 14 digitos y CCI de 20 digitos sin confundirlos con telefono`() {
        val backOcr = """
            ACEROS INOXIDABLES G&L
            992 692 458
            ELABORACIÓN DE EQUIPOS GASTRONÓMICOS EN GENERAL
            >BCP> 19138662923056 CCI: 00219113866292305658
        """.trimIndent()

        val parsed = CardTextParser.parse("", backOcr)

        assertEquals(listOf("992 692 458"), parsed.phones)
        assertEquals(listOf("19138662923056"), parsed.bankAccounts)
        assertEquals(listOf("00219113866292305658"), parsed.interbankAccounts)
        assertFalse(parsed.phones.any { it.contains("19138662923056") })
    }

    @Test
    fun `detecta cuenta bancaria de 14 digitos y CCI de 20 digitos aun sin etiquetas`() {
        val ocr = """
            Juan Perez
            987 654 321
            19138662923056
            00219113866292305658
        """.trimIndent()

        val parsed = CardTextParser.parse(ocr, "")

        assertEquals(listOf("987 654 321"), parsed.phones)
        assertEquals(listOf("19138662923056"), parsed.bankAccounts)
        assertEquals(listOf("00219113866292305658"), parsed.interbankAccounts)
    }

    @Test
    fun `detecta cuentas con guiones y cuentas etiquetadas de otros bancos`() {
        val ocr = """
            BCP: 191-38662923-0-56
            CCI: 002-191-138662923056-58
            BBVA 0011-0123-0200123456
            Scotiabank: 000-1234567
            RUC: 20512345678
        """.trimIndent()

        val parsed = CardTextParser.parse(ocr, "")

        assertTrue(parsed.phones.isEmpty())
        assertEquals(listOf("19138662923056", "001101230200123456", "0001234567"), parsed.bankAccounts)
        assertEquals(listOf("00219113866292305658"), parsed.interbankAccounts)
    }

    @Test
    fun `no fusiona dos telefonos en la misma linea como cuenta bancaria`() {
        val ocr = """
            Patricia Izaguirre
            980 528 726 960 779 360
        """.trimIndent()

        val parsed = CardTextParser.parse(ocr, "")

        assertTrue(parsed.bankAccounts.isEmpty())
        assertTrue(parsed.interbankAccounts.isEmpty())
        assertEquals(2, parsed.phones.size)
    }
}
