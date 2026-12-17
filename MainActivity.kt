package com.smartattendance.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Student(val id: Long, val name: String, val batch: String, val phone: String,
    var status: String = "Not marked", var markedAt: Long = 0L, var reply: String = "")

class MainActivity : Activity() {
    private val data = mutableListOf<Student>()
    private val prefs by lazy { getSharedPreferences("attendance", MODE_PRIVATE) }
    private lateinit var body: LinearLayout
    private val dark = Color.rgb(16,37,29)
    private val green = Color.rgb(22,163,74)
    private val pale = Color.rgb(239,246,241)
    private val today get() = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); load(); page("Dashboard") }
    private fun label(s:String, size:Float=15f, color:Int=dark, bold:Boolean=false) = TextView(this).apply {
        text=s; textSize=size; setTextColor(color); if(bold) setTypeface(typeface, 1)
        setPadding(4,dp(5),4,dp(5))
    }
    private fun dp(n:Int)= (n*resources.displayMetrics.density).toInt()
    private fun btn(s:String, action:()->Unit, primary:Boolean=false)=Button(this).apply {
        text=s; isAllCaps=false; textSize=13f; setTextColor(if(primary) Color.WHITE else dark)
        if(primary) setBackgroundColor(green); setOnClickListener { action() }
    }
    private fun card()=LinearLayout(this).apply {
        orientation=LinearLayout.VERTICAL; setPadding(dp(14),dp(10),dp(14),dp(10))
        setBackgroundColor(Color.WHITE); elevation=dp(2).toFloat()
        layoutParams=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(12) }
    }
    private fun page(name:String) {
        val root=LinearLayout(this).apply { orientation=1; setBackgroundColor(pale) }
        val head=LinearLayout(this).apply { orientation=1; setPadding(dp(18),dp(16),dp(18),dp(12)); setBackgroundColor(dark) }
        head.addView(label("SMART ATTENDANCE",12f,Color.rgb(161,220,178),true))
        head.addView(label(name,25f,Color.WHITE,true))
        head.addView(label("Coaching Institute • $today",13f,Color.LTGRAY))
        root.addView(head)
        val nav=LinearLayout(this).apply { gravity=Gravity.CENTER; setBackgroundColor(Color.WHITE) }
        listOf("Dashboard","Students","Attendance","Reports").forEach { tab ->
            nav.addView(btn(tab,{page(tab)}),LinearLayout.LayoutParams(0,dp(48),1f))
        }
        root.addView(nav)
        val scroll=ScrollView(this)
        body=LinearLayout(this).apply { orientation=1; setPadding(dp(16),dp(14),dp(16),dp(24)) }
        scroll.addView(body); root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f)); setContentView(root)
        when(name) { "Dashboard"->dashboard(); "Students"->studentPage(); "Attendance"->attendancePage(); else->reports() }
    }
    private fun dashboard() {
        val p=data.count{it.status=="Present"}; val a=data.count{it.status=="Absent"}
        val pending=data.count{it.status=="Absent"&&it.reply.isBlank()&&System.currentTimeMillis()-it.markedAt>=600000}
        body.addView(label("Today's overview",18f,dark,true))
        val c=card(); c.addView(label("TOTAL STUDENTS     ${data.size}",17f,dark,true))
        c.addView(label("PRESENT     $p       ABSENT     $a",15f,green,true))
        c.addView(label("FOLLOW-UP TASKS     $pending",14f)); body.addView(c)
        body.addView(btn("＋  Add student",{addStudent()},true))
        body.addView(btn("✓  Take attendance",{page("Attendance")}))
        body.addView(btn("▤  View reports",{page("Reports")}))
        body.addView(label("Absent verification",18f,dark,true))
        data.filter{it.status=="Absent"}.forEach{body.addView(absentCard(it))}
        if(data.isEmpty()) body.addView(label("No students yet. Add a student to begin."))
        body.addView(label("Demo: parent responses are simulated; no message is sent.",12f,Color.GRAY))
    }
    private fun studentPage() {
        body.addView(btn("＋  Add new student",{addStudent()},true))
        if(data.isEmpty()) body.addView(label("No students registered."))
        data.forEach { s ->
            val c=card(); c.addView(label(s.name,17f,dark,true)); c.addView(label("Batch: ${s.batch}"))
            c.addView(label("Parent phone: ${s.phone.ifBlank{"Not provided"}}"))
            c.addView(btn("Delete student",{data.remove(s); save(); page("Students")}))
            body.addView(c)
        }
    }
    private fun attendancePage() {
        body.addView(label("Mark today's attendance",18f,dark,true))
        if(data.isEmpty()) body.addView(btn("Add students first",{addStudent()},true))
        data.forEach { s ->
            val c=card(); c.addView(label(s.name,17f,dark,true))
            c.addView(label("${s.batch} • ${s.status}"))
            val row=LinearLayout(this).apply{orientation=0}
            row.addView(btn("Present",{mark(s,"Present");page("Attendance")},true),LinearLayout.LayoutParams(0,-2,1f))
            row.addView(btn("Absent",{mark(s,"Absent");page("Attendance")}),LinearLayout.LayoutParams(0,-2,1f))
            c.addView(row); body.addView(c)
        }
    }
    private fun reports() {
        val p=data.count{it.status=="Present"}; val a=data.count{it.status=="Absent"}
        body.addView(label("Attendance report",18f,dark,true))
        val c=card(); c.addView(label("Present: $p",17f,green,true)); c.addView(label("Absent: $a",17f))
        c.addView(label("Not marked: ${data.size-p-a}"))
        c.addView(label("Attendance rate: ${if(p+a==0) 0 else p*100/(p+a)}%")); body.addView(c)
        data.forEach { s -> val x=card(); x.addView(label(s.name,16f,dark,true))
            x.addView(label("${s.batch} • ${s.status}"))
            if(s.status=="Absent") x.addView(label("Parent response: ${s.reply.ifBlank{"No reply"}}"))
            body.addView(x)
        }
    }
    private fun absentCard(s:Student):LinearLayout {
        val c=card(); c.addView(label(s.name,16f,dark,true))
        val mins=((System.currentTimeMillis()-s.markedAt)/60000).coerceAtLeast(0)
        c.addView(label("Absent about $mins min • Parent: ${s.phone}"))
        when {
            s.reply.isNotBlank()->c.addView(label("Response: ${s.reply}",14f,green,true))
            mins>=10->{c.addView(label("Follow-up task: Contact parent / verify absence.",14f))
                c.addView(btn("Mark follow-up completed",{s.reply="Staff follow-up completed";save();page("Dashboard")}))}
            else->{c.addView(label("Waiting for parent verification."))
                c.addView(btn("Parent: On Leave",{s.reply="On Leave";save();page("Dashboard")}))
                c.addView(btn("Parent: Running Late",{s.reply="Running Late";save();page("Dashboard")}))}
        }
        return c
    }
    private fun mark(s:Student,status:String){s.status=status;s.markedAt=System.currentTimeMillis();s.reply="";save()}
    private fun addStudent() {
        val box=LinearLayout(this).apply{orientation=1;setPadding(dp(18),0,dp(18),0)}
        val n=EditText(this).apply{hint="Student full name"}
        val b=EditText(this).apply{hint="Class / batch"}
        val ph=EditText(this).apply{hint="Parent phone (optional)";inputType=3}
        box.addView(n);box.addView(b);box.addView(ph)
        AlertDialog.Builder(this).setTitle("Add student").setView(box).setNegativeButton("Cancel",null)
            .setPositiveButton("Save"){_,_->if(n.text.isNotBlank()&&b.text.isNotBlank()){
                data.add(Student(System.currentTimeMillis(),n.text.toString().trim(),b.text.toString().trim(),ph.text.toString().trim()))
                save();page("Students")
            }else Toast.makeText(this,"Name and batch are required",Toast.LENGTH_LONG).show()}.show()
    }
    private fun save() {
        val arr=JSONArray()
        data.forEach{s->arr.put(JSONObject().apply{put("id",s.id);put("name",s.name);put("batch",s.batch)
            put("phone",s.phone);put("status",s.status);put("markedAt",s.markedAt);put("reply",s.reply)})}
        prefs.edit().putString("students",arr.toString()).apply()
    }
    private fun load() {
        try { val arr=JSONArray(prefs.getString("students","[]"))
            for(i in 0 until arr.length()){val o=arr.getJSONObject(i);data.add(Student(o.optLong("id"),
                o.optString("name"),o.optString("batch"),o.optString("phone"),o.optString("status","Not marked"),
                o.optLong("markedAt"),o.optString("reply")))}
        } catch(_:Exception){}
    }
}
