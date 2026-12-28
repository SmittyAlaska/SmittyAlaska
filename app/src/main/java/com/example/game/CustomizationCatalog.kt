package com.example.game

import androidx.compose.runtime.Immutable

enum class CardBackCategory(val displayName: String) {
    HERITAGE("Heritage"),
    ROYAL("Royal"),
    BOTANICAL("Botanical"),
    MARITIME("Maritime"),
    ALPINE("Alpine"),
    ART_DECO("Art Deco"),
    CELESTIAL("Celestial"),
    GEOMETRIC("Geometric"),
    WEAVE("Weave"),
    GILDED("Gilded")
}

enum class CardBackPattern {
    DIAMOND_LATTICE,
    SUNBURST,
    BOTANICAL_VINE,
    HERRINGBONE,
    COMPASS_ROSE,
    ART_DECO_ARCH,
    CELESTIAL_ORB,
    TARTAN_PLAID,
    GUILLOCHE,
    CHEVRON_CREST
}

@Immutable
data class CardBackStyle(
    val id: String,
    val number: Int,
    val name: String,
    val category: CardBackCategory,
    val primaryColor: Long,
    val secondaryColor: Long,
    val accentColor: Long,
    val trimColor: Long,
    val pattern: CardBackPattern,
    val centerGlyph: String,
    val variation: Int
)

enum class PegCategory(val displayName: String) {
    METALLIC("Metallic"),
    GEMSTONE("Gemstone"),
    HEIRLOOM_WOOD("Wood"),
    ENAMEL("Enamel")
}

enum class PegShape {
    CLASSIC_KNOB,
    CROWN,
    DIAMOND,
    TEARDROP,
    HEX_PRISM,
    BULLET,
    STAR_FINIAL,
    RING_TOP,
    ACORN,
    SHIELD
}

@Immutable
data class PegStyle(
    val id: String,
    val number: Int,
    val name: String,
    val category: PegCategory,
    val bodyColor: Long,
    val highlightColor: Long,
    val shadowColor: Long,
    val collarColor: Long,
    val shape: PegShape
)

enum class BoardLayoutType(val displayName: String, val shortLabel: String) {
    LINEAR_RACE("Linear Track", "Linear"),
    SERPENTINE_S("Serpentine S-Curve", "S-Curve"),
    OVAL_STADIUM("Oval Stadium", "Oval"),
    ARCH_PARLOR("Parlor Arch", "Arch"),
    DOUBLE_LOOP("Twin Hairpin", "Hairpin")
}

enum class BoardFinishFamily(val displayName: String) {
    HERITAGE_WOOD("Heritage Wood"),
    EXOTIC_TIMBER("Exotic Timber"),
    STONE_MARBLE("Stone & Marble"),
    METAL_LEATHER("Metal & Leather"),
    CLUB_EDITION("Club Edition")
}

@Immutable
data class BoardStyle(
    val id: String,
    val number: Int,
    val name: String,
    val family: BoardFinishFamily,
    val layout: BoardLayoutType,
    val baseColor: Long,
    val edgeColor: Long,
    val grooveColor: Long,
    val inlayColor: Long,
    val holeColor: Long,
    val accentColor: Long,
    val hasGrainLines: Boolean,
    val hasCornerRivets: Boolean,
    val hasCenterMedallion: Boolean
)

@Immutable
data class PlayerCosmetics(
    val cardBackId: String = CustomizationCatalog.DEFAULT_CARD_BACK_ID,
    val pegId: String = CustomizationCatalog.DEFAULT_PEG_ID,
    val boardId: String = CustomizationCatalog.DEFAULT_BOARD_ID
) {
    val cardBack: CardBackStyle
        get() = CustomizationCatalog.cardBackById(cardBackId)

    val peg: PegStyle
        get() = CustomizationCatalog.pegById(pegId)

    val board: BoardStyle
        get() = CustomizationCatalog.boardById(boardId)
}

