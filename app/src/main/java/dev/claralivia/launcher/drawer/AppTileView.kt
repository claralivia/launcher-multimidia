package dev.claralivia.launcher.drawer

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import dev.claralivia.launcher.ui.Theme

/** A card with the app's icon and name; [unit] is one pixel of the design grid. */
@SuppressLint("ViewConstructor")
class AppTileView(context: Context, unit: Float) : LinearLayout(context) {
    private val icon = ImageView(context)
    private val label = TextView(context)

    init {
        fun px(value: Int) = (value * unit).toInt()
        orientation = VERTICAL
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            cornerRadius = 22 * unit
            setColor(Theme.CARD)
            setStroke(1, Theme.BORDER)
        }
        setPadding(px(10), 0, px(10), 0)
        addView(icon, LayoutParams(px(68), px(68)))
        label.apply {
            setTextColor(Theme.TEXT)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, 14 * unit)
            typeface = Theme.semiBold
            maxLines = 1
            gravity = Gravity.CENTER
            ellipsize = TextUtils.TruncateAt.END
        }
        addView(label, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(14) })
        layoutParams = AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(154))
    }

    fun bind(name: String, drawable: Drawable?) {
        label.text = name
        icon.setImageDrawable(drawable)
    }
}
