package com.mzpoolmaster.v3

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.*

/** Lightweight on-device heuristic detector. Results are suggestions and always remain editable. */
object BallDetector {
    data class Detection(val bounds: TableBounds, val balls: List<Ball>, val pockets: List<V2>)

    fun detect(bitmap: Bitmap): Detection {
        val scale = min(1f, 480f / max(bitmap.width, bitmap.height))
        val w = max(1, (bitmap.width * scale).toInt()); val h = max(1, (bitmap.height * scale).toInt())
        val small = Bitmap.createScaledBitmap(bitmap, w, h, true)
        var minX=w; var minY=h; var maxX=0; var maxY=0; var count=0
        for (y in 0 until h step 2) for (x in 0 until w step 2) {
            val c=small.getPixel(x,y); val hsv=FloatArray(3); Color.colorToHSV(c,hsv)
            if (hsv[0] in 75f..165f && hsv[1] > .18f && hsv[2] > .12f) { minX=min(minX,x); minY=min(minY,y); maxX=max(maxX,x); maxY=max(maxY,y); count++ }
        }
        if (count < 30 || maxX-minX < w*.25f || maxY-minY < h*.18f) { minX=(w*.06f).toInt(); minY=(h*.08f).toInt(); maxX=(w*.94f).toInt(); maxY=(h*.92f).toInt() }
        val sx=bitmap.width.toFloat()/w; val sy=bitmap.height.toFloat()/h
        val bounds=TableBounds(minX*sx,minY*sy,maxX*sx,maxY*sy)
        val pockets=listOf(V2(bounds.left,bounds.top),V2((bounds.left+bounds.right)/2,bounds.top),V2(bounds.right,bounds.top),V2(bounds.left,bounds.bottom),V2((bounds.left+bounds.right)/2,bounds.bottom),V2(bounds.right,bounds.bottom))
        val cell=max(3, min(w,h)/90); val seen=BooleanArray(w*h); val balls=mutableListOf<Ball>()
        for (y in minY until maxY step cell) for (x in minX until maxX step cell) {
            val idx=y*w+x; if(seen[idx]) continue
            val c=small.getPixel(x,y); val hsv=FloatArray(3); Color.colorToHSV(c,hsv)
            val white=hsv[1] < .22f && hsv[2] > .72f
            val vivid=hsv[1] > .42f && hsv[2] > .28f && !(hsv[0] in 75f..165f)
            if(!white && !vivid) continue
            var n=0; var sumX=0f; var sumY=0f; val q=ArrayDeque<Int>(); q.add(idx); seen[idx]=true
            while(q.isNotEmpty() && n<1800) {
                val a=q.removeFirst(); val ax=a%w; val ay=a/w; n++; sumX+=ax; sumY+=ay
                for(dy in -1..1) for(dx in -1..1) { val nx=ax+dx*cell; val ny=ay+dy*cell; if(nx !in minX until maxX || ny !in minY until maxY) continue
                    val ni=ny*w+nx; if(seen[ni]) continue
                    val nc=small.getPixel(nx,ny); val nh=FloatArray(3); Color.colorToHSV(nc,nh)
                    val ok=if(white) nh[1]<.3f && nh[2]>.65f else nh[1]>.35f && nh[2]>.22f && !(nh[0] in 75f..165f)
                    if(ok) { seen[ni]=true; q.add(ni) }
                }
            }
            val area=n*cell*cell; if(area !in 5..900) continue
            val px=(sumX/n)*sx; val py=(sumY/n)*sy; val radius=(sqrt(area.toDouble()/Math.PI).toFloat()*((sx+sy)/2f)).coerceIn(5f,22f)
            if(balls.none { (it.p-V2(px,py)).length()<radius*1.7f }) balls += Ball(V2(px,py),radius,white,if(white) Color.WHITE else c)
        }
        small.recycle()
        val cue=balls.firstOrNull { it.cue }
        if(cue==null && balls.isNotEmpty()) balls.minByOrNull { it.p.x }?.cue=true
        return Detection(bounds,balls.take(20),pockets)
    }
}
