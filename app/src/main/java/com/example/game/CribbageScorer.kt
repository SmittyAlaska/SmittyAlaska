package com.example.game

object CribbageScorer {

    fun scoreHand(
        hand: List<PlayingCard>,
        starter: PlayingCard?,
        isCrib: Boolean = false
    ): HandScoreBreakdown {
        val allCards = if (starter != null) hand + starter else hand
        val fifteens = countFifteens(allCards) * 2
        val pairs = countPairs(allCards) * 2
        val runs = countRuns(allCards)
        val flush = countFlush(hand, starter, isCrib)
        val nobs = countNobs(hand, starter)
        val total = fifteens + pairs + runs + flush + nobs

        val lines = buildList {
            if (fifteens > 0) add("15s for $fifteens")
            if (pairs > 0) add("Pairs for $pairs")
            if (runs > 0) add("Runs for $runs")
            if (flush > 0) add("Flush for $flush")
            if (nobs > 0) add("His Nobs for 1")
            if (isEmpty()) add("Nineteen (0 pts)")
        }

        return HandScoreBreakdown(
            total = total,
            fifteens = fifteens,
            pairs = pairs,
            runs = runs,
            flush = flush,
            nobs = nobs,
            summaryLines = lines
        )
    }

    /**
     * Scores a 4-card dealer crib against the starter card.
     * Identical to [scoreHand] except a flush requires all 5 cards (crib + starter) to match suit.
     */
    fun scoreCrib(
        crib: List<PlayingCard>,
        starter: PlayingCard?
    ): HandScoreBreakdown = scoreHand(hand = crib, starter = starter, isCrib = true)

    /**
     * Returns 2 points ("Two for His Heels") if the cut starter card is a Jack, otherwise 0.
     */
    fun scoreHisHeels(starter: PlayingCard?): Int =
        if (starter?.rank == 11) 2 else 0

    private fun countFifteens(cards: List<PlayingCard>): Int {
        var count = 0
        val n = cards.size
        val totalMasks = 1 shl n
        for (mask in 1 until totalMasks) {
            var sum = 0
            for (i in 0 until n) {
                if ((mask and (1 shl i)) != 0) {
                    sum += cards[i].pipValue
                }
            }
            if (sum == 15) count++
        }
        return count
    }

    private fun countPairs(cards: List<PlayingCard>): Int {
        var pairs = 0
        for (i in cards.indices) {
            for (j in i + 1 until cards.size) {
                if (cards[i].rank == cards[j].rank) pairs++
            }
        }
        return pairs
    }

    private fun countRuns(cards: List<PlayingCard>): Int {
        if (cards.size < 3) return 0
        val rankCounts = IntArray(14)
        for (c in cards) rankCounts[c.rank]++

        var total = 0
        var r = 1
        while (r <= 13) {
            if (rankCounts[r] == 0) {
                r++
                continue
            }
            var end = r
            var mult = 1
            while (end <= 13 && rankCounts[end] > 0) {
                mult *= rankCounts[end]
                end++
            }
            val length = end - r
            if (length >= 3) {
                total += length * mult
            }
            r = end
        }
        return total
    }

    private fun countFlush(hand: List<PlayingCard>, starter: PlayingCard?, isCrib: Boolean): Int {
        if (hand.size < 4) return 0
        val suit = hand.first().suit
        if (!hand.all { it.suit == suit }) return 0
        val starterMatches = starter != null && starter.suit == suit
        return when {
            isCrib -> if (starterMatches) 5 else 0
            starterMatches -> 5
            else -> 4
        }
    }

    private fun countNobs(hand: List<PlayingCard>, starter: PlayingCard?): Int {
        if (starter == null) return 0
        return if (hand.any { it.rank == 11 && it.suit == starter.suit }) 1 else 0
    }