object CustomizationCatalog {
    const val DEFAULT_CARD_BACK_ID = "cb_001"
    const val DEFAULT_PEG_ID = "peg_01"
    const val DEFAULT_BOARD_ID = "bd_01"

    private data class CardFamilySeed(
        val category: CardBackCategory,
        val defaultPattern: CardBackPattern,
        val glyph: String,
        val names: List<String>,
        val palettes: List<QuadColor>
    )

    private data class QuadColor(
        val primary: Long,
        val secondary: Long,
        val accent: Long,
        val trim: Long
    )

    private val cardFamilySeeds = listOf(
        CardFamilySeed(
            category = CardBackCategory.HERITAGE,
            defaultPattern = CardBackPattern.DIAMOND_LATTICE,
            glyph = "\u2660",
            names = listOf(
                "Emerald Parlor", "Oxblood Ledger", "Navy Club", "Walnut Crest", "Ivory Seal",
                "Burgundy Lounge", "Bottle Green", "Saddle Leather", "Charcoal Baize", "Antique Brass"
            ),
            palettes = listOf(
                QuadColor(0xFF114D34, 0xFF0B3021, 0xFFE7C77A, 0xFFC89B3C),
                QuadColor(0xFF6B1D24, 0xFF3E0F14, 0xFFF2D7A0, 0xFFD4A641),
                QuadColor(0xFF162B49, 0xFF0D1A2D, 0xFFDEC38B, 0xFFB8964C),
                QuadColor(0xFF4A3222, 0xFF281A10, 0xFFEAD4A8, 0xFFC29B54),
                QuadColor(0xFFEEE6D5, 0xFFD9CDB4, 0xFF8C2F30, 0xFFB68B3C),
                QuadColor(0xFF52182D, 0xFF2F0C19, 0xFFEFC9D1, 0xFFD4AF67),
                QuadColor(0xFF163D36, 0xFF0B211D, 0xFFC8DFC9, 0xFFC3A15C),
                QuadColor(0xFF6E4326, 0xFF422614, 0xFFF3D5A8, 0xFFD1A459),
                QuadColor(0xFF262A2D, 0xFF15181A, 0xFFD3D8DC, 0xFFC49E48),
                QuadColor(0xFF5B4824, 0xFF332812, 0xFFF8E19C, 0xFFD9B24F)
            )
        ),
        CardFamilySeed(
            category = CardBackCategory.ROYAL,
            defaultPattern = CardBackPattern.SUNBURST,
            glyph = "\u265B",
            names = listOf(
                "Imperial Crown", "Velvet Sovereign", "Gilded Sapphire", "Ruby Regalia", "Amethyst Court",
                "Sceptre Gold", "Duke of Hearts", "Monarch Plum", "Coronation Teal", "Palace Crimson"
            ),
            palettes = listOf(
                QuadColor(0xFF3A1A4F, 0xFF1E0B2B, 0xFFF5D87B, 0xFFD6A83E),
                QuadColor(0xFF5A1634, 0xFF2D0919, 0xFFF2CF7E, 0xFFD4A244),
                QuadColor(0xFF153166, 0xFF0A1A38, 0xFFFFE199, 0xFFCCA342),
                QuadColor(0xFF8B1626, 0xFF4E0A14, 0xFFFFE0A6, 0xFFDAB053),
                QuadColor(0xFF4D2A6E, 0xFF2A143E, 0xFFE6D0F7, 0xFFCDA758),
                QuadColor(0xFF6D5015, 0xFF3C2B08, 0xFFFFE9A3, 0xFFDFB54B),
                QuadColor(0xFF7D1B2D, 0xFF440B16, 0xFFFFD8CE, 0xFFE0B45A),
                QuadColor(0xFF411B33, 0xFF230C1A, 0xFFECC6DC, 0xFFD2A460),
                QuadColor(0xFF12464F, 0xFF08252B, 0xFFC5F0EE, 0xFFD4B257),
                QuadColor(0xFF9A1E24, 0xFF550E12, 0xFFFBE5B5, 0xFFD7A843)
            )
        ),
        CardFamilySeed(
            category = CardBackCategory.BOTANICAL,
            defaultPattern = CardBackPattern.BOTANICAL_VINE,
            glyph = "\u2663",
            names = listOf(
                "Fern Conservatory", "Sage Meadow", "Olive Grove", "Magnolia Blush", "Moss Hollow",
                "Lavender Sprig", "Juniper Berry", "Terracotta Pot", "Lotus Pond", "Cypress Ridge"
            ),
            palettes = listOf(
                QuadColor(0xFF1F4D37, 0xFF102A1E, 0xFFCCE7BD, 0xFFA5C891),
                QuadColor(0xFF5C7461, 0xFF37473B, 0xFFE7EDE3, 0xFFBFD0BC),
                QuadColor(0xFF4E5B31, 0xFF2C341A, 0xFFE4E6B8, 0xFFB8C178),
                QuadColor(0xFF7A444F, 0xFF48252C, 0xFFF9E1E5, 0xFFE2B4BE),
                QuadColor(0xFF2E472D, 0xFF182817, 0xFFCBE0AA, 0xFF90B36B),
                QuadColor(0xFF584A7A, 0xFF32284A, 0xFFEAE2FA, 0xFFBEB0DF),
                QuadColor(0xFF264E54, 0xFF132A2E, 0xFFC3E4DF, 0xFF83B8B2),
                QuadColor(0xFF914833, 0xFF59291C, 0xFFF8D8BE, 0xFFDF9F7A),
                QuadColor(0xFF2A5A5E, 0xFF153235, 0xFFF5CBD7, 0xFFD9B277),
                QuadColor(0xFF1C3F2F, 0xFF0E2118, 0xFFD4C794, 0xFF9C9A5A)
            )
        ),
        CardFamilySeed(
            category = CardBackCategory.MARITIME,
            defaultPattern = CardBackPattern.COMPASS_ROSE,
            glyph = "\u2693",
            names = listOf(
                "Harbor Compass", "Deep Atlantic", "Brass Sextant", "Sea Glass", "Coral Reef",
                "Lighthouse Red", "Stormy Squall", "Driftwood Cove", "Tidal Foam", "Admiral Stripe"
            ),
            palettes = listOf(
                QuadColor(0xFF1B4566, 0xFF0E2538, 0xFFE7C77A, 0xFF94C5E8),
                QuadColor(0xFF0D2840, 0xFF061522, 0xFF7EC4E8, 0xFF4B90BA),
                QuadColor(0xFF2A4054, 0xFF16232F, 0xFFF2CC78, 0xFFC59B43),
                QuadColor(0xFF2C6B6E, 0xFF163D3F, 0xFFCDEEE9, 0xFF88CFC8),
                QuadColor(0xFF8D3739, 0xFF521D1F, 0xFFFFD3C4, 0xFFEC9B8B),
                QuadColor(0xFF8A2226, 0xFF4C1114, 0xFFF6F2EA, 0xFF1F3E5E),
                QuadColor(0xFF2E3C48, 0xFF19222A, 0xFFB8CAD9, 0xFF7892A6),
                QuadColor(0xFF5B5044, 0xFF342D26, 0xFFE5DACB, 0xFFB6A48D),
                QuadColor(0xFF225B75, 0xFF103242, 0xFFD9F3FA, 0xFF78B7CD),
                QuadColor(0xFF142A4C, 0xFF0A1529, 0xFFF0E8D5, 0xFFD8B256)
            )
        ),
        CardFamilySeed(
            category = CardBackCategory.ALPINE,
            defaultPattern = CardBackPattern.CHEVRON_CREST,
            glyph = "\u25B2",
            names = listOf(
                "Glacier Peak", "Timberline Pine", "Nordic Slate", "Aurora Frost", "Cedar Chalet",
                "Summit Snow", "Birch Bark", "Canyon Ochre", "Tundra Blue", "Fireside Ember"
            ),
            palettes = listOf(
                QuadColor(0xFF25506B, 0xFF132D3E, 0xFFDDF1FA, 0xFF8DC4DF),
                QuadColor(0xFF1D4433, 0xFF0F261C, 0xFFBBDDC6, 0xFF72A985),
                QuadColor(0xFF333E4A, 0xFF1B222A, 0xFFD2DBE3, 0xFF8E9FAE),
                QuadColor(0xFF14353E, 0xFF091D23, 0xFF8DF2CE, 0xFF6DB8E8),
                QuadColor(0xFF5A3724, 0xFF331D12, 0xFFEBD0B1, 0xFFC18A56),
                QuadColor(0xFF3B5166, 0xFF223140, 0xFFF5F7FA, 0xFFBFD3E5),
                QuadColor(0xFFD6CEC0, 0xFFABA08E, 0xFF3C332B, 0xFF7C6B57),
                QuadColor(0xFF8E4D24, 0xFF542B12, 0xFFF6D2A3, 0xFFD68D47),
                QuadColor(0xFF1C3B5C, 0xFF0F2238, 0xFFC2DEF7, 0xFF6FA3D1),
                QuadColor(0xFF6E241C, 0xFF3C110C, 0xFFFFB56B, 0xFFE06D32)
            )
        ),
        CardFamilySeed(
            category = CardBackCategory.ART_DECO,
            defaultPattern = CardBackPattern.ART_DECO_ARCH,
            glyph = "\u25C6",
            names = listOf(
                "Gatsby Gold", "Chrysler Silver", "Metropolis Teal", "Jazz Obsidian", "Riviera Coral",
                "Speakeasy Bronze", "Broadway Pearl", "Empire Copper", "Marquee Indigo", "Savoy Emerald"
            ),
            palettes = listOf(
                QuadColor(0xFF1A1814, 0xFF0C0B09, 0xFFF4D176, 0xFFC69935),
                QuadColor(0xFF2A2F35, 0xFF15181C, 0xFFE3EAF0, 0xFF9EAAB5),
                QuadColor(0xFF0F4C54, 0xFF07292E, 0xFFF2D080, 0xFF56B7BA),
                QuadColor(0xFF17171A, 0xFF09090B, 0xFFE5BA5D, 0xFF9E7B2B),
                QuadColor(0xFF7F3438, 0xFF471A1D, 0xFFFFD8C2, 0xFFE5A482),
                QuadColor(0xFF4A311D, 0xFF27180C, 0xFFE8BE83, 0xFFB87F42),
                QuadColor(0xFFE7DFD0, 0xFFC9BEA8, 0xFF2B2825, 0xFFB8923E),
                QuadColor(0xFF5E2F1F, 0xFF34180F, 0xFFF4BC8B, 0xFFC97848),
                QuadColor(0xFF1E224A, 0xFF0F112A, 0xFFF3D47E, 0xFF7982CC),
                QuadColor(0xFF0D4432, 0xFF06241A, 0xFFF3CE74, 0xFF4CA885)
            )
        ),
        CardFamilySeed(
            category = CardBackCategory.CELESTIAL,
            defaultPattern = CardBackPattern.CELESTIAL_ORB,
            glyph = "\u2605",
            names = listOf(
                "Midnight Star", "Solar Flare", "Lunar Silver", "Nebula Plum", "Comet Cyan",
                "Eclipse Onyx", "Zodiac Navy", "Twilight Rose", "Supernova Amber", "Astral Mint"
            ),
            palettes = listOf(
                QuadColor(0xFF101B3B, 0xFF080D20, 0xFFFFE694, 0xFFA2BAEE),
                QuadColor(0xFF6B2418, 0xFF38100A, 0xFFFFDF7A, 0xFFED8B3A),
                QuadColor(0xFF273042, 0xFF141924, 0xFFEAF0FA, 0xFFAEBBD4),
                QuadColor(0xFF3A1D4D, 0xFF1D0D29, 0xFFF0B7E8, 0xFF9E70CC),
                QuadColor(0xFF123347, 0xFF081B26, 0xFF9BF2F7, 0xFF48B4C4),
                QuadColor(0xFF141417, 0xFF070709, 0xFFF5C969, 0xFF8C7A52),
                QuadColor(0xFF17274D, 0xFF0B142B, 0xFFEAD18A, 0xFF6E8EC9),
                QuadColor(0xFF4B283E, 0xFF281320, 0xFFFFC9D6, 0xFFD98DA4),
                QuadColor(0xFF5A3312, 0xFF301908, 0xFFFFDC73, 0xFFEA9C38),
                QuadColor(0xFF163834, 0xFF0A1F1D, 0xFFA9F5DE, 0xFF59BDA1)
            )
        ),
        CardFamilySeed(
            category = CardBackCategory.GEOMETRIC,
            defaultPattern = CardBackPattern.HERRINGBONE,
            glyph = "\u25C8",
            names = listOf(
                "Bauhaus Blue", "Signal Red", "Ochre Grid", "Mint Parquet", "Cobalt Tile",
                "Coral Chevron", "Slate Mosaic", "Plum Parquet", "Amber Lattice", "Sage Herringbone"
            ),
            palettes = listOf(
                QuadColor(0xFF1E4C8A, 0xFF102A4F, 0xFFEBF3FC, 0xFF72A7E6),
                QuadColor(0xFF9E2628, 0xFF591214, 0xFFFCE9E3, 0xFFE3787A),
                QuadColor(0xFF9A6A1D, 0xFF5A3D0E, 0xFFFFF0C8, 0xFFE0B253),
                QuadColor(0xFF246A5A, 0xFF123D34, 0xFFD7F7EE, 0xFF6AC4AE),
                QuadColor(0xFF233982, 0xFF121F4B, 0xFFDCE5FF, 0xFF6D8AE0),
                QuadColor(0xFFA64638, 0xFF61251C, 0xFFFFE2DC, 0xFFE88F80),
                QuadColor(0xFF37414C, 0xFF1E252B, 0xFFD8E0E8, 0xFF8C9CAC),
                QuadColor(0xFF5C2B57, 0xFF341631, 0xFFF4DCFA, 0xFFB97CC2),
                QuadColor(0xFF8C4E16, 0xFF4F2B0A, 0xFFFFE2B8, 0xFFE29D4D),
                QuadColor(0xFF4B6652, 0xFF293B2E, 0xFFE3EFE6, 0xFF93B39B)
            )
        ),
        CardFamilySeed(
            category = CardBackCategory.WEAVE,
            defaultPattern = CardBackPattern.TARTAN_PLAID,
            glyph = "\u2666",
            names = listOf(
                "Highland Stewart", "Glen Check", "Hunter Tartan", "Balmoral Navy", "Hearthside Plaid",
                "Loch Teal", "Gaelic Ochre", "Thistle Heather", "Cottage Linen", "Blackwatch"
            ),
            palettes = listOf(
                QuadColor(0xFF8A1F24, 0xFF4C0F12, 0xFFEBD075, 0xFF1B4F37),
                QuadColor(0xFF3A3C40, 0xFF202124, 0xFFDEDAD2, 0xFF87898F),
                QuadColor(0xFF1E4430, 0xFF0F261A, 0xFFC7A857, 0xFF7D2528),
                QuadColor(0xFF1C2E4A, 0xFF0E1828, 0xFFD4C5A3, 0xFF8A2B30),
                QuadColor(0xFF6B3022, 0xFF3B1810, 0xFFF2D29B, 0xFF3E5E42),
                QuadColor(0xFF174A4E, 0xFF0B292B, 0xFFB6E0DE, 0xFFD6A856),
                QuadColor(0xFF7A561E, 0xFF45300E, 0xFFF5DFA4, 0xFF2F4E3A),
                QuadColor(0xFF4E3156, 0xFF2B1A30, 0xFFE2C9EB, 0xFF4E735A),
                QuadColor(0xFF8A7A63, 0xFF524738, 0xFFF5EFE3, 0xFF5B3B2B),
                QuadColor(0xFF132F38, 0xFF081A20, 0xFF4F876A, 0xFF9EB4B8)
            )
        ),
        CardFamilySeed(
            category = CardBackCategory.GILDED,
            defaultPattern = CardBackPattern.GUILLOCHE,
            glyph = "\u2726",
            names = listOf(
                "Treasury Mint", "Reserve Note", "Bullion Gold", "Platinum Vault", "Copper Penny",
                "Sovereign Ink", "Atelier Rose", "Engraver Teal", "Obsidian Foil", "Champagne Edition"
            ),
            palettes = listOf(
                QuadColor(0xFF1B4B3E, 0xFF0D2922, 0xFFDDF5E4, 0xFF88C9A4),
                QuadColor(0xFF263B2F, 0xFF121E17, 0xFFF1E8CC, 0xFFB0A67C),
                QuadColor(0xFF5E4715, 0xFF332509, 0xFFFFE594, 0xFFD7AD44),
                QuadColor(0xFF3B4148, 0xFF1E2226, 0xFFEAF0F5, 0xFFB6C2CC),
                QuadColor(0xFF633220, 0xFF36190F, 0xFFF5C6A2, 0xFFD1865A),
                QuadColor(0xFF1E2633, 0xFF0E131B, 0xFFF3D58C, 0xFF97AECB),
                QuadColor(0xFF5C2F39, 0xFF33181E, 0xFFFAD8D4, 0xFFDAA09E),
                QuadColor(0xFF12474A, 0xFF082729, 0xFFBCECE8, 0xFFDFB86B),
                QuadColor(0xFF121315, 0xFF060607, 0xFFFFDF8A, 0xFFBFA14C),
                QuadColor(0xFF665640, 0xFF3B3124, 0xFFFDF0D5, 0xFFD8BE8F)
            )
        )
    )

