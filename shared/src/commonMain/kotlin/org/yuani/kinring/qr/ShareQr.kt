package org.yuani.kinring.qr

import org.yuani.kinring.encoding.ShareCode
import org.yuani.kinring.sharing.KeyShare

/** Turns a share into the QR code printed on its card. */
object ShareQr {
    /**
     * The text a share's QR code carries: its share code without the
     * hyphens. Scanning it and passing the result to [ShareCode.decode]
     * gives back the share.
     */
    fun payload(share: KeyShare): String = ShareCode.encode(share).replace("-", "")

    /**
     * A share code uses only digits and upper-case letters, so it fits the
     * compact alphanumeric mode. A share of a 256-bit key becomes a
     * version 4 symbol, 33 modules per side, at medium error correction.
     */
    fun encode(share: KeyShare): QrCode = QrCode.encode(payload(share), ErrorCorrection.MEDIUM)
}
