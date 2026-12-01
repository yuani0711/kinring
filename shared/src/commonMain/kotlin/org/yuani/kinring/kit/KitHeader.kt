package org.yuani.kinring.kit

/**
 * The unencrypted start of a kit file.
 *
 * @property version the kit format version.
 * @property splitId identifies the set of shares that opens this kit.
 */
data class KitHeader(val version: Int, val splitId: Int)
