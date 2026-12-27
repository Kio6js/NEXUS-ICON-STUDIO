// SPDX-License-Identifier: GPL-3.0-or-later
// Glasmio / Glassgram expanded bottom navigation port, 2026-12-27.
// Copyright 2026 NEORUAA (Apache-2.0). See assets/glass-dock.
package io.nexus.retroicons
import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.roundToInt
private val ExpandedNavigationIconSize = 28.dp
private val ExpandedNavigationItemHeight = 50.dp
private val ExpandedNavigationItemMinWidth = 75.dp
private val NavigationItemIconClearance = 4.dp

private data class NavigationTabGeometry(val widthPx: Float, val stepPx: Float) {
    fun center(index: Float): Float = widthPx / 2f + index * stepPx

    fun labelMaxWidth(itemCount: Int, density: Density): Dp = with(density) {
        // Glass slots may overlap; captions must fit between neighboring centers.
        val available = if (itemCount > 1) minOf(widthPx, stepPx) else widthPx
        (available.toDp() - 4.dp).coerceAtLeast(1.dp)
    }
}

/** UIKit's vertical phone allocation when every intrinsic item width is at most 42 pt. */
internal fun nativeShortTabWidth(platterWidth: Float, itemCount: Int): Float {
    require(itemCount in 4..5)
    val inset = if (itemCount == 4) 24f else 15f
    val available = platterWidth - 2f * inset
    val gapCount = itemCount - 1
    if ((available - itemCount * 54f) / gapCount < 14f) {
        // The crowded allocation changes the content inset to 14, then outsets buttons
        // by 14 - 4. Keep this native branch instead of interpolating across its threshold.
        return (platterWidth - 28f) / itemCount + 20f
    }
    val contentOutset = inset - 4f
    val allocation = maxOf(
        minOf(54f, (available - 2f * gapCount) / itemCount),
        available / itemCount - contentOutset,
    )
    return allocation + 2f * contentOutset
}

internal fun nativeFourShortTabWidth(platterWidth: Float): Float = nativeShortTabWidth(platterWidth, 4)

private fun navigationTabGeometry(
    contentWidthPx: Float,
    itemCount: Int,
    minimumWidthPx: Float,
    protectedIconRadiusPx: Float,
    nativeShortItemWidthPx: Float? = null,
): NavigationTabGeometry {
    val availableWidth = contentWidthPx.coerceAtLeast(1f)
    // The fallback keeps width / 2 + protectedIconRadius inside the center-to-center step.
    val maximumWidth = if (itemCount > 1) {
        (2f * (availableWidth - (itemCount - 1) * protectedIconRadiusPx) / (itemCount + 1))
            .coerceIn(1f, availableWidth)
    } else availableWidth
    val width = if (nativeShortItemWidthPx != null) {
        nativeShortItemWidthPx.coerceIn(1f, availableWidth)
    } else {
        (availableWidth / itemCount)
            .coerceAtLeast(minimumWidthPx)
            .coerceAtMost(maximumWidth)
    }
    // Keep the outer edges inside the capsule; narrow bars overlap adjacent items.
    val step = if (itemCount > 1) (availableWidth - width) / (itemCount - 1) else 0f
    return NavigationTabGeometry(width, step)
}
internal fun navigationPlatterPressScale(
    expandedWidth: Float,
    expandedHeight: Float,
    compactSize: Float,
    compactProgress: Float,
    pressProgress: Float,
): Float {
    fun liftPoints(shortDimension: Float, longDimension: Float): Float =
        if (longDimension < 120f) 16f else 16f - 12f * ((shortDimension - 44f) / 116f).coerceIn(0f, 1f)

    val expandedLength = maxOf(expandedWidth, expandedHeight)
    val expandedLift = liftPoints(minOf(expandedWidth, expandedHeight), expandedLength)
    val compactLift = liftPoints(compactSize, compactSize)
    val progress = compactProgress.coerceIn(0f, 1f)
    val liftProgress = progress * progress * (3f - 2f * progress)
    // Normalize against the moving contour, including its overshoot, so the press
    // displacement follows the same geometry on both sides of the endpoint.
    val length = lerp(expandedLength, compactSize, compactProgress)
    return navigationPressScale(length, lerp(expandedLift, compactLift, liftProgress) * .5f, pressProgress)
}
fun navigationPressScale(width: Float, expansion: Float, press: Float): Float =
    1f + expansion * press / width.coerceAtLeast(1f)