    val cardBacks: List<CardBackStyle> = buildList {
        var index = 1
        cardFamilySeeds.forEach { seed ->
            seed.names.forEachIndexed { variantIdx, name ->
                val p = seed.palettes[variantIdx]
                val numStr = index.toString().padStart(3, '0')
                add(
                    CardBackStyle(
                        id = "cb_$numStr",
                        number = index,
                        name = name,
                        category = seed.category,
                        primaryColor = p.primary,
                        secondaryColor = p.secondary,
                        accentColor = p.accent,
                        trimColor = p.trim,
                        pattern = seed.defaultPattern,
                        centerGlyph = seed.glyph,
                        variation = variantIdx
                    )
                )
                index++
            }
        }
    }

    val pegs: List<PegStyle> = listOf(
        // Metallic (5)
        PegStyle("peg_01", 1, "Burnished Brass", PegCategory.METALLIC, 0xFFD4A641, 0xFFFFE79E, 0xFF7D5C17, 0xFF9E7420, PegShape.CLASSIC_KNOB),
        PegStyle("peg_02", 2, "Sterling Silver", PegCategory.METALLIC, 0xFFCFD6DC, 0xFFFFFFFF, 0xFF6D7680, 0xFF9AA4AF, PegShape.CROWN),
        PegStyle("peg_03", 3, "Hammered Copper", PegCategory.METALLIC, 0xFFC86F48, 0xFFF7B996, 0xFF73371E, 0xFF994E2E, PegShape.ACORN),
        PegStyle("peg_04", 4, "Rose Gold", PegCategory.METALLIC, 0xFFE0A298, 0xFFFFDDD6, 0xFF8C5349, 0xFFB8766A, PegShape.TEARDROP),
        PegStyle("peg_05", 5, "Gunmetal Steel", PegCategory.METALLIC, 0xFF535D68, 0xFFA2AFBD, 0xFF232930, 0xFF39424C, PegShape.HEX_PRISM),

        // Gemstone (5)
        PegStyle("peg_06", 6, "Ruby Cabochon", PegCategory.GEMSTONE, 0xFFC42B36, 0xFFFF8F96, 0xFF690E16, 0xFFD4A641, PegShape.DIAMOND),
        PegStyle("peg_07", 7, "Emerald Cut", PegCategory.GEMSTONE, 0xFF1A8F62, 0xFF8FF5C8, 0xFF0A4730, 0xFFD4A641, PegShape.HEX_PRISM),
        PegStyle("peg_08", 8, "Royal Sapphire", PegCategory.GEMSTONE, 0xFF2561B5, 0xFF99C6FF, 0xFF102E5C, 0xFFCFD6DC, PegShape.STAR_FINIAL),
        PegStyle("peg_09", 9, "Imperial Amethyst", PegCategory.GEMSTONE, 0xFF7A41A8, 0xFFD7ADFA, 0xFF3B1A57, 0xFFE7C77A, PegShape.TEARDROP),
        PegStyle("peg_10", 10, "Sunstone Amber", PegCategory.GEMSTONE, 0xFFE08D26, 0xFFFFDC8F, 0xFF80460A, 0xFFC89B3C, PegShape.DIAMOND),

        // Heirloom Wood (5)
        PegStyle("peg_11", 11, "Black Walnut", PegCategory.HEIRLOOM_WOOD, 0xFF5C3B26, 0xFFA37858, 0xFF29180D, 0xFFC89B3C, PegShape.CLASSIC_KNOB),
        PegStyle("peg_12", 12, "Birdseye Maple", PegCategory.HEIRLOOM_WOOD, 0xFFD9BE94, 0xFFF7EBDA, 0xFF8B7048, 0xFF4A3222, PegShape.BULLET),
        PegStyle("peg_13", 13, "Redwood Burl", PegCategory.HEIRLOOM_WOOD, 0xFF933A28, 0xFFD97E6B, 0xFF4E1A0F, 0xFFD4A641, PegShape.ACORN),
        PegStyle("peg_14", 14, "Gabon Ebony", PegCategory.HEIRLOOM_WOOD, 0xFF262321, 0xFF6B635E, 0xFF0A0908, 0xFFE7C77A, PegShape.SHIELD),
        PegStyle("peg_15", 15, "Olivewood", PegCategory.HEIRLOOM_WOOD, 0xFFA5864D, 0xFFDEC895, 0xFF5C4722, 0xFF3B2C15, PegShape.RING_TOP),

        // Enamel & Lacquer (5)
        PegStyle("peg_16", 16, "Ivory Porcelain", PegCategory.ENAMEL, 0xFFF2ECE0, 0xFFFFFFFF, 0xFFABA18E, 0xFFC89B3C, PegShape.RING_TOP),
        PegStyle("peg_17", 17, "Harbor Teal", PegCategory.ENAMEL, 0xFF1F7A8C, 0xFF8FE0EE, 0xFF0B3F4A, 0xFFE7C77A, PegShape.BULLET),
        PegStyle("peg_18", 18, "Oxblood Lacquer", PegCategory.ENAMEL, 0xFF8F2429, 0xFFE0767B, 0xFF470E11, 0xFFD4A641, PegShape.SHIELD),
        PegStyle("peg_19", 19, "Cobalt Enamel", PegCategory.ENAMEL, 0xFF294E9E, 0xFF8CB0F7, 0xFF122654, 0xFFCFD6DC, PegShape.CROWN),
        PegStyle("peg_20", 20, "Jade Cloisonne", PegCategory.ENAMEL, 0xFF2F8C78, 0xFF9DF0DC, 0xFF13453A, 0xFFFFD87A, PegShape.STAR_FINIAL)
    )

