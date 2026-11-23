package vadiole.brick.ui.common

class Palette(val night: Boolean) {
    val background = if (night) 0xFF1B1B1D.toInt() else 0xFFE9E7E1.toInt()
    val text = if (night) 0xFFEDEDEB.toInt() else 0xFF1B1B1C.toInt()
    val secondary = if (night) 0xFF8D8D91.toInt() else 0xFF67666C.toInt()
    val track = if (night) 0xFF343437.toInt() else 0xFFD3D0C8.toInt()
    val card = if (night) 0xFF262628.toInt() else 0xFFF6F5F1.toInt()
    val raised = if (night) 0xFF4A4A4E.toInt() else 0xFFF6F5F1.toInt()
    val ripple = if (night) 0x29FFFFFF else 0x1F000000
    val accent = if (night) 0xFF2C7D58.toInt() else 0xFF156141.toInt()
    val lightInk = 0xFFF4F4F2.toInt()
}
