package com.emp.qscan

import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.emp.qscan.ui.qrScanner
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/** The bundled ML Kit model reads the printed test codes with no module download. */
@RunWith(AndroidJUnit4::class)
class QrDecodeTest {
    @Test
    fun readsTestCodes() {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val expected = mapOf(
            "01-pregled.png" to Task.INSPECT,
            "02-premik.png" to Task.MOVE,
            "03-odprema.png" to Task.SHIP,
            "04-napacna-verzija.png" to null,
            "05-ni-qscan.png" to null,
        )
        qrScanner().use { scanner ->
            expected.forEach { (file, task) ->
                val bitmap = assets.open(file).use(BitmapFactory::decodeStream)
                val codes = Tasks.await(scanner.process(InputImage.fromBitmap(bitmap, 0)), 30, TimeUnit.SECONDS)
                assertEquals(file, 1, codes.size)
                assertEquals(file, task, codes[0].rawValue?.let(::parsePackage)?.task)
            }
        }
    }
}
