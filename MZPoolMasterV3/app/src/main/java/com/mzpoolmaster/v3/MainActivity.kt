package com.mzpoolmaster.v3

import android.app.*
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import kotlin.math.*

class MainActivity : ComponentActivity() {
    private lateinit var board: PoolBoardView
    private lateinit var status: TextView
    private var mode = ShotMode.DIRECT
    private val prefs by lazy { getSharedPreferences("mz_settings", MODE_PRIVATE) }
    private val importImage = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? -> uri?.let { loadImage(it) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor=Color.rgb(12,17,26); window.navigationBarColor=Color.rgb(12,17,26)
        buildUi()
    }

    private fun buildUi() {
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(12,17,26)) }
        val header=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; setPadding(14,7,14,7); setBackgroundColor(Color.rgb(19,27,40)) }
        val logo=LogoView(this); header.addView(logo,LinearLayout.LayoutParams(46,46))
        val title=TextView(this).apply { text="MZ POOL MASTER"; setTextColor(Color.WHITE); textSize=16f; setTypeface(null,1); letterSpacing=.08f; setPadding(10,0,0,0) }
        header.addView(title,LinearLayout.LayoutParams(0, -2,1f))
        val import=makeButton("IMPORT",true) { importImage.launch(arrayOf("image/*")) }; header.addView(import)
        val help=makeButton("?",false) { showHelp() }; header.addView(help)
        root.addView(header)
        board=PoolBoardView(this).apply { setStateListener { updateStatus() } }
        root.addView(board,LinearLayout.LayoutParams(-1,0,1f))
        val bar=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; setPadding(7,6,7,6); setBackgroundColor(Color.rgb(19,27,40)) }
        val modes=listOf("DIRECT" to ShotMode.DIRECT,"3-LINE" to ShotMode.THREE_LINE,"BANK" to ShotMode.BANK,"KICK" to ShotMode.KICK)
        modes.forEach { (label,m)-> bar.addView(makeButton(label,mode==m){mode=m;board.mode=m;board.invalidate();updateStatus()},LinearLayout.LayoutParams(0,48,1f).apply { setMargins(3,0,3,0) }) }
        bar.addView(makeButton("BALL +") { board.addBall() },LinearLayout.LayoutParams(0,48,1f).apply { setMargins(3,0,3,0) })
        bar.addView(makeButton("BALL −") { board.removeBall() },LinearLayout.LayoutParams(0,48,1f).apply { setMargins(3,0,3,0) })
        bar.addView(makeButton("ZOOM +") { board.zoomBy(1.15f) },LinearLayout.LayoutParams(0,48,1f).apply { setMargins(3,0,3,0) })
        bar.addView(makeButton("ZOOM −") { board.zoomBy(.87f) },LinearLayout.LayoutParams(0,48,1f).apply { setMargins(3,0,3,0) })
        bar.addView(makeButton("SETTINGS") { showSettings() },LinearLayout.LayoutParams(0,48,1f).apply { setMargins(3,0,3,0) })
        bar.addView(makeButton("RESET") { board.reset() },LinearLayout.LayoutParams(0,48,1f).apply { setMargins(3,0,3,0) })
        root.addView(bar)
        status=TextView(this).apply { text="Import a table screenshot or use the practice layout · Drag balls to adjust"; setTextColor(Color.rgb(130,160,185)); textSize=11f; gravity=Gravity.CENTER; setPadding(4,5,4,5) }
        root.addView(status)
        setContentView(root)
        board.lineLength=prefs.getFloat("length",1.5f); board.lineWidth=prefs.getFloat("width",3f)
        board.showCue=prefs.getBoolean("cue",true); board.showObject=prefs.getBoolean("object",true); board.showTarget=prefs.getBoolean("target",true)
    }

    private fun makeButton(label:String, selected:Boolean=false, action:()->Unit): Button = Button(this).apply {
        text=label; textSize=10f; isAllCaps=false; setTextColor(if(selected) Color.BLACK else Color.rgb(205,225,240)); backgroundTintList=ContextCompat.getColorStateList(this@MainActivity, if(selected) android.R.color.holo_blue_light else android.R.color.darker_gray)
        setOnClickListener { action() }
    }
    private fun updateStatus() { status.text="${mode.name.replace('_',' ')}  ·  ${board.balls.size} balls  ·  ${board.selectedInfo()}" }

    private fun loadImage(uri:Uri) {
        try {
            contentResolver.openInputStream(uri).use { stream ->
                val bitmap=BitmapFactory.decodeStream(stream) ?: throw IllegalArgumentException("Unsupported image")
                board.setImage(bitmap)
                val d=BallDetector.detect(bitmap); board.setDetection(d)
                updateStatus()
            }
        } catch(e:Exception) { Toast.makeText(this,"Could not open this image: ${e.message}",Toast.LENGTH_LONG).show() }
    }

    private fun showSettings() {
        val panel=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(20,8,20,8) }
        fun check(label:String, initial:Boolean, apply:(Boolean)->Unit) { val c=CheckBox(this).apply { text=label; isChecked=initial; setTextColor(Color.WHITE); buttonTintList=android.content.res.ColorStateList.valueOf(Color.CYAN); setOnCheckedChangeListener { _,v->apply(v) } }; panel.addView(c) }
        panel.setBackgroundColor(Color.rgb(25,34,49))
        check("Cue-ball guideline",board.showCue){board.showCue=it;board.invalidate()}
        check("Object-ball guideline",board.showObject){board.showObject=it;board.invalidate()}
        check("Target direction line",board.showTarget){board.showTarget=it;board.invalidate()}
        check("Show floating controls",board.showControls){board.showControls=it;board.invalidate()}
        fun slider(label:String,min:Int,max:Int,initial:Int,change:(Int)->Unit) { panel.addView(TextView(this).apply { text=label;setTextColor(Color.LTGRAY) }); panel.addView(SeekBar(this).apply { this.max=max-min; progress=initial-min; setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener { override fun onProgressChanged(s:SeekBar?,p:Int,u:Boolean)=change(p+min); override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){} }) }) }
        slider("Guideline length",50,300,(board.lineLength*100).toInt()){board.lineLength=it/100f;board.invalidate();prefs.edit().putFloat("length",board.lineLength).apply()}
        slider("Line thickness",1,10,board.lineWidth.toInt()){board.lineWidth=it.toFloat();board.invalidate();prefs.edit().putFloat("width",board.lineWidth).apply()}
        val colors= listOf("Cyan" to Color.CYAN,"Blue" to Color.rgb(50,130,255),"Lime" to Color.rgb(120,255,120),"Orange" to Color.rgb(255,180,60))
        fun colorPicker(label:String, apply:(Int)->Unit) { panel.addView(TextView(this).apply { text=label;setTextColor(Color.LTGRAY) }); val row=LinearLayout(this); colors.forEach { (n,c)-> row.addView(makeButton(n){apply(c);board.invalidate()},LinearLayout.LayoutParams(0,40,1f)) };panel.addView(row) }
        colorPicker("Cue-ball line color") { board.cueColor=it }
        colorPicker("Object-ball line color") { board.objectColor=it }
        colorPicker("Target direction color") { board.targetColor=it }
        AlertDialog.Builder(this).setTitle("Aiming controls").setView(ScrollView(this).apply { addView(panel) }).setPositiveButton("SAVE"){_,_->prefs.edit().putBoolean("cue",board.showCue).putBoolean("object",board.showObject).putBoolean("target",board.showTarget).apply()}.setNegativeButton("CLOSE",null).show().window?.setBackgroundDrawableResource(android.R.color.background_dark)
    }

    private fun showHelp() {
        AlertDialog.Builder(this).setTitle("MZ Pool Master V3 · Quick guide")
            .setMessage("1. IMPORT a pool-table screenshot.\n2. AUTO DETECTION suggests table bounds and ball positions; correct them by dragging.\n3. Tap a ball to select it; tap again to mark it as cue ball. Use BALL + to add a ball.\n4. Select a pocket by tapping near one of the six pocket markers.\n5. Choose DIRECT, 3-LINE, BANK or KICK.\n6. SETTINGS controls line visibility, color, length and thickness.\n\nDetection is heuristic and can be inaccurate. Manually correct every position before relying on a shot guide. This is a standalone screenshot practice tool; it does not interact with other apps or live games.")
            .setPositiveButton("GOT IT",null).show()
    }
}

