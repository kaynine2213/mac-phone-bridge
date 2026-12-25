package io.github.anmirror.phone.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Signed once with the real key, so this also proves the key in the app is the right one. */
class UpdateManifestTest {
    private val body = """
android.build=10020
android.version=0.2.20
android.url=https://raw.githubusercontent.com/kaynine2213/mac-phone-bridge/updates/Pocket.apk
android.sha256=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa
android.size=5
note=One
note=Two = 2
""".trimStart('\n')
    private val signature = "a1VaMFtbANrKYOESiBO0j+Jtfc1pjmYehiU8DmII+kKKxE2AutDWM4WoAK9hC4Unpj6PDXmJIQOqRD/d0d6A/DwKylrLMs364LxcJ6kgyJ0evRmgErIM/2fvM5TRJyFnSdOc6djwy3+62GJWP6GLRzS/+SzKsHCbcvvIG+h350q1iLxp48krBbR98Yt/c5MecmY6/BhIS2sg26qb4PAvpkolAfvgvftWNsKMBOs7DANmIQfYssnM+fDsrj/1W4TQZNsp5l5GjZAocPzlNvSKkOSPdfoYUX+5QetYFMXhMBke9xWjjeJR3sKm8cYognnVHuW7sPne7wiA4qSo2DxCt5sZ3aiW0/VZF6vOL5Esmo7qj0xk7jQ8cA68Js7vqNnVj5fuuQx6H/dbQnXPt0b5U/drmdYCYLIDojQurBhVYeYpsA0AiW/SWwLXOaNmX5fXg5ggOamZOzZ0lVDgj3Tlrm6eTQA5M+coj+YLFHeH3y8Ua765ULRLUOQ9ISo4v4UA/K7VUuK/JFW4g6R2zWKyPjN9dO6OeoKulW5kp0unvhO1GtK04LwF4cItzs+MhBWcik8Fl8jfkcoHjfM5QpzJSacAjbx6OvRyjXJ0FNmdKUmPnx1QEdyeNPFBF3ciTKu/MKWvF7oHjiPGbpnNZl/vMK74hk78zXsMEysAknOz5wA="

    @Test
    fun aSignedFileIsRead() {
        val info = assertNotNull(UpdateManifest.parse("signature=$signature\n$body"))
        assertEquals(10020, info.code)
        assertEquals("0.2.20", info.version)
        assertEquals(listOf("One", "Two = 2"), info.notes)
    }

    @Test
    fun anythingChangedIsRefused() {
        assertNull(UpdateManifest.parse("signature=$signature\n" + body.replace("10020", "10021")))
        assertNull(UpdateManifest.parse("signature=AAAA\n$body"))
        assertNull(UpdateManifest.parse(body))
        assertNull(UpdateManifest.parse(""))
    }
}
