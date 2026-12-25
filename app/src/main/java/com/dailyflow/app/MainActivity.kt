package com.dailyflow.app

import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import androidx.activity.ComponentActivity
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val Bg = Color(0xFF080D1B)
private val Panel = Color(0xFF141E34)
private val Blue = Color(0xFF398BFF)
private val Cyan = Color(0xFF45D9D0)
private val Muted = Color(0xFF9AAAC7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        setContent { DailyFlowApp() }
    }
}

data class Task(val id: Long, val title: String, val time: String, val done: Boolean = false, val priority: String = "Normal")
enum class Tab(val label: String) { HOME("Home"), TASKS("Tasks"), CALENDAR("Calendar"), FOCUS("Focus"), HABITS("Habits"), AI("AI") }

@Composable
fun DailyFlowApp() {
    val auth = remember { FirebaseAuth.getInstance() }
    var signedIn by remember { mutableStateOf(auth.currentUser != null) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { signedIn = it.currentUser != null }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    if (signedIn) DailyFlowWorkspace(auth.currentUser!!.uid) else AuthScreen(auth)
}

@Composable
fun AuthScreen(auth: FirebaseAuth) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var registering by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(Bg).padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("DAILYFLOW", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
        Spacer(Modifier.height(12.dp))
        Text(if (registering) "Create your account" else "Welcome back", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Sign in to sync your tasks across your phones.", color = Muted)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(password, { password = it }, label = { Text("Password (minimum 6 characters)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        error?.let { Text(it, color = Color(0xFFFF8B8B), fontSize = 12.sp) }
        Spacer(Modifier.height(16.dp))
        Button(enabled = !busy && email.isNotBlank() && password.length >= 6, onClick = {
            busy = true
            error = null
            val request = if (registering) auth.createUserWithEmailAndPassword(email.trim(), password)
                else auth.signInWithEmailAndPassword(email.trim(), password)
            request.addOnCompleteListener { result ->
                busy = false
                if (!result.isSuccessful) error = result.exception?.localizedMessage ?: "Sign-in failed."
            }
        }, modifier = Modifier.fillMaxWidth()) {
            Text(if (busy) "Please wait..." else if (registering) "Create account" else "Sign in")
        }
        TextButton(onClick = { registering = !registering; error = null }) {
            Text(if (registering) "Already registered? Sign in" else "New here? Create account", color = Cyan)
        }
        Text("Use the same account on every phone to see the same cloud tasks.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
fun DailyFlowWorkspace(userId: String) {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var tasks by remember { mutableStateOf(emptyList<Task>()) }
    val taskCollection = remember(userId) {
        FirebaseFirestore.getInstance().collection("users").document(userId).collection("tasks")
    }
    DisposableEffect(taskCollection) {
        val registration: ListenerRegistration = taskCollection.addSnapshotListener { snapshot, error ->
            if (error == null && snapshot != null) {
                tasks = snapshot.documents.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    Task(doc.getLong("id") ?: doc.id.toLongOrNull() ?: 0L, title,
                        doc.getString("time") ?: "No time",
                        doc.getBoolean("done") ?: false,
                        doc.getString("priority") ?: "Normal")
                }.sortedBy { it.id }
            }
        }
        onDispose { registration.remove() }
    }
    var newTask by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    val done = tasks.count { it.done }
    val progress = if (tasks.isEmpty()) 0f else done.toFloat() / tasks.size
    MaterialTheme(colorScheme = darkColorScheme(background=Bg, surface=Panel, primary=Blue, secondary=Cyan)) {
        Scaffold(containerColor=Bg, bottomBar={
            NavigationBar(containerColor=Color(0xFF0E1729)) {
                Tab.entries.forEach { item ->
                    val icon = when(item) {
                        Tab.HOME -> Icons.Default.Home; Tab.TASKS -> Icons.Default.CheckCircle
                        Tab.CALENDAR -> Icons.Default.CalendarMonth; Tab.FOCUS -> Icons.Default.Timer
                        Tab.HABITS -> Icons.Default.Whatshot; Tab.AI -> Icons.Default.AutoAwesome
                    }
                    NavigationBarItem(selected=tab==item, onClick={tab=item}, icon={Icon(icon,item.label)},
                        label={Text(item.label,fontSize=10.sp)},
                        colors=NavigationBarItemDefaults.colors(selectedIconColor=Blue, selectedTextColor=Blue,
                            indicatorColor=Color(0xFF1B3154), unselectedIconColor=Muted, unselectedTextColor=Muted))
                }
            }
        }, floatingActionButton={
            if(tab==Tab.HOME || tab==Tab.TASKS) FloatingActionButton(onClick={showAdd=true},containerColor=Blue) { Icon(Icons.Default.Add,"Add task") }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                when(tab) {
                    Tab.HOME -> HomeScreen(tasks,progress,done,{id->tasks.firstOrNull{it.id==id}?.let { task -> taskCollection.document(id.toString()).update("done", !task.done) }},{tab=it})
                    Tab.TASKS -> TasksScreen(tasks,{id->tasks.firstOrNull{it.id==id}?.let { task -> taskCollection.document(id.toString()).update("done", !task.done) }},{id->taskCollection.document(id.toString()).delete()})
                    Tab.CALENDAR -> CalendarScreen(tasks)
                    Tab.FOCUS -> FocusScreen()
                    Tab.HABITS -> HabitsScreen()
                    Tab.AI -> AiScreen()
                }
            }
        }
        if(showAdd) AlertDialog(onDismissRequest={showAdd=false},title={Text("Create a task")},
            text={OutlinedTextField(value=newTask,onValueChange={newTask=it},label={Text("Task name")},singleLine=true)},
            confirmButton={TextButton(onClick={
                if(newTask.isNotBlank()) {
                    val id = System.currentTimeMillis()
                    val task = Task(id,newTask.trim(),"No time")
                    taskCollection.document(id.toString()).set(mapOf("id" to id,"title" to task.title,"time" to task.time,"done" to false,"priority" to task.priority))
                }
                newTask="";showAdd=false
            }){Text("Add task")}},
            dismissButton={TextButton(onClick={showAdd=false}){Text("Cancel")}},containerColor=Panel)
    }
}

@Composable fun PageHeader(title:String, subtitle:String) {
    Column(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=18.dp)) {
        Text(title,fontSize=27.sp,fontWeight=FontWeight.Bold,color=Color.White)
        Text(subtitle,fontSize=13.sp,color=Muted)
    }
}
@Composable fun SectionTitle(title:String, action:String, onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal=20.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
        Text(title,color=Color.White,fontSize=17.sp,fontWeight=FontWeight.SemiBold)
        Text(action,color=Blue,fontSize=12.sp,modifier=Modifier.clickable{onClick()})
    }
}
@Composable fun TaskRow(task:Task,onToggle:(Long)->Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal=20.dp).background(Panel,RoundedCornerShape(16.dp)).clickable{onToggle(task.id)}.padding(15.dp),verticalAlignment=Alignment.CenterVertically) {
        Icon(if(task.done)Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,null,tint=if(task.done)Cyan else Muted)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(task.title,color=if(task.done)Muted else Color.White,fontWeight=FontWeight.Medium)
            Text(task.time,color=Muted,fontSize=11.sp)
        }
        if(task.priority=="High") Text("HIGH",color=Color(0xFFFF9D8E),fontSize=9.sp,fontWeight=FontWeight.Bold)
    }
}
@Composable fun HomeScreen(tasks:List<Task>,progress:Float,done:Int,onToggle:(Long)->Unit,onNavigate:(Tab)->Unit) {
    LazyColumn(contentPadding=PaddingValues(bottom=22.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(20.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                Column {
                    Text("DAILYFLOW",color=Cyan,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
                    Text("Hello, Vishal 👋",color=Color.White,fontSize=25.sp,fontWeight=FontWeight.Bold)
                    Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),color=Muted,fontSize=13.sp)
                }
                Icon(Icons.Default.Notifications,null,tint=Color.White,modifier=Modifier.padding(10.dp))
            }
        }
        item {
            Card(Modifier.padding(horizontal=20.dp).fillMaxWidth(),shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=Color.Transparent)) {
                Column(Modifier.background(Brush.linearGradient(listOf(Color(0xFF174A9B),Color(0xFF452A92)))).padding(20.dp)) {
                    Text("TODAY'S PROGRESS",color=Color(0xFFD8E8FF),fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
                    Row(verticalAlignment=Alignment.Bottom) {
                        Text("${(progress*100).toInt()}%",fontSize=42.sp,fontWeight=FontWeight.Bold,color=Color.White)
                        Spacer(Modifier.width(10.dp)); Text("$done of ${tasks.size} tasks completed",color=Color(0xFFD8E8FF),modifier=Modifier.padding(bottom=8.dp))
                    }
                    LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth().height(8.dp),color=Cyan,trackColor=Color(0x664D70A8))
                    Text("Small steps. Big changes. ✨",color=Color.White,fontSize=13.sp,modifier=Modifier.padding(top=8.dp))
                }
            }
        }
        item { SectionTitle("Today's tasks","See all"){onNavigate(Tab.TASKS)} }
        items(tasks.take(5),key={it.id}) { TaskRow(it,onToggle) }
        item {
            SectionTitle("Productivity tools","Explore"){onNavigate(Tab.AI)}
            Row(Modifier.padding(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                ToolCard("AI Planner",Icons.Default.AutoAwesome,Color(0xFF9B7BFF),Modifier.weight(1f)){onNavigate(Tab.AI)}
                ToolCard("Focus timer",Icons.Default.Timer,Cyan,Modifier.weight(1f)){onNavigate(Tab.FOCUS)}
            }
            Row(Modifier.padding(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                ToolCard("Calendar",Icons.Default.CalendarMonth,Blue,Modifier.weight(1f)){onNavigate(Tab.CALENDAR)}
                ToolCard("Habits",Icons.Default.Whatshot,Color(0xFFFFB84D),Modifier.weight(1f)){onNavigate(Tab.HABITS)}
            }
        }
    }
}
@Composable fun ToolCard(title:String,icon:androidx.compose.ui.graphics.vector.ImageVector,tint:Color,modifier:Modifier,onClick:()->Unit) {
    Row(modifier.padding(vertical=5.dp).background(Panel,RoundedCornerShape(16.dp)).clickable{onClick()}.padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
        Icon(icon,null,tint=tint); Spacer(Modifier.width(8.dp)); Text(title,color=Color.White,fontSize=12.sp,fontWeight=FontWeight.Medium)
    }
}
@Composable fun TasksScreen(tasks:List<Task>,onToggle:(Long)->Unit,onDelete:(Long)->Unit) {
    PageHeader("My tasks","Stay in control of everything")
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { Text("${tasks.count{it.done}} completed • ${tasks.count{!it.done}} remaining",color=Muted,modifier=Modifier.padding(horizontal=20.dp)) }
        items(tasks,key={it.id}) { task ->
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)){TaskRow(task,onToggle)}
                IconButton(onClick={onDelete(task.id)}){Icon(Icons.Default.DeleteOutline,"Delete",tint=Muted)}
            }
        }
        if(tasks.isEmpty()) item { Text("No tasks yet. Tap + to add your first task.",color=Muted,modifier=Modifier.padding(24.dp)) }
    }
}
@Composable fun CalendarScreen(tasks:List<Task>) {
    PageHeader("Calendar","Your schedule at a glance")
    val today=LocalDate.now()
    Column(Modifier.padding(horizontal=20.dp).fillMaxWidth().background(Panel,RoundedCornerShape(22.dp)).padding(16.dp)) {
        Text(today.format(DateTimeFormatter.ofPattern("MMMM yyyy")),color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){listOf("M","T","W","T","F","S","S").forEach{Text(it,color=Muted,modifier=Modifier.weight(1f))}}
        Spacer(Modifier.height(12.dp))
        val first=today.withDayOfMonth(1); val blanks=first.dayOfWeek.value-1; val days=first.lengthOfMonth()
        for(week in 0..5) {
            Row(Modifier.fillMaxWidth()) {
                for(day in 1..7) {
                    val n=week*7+day-blanks
                    Box(Modifier.weight(1f).padding(3.dp).aspectRatio(1f).background(if(n==today.dayOfMonth)Blue else Color.Transparent,CircleShape),contentAlignment=Alignment.Center) {
                        if(n in 1..days) Text("$n",color=if(n==today.dayOfMonth)Color.White else Muted,fontSize=12.sp)
                    }
                }
            }
            if(week*7+7-blanks>=days) break
        }
    }
    Spacer(Modifier.height(20.dp)); SectionTitle("Scheduled tasks","",{})
    tasks.forEach { TaskRow(it,{}) }
}
@Composable fun FocusScreen() {
    var seconds by remember { mutableIntStateOf(25*60) }; var running by remember { mutableStateOf(false) }; var sessions by remember { mutableIntStateOf(0) }
    LaunchedEffect(running) {
        while(running && seconds>0){delay(1000);seconds--}
        if(running && seconds==0){running=false;sessions++;seconds=5*60}
    }
    PageHeader("Focus room","One thing at a time. You’ve got this.")
    Column(Modifier.fillMaxWidth().padding(22.dp).background(Panel,RoundedCornerShape(24.dp)).padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Text("POMODORO",color=Cyan,fontSize=11.sp,letterSpacing=2.sp,fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(24.dp)); Text("%02d:%02d".format(seconds/60,seconds%60),color=Color.White,fontSize=58.sp,fontWeight=FontWeight.Light)
        Text(if(seconds>5*60)"Focus session" else "Break time",color=Muted)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Button(onClick={running=!running}){Text(if(running)"Pause" else "Start focus")}
            OutlinedButton(onClick={running=false;seconds=25*60}){Text("Reset")}
        }
        Spacer(Modifier.height(18.dp)); Text("Sessions completed: $sessions",color=Muted)
    }
}
@Composable fun HabitsScreen() {
    PageHeader("Habit tracker","Build consistency, one day at a time")
    val habits=listOf("Exercise daily","Read 10 pages","Drink 8 glasses of water","Study German")
    var checked by remember { mutableStateOf(setOf(0,2)) }
    Column(verticalArrangement=Arrangement.spacedBy(12.dp),modifier=Modifier.padding(horizontal=20.dp)) {
        Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(18.dp)){Text("🔥  12 day streak",color=Color(0xFFFFC15B),fontSize=22.sp,fontWeight=FontWeight.Bold);Text("Keep your momentum going!",color=Muted)}
        }
        habits.forEachIndexed { index,habit ->
            Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(15.dp)).clickable{checked=if(index in checked)checked-index else checked+index}.padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                Checkbox(checked=index in checked,onCheckedChange={checked=if(it)checked+index else checked-index})
                Text(habit,color=Color.White,modifier=Modifier.weight(1f)); Text(if(index in checked)"Done" else "Today",color=if(index in checked)Cyan else Muted,fontSize=11.sp)
            }
        }
    }
}
@Composable fun AiScreen() {
    var prompt by remember { mutableStateOf("") }
    PageHeader("AI assistant","Your planning companion")
    Column(Modifier.fillMaxSize().padding(horizontal=20.dp)) {
        Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(18.dp)) {
                Icon(Icons.Default.AutoAwesome,null,tint=Color(0xFFB69CFF),modifier=Modifier.size(30.dp))
                Text("Hi Vishal! 👋",color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
                Text("I can help organize your day, prioritize tasks and build a study routine.",color=Muted)
            }
        }
        Spacer(Modifier.height(14.dp))
        listOf("Plan my day","Create a German B2 study routine","Help me prioritize my tasks").forEach {
            AssistChip(onClick={prompt=it},label={Text(it)},leadingIcon={Icon(Icons.Default.AutoAwesome,null)})
        }
        Spacer(Modifier.weight(1f))
        Text("AI requires a secure backend and provider API key. This starter sends no data.",color=Muted,fontSize=11.sp)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(18.dp)).padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
            androidx.compose.foundation.text.BasicTextField(value=prompt,onValueChange={prompt=it},modifier=Modifier.weight(1f),singleLine=true,decorationBox={inner->if(prompt.isEmpty())Text("Ask DailyFlow...",color=Muted);inner()})
            IconButton(onClick={prompt=""}){Icon(Icons.Default.Send,null,tint=Blue)}
        }
        Spacer(Modifier.height(12.dp))
    }
}