class LogoView(c:android.content.Context):View(c) {
    private val p=Paint(3)
    override fun onDraw(c:Canvas) { val r=width/2f; p.color=Color.rgb(12,30,48); c.drawCircle(r,r,r,p); p.color=Color.CYAN;p.style=Paint.Style.STROKE;p.strokeWidth=3f;c.drawCircle(r,r,r-3,p);p.style=Paint.Style.FILL;p.color=Color.WHITE;p.textAlign=Paint.Align.CENTER;p.textSize=17f;p.typeface=Typeface.create("sans-serif-black",Typeface.BOLD);c.drawText("MZ",r,r+6,p);p.color=Color.CYAN;p.textSize=5f;c.drawText("POOL",r,r+14,p) }
}

class PoolBoardView(c:android.content.Context):View(c) {
    var balls= mutableListOf<Ball>(); private set
    var bounds=TableBounds(50f,50f,950f,550f); private set
    var pockets= mutableListOf<V2>(); private set
    var mode=ShotMode.DIRECT
    var showCue=true;var showObject=true;var showTarget=true;var showControls=true
    var lineLength=1.5f;var lineWidth=3f;var cueColor=Color.CYAN;var objectColor=Color.rgb(255,180,55);var targetColor=Color.rgb(100,190,255)
    private var image:Bitmap?=null; private var selected=0; private var pocketIndex=2; private var zoom=1f; private var pan=V2(0f,0f); private var dragging=false; private var last=V2(0f,0f)
    private val paint=Paint(3); private var listener:(()->Unit)?=null
    init { setLayerType(View.LAYER_TYPE_SOFTWARE,null); reset() }
    fun setStateListener(f:()->Unit){listener=f}
    fun setImage(b:Bitmap){image=b;invalidate()}
    fun setDetection(d:BallDetector.Detection){bounds=d.bounds;balls=d.balls.toMutableList();pockets=d.pockets.toMutableList();selected=balls.indexOfFirst{it.cue}.coerceAtLeast(0);invalidate();listener?.invoke()}
    fun reset(){image=null;bounds=TableBounds(50f,50f,950f,550f);balls= mutableListOf(Ball(V2(300f,300f),18f,true,Color.WHITE),Ball(V2(550f,300f),18f,false,Color.YELLOW),Ball(V2(620f,250f),18f,false,Color.RED));pockets=defaultPockets();selected=0;invalidate()}
    private fun defaultPockets()= mutableListOf(V2(bounds.left,bounds.top),V2((bounds.left+bounds.right)/2,bounds.top),V2(bounds.right,bounds.top),V2(bounds.left,bounds.bottom),V2((bounds.left+bounds.right)/2,bounds.bottom),V2(bounds.right,bounds.bottom))
    fun removeBall(){if(balls.size>1){balls.removeAt(selected.coerceIn(0,balls.lastIndex));selected=selected.coerceAtMost(balls.lastIndex);if(balls.none{it.cue})balls.first().cue=true;invalidate();listener?.invoke()}}
    fun zoomBy(f:Float){zoom=(zoom*f).coerceIn(.55f,3.5f);invalidate()}
    fun addBall(){val p=V2((bounds.left+bounds.right)/2,(bounds.top+bounds.bottom)/2);balls+=Ball(p,18f,false,Color.rgb(255,160,40));selected=balls.lastIndex;invalidate();listener?.invoke()}
    fun selectedInfo()=if(balls.isEmpty())"No balls" else "Ball ${selected+1} selected"
    private fun cue()=balls.firstOrNull{it.cue} ?: balls.getOrNull(selected)
    private fun target()=balls.firstOrNull{!it.cue && it!==cue()} ?: balls.getOrNull((selected+1).coerceAtMost(balls.lastIndex))
    override fun onDraw(canvas:Canvas){super.onDraw(canvas);canvas.drawColor(Color.rgb(9,14,22));val b=bounds;val scale=min(width/(b.right-b.left+80f),height/(b.bottom-b.top+80f))*zoom;val ox=(width-(b.right-b.left)*scale)/2f+pan.x;val oy=(height-(b.bottom-b.top)*scale)/2f+pan.y
        canvas.save();canvas.translate(ox-b.left*scale,oy-b.top*scale);canvas.scale(scale,scale)
        image?.let { paint.color=Color.WHITE;paint.alpha=255;canvas.drawBitmap(it,null,RectF(b.left,b.top,b.right,b.bottom),paint) } ?: run { paint.color=Color.rgb(24,105,82);canvas.drawRoundRect(RectF(b.left,b.top,b.right,b.bottom),28f,28f,paint);paint.color=Color.rgb(70,42,25);paint.style=Paint.Style.STROKE;paint.strokeWidth=16f;canvas.drawRoundRect(RectF(b.left,b.top,b.right,b.bottom),28f,28f,paint);paint.style=Paint.Style.FILL }
        paint.color=Color.rgb(5,8,12);pockets.ifEmpty{defaultPockets()}.forEach{canvas.drawCircle(it.x,it.y,24f,paint)}
        val cue=cue();val target=target()
        if(cue!=null&&target!=null){val result=ShotMath.calculate(cue,target,pockets.getOrElse(pocketIndex){pockets.getOrElse(2){V2(b.right,b.top)}},b,mode)
            if(showCue){paint.color=cueColor;paint.strokeWidth=lineWidth;paint.style=Paint.Style.STROKE;canvas.drawLine(cue.p.x,cue.p.y,result.contact.x,result.contact.y,paint);canvas.drawLine(cue.p.x,cue.p.y,cue.p.x+(result.contact.x-cue.p.x)*lineLength,cue.p.y+(result.contact.y-cue.p.y)*lineLength,paint)}
            if(showObject){paint.color=objectColor;paint.strokeWidth=lineWidth;canvas.drawLine(target.p.x,target.p.y,result.objectEnd.x,target.p.y+(result.objectEnd.y-target.p.y)*lineLength,paint)}
            if(showTarget){paint.color=targetColor;paint.strokeWidth=lineWidth;canvas.drawLine(target.p.x,target.p.y,result.objectEnd.x,result.objectEnd.y,paint)}
            paint.style=Paint.Style.FILL;paint.color=Color.WHITE;canvas.drawCircle(result.contact.x,result.contact.y,6f,paint)
            if(result.bankPoints.isNotEmpty()){paint.color=Color.MAGENTA;result.bankPoints.forEach{canvas.drawCircle(it.x,it.y,9f,paint)};paint.color=Color.MAGENTA;paint.strokeWidth=lineWidth;for(i in 0 until result.cuePath.size-1)canvas.drawLine(result.cuePath[i].x,result.cuePath[i].y,result.cuePath[i+1].x,result.cuePath[i+1].y,paint)}
            paint.color=Color.WHITE;paint.textSize=18f;canvas.drawText("Cut ${"%.1f".format(result.angle)}°",b.left+12,b.top+28,paint)
        }
        balls.forEachIndexed{idx,ball->paint.color=ball.color;canvas.drawCircle(ball.p.x,ball.p.y,ball.r,paint);paint.color=Color.BLACK;paint.style=Paint.Style.STROKE;paint.strokeWidth=2f;canvas.drawCircle(ball.p.x,ball.p.y,ball.r,paint);paint.style=Paint.Style.FILL;if(idx==selected){paint.color=Color.CYAN;paint.style=Paint.Style.STROKE;paint.strokeWidth=3f;canvas.drawCircle(ball.p.x,ball.p.y,ball.r+7,paint);paint.style=Paint.Style.FILL}}
        if(showControls){paint.color=0xCC111E2E.toInt();canvas.drawRoundRect(RectF(b.left+14,b.bottom-52,b.left+210,b.bottom-12),12f,12f,paint);paint.color=Color.CYAN;paint.textSize=16f;canvas.drawText("DRAG BALLS  ·  PINCH ZOOM",b.left+24,b.bottom-27,paint)}
        canvas.restore()
    }
    private fun screenToTable(p:V2):V2 {val b=bounds;val scale=min(width/(b.right-b.left+80f),height/(b.bottom-b.top+80f))*zoom;val ox=(width-(b.right-b.left)*scale)/2f+pan.x;val oy=(height-(b.bottom-b.top)*scale)/2f+pan.y;return V2((p.x-ox)/scale+b.left,(p.y-oy)/scale+b.top)}
    override fun onTouchEvent(e:android.view.MotionEvent):Boolean {val pt=V2(e.x,e.y);when(e.actionMasked){MotionEvent.ACTION_DOWN->{last=pt;val q=screenToTable(pt);val hit=balls.indices.minByOrNull{(balls[it].p-q).length()};if(hit!=null&&(balls[hit].p-q).length()<balls[hit].r*2.4f){if(selected==hit){balls.forEachIndexed{index,ball->ball.cue=(index==hit)}};selected=hit;dragging=true}else{val pi=pockets.indices.minByOrNull{(pockets[it]-q).length()};if(pi!=null&&(pockets[pi]-q).length()<45f)pocketIndex=pi};invalidate();return true}
        MotionEvent.ACTION_MOVE->{if(dragging){val q=screenToTable(pt);balls.getOrNull(selected)?.p=bounds.clamp(q,balls.getOrNull(selected)?.r?:0f);invalidate()}else if(e.pointerCount==1){pan=pan+(pt-last);invalidate()};last=pt;return true}
        MotionEvent.ACTION_UP->{dragging=false;listener?.invoke();return true}}
        return true
    }
}
