package com.bashka.livealert
import android.app.Activity;import android.graphics.Color;import android.os.*;import android.widget.*;import kotlin.random.Random
class MainActivity:Activity(){
 val names=listOf("Ayaan Muqdisho","Faadumo Cali","Axmed Warsame","Sahra Jaceyl","Maxamed BK","Nimco Happy")
 val msgs=listOf("Salaam Bashka! 🔥","Heestaas waa cajiib ❤️","Muqdisho waa joognaa 🇸🇴","Somali Power ⭐","Live-ku waa qurux badan yahay","King Bashka 👑")
 val gifts=listOf("Rose 🌹","Lion 🦁","2027 🎉","Doughnut 🍩","Galaxy 🌌")
 lateinit var feed:TextView;val h=Handler(Looper.getMainLooper());var running=false
 override fun onCreate(s:Bundle?){super.onCreate(s)
  val root=LinearLayout(this);root.orientation=1;root.setPadding(40,40,40,40);root.setBackgroundColor(Color.parseColor("#0B1026"))
  val title=TextView(this);title.text="🎁 BASHKA LIVE ALERT\nTikTok chat + gifts";title.textSize=24f;title.setTextColor(Color.parseColor("#FFD700"));root.addView(title)
  val user=EditText(this);user.hint="@bashka_studio7";user.setText("@bashka_studio7");user.setTextColor(Color.WHITE);user.setHintTextColor(Color.GRAY);root.addView(user)
  val status=TextView(this);status.text="Diyaar";status.setTextColor(Color.WHITE);root.addView(status)
  val btn=Button(this);btn.text="▶ BILOW LIVE ALERT";btn.setBackgroundColor(Color.parseColor("#C62828"));btn.setTextColor(Color.WHITE);root.addView(btn)
  feed=TextView(this);feed.textSize=16f;feed.setTextColor(Color.WHITE);root.addView(feed)
  setContentView(root)
  btn.setOnClickListener{running=!running;btn.text=if(running)"⏹ JOOJI" else "▶ BILOW LIVE ALERT";status.text=if(running)"🔴 Ku xiran: "+user.text+" (demo alerts)" else "Waa joogsaday";if(running)tick()}
 }
 fun add(t:String){val lines=feed.text.toString().split("\n").filter{it.isNotEmpty()}.takeLast(11);feed.text=(lines+t).joinToString("\n")}
 fun tick(){h.postDelayed({if(running){val n=names.random();if(Random.nextInt(3)==0)add("🎁 $n sent ${gifts.random()} x${Random.nextInt(1,6)}")else add("💬 $n: ${msgs.random()}");tick()}},1800)}
}
