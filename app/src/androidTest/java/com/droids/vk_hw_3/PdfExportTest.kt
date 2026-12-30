package com.droids.vk_hw_3

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import com.droids.vk_hw_3.ui.splitSlides
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class PdfExportTest {
    @Test fun exportTwoSlides() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val slides = splitSlides("# Привет\nТекст\n---\n# Второй слайд\n- **Пример**")
        val file = File.createTempFile("slides", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { writePdf(context.resources, slides, Color.YELLOW, it) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            PdfRenderer(descriptor).use { pdf ->
                assertEquals(2, pdf.pageCount)
                for (i in slides.indices) {
                    pdf.openPage(i).use { page ->
                        assertEquals(1280, page.width)
                        assertEquals(720, page.height)
                        val image = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                        page.render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        assertEquals(Color.YELLOW, image.getPixel(10, 10))
                        assertTrue((70..180).any { y ->
                            (80..600).any { x -> Color.red(image.getPixel(x, y)) < 100 }
                        })
                    }
                }
            }
        } finally {
            file.delete()
        }
    }
}
