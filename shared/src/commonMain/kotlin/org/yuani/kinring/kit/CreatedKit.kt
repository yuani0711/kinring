package org.yuani.kinring.kit

import org.yuani.kinring.sharing.KeyShare

/**
 * What creating a kit produces.
 *
 * @property kitFile the encrypted kit; safe to copy and back up anywhere.
 * @property shares the family shares in index order, then the sealed
 *   share if one was requested. Hand each to a different person.
 * @property ownerKey the kit key, for the owner's own device only. Keeping
 *   it in the platform's secure storage lets the owner update the kit
 *   later without issuing new shares. Never give it to anyone.
 * @property content what was sealed, kept so the family guide can say
 *   what the kit holds (a letter, a voice) and when it was made.
 */
class CreatedKit(
    val kitFile: ByteArray,
    val shares: List<KeyShare>,
    val ownerKey: ByteArray,
    val content: KitContent,
)