    private data class BoardFinishSeed(
        val name: String,
        val family: BoardFinishFamily,
        val base: Long,
        val edge: Long,
        val groove: Long,
        val inlay: Long,
        val hole: Long,
        val accent: Long,
        val grain: Boolean,
        val rivets: Boolean,
        val medallion: Boolean
    )

    // 10 distinct material finishes × 5 board layout types = 50 unique board designs
    private val boardFinishSeeds = listOf(
        BoardFinishSeed("Heritage Walnut", BoardFinishFamily.HERITAGE_WOOD, 0xFF3E291B, 0xFF25170E, 0xFF1F120A, 0xFF7B573D, 0xFF120A05, 0xFFC89B3C, true, true, true),
        BoardFinishSeed("Honey Oak", BoardFinishFamily.HERITAGE_WOOD, 0xFF8B6239, 0xFF5D3E20, 0xFF4B3017, 0xFFC19866, 0xFF2B1A0B, 0xFF3B2816, true, false, false),
        BoardFinishSeed("Mahogany Parlor", BoardFinishFamily.EXOTIC_TIMBER, 0xFF541F1B, 0xFF31100D, 0xFF260A08, 0xFF9E5146, 0xFF180504, 0xFFE7C77A, true, true, true),
        BoardFinishSeed("Birdseye Maple", BoardFinishFamily.EXOTIC_TIMBER, 0xFFCBB084, 0xFF967A51, 0xFF806540, 0xFFEAD9BA, 0xFF473720, 0xFF5A3B22, true, false, true),
        BoardFinishSeed("Carrara Marble", BoardFinishFamily.STONE_MARBLE, 0xFFDADCD9, 0xFFA2A7A3, 0xFF919692, 0xFFF7F8F7, 0xFF414744, 0xFFC89B3C, true, true, true),
        BoardFinishSeed("Verde Slate", BoardFinishFamily.STONE_MARBLE, 0xFF1E3831, 0xFF0F211C, 0xFF0A1713, 0xFF487366, 0xFF060E0B, 0xFFE7C77A, false, true, true),
        BoardFinishSeed("Brushed Brass", BoardFinishFamily.METAL_LEATHER, 0xFF7C6226, 0xFF4B3912, 0xFF3A2B0C, 0xFFD1AE54, 0xFF241A06, 0xFFFFE599, true, true, true),
        BoardFinishSeed("Saddle Leather", BoardFinishFamily.METAL_LEATHER, 0xFF5E3924, 0xFF382012, 0xFF2D180C, 0xFFA36E4A, 0xFF1B0E06, 0xFFE0B866, false, true, false),
        BoardFinishSeed("Emerald Baize", BoardFinishFamily.CLUB_EDITION, 0xFF124735, 0xFF0A2B1F, 0xFF082118, 0xFF2A7A5D, 0xFF04140E, 0xFFE7C77A, false, true, true),
        BoardFinishSeed("Midnight Obsidian", BoardFinishFamily.CLUB_EDITION, 0xFF1A1E24, 0xFF0C0E12, 0xFF080A0D, 0xFF495363, 0xFF040507, 0xFFE7C77A, false, true, true)
    )