    fun scorePeggingPlay(existingPile: List<PlayingCard>, card: PlayingCard): PegPlayResult {
        val pile = existingPile + card
        val newTotal = pile.sumOf { it.pipValue }
        var points = 0
        val reasons = mutableListOf<String>()

        if (newTotal == 15) {
            points += 2
            reasons += "15 for 2"
        }
        if (newTotal == 31) {
            points += 2
            reasons += "31 for 2"
        }

        // Pairs, triples, four-of-a-kind at end of pile
        var sameCount = 1
        for (i in pile.size - 2 downTo 0) {
            if (pile[i].rank == card.rank) sameCount++ else break
        }
        when (sameCount) {
            2 -> {
                points += 2
                reasons += "Pair for 2"
            }
            3 -> {
                points += 6
                reasons += "Pair Royal for 6"
            }
            4 -> {
                points += 12
                reasons += "Double Pair Royal for 12"
            }
        }

        // Longest run ending with the played card (must be >= 3 cards)
        for (len in pile.size downTo 3) {
            val slice = pile.subList(pile.size - len, pile.size)
            val sortedRanks = slice.map { it.rank }.sorted()
            val isRun = sortedRanks.zipWithNext().all { (a, b) -> b == a + 1 }
            if (isRun) {
                points += len
                reasons += "Run of $len"
                break
            }
        }

        return PegPlayResult(points = points, reasons = reasons, newTotal = newTotal)
    }

    fun chooseBotDiscards(
        hand: List<PlayingCard>,
        discardCount: Int,
        isDealer: Boolean
    ): List<PlayingCard> {
        if (hand.size <= discardCount) return hand.take(discardCount)
        var bestScore = Double.NEGATIVE_INFINITY
        var bestDiscard: List<PlayingCard> = hand.take(discardCount)

        if (discardCount == 2) {
            for (i in hand.indices) {
                for (j in i + 1 until hand.size) {
                    val d1 = hand[i]
                    val d2 = hand[j]
                    val kept = hand.filterIndexed { idx, _ -> idx != i && idx != j }
                    val handValue = scoreHand(kept, null, false).total.toDouble()
                    val cribBonus = estimateCribValue(listOf(d1, d2)) * (if (isDealer) 1.0 else -0.85)
                    val total = handValue + cribBonus
                    if (total > bestScore) {
                        bestScore = total
                        bestDiscard = listOf(d1, d2)
                    }
                }
            }
        } else {
            for (i in hand.indices) {
                val d1 = hand[i]
                val kept = hand.filterIndexed { idx, _ -> idx != i }
                val handValue = scoreHand(kept, null, false).total.toDouble()
                val singleCrib = (if (d1.rank == 5) 1.8 else if (d1.pipValue == 10) 0.5 else 0.2) *
                    (if (isDealer) 1.0 else -0.8)
                val total = handValue + singleCrib
                if (total > bestScore) {
                    bestScore = total
                    bestDiscard = listOf(d1)
                }
            }
        }
        return bestDiscard
    }

    private fun estimateCribValue(cards: List<PlayingCard>): Double {
        if (cards.size < 2) return 0.0
        var bonus = 0.0
        val a = cards[0]
        val b = cards[1]
        if (a.pipValue + b.pipValue == 15) bonus += 2.2
        if (a.rank == b.rank) bonus += 2.1
        if (kotlin.math.abs(a.rank - b.rank) == 1) bonus += 1.0
        if (a.rank == 5 || b.rank == 5) bonus += 1.4
        if (a.suit == b.suit) bonus += 0.4
        return bonus
    }

    fun chooseBotPegCard(
        hand: List<PlayingCard>,
        pile: List<PlayingCard>,
        currentTotal: Int
    ): PlayingCard? {
        val legal = hand.filter { currentTotal + it.pipValue <= 31 }
        if (legal.isEmpty()) return null
        return legal.maxByOrNull { card ->
            val peg = scorePeggingPlay(pile, card)
            var heuristic = peg.points * 10.0
            val next = peg.newTotal
            if (next == 5 || next == 11 || next == 21) heuristic -= 3.5
            if (next == 31) heuristic += 4.0
            if (card.rank != 5 && currentTotal == 0) heuristic += 1.2
            heuristic + card.pipValue * 0.05
        }
    }
}
