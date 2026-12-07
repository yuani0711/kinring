package org.yuani.kinring

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import java.awt.Taskbar
import javax.imageio.ImageIO

fun main() {
    // macOS takes the Dock icon from the application, not from the window.
    Thread.currentThread().contextClassLoader.getResourceAsStream("kinring-icon.png")?.use { stream ->
        if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
            Taskbar.getTaskbar().iconImage = ImageIO.read(stream)
        }
    }
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Kinring",
            icon = painterResource("kinring-icon.png"),
        ) {
            App()
        }
    }
}
