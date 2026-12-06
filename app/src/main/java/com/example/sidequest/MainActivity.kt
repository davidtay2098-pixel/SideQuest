package com.example.sidequest

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import org.json.JSONArray
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

// AI-assisted: ChatGPT, AI-039 / P039. Goal: compact native Android demo, navigation, wheels, persistence, search and external actions.
class MainActivity : Activity() {
    private val gold = Color.rgb(212,175,55)
    private val white = Color.WHITE
    private val dark = Color.rgb(20,20,20)
    private val card = Color.rgb(42,42,42)
    private val muted = Color.rgb(190,190,190)
    private val prefs by lazy { getSharedPreferences("sidequest", MODE_PRIVATE) }
    private lateinit var root: LinearLayout
    private lateinit var body: LinearLayout
    private var tab = "Home"
    private var person = "Any"
    private var cats = mutableSetOf<String>()
    private var max = Int.MAX_VALUE
    private var last: Quest? = null
    private var spinning = false
    private val ideas = mutableListOf<String>()
    private var backAction: (() -> Unit)? = null
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.statusBarColor = dark; window.navigationBarColor = dark
        show("Home")
        if (!prefs.getBoolean("welcomed", false)) AlertDialog.Builder(this).setTitle("Welcome to SideQuest").setMessage("Your greatest adventure starts here.").setPositiveButton("Continue as Guest") { _, _ -> prefs.edit().putBoolean("welcomed", true).apply() }.setCancelable(false).show()
    }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Int = 14) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun label(s: String, size: Float = 16f, color: Int = white) = TextView(this).apply { text = s; textSize = size; setTextColor(color); setPadding(0,dp(7),0,dp(7)) }
    private fun heading(s: String) { body.addView(label(s, 28f, gold).apply { typeface = Typeface.DEFAULT_BOLD }) }
    private fun button(s: String, primary: Boolean = false, action: () -> Unit): Button = Button(this).apply { text = s; isAllCaps = false; setTextColor(if(primary) dark else white); background = rounded(if(primary) gold else card); minHeight = dp(48); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0,dp(4),0,dp(4)) }; setOnClickListener { action() } }
    private fun add(s: String, primary: Boolean = false, action: () -> Unit) { body.addView(button(s,primary,action)) }
    private fun shell(title: String) {
        root = column().apply { setBackgroundColor(dark); fitsSystemWindows = true }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        body = column().apply { setPadding(dp(20),dp(16),dp(20),dp(16)) }
        scroll.addView(body); root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setBackgroundColor(card) }
        listOf("Discover","Home","Social","Profile").forEach { name ->
            val b = TextView(this).apply { text = name; gravity = Gravity.CENTER; textSize = 14f; setTextColor(if(name==tab) gold else white); setPadding(0,dp(18),0,dp(18)); setOnClickListener { if(!spinning) show(name) } }
            nav.addView(b,LinearLayout.LayoutParams(0,-2,1f))
        }
        root.addView(nav); setContentView(root); heading(title)
    }
    private fun show(name: String) { tab=name; backAction=null; when(name) { "Home" -> home(); "Discover" -> discover(); "Social" -> group(); else -> profile() } }
    private fun home(autoSpin: Boolean = false) {
        shell("SideQuest")
        body.addView(label("Welcome to the beginning of your greatest adventure.",16f,muted))
        val actions=LinearLayout(this)
        actions.addView(button("Group Wheel") { if(!spinning) show("Social") },LinearLayout.LayoutParams(0,-2,1f))
        actions.addView(button("Filters") { filters() },LinearLayout.LayoutParams(0,-2,1f)); body.addView(actions)
        body.addView(label("$person • ${if(cats.isEmpty()) "All categories" else cats.joinToString()} • ${if(max==Int.MAX_VALUE) "Any time" else "$max min"}",13f,muted))
        val wheel=Wheel(QuestData.categories); body.addView(wheel,LinearLayout.LayoutParams(-1,dp(290)))
        fun spin() {
            if(spinning) return
            val q=QuestData.pick(QuestData.eligible(person,cats,max),last?.id)
            if(q==null) { AlertDialog.Builder(this).setTitle("No matching activities").setMessage("Try changing your filters.").setPositiveButton("Filters") { _,_->filters() }.setNegativeButton("Close",null).show(); return }
            spinning=true
            wheel.spin(QuestData.categories.indexOf(q.categories.first())) { spinning=false; last=q; record(q); details(q,true) }
        }
        wheel.setOnClickListener { spin() }; add("Quick Spin",true) { spin() }
        if(last!=null) add("Try Again") { spin() }
        add("Favorites") { if(!spinning) favorites() }
        if(autoSpin) wheel.post { if(!isFinishing && !isDestroyed) spin() }
    }
    private fun filters() {
        if(spinning) return
        val layout=column().apply { setPadding(dp(20),dp(8),dp(20),dp(8)) }
        fun spinner(options: List<String>, selected: Int): Spinner = Spinner(this).apply { adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,options); setSelection(selected.coerceAtLeast(0)); layout.addView(this) }
        val people=listOf("Any","Solo","Duo","Group")
        layout.addView(TextView(this).apply{text="Participants"}); val p=spinner(people,people.indexOf(person))
        val times=listOf(Int.MAX_VALUE,59,120,240,480,1440)
        layout.addView(TextView(this).apply{text="Available time"}); val t=spinner(listOf("Any time","Less than 1 hour","Up to 2 hours","Up to 4 hours","Half day","Full day"),times.indexOf(max))
        val boxes=QuestData.categories.map { c->CheckBox(this).apply { text=c; isChecked=c in cats; layout.addView(this) } }
        val scroll=ScrollView(this); scroll.addView(layout)
        AlertDialog.Builder(this).setTitle("Customize filters").setView(scroll).setPositiveButton("Apply") { _,_->person=people[p.selectedItemPosition]; max=times[t.selectedItemPosition]; cats=boxes.filter{it.isChecked}.map{it.text.toString()}.toMutableSet(); home() }.setNeutralButton("Reset") { _,_->person="Any"; max=Int.MAX_VALUE; cats.clear(); home() }.setNegativeButton("Cancel",null).show()
    }
    private fun details(q: Quest, generated: Boolean, returnTo: (() -> Unit)? = null) {
        backAction=returnTo ?: { show(tab) }; shell(if(generated) "✦ Your SideQuest" else "Activity details")
        body.addView(label(q.name,30f)); body.addView(label(q.categories.joinToString(" • "),14f,gold)); body.addView(label(q.description)); body.addView(label("${q.minutes} minutes • ${q.people.joinToString()}")); body.addView(label("Estimated cost: ${q.cost} CAD",16f,muted))
        add(if(q.id in saved()) "Remove from Favorites" else "Save to Favorites",true) { val ids=saved(); if(!ids.add(q.id)) ids.remove(q.id); prefs.edit().putStringSet("favorites",ids).apply(); details(q,generated,returnTo) }
        if(q.maps.isNotEmpty()) add("Find nearby locations") { openIntent(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/maps/search/?api=1&query="+Uri.encode(q.maps)))) }
        add("Share activity") { openIntent(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,"My SideQuest: ${q.name} — ${q.description} (${q.minutes} min)")},"Share SideQuest")) }
        if(generated) add("Try Again") { home(true) }
        add("Back") { (returnTo ?: {show(tab)})() }
    }
    private fun openIntent(i:Intent) { try {startActivity(i)} catch(e:Exception){Toast.makeText(this,"No compatible app available",Toast.LENGTH_SHORT).show()} }
    private fun discover() {
        shell("Discover"); val input=EditText(this).apply { hint="Search activities...";setSingleLine();setTextColor(white);setHintTextColor(muted);setPadding(dp(12),dp(12),dp(12),dp(12));background=rounded(card) };body.addView(input)
        val selector=Spinner(this).apply { adapter=object:ArrayAdapter<String>(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("All categories")+QuestData.categories){override fun getView(position:Int,convertView:View?,parent:ViewGroup):View = super.getView(position,convertView,parent).also{(it as? TextView)?.setTextColor(white)}} };body.addView(selector)
        val list=column();body.addView(list)
        fun refresh(){ val query=input.text.toString().trim();val c=selector.selectedItem?.toString()?:"All categories";list.removeAllViews();val matches=QuestData.quests.filter{(c=="All categories"||c in it.categories)&& (it.name+" "+it.description+" "+it.categories.joinToString()).contains(query,true)};if(matches.isEmpty())list.addView(label("No matching activities",16f,muted));matches.forEach{q->list.addView(button("${q.name}  ·  ${q.minutes} min"){details(q,false)})} }
        input.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){refresh()};override fun afterTextChanged(s:Editable?){}})
        selector.onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{override fun onItemSelected(p:AdapterView<*>?,v:View?,pos:Int,id:Long){refresh()};override fun onNothingSelected(p:AdapterView<*>?){}}
        refresh()
    }
    private fun group() {
        shell("Group Quest");body.addView(label("Add your own ideas. Let the wheel decide.",16f,muted))
        val entry=EditText(this).apply{hint="Enter activity";setSingleLine();setTextColor(white);setHintTextColor(muted)};body.addView(entry)
        add("Add idea"){if(spinning)return@add;val s=entry.text.toString().trim();if(s.isEmpty()||s.length>60||ideas.size>=12||ideas.any{it.equals(s,true)})Toast.makeText(this,"Use a unique idea, 1–60 characters, maximum 12",Toast.LENGTH_SHORT).show() else {ideas.add(s);group()}}
        ideas.forEachIndexed{i,s->add("$s  ×"){if(!spinning){ideas.removeAt(i);group()}}}
        val wheel=Wheel(ideas.toList());body.addView(wheel,LinearLayout.LayoutParams(-1,dp(250)))
        add("Spin Group Wheel",true){if(!spinning){if(ideas.size<2)Toast.makeText(this,"Add at least two ideas",Toast.LENGTH_SHORT).show() else {val index=ideas.indices.random();val winner=ideas[index];spinning=true;wheel.spin(index){spinning=false;AlertDialog.Builder(this).setTitle("✦ Your group SideQuest").setMessage(winner).setPositiveButton("Done",null).show()}}}}
        add("Reset ideas"){if(!spinning){ideas.clear();group()}}
    }
    private fun saved()=prefs.getStringSet("favorites",emptySet())!!.toMutableSet()
    private fun favorites(){backAction={show(tab)};shell("Favorites");val items=QuestData.quests.filter{it.id in saved()};if(items.isEmpty())body.addView(label("No saved activities yet.",16f,muted));items.forEach{q->add(q.name){details(q,false,{favorites()})}};add("Back"){show(tab)}}
    private fun historyArray():JSONArray=try{JSONArray(prefs.getString("history","[]"))}catch(e:Exception){JSONArray()}
    private fun record(q:Quest){val old=historyArray();val updated=JSONArray().put(JSONObject().put("id",q.id).put("time",System.currentTimeMillis()));for(i in 0 until minOf(old.length(),49))old.optJSONObject(i)?.let{updated.put(it)};prefs.edit().putString("history",updated.toString()).apply()}
    private fun history(){backAction={show("Profile")};shell("Activity history");val a=historyArray();if(a.length()==0)body.addView(label("No suggestions yet.",16f,muted));for(i in 0 until a.length()){val item=a.optJSONObject(i)?:continue;val q=QuestData.quests.find{it.id==item.optString("id")}?:continue;add(q.name+" · "+DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(Date(item.optLong("time")))){details(q,false,{history()})}};add("Clear history"){prefs.edit().remove("history").apply();history()};add("Back"){show("Profile")}}
    private fun profile(){shell("Profile");body.addView(label(prefs.getString("name","Adventurer")?:"Adventurer",24f));body.addView(label("Local guest profile",14f,muted));add("Edit display name"){val e=EditText(this);e.setText(prefs.getString("name","Adventurer"));AlertDialog.Builder(this).setTitle("Display name").setView(e).setPositiveButton("Save"){_,_->val n=e.text.toString().trim();if(n.length in 1..30){prefs.edit().putString("name",n).apply();profile()}else Toast.makeText(this,"Enter 1–30 characters",Toast.LENGTH_SHORT).show()}.setNegativeButton("Cancel",null).show()};add("Favorites"){favorites()};add("Activity history"){history()};add("Settings"){settings()}}
    private fun settings(){backAction={show("Profile")};shell("Settings");body.addView(label("SideQuest · Academic demo",18f));val sw=Switch(this).apply{text="Wheel animation";setTextColor(white);isChecked=prefs.getBoolean("animation",true);setOnCheckedChangeListener{_,v->prefs.edit().putBoolean("animation",v).apply()}};body.addView(sw);add("Back"){show("Profile")}}
    @Deprecated("Legacy back handling for compact demo") override fun onBackPressed(){if(spinning)return;val b=backAction;if(b!=null){backAction=null;b()}else if(tab!="Home")show("Home")else super.onBackPressed()}
    inner class Wheel(private val names:List<String>):View(this@MainActivity){
        private val paint=Paint(Paint.ANTI_ALIAS_FLAG);private var angle=0f
        init{contentDescription="Activity wheel"}
        override fun onDraw(c:Canvas){super.onDraw(c);val x=width/2f;val y=height/2f;val r=minOf(x,y)-dp(16);if(r<=0)return;val bounds=RectF(x-r,y-r,x+r,y+r);val n=maxOf(names.size,1);val sweep=360f/n;for(i in 0 until n){paint.color=if(i%2==0)gold else card;c.drawArc(bounds,-90f+angle+i*sweep,sweep,true,paint);if(names.isNotEmpty()){c.save();c.rotate(angle+(i+.5f)*sweep,x,y);paint.color=if(i%2==0)dark else white;paint.textSize=dp(if(n>8)10 else 12).toFloat();paint.textAlign=Paint.Align.CENTER;c.drawText(names[i].take(15),x,y-r*.70f,paint);c.restore()}};paint.color=dark;c.drawCircle(x,y,r*.28f,paint);paint.color=white;paint.textSize=dp(16).toFloat();paint.textAlign=Paint.Align.CENTER;c.drawText("SQ",x,y+dp(5),paint);paint.color=white;val pointer=Path().apply{moveTo(x-dp(10),y-r-dp(8));lineTo(x+dp(10),y-r-dp(8));lineTo(x,y-r+dp(14));close()};c.drawPath(pointer,paint)}
        fun spin(index:Int,done:()->Unit){val n=maxOf(names.size,1);val target=360f-(index+.5f)*360f/n;val delta=((target-angle)%360f+360f)%360f;val a=android.animation.ValueAnimator.ofFloat(angle,angle+1080f+delta);a.duration=if(prefs.getBoolean("animation",true))1800 else 0;a.interpolator=android.view.animation.DecelerateInterpolator();a.addUpdateListener{angle=it.animatedValue as Float;invalidate()};a.addListener(object:android.animation.AnimatorListenerAdapter(){override fun onAnimationEnd(animation:android.animation.Animator){if(!isFinishing && !isDestroyed)done()}});a.start()}
    }
}
