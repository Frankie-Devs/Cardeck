// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.transfer

import com.frankie.dev.cardeck.data.CardShareManager
import com.frankie.dev.cardeck.data.InspectedCardeckPackage
import com.frankie.dev.cardeck.data.SharedCardPayload
import com.frankie.dev.cardeck.data.SharedCollectionCard
import com.frankie.dev.cardeck.data.SharedCollectionPayload
import com.frankie.dev.cardeck.data.SharedGroupMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardTransferAndPackageTest {

    @Test
    fun `QR nearby codifica y detecta los 3 tipos card folder y deck`() {
        val cardUri = CardTransferProtocol.buildNearbyUri("AB12CD", CardTransferKind.CARD)
        val folderUri = CardTransferProtocol.buildNearbyUri("EF34GH", CardTransferKind.FOLDER)
        val deckUri = CardTransferProtocol.buildNearbyUri("JK56MN", CardTransferKind.DECK)

        val parsedCard = CardTransferProtocol.parse(cardUri) as CardTransferLink.Nearby
        val parsedFolder = CardTransferProtocol.parse(folderUri) as CardTransferLink.Nearby
        val parsedDeck = CardTransferProtocol.parse(deckUri) as CardTransferLink.Nearby

        assertEquals("AB12CD", parsedCard.sessionToken)
        assertEquals(CardTransferKind.CARD, parsedCard.kind)

        assertEquals("EF34GH", parsedFolder.sessionToken)
        assertEquals(CardTransferKind.FOLDER, parsedFolder.kind)

        assertEquals("JK56MN", parsedDeck.sessionToken)
        assertEquals(CardTransferKind.DECK, parsedDeck.kind)
    }

    @Test
    fun `QR nearby legado sin parametro t sigue funcionando como CARD`() {
        val parsed = CardTransferProtocol.parse("cardeck://v1/nearby?s=ZX98CV") as CardTransferLink.Nearby
        assertEquals("ZX98CV", parsed.sessionToken)
        assertEquals(CardTransferKind.CARD, parsed.kind)
    }

    @Test
    fun `paquete de carpeta conserva type y scope y se detecta como Folder Collection`() {
        val payload = SharedCollectionPayload(
            scope = CardShareManager.SCOPE_FOLDER,
            title = "Computadoras",
            groups = listOf(SharedGroupMeta("Computadoras", "computer", "#38BDF8")),
            cards = listOf(
                SharedCollectionCard(
                    cardUid = "CD-P1-AAA111",
                    groupNames = listOf("Computadoras"),
                    fullName = "Ana Torres",
                    phones = listOf("999111222")
                ),
                SharedCollectionCard(
                    cardUid = "CD-P1-BBB222",
                    groupNames = listOf("Computadoras"),
                    fullName = "Luis Ramos",
                    phones = listOf("988333444")
                )
            )
        )

        val rawJson = CardShareManager.encodeCollectionJson(payload)
        assertTrue(rawJson.contains("\"type\": \"cardeck_collection\""))
        assertTrue(rawJson.contains("\"scope\": \"folder\""))

        val inspected = CardShareManager.decodeInspectedPackage(rawJson)
        assertTrue(inspected is InspectedCardeckPackage.Collection)
        val collection = (inspected as InspectedCardeckPackage.Collection).payload
        assertFalse(collection.isFullDeck)
        assertEquals("Computadoras", collection.title)
        assertEquals(2, collection.cards.size)
        assertEquals("computer", collection.groups.first().iconKey)
        assertEquals("#38BDF8", collection.groups.first().accentColorHex)
    }

    @Test
    fun `paquete de tarjetero completo se detecta como Deck Collection`() {
        val payload = SharedCollectionPayload(
            scope = CardShareManager.SCOPE_DECK,
            title = "Tarjetero Cardeck",
            groups = listOf(
                SharedGroupMeta("Hogar", "home", "#22C55E"),
                SharedGroupMeta("Trabajo", "work", "#14B8A6")
            ),
            cards = listOf(
                SharedCollectionCard(fullName = "Carlos", groupNames = listOf("Trabajo"))
            )
        )

        val rawJson = CardShareManager.encodeCollectionJson(payload)
        assertTrue(rawJson.contains("\"scope\": \"deck\""))

        val inspected = CardShareManager.decodeInspectedPackage(rawJson)
        assertTrue(inspected is InspectedCardeckPackage.Collection)
        val collection = (inspected as InspectedCardeckPackage.Collection).payload
        assertTrue(collection.isFullDeck)
        assertEquals(2, collection.groups.size)
    }

    @Test
    fun `paquete coleccion legado sin campo type se detecta igualmente como Collection`() {
        val legacyJson = """
            {
              "title": "Impresoras",
              "groups": [{"name": "Impresoras", "iconKey": "print", "accentColorHex": "#22C55E"}],
              "cards": [{"fullName": "Colorprint", "groupNames": ["Impresoras"]}]
            }
        """.trimIndent()

        val inspected = CardShareManager.decodeInspectedPackage(legacyJson)
        assertTrue(inspected is InspectedCardeckPackage.Collection)
        val collection = (inspected as InspectedCardeckPackage.Collection).payload
        assertFalse(collection.isFullDeck)
        assertEquals("Impresoras", collection.title)
    }

    @Test
    fun `paquete de tarjeta individual conserva carpeta sugerida y se detecta como SingleCard`() {
        val payload = SharedCardPayload(
            cardUid = "CD-P1-123456",
            suggestedGroup = SharedGroupMeta("Hogar", "home", "#F97316"),
            fullName = "Maria Lopez",
            phones = listOf("912345678")
        )

        val rawJson = CardShareManager.encodeSingleCardJson(payload)
        assertTrue(rawJson.contains("\"type\": \"cardeck_card\""))

        val inspected = CardShareManager.decodeInspectedPackage(rawJson)
        assertTrue(inspected is InspectedCardeckPackage.SingleCard)
        val single = (inspected as InspectedCardeckPackage.SingleCard).payload
        assertEquals("Hogar", single.suggestedGroup?.name)
        assertEquals("home", single.suggestedGroup?.iconKey)
        assertEquals("#F97316", single.suggestedGroup?.accentColorHex)
    }
}
