package com.example.data

import android.content.Context
import com.example.game.CustomizationCatalog
import com.example.game.PlayerCosmetics

class CosmeticsStore(context: Context, userId: String) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "pegline_cosmetics_${userId.ifBlank { "guest" }}",
        Context.MODE_PRIVATE
    )

    fun load(): PlayerCosmetics {
        val cardBackId = prefs.getString(KEY_CARD_BACK, CustomizationCatalog.DEFAULT_CARD_BACK_ID)
            ?: CustomizationCatalog.DEFAULT_CARD_BACK_ID
        val pegId = prefs.getString(KEY_PEG, CustomizationCatalog.DEFAULT_PEG_ID)
            ?: CustomizationCatalog.DEFAULT_PEG_ID
        val boardId = prefs.getString(KEY_BOARD, CustomizationCatalog.DEFAULT_BOARD_ID)
            ?: CustomizationCatalog.DEFAULT_BOARD_ID
        return PlayerCosmetics(
            cardBackId = CustomizationCatalog.cardBackById(cardBackId).id,
            pegId = CustomizationCatalog.pegById(pegId).id,
            boardId = CustomizationCatalog.boardById(boardId).id
        )
    }

    fun save(cosmetics: PlayerCosmetics) {
        prefs.edit()
            .putString(KEY_CARD_BACK, cosmetics.cardBackId)
            .putString(KEY_PEG, cosmetics.pegId)
            .putString(KEY_BOARD, cosmetics.boardId)
            .apply()
    }

    companion object {
        private const val KEY_CARD_BACK = "card_back_id"
        private const val KEY_PEG = "peg_id"
        private const val KEY_BOARD = "board_id"
    }
}
