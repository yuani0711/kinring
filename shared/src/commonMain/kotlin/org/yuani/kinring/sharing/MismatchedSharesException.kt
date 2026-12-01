package org.yuani.kinring.sharing

/** Thrown when shares from different splits, or conflicting copies, are mixed. */
class MismatchedSharesException(message: String) : IllegalArgumentException(message)
