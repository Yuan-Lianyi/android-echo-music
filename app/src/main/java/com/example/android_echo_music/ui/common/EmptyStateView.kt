package com.example.android_echo_music.ui.common

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.content.res.use
import androidx.core.view.isVisible
import com.example.android_echo_music.R
import com.google.android.material.button.MaterialButton

/**
 * 统一空态 / 错误态组件（[C] 维护，W4）。
 *
 * 图标 + 标题 + 说明 +（可选）操作按钮，各页面不再各写一段 TextView。
 * 颜色全部走主题属性，浅色 / 深色模式与动态取色都能自动适配。
 *
 * XML 用法：
 * ```xml
 * <com.example.android_echo_music.ui.common.EmptyStateView
 *     android:id="@+id/songEmpty"
 *     android:layout_width="wrap_content"
 *     android:layout_height="wrap_content"
 *     app:emptyIcon="@drawable/ic_music_note"
 *     app:emptyTitle="@string/empty_library_title"
 *     app:emptySubtitle="@string/empty_library_subtitle" />
 * ```
 */
class EmptyStateView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val iconContainer: View
    private val iconView: ImageView
    private val titleView: TextView
    private val subtitleView: TextView
    private val actionButton: MaterialButton

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER

        LayoutInflater.from(context).inflate(R.layout.view_empty_state, this, true)
        iconContainer = findViewById(R.id.emptyIconContainer)
        iconView = findViewById(R.id.emptyIcon)
        titleView = findViewById(R.id.emptyTitle)
        subtitleView = findViewById(R.id.emptySubtitle)
        actionButton = findViewById(R.id.emptyAction)

        // 调用方没显式设置 padding 时给一个默认留白，避免空态贴边
        if (paddingLeft == 0 && paddingTop == 0 && paddingRight == 0 && paddingBottom == 0) {
            val padding = resources.getDimensionPixelSize(R.dimen.spacing_large)
            setPadding(padding, padding, padding, padding)
        }

        context.obtainStyledAttributes(attrs, R.styleable.EmptyStateView).use { typedArray ->
            val iconRes = typedArray.getResourceId(R.styleable.EmptyStateView_emptyIcon, 0)
            if (iconRes != 0) {
                iconView.setImageResource(iconRes)
            } else {
                iconContainer.isVisible = false
            }
            titleView.text = typedArray.getString(R.styleable.EmptyStateView_emptyTitle)
            subtitleView.text = typedArray.getString(R.styleable.EmptyStateView_emptySubtitle)
            actionButton.text = typedArray.getString(R.styleable.EmptyStateView_emptyActionText)
        }
        subtitleView.isVisible = !subtitleView.text.isNullOrBlank()
        actionButton.isVisible = !actionButton.text.isNullOrBlank()
    }

    /** 代码里动态改文案（如搜索无结果的「没有找到「关键词」」）。 */
    fun setContent(
        @DrawableRes iconRes: Int,
        title: CharSequence,
        subtitle: CharSequence? = null
    ) {
        iconView.setImageResource(iconRes)
        iconContainer.isVisible = true
        titleView.text = title
        subtitleView.text = subtitle ?: ""
        subtitleView.isVisible = !subtitle.isNullOrBlank()
    }

    /** 空态里的主操作，例如错误态的「重试」。 */
    fun setAction(text: CharSequence, onClick: () -> Unit) {
        actionButton.text = text
        actionButton.isVisible = true
        actionButton.setOnClickListener { onClick() }
    }

    /** 没有操作按钮时隐藏，避免空白占位。 */
    fun clearAction() {
        actionButton.setOnClickListener(null)
        actionButton.text = null
        actionButton.isVisible = false
    }
}