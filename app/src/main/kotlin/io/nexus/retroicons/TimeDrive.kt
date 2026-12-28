package io.nexus.retroicons

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import kotlin.math.*

// One scalable illustration shared by the console and the transition.
private fun DrawScope.coupe(x:Float,y:Float,w:Float,boost:Float) {
    val unit=w/180f
    val ice=Color(0xff58faff)
    withTransform({translate(x,y);scale(unit,unit,Offset.Zero)}){
        drawOval(Color(0x88040726),Offset(4f,45f),Size(168f,16f))
        for(i in 0..2) drawLine(if(i==1)Color.White else ice,Offset(14f,35f+i*4),Offset(-6f-boost*(58f+i*12),35f+i*4),2f)
        val hull=Path().apply{
            moveTo(4f,29f);lineTo(39f,24f);lineTo(62f,7f);lineTo(104f,7f)
            lineTo(134f,24f);lineTo(171f,31f);lineTo(177f,44f);lineTo(163f,49f)
            lineTo(12f,49f);close()
        }
        drawPath(hull,Brush.verticalGradient(0f to Color.White,.47f to Color(0xffa0c1ef),.52f to Color.White,1f to Color(0xff5863a2),startY=7f,endY=49f))
        drawPath(Path().apply{moveTo(48f,24f);lineTo(65f,10f);lineTo(102f,10f);lineTo(125f,24f);close()},Color(0xff15234c))
        drawLine(ice,Offset(83f,10f),Offset(80f,24f),2f)
        drawLine(Color(0xff222456),Offset(8f,37f),Offset(172f,37f),4f)
        drawLine(ice,Offset(14f,47f),Offset(163f,47f),2f)
        drawLine(Color(0xffff4383),Offset(6f,32f),Offset(24f,32f),5f)
        drawLine(Color.White,Offset(153f,33f),Offset(171f,33f),4f)
        for(i in 0..3) drawLine(ice,Offset(13f+6*i,17f),Offset(17f+6*i,26f),3f)
        for(cx in listOf(39f,139f)){
            val c=Offset(cx,46f)
            drawCircle(Color(0xff080d27),15f,c)
            drawCircle(ice,10f,c,style=Stroke(2f))
            drawCircle(Color(0xff96aadd),5f,c)
        }
    }
}

@Composable internal fun TimeConsole(label:String,year:Int,returning:Boolean,click:()->Unit){
    val shape=RoundedCornerShape(22.dp)
    Row(Modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(listOf(Color(0xff192558),Color(0xff402576),Color(0xff154e76))))
        .border(1.dp,Color(0xff829bec),shape).clickable(role=Role.Button,onClick=click)
        .padding(horizontal=14.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
        Canvas(Modifier.weight(.43f).height(66.dp)){
            val w=min(size.width*.93f,size.height*2.35f)
            drawCircle(Brush.radialGradient(listOf(Color(0x991acdea),Color.Transparent),center,w*.55f),w*.55f)
            for(i in 0..3)drawLine(Color(0x665ffbff),Offset(0f,size.height*(.75f+i*.06f)),Offset(size.width,size.height*(.75f+i*.06f)),1.dp.toPx())
            coupe(center.x-w/2,center.y-w*.18f,w,0f)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(.57f)){
            Text(if(returning)"2007  →  $year" else "$year  →  2007",fontFamily=FontFamily.Monospace,fontSize=13.sp,fontWeight=FontWeight.Bold,color=Color(0xff80fff2))
            Text(label,color=Color.White,fontWeight=FontWeight.Bold,fontSize=17.sp,lineHeight=22.sp)
        }
    }
}

@Composable internal fun TimeTransit(toPast:Boolean,year:Int,swap:()->Unit,done:()->Unit){
    val t=remember{Animatable(0f)}
    LaunchedEffect(Unit){
        t.animateTo(.5f,tween(440,easing=FastOutSlowInEasing))
        swap()
        t.animateTo(1f,tween(440,easing=LinearOutSlowInEasing))
        done()
    }
    Box(Modifier.fillMaxSize().clickable(interactionSource=remember{androidx.compose.foundation.interaction.MutableInteractionSource()},indication=null){},contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize()){
            val p=t.value
            val alpha=min(1f,min(p,1f-p)*5).coerceIn(0f,1f)
            drawRect(Color(0xff070e2c),alpha=alpha)
            val radius=size.maxDimension*.78f
            val origin=Offset(center.x,size.height*.43f)
            val cyan=Color(0xff61f3ff)
            repeat(72){i->
                val a=i*2.39996f
                val dir=Offset(cos(a),sin(a))
                val f=(i*.618f+p*1.6f)%1f
                val d=radius*f*f
                drawLine(if(i%3==0)Color(0xffd69aff) else cyan,origin+dir*d,origin+dir*(d*(1.08f+.32f*alpha)),(1f+f).dp.toPx(),alpha=alpha*f)
            }
            repeat(6){i->
                val f=(i/6f+p)%1f
                drawCircle(cyan,radius*f*f,origin,alpha=alpha*(1f-f)*.48f,style=Stroke(2.dp.toPx()))
            }
            val w=size.minDimension*.56f
            withTransform({translate(-w+p*(size.width+w),size.height*.57f)}){coupe(0f,0f,w,alpha)}
        }
        val p=t.value
        Text((2007+(year-2007)*(if(toPast)1f-p else p)).roundToInt().toString(),
            Modifier.graphicsLayer{alpha=min(1f,min(p,1f-p)*5)},fontFamily=FontFamily.Monospace,fontWeight=FontWeight.Bold,color=Color.White,fontSize=52.sp)
    }
}
