package local.zeus.icons;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowInsetsController;
import android.widget.*;

/** Device-private UI preference. No broadcasting and no writes to launcher settings. */
final class ThemeUi {
    private static final String FILE="zeus_appearance";
    static ThemePalette read(Context c){
        SharedPreferences p=c.getSharedPreferences(FILE,Context.MODE_PRIVATE);
        boolean night=(c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        return new ThemePalette(p.getInt("mode",ThemePalette.SYSTEM),p.getInt("accent",0),night);
    }
    static int style(ThemePalette p){
        return p.dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar;
    }
    static void bars(Window w,ThemePalette p){
        if(w==null)return;
        WindowInsetsController c=w.getInsetsController();
        int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        if(c!=null)c.setSystemBarsAppearance(p.dark?0:flags,flags);
    }
    static void control(Switch s,ThemePalette p){
        int[][] states={{android.R.attr.state_checked},{}};
        s.setThumbTintList(new ColorStateList(states,new int[]{p.accent,p.muted}));
        s.setTrackTintList(new ColorStateList(states,new int[]{ThemePalette.blend(p.surface,p.accent,.35),ThemePalette.blend(p.surface,p.muted,.30)}));
    }
    static void entry(SettingsActivity a,LinearLayout content){
        ThemePalette p=a.appearance;
        LinearLayout row=a.group(true);row.setPadding(a.dp(12),a.dp(5),a.dp(12),a.dp(5));
        row.setMinimumHeight(a.dp(56));row.setBackground(new android.graphics.drawable.RippleDrawable(
            ColorStateList.valueOf(p.ripple),a.shape(p.surface,16),null));
        android.view.View swatch=new android.view.View(a);
        swatch.setBackground(a.shape(p.accent,16));
        LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(a.dp(24),a.dp(24));sl.rightMargin=a.dp(12);row.addView(swatch,sl);
        LinearLayout texts=a.group(false);
        texts.addView(a.label("Оформление",15,p.ink,true));
        texts.addView(a.label(ThemePalette.MODES[p.mode]+"  ·  "+ThemePalette.ACCENTS[p.index],13,p.muted,false));
        row.addView(texts,new LinearLayout.LayoutParams(0,-2,1));
        row.addView(a.label("Изменить",14,p.accent,true));
        row.setFocusable(true);row.setOnClickListener(v->choose(a));
        row.setContentDescription("Оформление: "+ThemePalette.MODES[p.mode]+", "+ThemePalette.ACCENTS[p.index]+". Изменить");
        a.add(content,row,12);
    }
    private static RadioGroup radios(SettingsActivity a,String[] labels,int current,boolean colored){
        RadioGroup group=new RadioGroup(a);group.setOrientation(LinearLayout.VERTICAL);
        for(int i=0;i<labels.length;i++){
            RadioButton radio=new RadioButton(a);radio.setId(android.view.View.generateViewId());
            radio.setTag(i);radio.setText(labels[i]);radio.setTextColor(a.INK);radio.setTextSize(16);radio.setMinHeight(a.dp(48));
            int active=colored?ThemePalette.accent(i,a.appearance.dark):a.TEAL;
            radio.setButtonTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{active,a.MUTED}));
            if(colored){
                android.graphics.drawable.GradientDrawable dot=a.shape(active,16);
                dot.setBounds(0,0,a.dp(18),a.dp(18));radio.setCompoundDrawablesRelative(null,null,dot,null);
                radio.setPaddingRelative(0,0,a.dp(6),0);
            }
            group.addView(radio);if(i==current)group.check(radio.getId());
        }
        return group;
    }
    static void choose(SettingsActivity a){
        final ThemePalette p=a.appearance;
        ScrollView scroll=new ScrollView(a);LinearLayout box=a.group(false);
        box.setPadding(a.dp(22),a.dp(10),a.dp(22),a.dp(8));scroll.addView(box);
        a.add(box,a.label("Яркость интерфейса",14,p.muted,true),0);
        RadioGroup modes=radios(a,ThemePalette.MODES,p.mode,false);a.add(box,modes,2);
        a.add(box,a.label("Цвет акцента",14,p.muted,true),12);
        RadioGroup colors=radios(a,ThemePalette.ACCENTS,p.index,true);a.add(box,colors,2);
        new AlertDialog.Builder(a).setTitle("Оформление Zeus Icons").setView(scroll)
          .setNegativeButton("Отмена",null).setPositiveButton("Готово",(d,w)->{
                int mode=(Integer)modes.findViewById(modes.getCheckedRadioButtonId()).getTag();
                int accent=(Integer)colors.findViewById(colors.getCheckedRadioButtonId()).getTag();
                if(mode==p.mode&&accent==p.index)return;
                a.getSharedPreferences(FILE,Context.MODE_PRIVATE).edit().putInt("mode",mode).putInt("accent",accent).apply();
                a.recreate();
          }).show();
    }
}
