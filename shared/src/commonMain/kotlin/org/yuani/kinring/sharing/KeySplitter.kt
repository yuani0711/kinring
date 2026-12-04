package org.yuani.kinring.sharing

/**
 * Splits a kit key among family members and rebuilds it.
 */
object KeySplitter {
    private const val SPLIT_ID_BYTES = 4

    /**
     * Splits [key] into [shareCount] family shares with the given
     * [threshold], plus one sealed share when [withSealedShare] is set.
     *
     * @return the family shares in index order, followed by the sealed
     *   share if one was requested.
     */
    fun split(
        key: ByteArray,
        threshold: Int,
        shareCount: Int,
        withSealedShare: Boolean,
        random: SecureRandomSource,
    ): List<KeyShare> {
        require(key.isNotEmpty()) { "Key must not be empty." }

        val splitId = toInt(drawExactly(random, SPLIT_ID_BYTES))
        val sealed = if (withSealedShare) drawExactly(random, key.size) else null
        val familySecret = if (sealed == null) key.copyOf() else xor(key, sealed)

        val shares = Shamir.split(familySecret, threshold, shareCount, random).map { share ->
            KeyShare(splitId, threshold, shareCount, withSealedShare, share.index, share.data)
        }
        familySecret.fill(0)

        if (sealed == null) return shares
        val sealedShare =
            KeyShare(splitId, threshold, shareCount, true, KeyShare.SEALED_INDEX, sealed)
        sealed.fill(0)
        return shares + sealedShare
    }

    /**
     * Reports how many more shares are needed, without rebuilding anything.
     *
     * Repeated copies of the same share count once.
     *
     * @throws MismatchedSharesException if the shares come from different
     *   splits or two copies of one share disagree.
     */
    fun progress(shares: List<KeyShare>): RecoveryProgress {
        val distinct = distinctShares(shares)
        val first = distinct.first()
        return RecoveryProgress(
            sharesHeld = distinct.count { !it.isSealed },
            sharesNeeded = first.threshold,
            sealedShareNeeded = first.sealedRequired,
            sealedShareHeld = distinct.any { it.isSealed },
        )
    }

    /**
     * Rebuilds the key from [shares].
     *
     * The result is correct only if every share is genuine. Shares carry no
     * proof of that, so the caller must confirm the key, for example by
     * using it for authenticated decryption.
     *
     * @throws MismatchedSharesException if the shares do not belong together.
     * @throws IllegalArgumentException if [progress] is not yet complete.
     */
    fun recover(shares: List<KeyShare>): ByteArray {
        val distinct = distinctShares(shares)
        val state = progress(distinct)
        require(state.isComplete) {
            "Not enough shares: ${state.sharesMissing} more needed" +
                    if (state.sealedShareMissing) ", and the sealed share is missing." else "."
        }

        val family = distinct.filter { !it.isSealed }.map { Share(it.index, it.data) }
        val familySecret = Shamir.combine(family)
        val sealed = distinct.firstOrNull { it.isSealed } ?: return familySecret

        val key = xor(familySecret, sealed.data)
        familySecret.fill(0)
        return key
    }

    private fun distinctShares(shares: List<KeyShare>): List<KeyShare> {
        require(shares.isNotEmpty()) { "At least one share is required." }
        val first = shares.first()
        val byIndex = LinkedHashMap<Int, KeyShare>()
        for (share in shares) {
            if (!share.belongsWith(first)) {
                throw MismatchedSharesException("These shares belong to different kits.")
            }
            val existing = byIndex.getOrPut(share.index) { share }
            if (existing != share) {
                throw MismatchedSharesException("Two copies of share ${share.index} disagree.")
            }
        }
        return byIndex.values.toList()
    }

    private fun drawExactly(random: SecureRandomSource, size: Int): ByteArray {
        val bytes = random.nextBytes(size)
        check(bytes.size == size) { "Random source returned ${bytes.size} bytes, expected $size." }
        return bytes
    }

    private fun xor(a: ByteArray, b: ByteArray): ByteArray =
        ByteArray(a.size) { i -> (a[i].toInt() xor b[i].toInt()).toByte() }

    private fun toInt(bytes: ByteArray): Int =
        bytes.fold(0) { acc, byte -> (acc shl 8) or (byte.toInt() and 0xFF) }
}
