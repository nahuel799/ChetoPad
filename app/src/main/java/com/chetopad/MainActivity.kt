package com.chetopad

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaRecorder
import android.media.SoundPool
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

private val defaults = listOf("KICK","SNARE","CLAP","RIM","HI-HAT","OPEN HAT","CRASH","PERC","808","BASS","SYNTH","CHORD","PLUCK","FX","BELL","SWEEP")
private val palette = listOf(Color(0xFFA78BFA),Color(0xFF22D3EE),Color(0xFFFBBF24),Color(0xFFF472B6))
private val bg = Color(0xFF101116)
private val panel = Color(0xFF1C1E27)
private val muted = Color(0xFF9CA3AF)

class MainActivity : ComponentActivity() {
    private lateinit var engine: Engine
    private var active by mutableStateOf(true)
    private var recorder: MediaRecorder? = null
    private var recordingFile: File? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        engine = Engine(this)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary=palette[0], background=bg, surface=panel)) { Studio() } }
    }
    override fun onStart() { super.onStart(); active = true }
    override fun onStop() { active = false; engine.stopAll(); cancelRecording(); super.onStop() }
    override fun onDestroy() { cancelRecording(); engine.release(); super.onDestroy() }
    private fun cancelRecording() { recorder?.let { runCatching { it.stop() }; it.release() }; recorder=null; recordingFile?.delete(); recordingFile=null }
    @Suppress("DEPRECATION")
    private fun beginRecording(): Boolean {
        val f = File(filesDir,"recording-temp.m4a")
        val r = MediaRecorder()
        return try { r.setAudioSource(MediaRecorder.AudioSource.MIC); r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC); r.setAudioSamplingRate(44100); r.setAudioEncodingBitRate(128000); r.setOutputFile(f.absolutePath); r.prepare(); r.start(); recorder=r; recordingFile=f; true }
        catch(e: Exception) { r.release(); f.delete(); false }
    }
    private fun finishRecording(): File? {
        val r=recorder ?: return null; val f=recordingFile; val ok=runCatching { r.stop() }.isSuccess; r.release(); recorder=null; recordingFile=null
        if (!ok) { f?.delete(); return null }; return f
    }
    @Composable private fun Studio() {
        val prefs = remember { getSharedPreferences("studio",MODE_PRIVATE) }
        val names = remember { mutableStateListOf<String>().apply { addAll(defaults) } }
        val samples = remember { mutableStateListOf<String>().apply { repeat(16){add("")} } }
        val volumes = remember { mutableStateListOf<Float>().apply { repeat(16){add(.75f)} } }
        val pattern = remember { mutableStateListOf<Int>().apply { repeat(16){add(0)} } }
        var bpm by remember { mutableIntStateOf(120) }; var master by remember { mutableFloatStateOf(.8f) }
        var playing by remember { mutableStateOf(false) }; var capture by remember { mutableStateOf(false) }
        var step by remember { mutableIntStateOf(-1) }; var selected by remember { mutableIntStateOf(0) }
        var editing by remember { mutableStateOf(false) }; var recording by remember { mutableStateOf(false) }
        var flash by remember { mutableStateOf(setOf<Int>()) }; val flashes = remember { mutableStateListOf<Long>().apply { repeat(16){add(0L)} } }
        var message by remember { mutableStateOf("") }; var projectName by remember { mutableStateOf("Mi ritmo") }; var projectsOpen by remember { mutableStateOf(false) }
        var tab by remember { mutableIntStateOf(0) }
        var bankOpen by remember { mutableStateOf(false) }
        var soundPicker by remember { mutableStateOf(false) }
        fun snapshot(): String = JSONObject().apply { put("bpm",bpm); put("master",master.toDouble()); put("names",JSONArray(names)); put("samples",JSONArray(samples)); put("volumes",JSONArray(volumes.map{it.toDouble()})); put("pattern",JSONArray(pattern)); put("name",projectName) }.toString()
        fun restore(raw:String) { runCatching { val j=JSONObject(raw); bpm=j.optInt("bpm",120).coerceIn(60,180); master=j.optDouble("master",.8).toFloat().coerceIn(0f,1f); projectName=j.optString("name","Mi ritmo"); for(i in 0..15){ names[i]=j.optJSONArray("names")?.optString(i,defaults[i]) ?: defaults[i]; samples[i]=j.optJSONArray("samples")?.optString(i,"") ?: ""; volumes[i]=(j.optJSONArray("volumes")?.optDouble(i,.75) ?: .75).toFloat().coerceIn(0f,1f); pattern[i]=j.optJSONArray("pattern")?.optInt(i,0) ?: 0; engine.load(i,samples[i]) } } }
        fun save() { prefs.edit().putString("autosave",snapshot()).apply() }
        fun applyBank(boom: Boolean, demo: Boolean = false) {
            playing=false; capture=false; engine.stopAll()
            for(i in 0..15) {
                names[i]=if(boom) boomKit[i].name else defaults[i]
                samples[i]=if(boom) boomKit[i].source else ""
                engine.load(i,samples[i])
                if(demo) pattern[i]=0
            }
            if(demo && boom) {
                bpm=88
                pattern[0]=0x0941
                pattern[4]=0x1010
                pattern[8]=0x5555
                pattern[9]=0x0200
                pattern[12]=0x0101
                pattern[13]=0x0080
                pattern[14]=0x2000
            }
            save()
        }
        fun hit(i:Int, live:Boolean=true) { engine.play(i,volumes[i]*master); flashes[i]=SystemClock.uptimeMillis(); flash=flash+i; if(live && capture && playing && step>=0) pattern[i]=pattern[i] or (1 shl step) }
        fun assign(file:File) { samples[selected]=file.absolutePath; names[selected]=file.nameWithoutExtension.substringBeforeLast('_').take(22).ifBlank { "SAMPLE" }; engine.load(selected,samples[selected]); save(); message="Sample asignado" }
        val importer=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri:Uri? -> if(uri!=null) { runCatching { val name=contentResolver.query(uri,null,null,null,null)?.use { c -> if(c.moveToFirst()) c.getString(c.getColumnIndexOrThrow(android.provider.OpenableColumns.DISPLAY_NAME)) else null } ?: "sample.wav"; val safe=name.replace(Regex("[^a-zA-Z0-9._-]"),"_"); val f=File(filesDir,"${System.currentTimeMillis()}_$safe"); contentResolver.openInputStream(uri)!!.use { input -> f.outputStream().use { output -> val buffer=ByteArray(8192); var total=0; while(true){val n=input.read(buffer); if(n<0)break; total+=n; require(total<=15_000_000){"Archivo demasiado grande"}; output.write(buffer,0,n)} } }; assign(f); names[selected]=name.substringBeforeLast('.').take(22); save() }.onFailure { message="No se pudo importar el audio" } } }
        val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if(granted){ recording=beginRecording(); if(!recording) message="No se pudo grabar" } else message="Permiso de micrófono denegado" }
        LaunchedEffect(Unit) { val saved=prefs.getString("autosave",null); if(saved!=null) restore(saved) else { applyBank(true, true) } }
        LaunchedEffect(playing,active) { if(!playing || !active){ step=-1; return@LaunchedEffect }; var n=0; var deadline=SystemClock.elapsedRealtimeNanos().toDouble(); while(true){ step=n; for(i in 0..15) if((pattern[i] and (1 shl n)) != 0) hit(i,false); deadline+=60_000_000_000.0/bpm/4; delay(((deadline-SystemClock.elapsedRealtimeNanos())/1_000_000).toLong().coerceAtLeast(1)); n=(n+1)%16 } }
        LaunchedEffect(Unit) { while(true){ delay(35); val now=SystemClock.uptimeMillis(); flash=flash.filter{now-flashes[it]<100}.toSet() } }
        LaunchedEffect(active) { if(!active){playing=false; capture=false; recording=false; save()} }
        LaunchedEffect(bpm,master,projectName,names.toList(),samples.toList(),volumes.toList(),pattern.toList()){ delay(250); save() }
        Scaffold(containerColor=bg, contentWindowInsets=WindowInsets.safeDrawing) { insets ->
            Column(Modifier.padding(insets).fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) { Text("Cheto",fontSize=28.sp,fontWeight=FontWeight.Black); Text("Pad",fontSize=28.sp,fontWeight=FontWeight.Black,color=palette[0]); Spacer(Modifier.weight(1f)); TextButton(onClick={projectsOpen=true}){Text("Proyectos")} }
                Text("BEAT STUDIO  /  ${projectName.uppercase()}",color=muted,fontSize=11.sp,letterSpacing=1.sp)
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)){Text("BPM",color=muted,fontSize=10.sp); Text("$bpm",fontSize=30.sp,fontWeight=FontWeight.Bold)}
                    FilledTonalButton(onClick={bpm=(bpm-1).coerceAtLeast(60)},contentPadding=PaddingValues(8.dp)){Text("−")}; FilledTonalButton(onClick={bpm=(bpm+1).coerceAtMost(180)},contentPadding=PaddingValues(8.dp)){Text("+")}
                    Button(onClick={playing=!playing; if(!playing) { capture=false; engine.stopAll() }},colors=ButtonDefaults.buttonColors(containerColor=if(playing) Color(0xFFEF4444) else Color(0xFF86EFAC),contentColor=Color.Black),contentPadding=PaddingValues(10.dp)){Text(if(playing) "■" else "▶",fontSize=20.sp)}
                    FilledTonalButton(onClick={capture=!capture; if(capture) playing=true},colors=ButtonDefaults.filledTonalButtonColors(containerColor=if(capture) Color(0xFF9F1239) else panel),contentPadding=PaddingValues(10.dp)){Text("● REC",color=Color(0xFFFDA4AF),fontSize=12.sp)}
                }
                Row(verticalAlignment=Alignment.CenterVertically){Text("Tempo",fontSize=11.sp,color=muted); Slider(value=bpm.toFloat(),onValueChange={bpm=it.roundToInt()},valueRange=60f..180f,modifier=Modifier.weight(1f)); Text("$bpm",fontSize=11.sp)}
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){ listOf("Pads","Secuenciador","Mixer").forEachIndexed { i,label -> FilterChip(selected=tab==i,onClick={tab=i},label={Text(label,fontSize=12.sp)}) } }
                if(tab==0 || tab==1) {
                    Column(Modifier.fillMaxWidth().background(panel,RoundedCornerShape(12.dp)).padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically){Text("SECUENCIADOR  ·  16 PASOS",fontSize=11.sp,color=muted); Spacer(Modifier.weight(1f)); TextButton(onClick={pattern[selected]=0}){Text("Limpiar",fontSize=11.sp)}}
                        val tracks=if(tab==1) (0..15).toList() else (if(samples[0].startsWith("asset:boom_bap/")) listOf(0,4,8,12,selected) else listOf(0,1,4,selected)).distinct()
                        for(i in tracks) { Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                            Text(names[i].take(7),fontSize=9.sp,color=if(i==selected) palette[i/4] else muted,modifier=Modifier.width(46.dp).clickable{selected=i},maxLines=1)
                            for(s in 0..15) { val on=(pattern[i] and (1 shl s)) != 0; Box(Modifier.weight(1f).height(27.dp).background(if(on) palette[i/4] else if(s%4==0) Color(0xFF454652) else Color(0xFF30313B),RoundedCornerShape(3.dp)).border(if(step==s) 2.dp else 0.dp,if(step==s) Color.White else Color.Transparent,RoundedCornerShape(3.dp)).clickable{pattern[i]=pattern[i] xor (1 shl s)}) }
                        } }
                    }
                }
                if(tab==0){ Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick={bankOpen=true},contentPadding=PaddingValues(0.dp)){Text(if(samples.all{it.startsWith("asset:boom_bap/")}) "DUSTY BOOM BAP ▾" else if(samples.all{it.isEmpty()}) "ELECTRONIC ▾" else "KIT MIXTO ▾",fontSize=11.sp)}; Spacer(Modifier.weight(1f)); TextButton(onClick={editing=true}){Text("Editar ${names[selected]}",fontSize=12.sp)}}
                    for(row in 0..3) { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){ for(col in 0..3){ val i=row*4+col; val c=palette[row]; val lit=i in flash
                        Box(Modifier.weight(1f).aspectRatio(1f).background(if(lit)c else c.copy(alpha=.16f),RoundedCornerShape(12.dp)).border(1.dp,if(selected==i)c else c.copy(alpha=.32f),RoundedCornerShape(12.dp)).pointerInput(i){detectTapGestures(onPress={selected=i; hit(i); tryAwaitRelease()},onLongPress={selected=i;editing=true})}.padding(9.dp)) {
                            Box(Modifier.fillMaxWidth().height(3.dp).background(c,RoundedCornerShape(4.dp)).align(Alignment.TopCenter)); Text("${i+1}".padStart(2,'0'),fontSize=10.sp,color=if(lit)Color.Black else c,modifier=Modifier.align(Alignment.CenterStart)); Text(names[i],fontSize=11.sp,fontWeight=FontWeight.Bold,color=if(lit)Color.Black else Color.White,modifier=Modifier.align(Alignment.BottomStart),maxLines=2)
                        }
                    } } }
                    Text("Tocá para tocar · Mantené presionado para editar",fontSize=11.sp,color=muted)
                }
                if(tab==2){ Text("Volumen general",fontWeight=FontWeight.Bold); Slider(value=master,onValueChange={master=it}); for(i in 0..15){Row(verticalAlignment=Alignment.CenterVertically){Text(names[i],color=palette[i/4],fontSize=12.sp,modifier=Modifier.width(85.dp)); Slider(value=volumes[i],onValueChange={volumes[i]=it},modifier=Modifier.weight(1f)); Text("${(volumes[i]*100).roundToInt()}%",fontSize=11.sp)}} }
                if(message.isNotEmpty()) Text(message,color=palette[1],fontSize=12.sp)
            }
        }
        if(editing) AlertDialog(onDismissRequest={if(!recording) editing=false},title={Text("Editar pad ${selected+1}")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(value=names[selected],onValueChange={names[selected]=it.take(22)},label={Text("Nombre")},singleLine=true)
            Text("Volumen"); Slider(value=volumes[selected],onValueChange={volumes[selected]=it},enabled=!recording)
            Button(onClick={soundPicker=true;editing=false},enabled=!recording){Text("Elegir sonido del drum kit")}
            Button(onClick={importer.launch(arrayOf("audio/*"))},enabled=!recording){Text("Importar audio")}
            Button(onClick={if(recording){ val f=finishRecording(); recording=false; if(f!=null){val dest=File(filesDir,"Grabacion_${System.currentTimeMillis()}.m4a"); if(f.renameTo(dest)){assign(dest); names[selected]="GRABACIÓN"} else message="No se pudo guardar"} else message="Grabación demasiado corta" } else { if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED){recording=beginRecording()} else permission.launch(Manifest.permission.RECORD_AUDIO) }}){Text(if(recording)"■ Detener grabación" else "● Grabar sonido")}
            TextButton(onClick={samples[selected]=""; names[selected]=defaults[selected]; engine.load(selected,"");save()},enabled=!recording){Text("Restaurar sonido electrónico")}
            Text("Usá samples cortos (idealmente menos de 5 segundos).",fontSize=11.sp,color=muted)
        }},confirmButton={TextButton(onClick={editing=false;save()},enabled=!recording){Text("Listo")}})
        if(bankOpen) AlertDialog(onDismissRequest={bankOpen=false},title={Text("Bancos de sonidos")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("Cargar un banco cambia los 16 sonidos y nombres del proyecto actual. No modifica tus proyectos guardados.")
            Button(onClick={applyBank(true);bankOpen=false}){Text("Dusty Boom Bap")}
            Button(onClick={applyBank(false);bankOpen=false}){Text("Electronic (original)")}
            TextButton(onClick={applyBank(true,true);bankOpen=false}){Text("Cargar demo boom bap · 88 BPM")}
            Text("La demo también reemplaza el patrón actual.",fontSize=11.sp,color=muted)
        }},confirmButton={TextButton(onClick={bankOpen=false}){Text("Cancelar")}})
        if(soundPicker) AlertDialog(onDismissRequest={soundPicker=false;editing=true},title={Text("Sonidos · Dusty Boom Bap")},text={Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState())){
            boomKit.forEach { sound ->
                TextButton(onClick={samples[selected]=sound.source;names[selected]=sound.name;engine.load(selected,sound.source);save();soundPicker=false;editing=true}){Text(sound.name)}
            }
        }},confirmButton={TextButton(onClick={soundPicker=false;editing=true}){Text("Volver")}})
        if(projectsOpen) AlertDialog(onDismissRequest={projectsOpen=false},title={Text("Proyectos")},text={Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())){ OutlinedTextField(value=projectName,onValueChange={projectName=it.take(40)},label={Text("Nombre del proyecto")},singleLine=true); Button(onClick={prefs.edit().putString("project:${projectName.ifBlank{"Mi ritmo"}}",snapshot()).apply();projectsOpen=false;message="Proyecto guardado"}){Text("Guardar proyecto")}; TextButton(onClick={playing=false; capture=false; for(i in 0..15){pattern[i]=0;names[i]=boomKit[i].name;samples[i]=boomKit[i].source;volumes[i]=.75f;engine.load(i,samples[i])};projectName="Nuevo ritmo";bpm=88;save();projectsOpen=false}){Text("Nuevo proyecto")}; prefs.all.keys.filter{it.startsWith("project:")}.sorted().forEach{key->TextButton(onClick={playing=false;capture=false;prefs.getString(key,null)?.let{restore(it)};save();projectsOpen=false}){Text(key.removePrefix("project:"))}} }},confirmButton={TextButton(onClick={projectsOpen=false}){Text("Cerrar")}})
    }
}

private class Engine(private val ctx:Context) {
    private val pool=SoundPool.Builder().setMaxStreams(24).setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).build()
    private val ids=IntArray(16); private val ready=mutableSetOf<Int>(); private val streams=ArrayDeque<Int>()
    init { pool.setOnLoadCompleteListener{_,id,status->if(status==0)ready.add(id)}; repeat(16){load(it,"")} }
    fun load(i:Int,path:String){ if(ids[i]!=0){pool.unload(ids[i]);ready.remove(ids[i])}; ids[i]=try{if(path.startsWith("asset:")) ctx.assets.openFd(path.removePrefix("asset:")).use{pool.load(it,1)} else if(path.isNotBlank() && File(path).exists()) pool.load(path,1) else ctx.assets.openFd("pad$i.wav").use{pool.load(it,1)}}catch(e:Exception){0} }
    fun play(i:Int,volume:Float){val id=ids[i]; if(id in ready){val stream=pool.play(id,volume.coerceIn(0f,1f),volume.coerceIn(0f,1f),1,0,1f); if(stream!=0){streams.addLast(stream); if(streams.size>128)streams.removeFirst()}}}
    fun stopAll(){streams.forEach{pool.stop(it)};streams.clear()}
    fun release(){pool.release()}
}
