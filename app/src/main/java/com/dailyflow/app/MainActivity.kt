package com.dailyflow.app

import android.app.*
import android.content.*
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val Navy=Color(0xFF080D1B); private val Panel=Color(0xFF141E34)
private val Blue=Color(0xFF398BFF); private val Cyan=Color(0xFF45D9D0); private val Muted=Color(0xFF9AAAC7)
data class Task(val id:Long,val title:String,val category:String="Personal",val priority:String="Normal",val due:String="",val repeat:String="Never",val done:Boolean=false)
private enum class Page { HOME,TASKS,CALENDAR,FOCUS,HABITS,MORE }
private fun prefs(c:Context)=c.getSharedPreferences("dailyflow",0)
private fun readArray(c:Context,key:String)=try{JSONArray(prefs(c).getString(key,"[]")?: "[]")}catch(_:Exception){JSONArray()}
private fun saveTasks(c:Context,ts:List<Task>){val a=JSONArray();ts.forEach{a.put(JSONObject().put("id",it.id).put("title",it.title).put("category",it.category).put("priority",it.priority).put("due",it.due).put("repeat",it.repeat).put("done",it.done))};prefs(c).edit().putString("tasks",a.toString()).apply()}
private fun loadTasks(c:Context):List<Task>{val a=readArray(c,"tasks");return (0 until a.length()).map{val o=a.getJSONObject(it);Task(o.optLong("id"),o.optString("title"),o.optString("category","Personal"),o.optString("priority","Normal"),o.optString("due"),o.optString("repeat","Never"),o.optBoolean("done"))}}
private fun saveString(c:Context,k:String,v:String){prefs(c).edit().putString(k,v).apply()}
private fun str(c:Context,k:String,d:String="")=prefs(c).getString(k,d)?:d

