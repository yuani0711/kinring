package org.yuani.kinring.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.yuani.kinring.qr.QrCode
import org.yuani.kinring.qr.QrSvg

/** Draws a QR code, with its quiet zone, on a white square. */
@Composable
fun QrImage(code: QrCode, side: Dp = 168.dp) {
    Canvas(modifier = Modifier.size(side)) {
        val cells = code.size + 2 * QrSvg.QUIET_ZONE
        val cell = size.minDimension / cells
        drawRect(Color.White)
        // A slight overlap hides hairline seams between neighbouring modules.
        val module = Size(cell + 0.5f, cell + 0.5f)
        for (y in 0 until code.size) {
            for (x in 0 until code.size) {
                if (code.isDark(x, y)) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset((x + QrSvg.QUIET_ZONE) * cell, (y + QrSvg.QUIET_ZONE) * cell),
                        size = module,
                    )
                }
            }
        }
    }
}
