package com.example

import com.example.game.BoardLayoutType
import com.example.game.CardBackCategory
import com.example.game.CustomizationCatalog
import com.example.game.PegCategory
import com.example.game.PegShape
import com.example.game.PlayerCosmetics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomizationCatalogTest {

    @Test
    fun catalogHasExactRequestedCounts() {
        assertEquals(100, CustomizationCatalog.cardBacks.size)
        assertEquals(20, CustomizationCatalog.pegs.size)
        assertEquals(50, CustomizationCatalog.boards.size)
    }

    @Test
    fun allIdsAndNamesAreUnique() {
        assertEquals(100, CustomizationCatalog.cardBacks.map { it.id }.toSet().size)
        assertEquals(100, CustomizationCatalog.cardBacks.map { it.name }.toSet().size)
        assertEquals(20, CustomizationCatalog.pegs.map { it.id }.toSet().size)
        assertEquals(20, CustomizationCatalog.pegs.map { it.name }.toSet().size)
        assertEquals(50, CustomizationCatalog.boards.map { it.id }.toSet().size)
        assertEquals(50, CustomizationCatalog.boards.map { it.name }.toSet().size)
    }

    @Test
    fun allCategoriesLayoutsAndShapesAreRepresented() {
        assertEquals(CardBackCategory.entries.toSet(), CustomizationCatalog.cardBacks.map { it.category }.toSet())
        assertEquals(PegCategory.entries.toSet(), CustomizationCatalog.pegs.map { it.category }.toSet())
        assertEquals(PegShape.entries.toSet(), CustomizationCatalog.pegs.map { it.shape }.toSet())
        assertEquals(BoardLayoutType.entries.toSet(), CustomizationCatalog.boards.map { it.layout }.toSet())
        assertTrue(CustomizationCatalog.cardBacks.map { it.number }.toList() == (1..100).toList())
        assertTrue(CustomizationCatalog.pegs.map { it.number }.toList() == (1..20).toList())
        assertTrue(CustomizationCatalog.boards.map { it.number }.toList() == (1..50).toList())
    }

    @Test
    fun unknownCosmeticIdsFallbackToDefaults() {
        val fallback = PlayerCosmetics(
            cardBackId = "missing_cb",
            pegId = "missing_peg",
            boardId = "missing_bd"
        )
        assertEquals(CustomizationCatalog.DEFAULT_CARD_BACK_ID, fallback.cardBack.id)
        assertEquals(CustomizationCatalog.DEFAULT_PEG_ID, fallback.peg.id)
        assertEquals(CustomizationCatalog.DEFAULT_BOARD_ID, fallback.board.id)
    }
}