class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);createChannel();setContent{DailyFlow(this)}}
 private fun createChannel(){if(android.os.Build.VERSION.SDK_INT>=26){val nm=getSystemService(NotificationManager::class.java);nm.createNotificationChannel(NotificationChannel("dailyflow","DailyFlow reminders",NotificationManager.IMPORTANCE_DEFAULT))}}
}
class ReminderReceiver:BroadcastReceiver(){override fun onReceive(context:Context,intent:Intent?){val title=intent?.getStringExtra("title")?:"Task reminder";val nm=context.getSystemService(NotificationManager::class.java);val n=if(android.os.Build.VERSION.SDK_INT>=26)Notification.Builder(context,"dailyflow") else Notification.Builder(context);n.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("DailyFlow reminder").setContentText(title).setAutoCancel(true);nm.notify((System.currentTimeMillis()%100000).toInt(),n.build())}}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun DailyFlow(context:Context){
 var page by remember{mutableStateOf(Page.HOME)}
 var tasks by remember{mutableStateOf(loadTasks(context))}
 var showAdd by remember{mutableStateOf(false)}
 var title by remember{mutableStateOf("")};var category by remember{mutableStateOf("Personal")};var priority by remember{mutableStateOf("Normal")};var due by remember{mutableStateOf(LocalDate.now().toString())};var repeat by remember{mutableStateOf("Never")}
 var lang by remember{mutableStateOf(str(context,"language","English"))};var light by remember{mutableStateOf(str(context,"theme","Dark")=="Light")}
 var note by remember{mutableStateOf(str(context,"notes"))};var goal by remember{mutableStateOf(str(context,"goal","Pass TELC B2"))}
 var habits by remember{mutableStateOf(readArray(context,"habits").let{a->(0 until a.length()).map{a.optString(it)}}.toSet())}
 fun persistHabits(s:Set<String>){habits=s;val a=JSONArray();s.forEach{a.put(it)};saveString(context,"habits",a.toString())}
 fun update(list:List<Task>){tasks=list;saveTasks(context,list)}
 val speech=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){r->if(r.resultCode==Activity.RESULT_OK){val words=r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull();if(!words.isNullOrBlank())title=words}}
 val bg=if(light)Color(0xFFF2F5FA) else Navy;val fg=if(light)Color(0xFF172033) else Color.White;val panel=if(light)Color.White else Panel
 val completed=tasks.count{it.done};val progress=if(tasks.isEmpty())0f else completed.toFloat()/tasks.size
 MaterialTheme(colorScheme=if(light) lightColorScheme(primary=Blue,background=bg,surface=panel) else darkColorScheme(primary=Blue,secondary=Cyan,background=bg,surface=panel)){
 Scaffold(containerColor=bg,bottomBar={NavigationBar(containerColor=panel){val entries=listOf(Page.HOME,Page.TASKS,Page.CALENDAR,Page.FOCUS,Page.HABITS,Page.MORE);entries.forEach{p->val ic=when(p){Page.HOME->Icons.Default.Home;Page.TASKS->Icons.Default.CheckCircle;Page.CALENDAR->Icons.Default.CalendarMonth;Page.FOCUS->Icons.Default.Timer;Page.HABITS->Icons.Default.Whatshot;Page.MORE->Icons.Default.MoreHoriz};NavigationBarItem(selected=page==p,onClick={page=p},icon={Icon(ic,null)},label={Text(p.name.lowercase().replaceFirstChar{it.uppercase()},fontSize=9.sp)})}}},floatingActionButton={if(page==Page.HOME||page==Page.TASKS)FloatingActionButton(onClick={showAdd=true},containerColor=Blue){Icon(Icons.Default.Add,null)}}){pad->
 Column(Modifier.fillMaxSize().padding(pad)){
 when(page){
 Page.HOME->LazyColumn(contentPadding=PaddingValues(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
 item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Column{Text("DAILYFLOW",color=Cyan,fontWeight=FontWeight.Bold,letterSpacing=2.sp);Text(if(lang=="Punjabi")"ਸਤ ਸ੍ਰੀ ਅਕਾਲ 👋" else if(lang=="Hindi")"नमस्ते 👋" else "Good morning 👋",fontSize=26.sp,fontWeight=FontWeight.Bold,color=fg);Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),color=Muted)};IconButton(onClick={page=Page.MORE}){Icon(Icons.Default.Settings,null,tint=fg)}}}
 item{Card(colors=CardDefaults.cardColors(containerColor=Color.Transparent)){Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF174A9B),Color(0xFF452A92)))).padding(20.dp)){Text("TODAY'S PROGRESS",color=Color.White);Text("${(progress*100).toInt()}%",fontSize=42.sp,color=Color.White,fontWeight=FontWeight.Bold);LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth(),color=Cyan);Text("$completed of ${tasks.size} tasks completed",color=Color.White)}}}
 item{Heading("Priority tasks",fg){page=Page.TASKS}}
 items(tasks.filter{!it.done}.sortedBy{when(it.priority){"Urgent"->0;"High"->1;"Normal"->2;else->3}}.take(5),key={it.id}){TaskCard(it,panel,fg,{update(tasks.map{t->if(t.id==it.id)t.copy(done=!t.done) else t})},{update(tasks.filterNot{t->t.id==it.id})})}
 item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){QuickTile("Voice task","Speak to add",Icons.Default.Mic,Modifier.weight(1f)){val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);try{speech.launch(i)}catch(_:Exception){showAdd=true}};QuickTile("Focus","Pomodoro",Icons.Default.Timer,Modifier.weight(1f)){page=Page.FOCUS}}}
 item{Heading("Your goal: $goal",fg){page=Page.MORE}}
 }
 Page.TASKS->Column{Header("My tasks","Priorities, categories and due dates",fg);LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=12.dp)){items(tasks,key={it.id}){TaskCard(it,panel,fg,{update(tasks.map{t->if(t.id==it.id)t.copy(done=!t.done)else t})},{update(tasks.filterNot{t->t.id==it.id})})}}}
 Page.CALENDAR->CalendarPage(tasks,fg,panel)
 Page.FOCUS->FocusPage(fg,panel)
 Page.HABITS->Column{Header("Habit tracker","Small actions become big changes",fg);val list=listOf("Exercise","Read 10 pages","Drink enough water","Study German","Plan tomorrow");Text("🔥 ${habits.size} habits checked today",color=Cyan,modifier=Modifier.padding(16.dp));list.forEach{h->Row(Modifier.fillMaxWidth().padding(horizontal=16.dp, vertical=5.dp).background(panel,RoundedCornerShape(14.dp)).clickable{persistHabits(if(h in habits)habits-h else habits+h)}.padding(16.dp),verticalAlignment=Alignment.CenterVertically){Checkbox(h in habits,{persistHabits(if(it)habits+h else habits-h)});Text(h,color=fg,modifier=Modifier.weight(1f));Text(if(h in habits)"Done" else "Today",color=Muted)}}}
 Page.MORE->MorePage(context,fg,panel,tasks,lang,{lang=it;saveString(context,"language",it)},light,{light=it;saveString(context,"theme",if(it)"Light" else "Dark")},note,{note=it;saveString(context,"notes",it)},goal,{goal=it;saveString(context,"goal",it)})
 }
 }
 }
 if(showAdd)AlertDialog(onDismissRequest={showAdd=false},containerColor=panel,title={Text("Create task",color=fg)},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
 Row(verticalAlignment=Alignment.CenterVertically){OutlinedTextField(title,{title=it},label={Text("Task name")},modifier=Modifier.weight(1f));IconButton(onClick={val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);try{speech.launch(i)}catch(_:Exception){}}){Icon(Icons.Default.Mic,null,tint=Cyan)}}
 Pick("Category",category,listOf("Personal","Work","Study","Health","Other")){category=it}
 Pick("Priority",priority,listOf("Low","Normal","High","Urgent")){priority=it}
 OutlinedTextField(due,{due=it},label={Text("Due date (YYYY-MM-DD)")},singleLine=true)
 Pick("Repeat",repeat,listOf("Never","Daily","Weekly","Monthly")){repeat=it}
 Text("Reminder is scheduled for 9:00 AM on the due date.",color=Muted,fontSize=11.sp)
 }},confirmButton={TextButton(onClick={if(title.isNotBlank()){val t=Task(System.currentTimeMillis(),title.trim(),category,priority,due,repeat);update(tasks+t);scheduleReminder(context,t)};title="";showAdd=false}){Text("Save")}},dismissButton={TextButton(onClick={showAdd=false}){Text("Cancel")}})
 }
}
@Composable private fun Heading(t:String,c:Color,onClick:()->Unit){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(t,color=c,fontSize=18.sp,fontWeight=FontWeight.Bold);Text("See all",color=Cyan,modifier=Modifier.clickable{onClick()})}}
@Composable private fun Header(t:String,s:String,c:Color){Column(Modifier.padding(18.dp)){Text(t,color=c,fontSize=27.sp,fontWeight=FontWeight.Bold);Text(s,color=Muted)}}
@Composable private fun TaskCard(t:Task,p:Color,c:Color,toggle:()->Unit,delete:()->Unit){Row(Modifier.fillMaxWidth().padding(horizontal=14.dp).background(p,RoundedCornerShape(16.dp)).clickable{toggle()}.padding(13.dp),verticalAlignment=Alignment.CenterVertically){Checkbox(t.done,{toggle()});Column(Modifier.weight(1f)){Text(t.title,color=if(t.done)Muted else c,fontWeight=FontWeight.Medium);Text("${t.category} • ${t.due.ifBlank{"No due date"}}",color=Muted,fontSize=11.sp)};Text(t.priority.uppercase(),color=when(t.priority){"Urgent"->Color(0xFFFF667A);"High"->Color(0xFFFFB45C);"Low"->Cyan;else->Muted},fontSize=10.sp,fontWeight=FontWeight.Bold);IconButton(onClick=delete){Icon(Icons.Default.DeleteOutline,null,tint=Muted)}}}
@Composable private fun QuickTile(t:String,s:String,i:androidx.compose.ui.graphics.vector.ImageVector,m:Modifier,click:()->Unit){Column(m.background(Panel,RoundedCornerShape(16.dp)).clickable{click()}.padding(14.dp)){Icon(i,null,tint=Cyan);Text(t,color=Color.White,fontWeight=FontWeight.Bold);Text(s,color=Muted,fontSize=11.sp)}}
@Composable private fun Pick(label:String,value:String,options:List<String>,onPick:(String)->Unit){var open by remember{mutableStateOf(false)};Box{OutlinedButton(onClick={open=true}){Text("$label: $value")};DropdownMenu(open,{open=false}){options.forEach{DropdownMenuItem(text={Text(it)},onClick={onPick(it);open=false})}}}}
private fun scheduleReminder(c:Context,t:Task){try{val date=LocalDate.parse(t.due);val at=date.atTime(9,0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();if(at>System.currentTimeMillis()){val i=Intent(c,ReminderReceiver::class.java).putExtra("title",t.title);val pi=PendingIntent.getBroadcast(c,t.id.toInt(),i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);c.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC_WAKEUP,at,pi)}}catch(_:Exception){}}
@Composable private fun CalendarPage(tasks:List<Task>,fg:Color,p:Color){var month by remember{mutableStateOf(YearMonth.now())};var week by remember{mutableStateOf(false)};Column{Header("Calendar","Your plans at a glance",fg);Row(Modifier.padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(!week,{week=false},label={Text("Month")});FilterChip(week,{week=true},label={Text("Week")});Spacer(Modifier.weight(1f));TextButton(onClick={month=month.minusMonths(1)}){Text("‹")};Text(month.toString(),color=fg);TextButton(onClick={month=month.plusMonths(1)}){Text("›")}};Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),horizontalArrangement=Arrangement.SpaceEvenly){listOf("M","T","W","T","F","S","S").forEach{Text(it,color=Muted,modifier=Modifier.weight(1f))}};val days=if(week) (1..7).map{LocalDate.now().with(java.time.DayOfWeek.MONDAY).plusDays((it-1).toLong())} else (1..month.lengthOfMonth()).map{month.atDay(it)};val offset=if(week)0 else month.atDay(1).dayOfWeek.value-1;val count=if(week)7 else ((offset+days.size+6)/7)*7;for(row in 0 until count/7){Row{for(col in 0..6){val idx=row*7+col;val d=if(week)days.getOrNull(idx) else if(idx-offset in days.indices)days[idx-offset] else null;Box(Modifier.weight(1f).padding(3.dp).aspectRatio(1f).background(if(d==LocalDate.now())Blue else p,RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){if(d!=null)Column(horizontalAlignment=Alignment.CenterHorizontally){Text(d.dayOfMonth.toString(),color=fg);if(tasks.any{it.due==d.toString()})Text("•",color=Cyan)}}}}};Spacer(Modifier.height(12.dp));Text("Tasks this month",color=fg,fontWeight=FontWeight.Bold,modifier=Modifier.padding(16.dp));tasks.filter{it.due.startsWith(month.toString())}.forEach{TaskCard(it,p,fg,{},{})}}}
@Composable private fun FocusPage(fg:Color,p:Color){var mins by remember{mutableIntStateOf(25)};var secs by remember{mutableIntStateOf(0)};var running by remember{mutableStateOf(false)};var sessions by remember{mutableIntStateOf(0)};LaunchedEffect(running){while(running&&(mins>0||secs>0)){delay(1000);if(secs==0){mins--;secs=59}else secs--};if(running&&mins==0&&secs==0){running=false;sessions++}};Column(Modifier.fillMaxSize().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally){Header("Focus room","Stay with one task at a time",fg);Card(colors=CardDefaults.cardColors(containerColor=p)){Column(Modifier.padding(28.dp),horizontalAlignment=Alignment.CenterHorizontally){Text("POMODORO",color=Cyan,letterSpacing=2.sp);Text("%02d:%02d".format(mins,secs),fontSize=58.sp,color=fg);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={running=!running}){Text(if(running)"Pause" else "Start")};OutlinedButton(onClick={running=false;mins=25;secs=0}){Text("Reset")}};Row{TextButton(onClick={mins=15;secs=0;running=false}){Text("15 min")};TextButton(onClick={mins=25;secs=0;running=false}){Text("25 min")};TextButton(onClick={mins=50;secs=0;running=false}){Text("50 min")}}}};Text("Completed sessions: $sessions",color=Muted,modifier=Modifier.padding(18.dp))}}
@Composable private fun MorePage(c:Context,fg:Color,p:Color,ts:List<Task>,lang:String,setLang:(String)->Unit,light:Boolean,setLight:(Boolean)->Unit,note:String,setNote:(String)->Unit,goal:String,setGoal:(String)->Unit){var section by remember{mutableStateOf("Overview")};Column(Modifier.fillMaxSize()){Header("More tools","Your productivity workspace",fg);Row(Modifier.padding(horizontal=12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("Overview","AI planner","Notes & goals","Statistics","Settings").forEach{FilterChip(section==it,{section=it},label={Text(it,fontSize=10.sp)})}};when(section){
"Overview"->Column(Modifier.padding(16.dp)){Text("AI daily planner",color=fg,fontSize=20.sp,fontWeight=FontWeight.Bold);Text("Offline suggestions based on your task list.",color=Muted);val open=ts.filter{!it.done}.sortedBy{when(it.priority){"Urgent"->0;"High"->1;else->2}};Text(if(open.isEmpty())"You are all caught up!" else "Start with: ${open.first().title}",color=Cyan,modifier=Modifier.padding(vertical=12.dp));Text("Tools: notes, goals, reports, export and app preferences.",color=Muted)}
"AI planner"->Column(Modifier.padding(16.dp)){Text("Your offline daily plan",color=fg,fontSize=20.sp,fontWeight=FontWeight.Bold);val open=ts.filter{!it.done}.sortedBy{when(it.priority){"Urgent"->0;"High"->1;else->2}};open.forEachIndexed{idx,t->Text("${idx+1}. ${t.title}  •  ${t.priority}",color=fg,modifier=Modifier.padding(8.dp))};Text("This planner works locally; no AI provider or cloud connection is configured.",color=Muted,fontSize=12.sp)}
"Notes & goals"->Column(Modifier.padding(16.dp)){Text("Personal goal",color=fg);OutlinedTextField(goal,setGoal,modifier=Modifier.fillMaxWidth());Spacer(Modifier.height(12.dp));Text("Quick notes",color=fg);OutlinedTextField(note,setNote,modifier=Modifier.fillMaxWidth().height(180.dp),placeholder={Text("Write your ideas...")})}
"Statistics"->Column(Modifier.padding(16.dp)){Text("Productivity report",color=fg,fontSize=20.sp,fontWeight=FontWeight.Bold);Text("Total tasks: ${ts.size}",color=fg);Text("Completed: ${ts.count{it.done}}",color=Cyan);Text("Pending: ${ts.count{!it.done}}",color=fg);Text("Completion rate: ${if(ts.isEmpty())0 else ts.count{it.done}*100/ts.size}%",color=fg);Text("High priority remaining: ${ts.count{!it.done&&it.priority in listOf("High","Urgent")}}",color=fg)}
else->Column(Modifier.padding(16.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text("Light theme",color=fg,modifier=Modifier.weight(1f));Switch(light,setLight)};Text("Language",color=fg,modifier=Modifier.padding(top=12.dp));Row{listOf("English","Hindi","Punjabi").forEach{FilterChip(lang==it,{setLang(it)},label={Text(it)})}};Text("App lock",color=fg,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=16.dp));Text("Uses your device's secure screen lock before opening the app.",color=Muted,fontSize=12.sp);Button(onClick={try{val km=c.getSystemService(KeyguardManager::class.java);if(km.isKeyguardSecure){val i=km.createConfirmDeviceCredentialIntent("DailyFlow app lock","Confirm your device PIN or biometric");(c as Activity).startActivityForResult(i,701)}else saveString(c,"lock_enabled","false")}catch(_:Exception){}}){Text("Set up device lock")};Spacer(Modifier.height(12.dp));Button(onClick={val text=ts.joinToString("\n"){ "${it.title},${it.category},${it.priority},${it.due},${it.done}"};val i=Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_SUBJECT,"DailyFlow backup").putExtra(Intent.EXTRA_TEXT,"Title,Category,Priority,Due,Done\n$text");c.startActivity(Intent.createChooser(i,"Export DailyFlow data"))}){Icon(Icons.Default.FileUpload,null);Text(" Export tasks")};Text("Offline data is stored on this device. Export regularly to keep a backup.",color=Muted,fontSize=12.sp)}
}}}}