    val boards: List<BoardStyle> = buildList {
        var index = 1
        BoardLayoutType.entries.forEach { layout ->
            boardFinishSeeds.forEach { finish ->
                val numStr = index.toString().padStart(2, '0')
                add(
                    BoardStyle(
                        id = "bd_$numStr",
                        number = index,
                        name = "${finish.name} · ${layout.shortLabel}",
                        family = finish.family,
                        layout = layout,
                        baseColor = finish.base,
                        edgeColor = finish.edge,
                        grooveColor = finish.groove,
                        inlayColor = finish.inlay,
                        holeColor = finish.hole,
                        accentColor = finish.accent,
                        hasGrainLines = finish.grain,
                        hasCornerRivets = finish.rivets,
                        hasCenterMedallion = finish.medallion
                    )
                )
                index++
            }
        }
    }

    private val cardBackMap = cardBacks.associateBy { it.id }
    private val pegMap = pegs.associateBy { it.id }
    private val boardMap = boards.associateBy { it.id }

    fun cardBackById(id: String): CardBackStyle =
        cardBackMap[id] ?: cardBacks.first()

    fun pegById(id: String): PegStyle =
        pegMap[id] ?: pegs.first()

    fun boardById(id: String): BoardStyle =
        boardMap[id] ?: boards.first()
}
