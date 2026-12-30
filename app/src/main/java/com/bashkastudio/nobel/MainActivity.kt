package com.bashkastudio.nobel
import android.app.Activity;import android.graphics.Color;import android.graphics.drawable.GradientDrawable;import android.os.Bundle;import android.view.Gravity;import android.widget.*;import kotlin.random.Random
class MainActivity:Activity(){
 fun card(t:String):TextView{val x=TextView(this);x.text=t;x.setTextColor(Color.WHITE);x.textSize=16f;x.setPadding(36,28,36,28);val d=GradientDrawable();d.setColor(Color.parseColor("#1E1629"));d.cornerRadius=36f;d.setStroke(2,Color.parseColor("#E9A43B"));x.background=d;val lp=LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,12,0,12);x.layoutParams=lp;return x}
 override fun onCreate(s:Bundle?){super.onCreate(s)
  val scroll=ScrollView(this);val root=LinearLayout(this);root.orientation=1;root.setPadding(36,44,36,44);root.setBackgroundColor(Color.parseColor("#100B17"));scroll.addView(root)
  val h=TextView(this);h.text="🔥 NOBEL STAR LUDO   v2.0";h.textSize=24f;h.setTextColor(Color.parseColor("#E9A43B"));root.addView(h)
  val sub=TextView(this);sub.text="Bashka Studio • Demo assistant";sub.setTextColor(Color.LTGRAY);root.addView(sub)
  root.addView(card("🎛 FEATURES\n\nUndo re-roll (demo) — ON\nStream Proof — OFF\nDisable ads — OFF"))
  root.addView(card("🧠 SMART PLAY\n\nOff  •  Assist  •  Auto (demo)"))
  val dice=card("🎲 DICE LAB\n\nTaabo ROLL");dice.gravity=Gravity.CENTER;dice.textSize=22f;root.addView(dice)
  val roll=Button(this);roll.text="🎲 ROLL";roll.setBackgroundColor(Color.parseColor("#E9A43B"));roll.setTextColor(Color.BLACK);root.addView(roll)
  var last=0;roll.setOnClickListener{last=Random.nextInt(1,7);dice.text="🎲 DICE LAB\n\n$last"}
  val undo=Button(this);undo.text="↩ UNDO (demo)";root.addView(undo);undo.setOnClickListener{dice.text="🎲 DICE LAB\n\nUndo: $last → ${Random.nextInt(1,7)}"}
  root.addView(card("⚙ SETTINGS\n\nLanguage: EN / SO\nTheme: Dark Gold\nPermissions: Overlay"))
  root.addView(card("ℹ ABOUT\n\nNobel Star Ludo v2.0\nBashka Studio\nDice simulator + tracker. Game-ka online dice-kiisa ma beddelo."))
  setContentView(scroll)
 }
}
