// SPDX-License-Identifier: GPL-3.0-or-later
// Adapted from KernelSU contributors, revision 6f02d30148555d8bed2ac4a2da8e8063013bfa59.
// Modified by Nexus Retro. See NOTICE for source paths and terms.
package io.nexus.retroicons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Pointer tracking is synchronous; only the final settle and press envelope animate. */
internal class DampedDragAnimation(
    private val motion:Boolean,
    private val animationScope:CoroutineScope,
    val initialValue:Float,
    val valueRange:ClosedRange<Float>,
    val visibilityThreshold:Float,
    val initialScale:Float,
    val pressedScale:Float,
    val canDrag:(Offset)->Boolean={true},
    val onDragStarted:DampedDragAnimation.(Offset)->Unit,
    val onDragStopped:DampedDragAnimation.()->Unit,
    val onDragCancelled:DampedDragAnimation.()->Unit=onDragStopped,
    val onDrag:DampedDragAnimation.(IntSize,Offset)->Unit,
){
    private var position by mutableFloatStateOf(initialValue)
    private var goal by mutableFloatStateOf(initialValue)
    private val pressure=Animatable(0f)
    private var settle:Job?=null
    private var pressJob:Job?=null
    val value:Float get()=position
    val targetValue:Float get()=goal
    val pressProgress:Float get()=pressure.value
    val scaleX:Float get()=initialScale+(pressedScale-initialScale)*pressProgress
    val scaleY:Float get()=scaleX
    val modifier:Modifier=Modifier.pointerInput(this){
        inspectDragGestures(
            onDragStart={down->down.consume();onDragStarted(down.position);press()},
            onDragEnd={up->up.consume();onDrag(size,up.position);onDragStopped();release()},
            onDragCancel={onDragCancelled();release()}
        ){change,_->
            if(canDrag(change.position)){change.consume();onDrag(size,change.position)}
        }
    }
    fun press(){setPressure(1f,90)}
    fun release(){setPressure(0f,170)}
    private fun setPressure(value:Float,duration:Int){
        pressJob?.cancel()
        if(motion)pressJob=animationScope.launch{
            pressure.animateTo(value,tween(duration,easing=FastOutSlowInEasing))
        }
    }
    fun updateValue(value:Float){
        settle?.cancel()
        val bounded=value.coerceIn(valueRange)
        goal=bounded
        position=bounded
    }
    fun animateToValue(value:Float){
        settle?.cancel()
        val bounded=value.coerceIn(valueRange)
        goal=bounded
        if(!motion){position=bounded;return}
        settle=animationScope.launch{
            Animatable(position,visibilityThreshold).animateTo(bounded,tween(215,easing=FastOutSlowInEasing)){
                position=this.value.coerceIn(valueRange)
            }
        }
    }
}
