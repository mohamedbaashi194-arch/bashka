package com.bashkastudio.cleaner
import android.app.Activity;import android.content.Intent;import android.graphics.Color;import android.os.Bundle;import android.os.Environment;import android.os.StatFs;import android.provider.Settings;import android.widget.*
class MainActivity:Activity(){
 override fun onCreate(s:Bundle?){super.onCreate(s)
  val root=LinearLayout(this);root.orientation=1;root.setPadding(40,50,40,50);root.setBackgroundColor(Color.parseColor("#100B17"))
  val h=TextView(this);h.text="🧹 BASHKA CLEANER";h.textSize=26f;h.setTextColor(Color.parseColor("#E9A43B"));root.addView(h)
  val info=TextView(this);info.setTextColor(Color.WHITE);info.textSize=18f
  val st=StatFs(Environment.getDataDirectory().path);val free=st.availableBytes/1073741824.0;val total=st.totalBytes/1073741824.0
  info.text="\nStorage: %.1f GB free / %.1f GB\n".format(free,total);root.addView(info)
  fun btn(t:String,action:()->Unit){val b=Button(this);b.text=t;b.setBackgroundColor(Color.parseColor("#E9A43B"));b.setTextColor(Color.BLACK);b.setOnClickListener{action()};root.addView(b)}
  btn("🗑 TRASH / STORAGE"){startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))}
  btn("📁 MY FILES"){try{startActivity(packageManager.getLaunchIntentForPackage("com.sec.android.app.myfiles"))}catch(e:Exception){}}
  btn("⚙ APPS - CACHE"){startActivity(Intent(Settings.ACTION_APPLICATION_SETTINGS))}
  btn("🧹 DEVICE CARE"){try{startActivity(packageManager.getLaunchIntentForPackage("com.samsung.android.lool"))}catch(e:Exception){}}
  val tip=TextView(this);tip.text="\n1. Trash → Empty\n2. Large files → Delete\n3. TikTok/WhatsApp → Clear cache";tip.setTextColor(Color.LTGRAY);root.addView(tip)
  setContentView(root)
 }
}
