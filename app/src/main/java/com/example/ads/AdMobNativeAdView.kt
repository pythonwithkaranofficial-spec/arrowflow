package com.example.ads

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

/**
 * Policy-compliant AdMob Native Ad Composable.
 * Features standard 'Ad' badge attribution, headline, body description, icon and call-to-action button.
 */
@Composable
fun AdMobNativeAdCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nativeAdState by remember { mutableStateOf<NativeAd?>(null) }

    LaunchedEffect(Unit) {
        AdMobManager.loadNativeAd(
            context = context,
            onLoaded = { ad ->
                nativeAdState = ad
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            nativeAdState?.destroy()
        }
    }

    nativeAdState?.let { ad ->
        Surface(
            color = Color(0xFFF8FAFC),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 2.dp,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("native_ad_card")
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                factory = { ctx ->
                    createNativeAdLayout(ctx, ad)
                },
                update = { view ->
                    populateNativeAd(view, ad)
                }
            )
        }
    }
}

private fun createNativeAdLayout(context: Context, nativeAd: NativeAd): NativeAdView {
    val nativeAdView = NativeAdView(context)
    nativeAdView.layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    val container = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpToPx(context, 14), dpToPx(context, 10), dpToPx(context, 14), dpToPx(context, 12))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    // Top Header: "Ad" badge + Advertiser name
    val headerLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    // Ad Attribution Badge (Strict AdMob policy requirement)
    val adBadge = TextView(context).apply {
        text = "Ad"
        textSize = 10f
        setTypeface(null, Typeface.BOLD)
        setTextColor(android.graphics.Color.WHITE)
        setBackgroundColor(android.graphics.Color.parseColor("#F59E0B"))
        setPadding(dpToPx(context, 5), dpToPx(context, 1), dpToPx(context, 5), dpToPx(context, 1))
    }
    headerLayout.addView(adBadge)

    val advertiserText = TextView(context).apply {
        textSize = 12f
        setTextColor(android.graphics.Color.parseColor("#64748B"))
        setPadding(dpToPx(context, 8), 0, 0, 0)
    }
    nativeAdView.advertiserView = advertiserText
    headerLayout.addView(advertiserText)
    container.addView(headerLayout)

    // Main MediaView for Image / Video assets (AdMob Native validator requirement)
    val mediaView = MediaView(context).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dpToPx(context, 140)
        ).apply {
            setMargins(0, dpToPx(context, 8), 0, dpToPx(context, 6))
        }
    }
    nativeAdView.mediaView = mediaView
    container.addView(mediaView)

    // Mid Row: Icon + Headline + Body + CTA Button
    val contentRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dpToPx(context, 4), 0, dpToPx(context, 4))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    val iconView = ImageView(context).apply {
        layoutParams = LinearLayout.LayoutParams(dpToPx(context, 40), dpToPx(context, 40))
        scaleType = ImageView.ScaleType.FIT_CENTER
    }
    nativeAdView.iconView = iconView
    contentRow.addView(iconView)

    val textCol = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dpToPx(context, 10), 0, dpToPx(context, 10), 0)
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }

    val headlineText = TextView(context).apply {
        textSize = 14f
        setTypeface(null, Typeface.BOLD)
        setTextColor(android.graphics.Color.parseColor("#0F172A"))
        maxLines = 1
    }
    nativeAdView.headlineView = headlineText
    textCol.addView(headlineText)

    val bodyText = TextView(context).apply {
        textSize = 12f
        setTextColor(android.graphics.Color.parseColor("#475569"))
        maxLines = 2
    }
    nativeAdView.bodyView = bodyText
    textCol.addView(bodyText)
    contentRow.addView(textCol)

    // CTA Button
    val ctaButton = Button(context).apply {
        textSize = 12f
        setTypeface(null, Typeface.BOLD)
        setTextColor(android.graphics.Color.WHITE)
        setBackgroundColor(android.graphics.Color.parseColor("#0284C7"))
        isAllCaps = false
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            dpToPx(context, 38)
        )
    }
    nativeAdView.callToActionView = ctaButton
    contentRow.addView(ctaButton)

    container.addView(contentRow)
    nativeAdView.addView(container)

    populateNativeAd(nativeAdView, nativeAd)
    return nativeAdView
}

private fun populateNativeAd(nativeAdView: NativeAdView, nativeAd: NativeAd) {
    (nativeAdView.headlineView as? TextView)?.text = nativeAd.headline
    (nativeAdView.bodyView as? TextView)?.text = nativeAd.body

    // MediaView binding (Satisfies AdMob native ad validator)
    val mediaView = nativeAdView.mediaView
    if (mediaView != null) {
        val mediaContent = nativeAd.mediaContent
        if (mediaContent != null) {
            mediaView.mediaContent = mediaContent
            mediaView.setImageScaleType(ImageView.ScaleType.CENTER_CROP)
            mediaView.visibility = View.VISIBLE
        } else {
            mediaView.visibility = View.GONE
        }
    }

    val icon = nativeAd.icon
    val iconView = nativeAdView.iconView as? ImageView
    if (icon != null && iconView != null) {
        iconView.setImageDrawable(icon.drawable)
        iconView.visibility = View.VISIBLE
    } else {
        iconView?.visibility = View.GONE
    }

    val cta = nativeAd.callToAction
    val ctaButton = nativeAdView.callToActionView as? Button
    if (!cta.isNullOrEmpty() && ctaButton != null) {
        ctaButton.text = cta
        ctaButton.visibility = View.VISIBLE
    } else {
        ctaButton?.visibility = View.GONE
    }

    val advertiser = nativeAd.advertiser
    val advertiserView = nativeAdView.advertiserView as? TextView
    if (!advertiser.isNullOrEmpty() && advertiserView != null) {
        advertiserView.text = advertiser
        advertiserView.visibility = View.VISIBLE
    } else {
        advertiserView?.visibility = View.GONE
    }

    nativeAdView.setNativeAd(nativeAd)
}

private fun dpToPx(context: Context, dp: Int): Int {
    val density = context.resources.displayMetrics.density
    return (dp * density).toInt()
}
