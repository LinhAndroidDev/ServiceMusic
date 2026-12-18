package com.example.serviceandroid.custom

import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.drawable.Drawable
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.example.serviceandroid.R
import com.example.serviceandroid.data.auth.AuthUser
import com.google.android.material.bottomnavigation.BottomNavigationView

/**
 * Shows the signed-in user's photo (circle-cropped, never tinted) as the Profile tab icon,
 * or restores the default profile icon when [user] is null.
 */
fun BottomNavigationView.showProfileAvatar(user: AuthUser?) {
    val profileItem = menu.findItem(R.id.nav_profile) ?: return
    (getTag(R.id.nav_profile) as? CustomTarget<*>)?.let { Glide.with(this).clear(it) }
    setTag(R.id.nav_profile, null)

    if (user == null) {
        profileItem.setIcon(R.drawable.ic_profile)
        return
    }

    val size = resources.getDimensionPixelSize(R.dimen.bottom_nav_icon_size)
    val target = object : CustomTarget<Drawable>(size, size) {
        override fun onLoadStarted(placeholder: Drawable?) {
            placeholder?.let { profileItem.icon = UntintedDrawable(it) }
        }

        override fun onResourceReady(resource: Drawable, transition: Transition<in Drawable>?) {
            profileItem.icon = UntintedDrawable(resource)
        }

        override fun onLoadFailed(errorDrawable: Drawable?) {
            errorDrawable?.let { profileItem.icon = UntintedDrawable(it) }
        }

        override fun onLoadCleared(placeholder: Drawable?) = Unit
    }
    setTag(R.id.nav_profile, target)

    val fallback = Glide.with(this).load(R.drawable.img_avatar).circleCrop()
    Glide.with(this)
        .load(user.photoUrl)
        .circleCrop()
        .thumbnail(fallback)
        .error(fallback.clone())
        .into(target)
}

/**
 * Wraps an avatar so BottomNavigationView's itemIconTint cannot recolor it:
 * the photo keeps its colors in both checked and unchecked states.
 */
private class UntintedDrawable(private val inner: Drawable) : Drawable() {
    override fun draw(canvas: Canvas) = inner.draw(canvas)
    override fun onBoundsChange(bounds: Rect) {
        inner.bounds = bounds
    }
    override fun getIntrinsicWidth() = inner.intrinsicWidth
    override fun getIntrinsicHeight() = inner.intrinsicHeight
    override fun setAlpha(alpha: Int) {
        inner.alpha = alpha
    }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
    override fun mutate(): Drawable = this
    override fun getConstantState(): ConstantState? = null

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun setTint(tintColor: Int) = Unit
    override fun setTintList(tint: ColorStateList?) = Unit
    override fun setTintMode(tintMode: PorterDuff.Mode?) = Unit
}
