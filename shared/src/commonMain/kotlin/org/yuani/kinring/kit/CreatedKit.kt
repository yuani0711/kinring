package org.yuani.kinring.kit

import org.yuani.kinring.sharing.KeyShare

class CreatedKit(
    val kitFile: ByteArray,
    val shares: List<KeyShare>,
    val ownerKey: ByteArray,
)
