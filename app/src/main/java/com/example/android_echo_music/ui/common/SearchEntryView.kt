package com.example.android_echo_music.ui.common

import android.content.Context
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.android_echo_music.R

/**
 * 顶部搜索入口（[C] 维护，仿 QQ 音乐）。
 *
 * 首页与本地音乐页都在标题上方放一个胶囊搜索条，点击进入搜索页；
 * 底部导航不再保留「搜索」标签，搜索页作为带返回的子页面展示。
 *
 * XML 用法：
 * ```xml
 * <com.example.android_echo_music.ui.common.SearchEntryView
 *     android:id="@+id/searchEntry"
 *     android:layout_width="match_parent"
 *     android:layout_height="@dimen/search_entry_height" />
 * ```
 */
class SearchEntryView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundResource(R.drawable.bg_search_entry)
        isClickable = true
        isFocusable = true

        LayoutInflater.from(context).inflate(R.layout.view_search_entry, this, true)
        applyRipple()
    }

    /** 首页与本地音乐页共用同一个搜索条，只改提示文案（搜网络 / 搜本地）。 */
    fun setHint(text: CharSequence) {
        findViewById<TextView>(R.id.searchEntryHint).text = text
    }

    /** 点击水波纹跟随主题色，深色模式与动态取色都不需要额外资源。 */
    private fun applyRipple() {
        val value = TypedValue()
        val resolved = context.theme.resolveAttribute(
            android.R.attr.selectableItemBackground,
            value,
            true
        )
        if (resolved) {
            foreground = ContextCompat.getDrawable(context, value.resourceId)
        }
    }
}