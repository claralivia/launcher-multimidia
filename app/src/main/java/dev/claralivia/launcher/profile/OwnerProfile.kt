package dev.claralivia.launcher.profile

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.util.Properties

/**
 * Who the launcher belongs to. Read from `assets/profile.properties`, which is kept out of version control;
 * the committed example is used when it is missing. Photo and QR code are optional for the same reason.
 */
data class OwnerProfile(
    val firstName: String,
    val lastName: String,
    val website: String,
    val instagram: String,
    val email: String,
    val carModel: String,
) {
    companion object {
        private const val PHOTO = "owner_photo.jpg"
        private const val QR_CODE = "owner_qr.png"

        fun load(assets: AssetManager): OwnerProfile {
            val values = Properties()
            val name = listOf("profile.properties", "profile.example.properties").first { it in assets.list("").orEmpty() }
            assets.open(name).reader(Charsets.UTF_8).use(values::load)
            fun value(key: String) = values.getProperty(key, "").trim()
            return OwnerProfile(
                value("first_name"), value("last_name"), value("website"),
                value("instagram"), value("email"), value("car_model"),
            )
        }

        fun photo(assets: AssetManager): Bitmap? = bitmap(assets, PHOTO)

        fun qrCode(assets: AssetManager): Bitmap? = bitmap(assets, QR_CODE)

        private fun bitmap(assets: AssetManager, name: String): Bitmap? =
            if (name in assets.list("").orEmpty()) assets.open(name).use(BitmapFactory::decodeStream) else null
    }
}