/** The live lens, not the committed route, determines which tab is anchored. */
fun navigationTabPanelScale(
    index: Int,
    lensPosition: Float,
    panelScale: Float,
    lensAnchoring: Float = 1f,
): Float {
    val distance = kotlin.math.abs(lensPosition - index).coerceIn(0f, 1f)
    val follow = distance * distance * (3f - 2f * distance)
    return panelScale - (panelScale - 1f) * (1f - follow) * lensAnchoring
}

@Composable
internal fun GlasmioNavigationBar(labels:List<String>,glyphs:List<String>,index:Int,
    surface:Int,normal:Int,accent:Int,night:Boolean,glass:Boolean,animate:Boolean,
    strength:Float,ticks:Boolean,onSelected:(Int)->Unit) {
    val density = LocalDensity.current
    val px=density.density
    val rtl=LocalLayoutDirection.current==LayoutDirection.Rtl
    val view=LocalView.current
    val current by rememberUpdatedState(index)
    val choose by rememberUpdatedState(onSelected)
    val haptic by rememberUpdatedState(ticks)
    val scope=rememberCoroutineScope()
    BoxWithConstraints(Modifier.fillMaxSize().padding(4.dp)) {
        val w=constraints.maxWidth.toFloat()
        val h=constraints.maxHeight.toFloat()
        if(w<4 || h<1) return@BoxWithConstraints
        val tabs=remember(w,density) {
            navigationTabGeometry(w,4,ExpandedNavigationItemMinWidth.value*px,
                (ExpandedNavigationIconSize.value/2+NavigationItemIconClearance.value)*px,
                (nativeFourShortTabWidth(w/px+8f)*px).takeIf { w/px>=264 && density.fontScale<=1.05f })
        }
        val step=tabs.stepPx.coerceAtLeast(1f)
        val labelWidth=tabs.labelMaxWidth(4,density)
        val width=tabs.widthPx
        val selectionMotion=remember(scope,tabs,h,rtl,animate,px) {
            NexusTabMotion(scope,false,px,tabs.center(current.toFloat()),width,h)
        }
        var held by remember(selectionMotion){mutableStateOf(false)}
        fun logicalTouchX(x:Float)=if(rtl)w-x else x
        fun touchedIndex(x:Float)=((x-width/2)/step).roundToInt().coerceIn(0,3)
        fun selectSurface(i:Int) {
            val center=tabs.center(i.toFloat())
            if(animate)selectionMotion.moveTo(center,width) else selectionMotion.snapTo(center,width)
        }
        LaunchedEffect(selectionMotion,index){if(!held)selectSurface(index)}
        val input=Modifier.pointerInput(selectionMotion) {
            var anchor=0f
            var last=current
            inspectDragGestures(
                onDragStart={ down ->
                    down.consume()
                    held=true
                    val x=logicalTouchX(down.position.x)
                    last=touchedIndex(x)
                    anchor=((x-tabs.center(last.toFloat()))/width).coerceIn(-.5f,.5f)
                    if(animate)selectionMotion.press()
                    selectSurface(last)
                },
                onDragEnd={ up ->
                    up.consume()
                    held=false
                    val dest=touchedIndex(logicalTouchX(up.position.x))
                    selectSurface(dest)
                    if(animate)selectionMotion.release()
                    choose(dest)
                },
                onDragCancel={held=false;selectSurface(current);selectionMotion.cancelPress()}
            ){change,_ ->
                change.consume()
                val x=logicalTouchX(change.position.x)
                val center=(x-anchor*width*.35f).coerceIn(tabs.center(0f),tabs.center(3f))
                val next=touchedIndex(x)
                if(haptic && next!=last)view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                last=next
                if(animate)selectionMotion.moveTo(center,width,true) else selectSurface(next)
            }
        }
        val preview by remember(selectionMotion){derivedStateOf{touchedIndex(selectionMotion.centerPx)}}
        val tint=Color(accent)
        val lens=remember(surface,tint,night,glass){
            val base=androidx.compose.ui.graphics.lerp(Color(surface),Color(normal),if(night).17f else .09f)
            Brush.verticalGradient(listOf(base.copy(alpha=if(glass).86f else 1f),base.copy(alpha=if(glass).66f else 1f)))
        }
        val rim=remember(tint,night){Brush.verticalGradient(listOf(Color.White.copy(alpha=if(night).4f else .86f),Color.White.copy(alpha=.04f),tint.copy(alpha=.24f)))}
        Box(Modifier.fillMaxSize().selectableGroup().then(input)){
            Box(Modifier.width((width/px).dp).fillMaxHeight().graphicsLayer{
                val press=selectionMotion.pressProgress*strength
                val panel=navigationPlatterPressScale(w/px,h/px,44f,0f,press)
                alpha=1f-selectionMotion.pressProgress.coerceIn(0f,1f)
                scaleX=panel*(1f+(selectionMotion.scaleX-1f)*strength)
                scaleY=panel*(1f+(selectionMotion.scaleY-1f)*strength)
                val left=selectionMotion.centerPx-size.width*.5f+selectionMotion.flexOffsetPx*strength
                translationX=(if(rtl)-1f else 1f)*left.coerceIn(0f,(w-size.width).coerceAtLeast(0f))
                shadowElevation=press*3.dp.toPx()
                shape=CircleShape
                clip=true
            }.background(lens,CircleShape).border(1.dp,rim,CircleShape))
            // The moving lens splits adjacent labels at the optical boundary.
            Box(Modifier.fillMaxSize().drawWithCache {
                val optics=DockLoupe(view.context,w,h,width,step,px,density.fontScale,
                    labels.toTypedArray(),glyphs.toTypedArray(),rtl,if(night)0xff71c8ff.toInt() else 0xff1284ce.toInt(),night)
                onDrawWithContent {
                    val lift=selectionMotion.pressProgress.coerceIn(0f,1f)
                    if(lift<.01f || !animate) drawContent()
                    else drawIntoCanvas { target ->
                        val c=target.nativeCanvas
                        val pos=selectionMotion.centerPx+selectionMotion.flexOffsetPx*strength
                        val x=if(rtl)w-pos else pos
                        val rx=width*(.49f+.16f*lift)*selectionMotion.scaleX.coerceIn(.87f,1.21f)
                        val ry=h*(.49f+.07f*lift)*selectionMotion.scaleY.coerceIn(.94f,1.05f)
                        optics.prepare(x,rx,ry,lift)
                        c.save()
                        c.clipPath(optics.outline,android.graphics.Region.Op.DIFFERENCE)
                        this@onDrawWithContent.drawContent()
                        c.restore()
                        optics.draw(c)
                    }
                }
            }){
            for(i in labels.indices){
                val active=i==preview && !held
                val ink=if(active)(if(night)0xff71c8ff.toInt() else 0xff1284ce.toInt()) else normal
                val center=tabs.center(i.toFloat())
                val left=if(i==0)0f else center-step/2
                val right=if(i==3)w else center+step/2
                Box(Modifier.offset{IntOffset(left.roundToInt(),0)}.width(((right-left)/px).dp).fillMaxHeight()
                    .selectable(selected=index==i,interactionSource=remember { androidx.compose.foundation.interaction.MutableInteractionSource() },indication=null,role=Role.Tab,onClick={choose(i)}), contentAlignment=Alignment.Center){
                    Column(Modifier.offset{IntOffset((center-(left+right)*.5f).roundToInt(),0)}
                        .graphicsLayer{
                            val pos=(selectionMotion.centerPx-width*.5f)/step
                            val lift=selectionMotion.pressProgress*strength
                            val panel=navigationPlatterPressScale(w/px,h/px,44f,0f,lift)
                            scaleX=navigationTabPanelScale(i,pos,panel)+.07f*lift*(1f-kotlin.math.abs(pos-i)).coerceIn(0f,1f)
                            scaleY=scaleX
                        },horizontalAlignment=Alignment.CenterHorizontally){
                        AndroidView(factory={MaterialSkin.Glyph(it,glyphs[i],ink)},update={it.update(ink,false)},
                            modifier=Modifier.size(if(density.fontScale>1.3f)22.dp else ExpandedNavigationIconSize))
                        Text(labels[i],color=Color(ink),fontSize=10.sp,lineHeight=12.sp,maxLines=1,
                            fontWeight=if(active)FontWeight.SemiBold else FontWeight.Medium,
                            overflow=TextOverflow.Ellipsis,modifier=Modifier.widthIn(max=labelWidth))
                    }
                }
            }
        }
    }
}
}
