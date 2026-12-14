package com.bibliovinilo.ui.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

/** Dibuja códigos EAN-13 y EAN-8 de verdad (patrones GS1) para probar ML Kit sin cámara. */
object BarcodeImages {

    private val L = listOf("0001101", "0011001", "0010011", "0111101", "0100011", "0110001", "0101111", "0111011", "0110111", "0001011")
    private val G = listOf("0100111", "0110011", "0011011", "0100001", "0011101", "0111001", "0000101", "0010001", "0001001", "0010111")
    private val R = listOf("1110010", "1100110", "1101100", "1000010", "1011100", "1001110", "1010000", "1000100", "1001000", "1110100")
    private val PARITY = listOf("LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG", "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL")

    fun ean13Modules(code: String): String {
        require(code.length == 13)
        val d = code.map { it - '0' }
        val parity = PARITY[d[0]]
        val left = (1..6).joinToString("") { i -> if (parity[i - 1] == 'L') L[d[i]] else G[d[i]] }
        val right = (7..12).joinToString("") { R[d[it]] }
        return "101${left}01010${right}101"
    }

    fun ean8Modules(code: String): String {
        require(code.length == 8)
        val d = code.map { it - '0' }
        return "101" + (0..3).joinToString("") { L[d[it]] } + "01010" + (4..7).joinToString("") { R[d[it]] } + "101"
    }

    /** Barras negras sobre blanco con zona de silencio, como la etiqueta de una funda. */
    fun render(modules: String, moduleWidth: Int = 6, height: Int = 300, quietModules: Int = 12): Bitmap {
        val width = (modules.length + quietModules * 2) * moduleWidth
        val bitmap = Bitmap.createBitmap(width, height + 80, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint().apply { color = Color.BLACK }
        modules.forEachIndexed { i, bit ->
            if (bit == '1') {
                val x = ((quietModules + i) * moduleWidth).toFloat()
                canvas.drawRect(x, 40f, x + moduleWidth, 40f + height, paint)
            }
        }
        return bitmap
    }
}
