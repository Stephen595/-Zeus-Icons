package local.zeus.icons;

import android.app.Activity;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

public final class SettingsActivity extends Activity {
    ThemePalette appearance;
    int INK,MUTED,TEAL,PURPLE,BG,SURFACE;
    private void configureAppearance(){
        appearance=ThemeUi.read(this);setTheme(ThemeUi.style(appearance));
        INK=appearance.ink;MUTED=appearance.muted;TEAL=appearance.accent;PURPLE=appearance.secondary;BG=appearance.background;SURFACE=appearance.surface;
    }
    SeekBar desk,dock,tall,recent,drawer,folder,widget;
    Switch follow;
    TextView status;
    Button save,choose;
    String selected;
    TextView packSummary;
    LinearLayout previews;
    int scan;
    Picker picker;
    Switch free,freeFolder,freeWidget,cropWidget;
    TextView folderFeedback,widgetFeedback;
    final LinearLayout[] pages=new LinearLayout[3];
    final Button[] tabs=new Button[3];
    int currentTab=2;
    ScrollView mainScroll;
    boolean restoringSizeMode;
    int generation;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int r){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;
    }
    LinearLayout group(boolean row){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(row?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        if(row)l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        return t;
    }
    void add(LinearLayout parent,View v,int gap){
        if(v instanceof Switch){((Switch)v).setMinHeight(dp(48));ThemeUi.control((Switch)v,appearance);}
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);
        parent.addView(v,lp);
    }
    Button button(String text,int bg,int color){
        Button b=new Button(this);b.setAllCaps(false);b.setText(text);b.setTextColor(color);
        b.setTextSize(16);b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(48));
        b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(appearance.ripple),shape(bg,16),null));
        b.setPadding(dp(6),dp(8),dp(6),dp(8));return b;
    }
    SeekBar card(LinearLayout root,String title,int accent,int value){return card(root,title,accent,value,false);}
    SeekBar card(LinearLayout root,String title,int accent,int value,boolean bounded){
        LinearLayout card=group(false);card.setBackground(shape(SURFACE,22));
        card.setPadding(dp(16),dp(16),dp(16),dp(12));add(root,card,14);
        LinearLayout head=group(true);
        TextView number=label(value+"%",24,accent,true);
        head.addView(label(title,18,INK,true),new LinearLayout.LayoutParams(0,-2,1));
        head.addView(number);add(card,head,0);
        LinearLayout row=group(true);
        SeekBar bar=new SeekBar(this);
        bar.setMax(bounded?199:Math.max(199,value-1));if(bounded)bar.setMin(49);bar.setProgress(value-1);bar.setKeyProgressIncrement(bounded?5:1);
        number.setMinHeight(dp(48));number.setGravity(Gravity.CENTER);
        number.setContentDescription(title+" · ввести процент");
        number.setTextColor(accent);number.setBackground(shape(BG,10));number.setPadding(dp(9),dp(6),dp(9),dp(6));
        number.setOnClickListener(v->{
            EditText input=new EditText(this);
            input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            input.setText(String.valueOf(bar.getProgress()+1));input.setSelectAllOnFocus(true);
            android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle(title+" · %").setView(input)
              .setPositiveButton("Установить",(ignoredDialog,which)->{
                try{
                    int val=Integer.parseInt(input.getText().toString());
                    if(val<1)throw new NumberFormatException();if(bounded)val=CellFit.pct(val);
                    bar.setMax(Math.max(199,val-1));bar.setProgress(val-1);
                    if(!bounded&&bar!=recent&&val>150)free.setChecked(true);
                }catch(Exception e){Toast.makeText(this,"Введите целое число от 1",Toast.LENGTH_SHORT).show();}
              }).setNegativeButton("Отмена",null).create();
            dialog.setOnShowListener(d->{input.requestFocus();input.post(()->input.selectAll());});
            if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            dialog.show();
        });
        bar.setProgressTintList(ColorStateList.valueOf(accent));bar.setThumbTintList(ColorStateList.valueOf(accent));
        bar.setContentDescription(title);bar.setStateDescription(value+"%");
        Button minus=button("−",BG,accent),plus=button("+",BG,accent);
        final int step=bounded?5:1;
        minus.setContentDescription(title+" −"+step+"%");plus.setContentDescription(title+" +"+step+"%");
        minus.setOnClickListener(v->bar.incrementProgressBy(-step));plus.setOnClickListener(v->{if(!bounded&&bar.getProgress()==bar.getMax()&&bar.getMax()<Integer.MAX_VALUE-1)bar.setMax(bar.getMax()+1);bar.incrementProgressBy(step);});
        row.addView(minus,dp(48),dp(48));row.addView(bar,new LinearLayout.LayoutParams(0,dp(48),1));
        row.addView(plus,dp(48),dp(48));add(card,row,10);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int n,boolean user){
                if(!bounded&&bar!=recent&&user&&n>=150&&free!=null)free.setChecked(true);
                number.setText((1+n)+"%");b.setStateDescription(number.getText());
                generation++;
                if(status!=null)status.setText("Нажмите «Применить», чтобы сохранить.");
                if(bounded&&b==folder&&folderFeedback!=null)folderFeedback.setText("Запрошено "+(n+1)+"% · ещё не применено");
                if(bounded&&b==widget&&widgetFeedback!=null)widgetFeedback.setText("Запрошено "+(n+1)+"% · ещё не применено");
            }
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });
        return bar;
    }
    @Override protected void onCreate(Bundle state){
        configureAppearance();
        super.onCreate(state);
        getWindow().setDecorFitsSystemWindows(false);
        
        ScrollView scroll=new ScrollView(this);mainScroll=scroll;scroll.setId(0x5a450001);scroll.setBackgroundColor(BG);
        LinearLayout frame=group(false);
        frame.setOnApplyWindowInsetsListener((v,insets)->{
            Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(i.left,i.top,i.right,i.bottom);return insets;
        });
        LinearLayout root=group(false);root.setPadding(dp(20),dp(24),dp(20),dp(24));
        scroll.addView(root,-1,-2);
        add(root,label("ZEUS ICONS   /   6.6",13,TEAL,true),0);
        add(root,label("Рабочий стол",29,INK,true),7);
        ThemeUi.entry(this,root);
        final LinearLayout all=root;
        LinearLayout nav=group(true);
        String[] tabNames={"Значки","Папки","Виджеты"};
        for(int i=0;i<3;i++){final int tab=i;tabs[i]=button(tabNames[i],SURFACE,TEAL);tabs[i].setTextSize(15);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(54),1);lp.setMargins(dp(i==0?0:4),0,dp(i==2?0:4),0);nav.addView(tabs[i],lp);tabs[i].setOnClickListener(v->showTab(tab,true));}
        // Tabs are outside scroll content and always reachable.
        LinearLayout fixedNav=group(false);fixedNav.setPadding(dp(20),dp(10),dp(20),dp(6));fixedNav.setBackgroundColor(BG);
        add(fixedNav,nav,0);frame.addView(fixedNav,new LinearLayout.LayoutParams(-1,-2));
        for(int i=0;i<3;i++){pages[i]=group(false);add(all,pages[i],4);}
        root=pages[0];
        selected=state==null?ConfigProvider.prefs(this).getString(Pack.KEY,""):state.getString(Pack.KEY,"");
        LinearLayout panel=group(false);panel.setBackground(shape(SURFACE,22));
        panel.setPadding(dp(16),dp(14),dp(16),dp(14));add(root,panel,12);
        add(panel,label("Набор значков",18,INK,true),0);
        choose=button("",appearance.tint,TEAL);choose.setOnClickListener(v->choosePack());add(panel,choose,10);
        previews=group(true);add(panel,previews,6);
        packSummary=label("",14,MUTED,false);add(panel,packSummary,4);
        Button individual=button("",BG,TEAL);add(panel,individual,10);
        picker=new Picker(this,state==null?ConfigProvider.prefs(this).getString(Picker.KEY,"{}"):state.getString(Picker.KEY,"{}"),individual);
        add(root,label("Размер значков",20,INK,true),18);
        add(root,label("Нажмите на процент для точного ввода. Выше 150% при вводе включается свободный размер.",15,MUTED,false),5);
        Scales s=ConfigProvider.read(this);
        desk=card(root,"Рабочий стол",TEAL,state==null?s.desk:state.getInt("a",s.desk));
        follow=new Switch(this);follow.setText("Все приложения — как на рабочем столе");follow.setTextSize(15);follow.setTextColor(INK);
        follow.setChecked(state==null?s.drawer==0:state.getBoolean("linked",true));add(root,follow,12);
        drawer=card(root,"Все приложения",TEAL,state==null?s.allApps():state.getInt("list",s.allApps()));
        View listCard=(View)drawer.getParent().getParent();
        listCard.setVisibility(follow.isChecked()?View.GONE:View.VISIBLE);
        follow.setOnCheckedChangeListener((btn,linked)->{
            listCard.setVisibility(linked?View.GONE:View.VISIBLE);
            if(!linked){drawer.setMax(desk.getMax());drawer.setProgress(desk.getProgress());}
        });
        dock=card(root,"Док-бар",PURPLE,state==null?s.dock:state.getInt("b",s.dock));
        tall=card(root,"Вертикальные 1×2",appearance.copper,state==null?s.tall:state.getInt("t",s.tall));
        recent=card(root,"Недавние",appearance.blue,state==null?s.recent:state.getInt("r",s.recent));
        add(root,label("В «Недавних» меняются только значки над карточками. 100% — исходный размер.",14,MUTED,false),10);
        // Keep category preferences independent; the same sticky Apply saves all current values.
        freeFolder=new Switch(this);freeFolder.setChecked(state==null?s.freeFolder:state.getBoolean("freeFolder",s.freeFolder));
        freeWidget=new Switch(this);freeWidget.setChecked(state==null?s.freeWidget:state.getBoolean("freeWidget",s.freeWidget));
        cropWidget=new Switch(this);cropWidget.setChecked(state==null?s.cropWidget:state.getBoolean("cropWidget",s.cropWidget));
        folder=sizeEditor(pages[1],true,state==null?s.folder:state.getInt("folderPct",s.folder));
        widget=sizeEditor(pages[2],false,state==null?s.widget:state.getInt("widgetPct",s.widget));
        free=new Switch(this);free.setText("Свободный размер");free.setTextSize(17);free.setTextColor(INK);
        free.setChecked(state==null?ConfigProvider.prefs(this).getBoolean("free",false):state.getBoolean("free"));
        add(root,free,16);
        add(root,label("Включено — значки могут выходить за ячейку, перекрываться или обрезаться. Выключено — подгонка по сетке.",14,MUTED,false),10);
        save=button("Применить",TEAL,appearance.onAccent);
        save.setOnClickListener(v->submit());add(root,save,20);
        Button reset=button("Вернуть размеры к 100%",BG,TEAL);
        reset.setOnClickListener(v->{desk.setProgress(99);dock.setProgress(99);tall.setProgress(99);recent.setProgress(99);folder.setProgress(99);widget.setProgress(99);freeFolder.setChecked(false);freeWidget.setChecked(false);cropWidget.setChecked(false);syncModes();drawer.setProgress(99);follow.setChecked(true);free.setChecked(false);});add(root,reset,4);
        status=label("В Vector выберите область действия «Рабочий стол» (com.miui.home).",14,MUTED,false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setText("Выберите размер и нажмите «Применить».");
        status.setTextSize(12);status.setPadding(dp(20),dp(1),dp(20),dp(1));status.setMaxLines(3);
        frame.setBackgroundColor(BG);
        frame.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        frame.addView(status,new LinearLayout.LayoutParams(-1,-2));
        root.removeView(save);
        LinearLayout.LayoutParams sticky=new LinearLayout.LayoutParams(-1,-2);
        sticky.setMargins(dp(20),dp(6),dp(20),dp(10));frame.addView(save,sticky);
        setContentView(frame);showTab(state==null?getPreferences(MODE_PRIVATE).getInt("category",2):state.getInt("category",2),false);showPack();
        ThemeUi.bars(getWindow(),appearance);
    }
    @Override protected void onSaveInstanceState(Bundle b){
        b.putInt("category",currentTab);b.putBoolean("cropWidget",cropWidget.isChecked());b.putBoolean("freeFolder",freeFolder.isChecked());b.putBoolean("freeWidget",freeWidget.isChecked());b.putInt("folderPct",folder.getProgress()+1);b.putInt("widgetPct",widget.getProgress()+1);b.putString(Picker.KEY,picker.choices.toString());b.putBoolean("free",free.isChecked());b.putString(Pack.KEY,selected);b.putInt("a",desk.getProgress()+1);b.putInt("b",dock.getProgress()+1);b.putInt("t",tall.getProgress()+1);b.putInt("r",recent.getProgress()+1);b.putInt("list",drawer.getProgress()+1);b.putBoolean("linked",follow.isChecked());super.onSaveInstanceState(b);
    }
    @Override protected void onDestroy(){if(picker!=null)picker.queue.shutdownNow();super.onDestroy();}
    private void choosePack(){
        choose.setEnabled(false);choose.setText("Ищу наборы…");
        new Thread(()->{
            java.util.List<String> packs;
            try{packs=Pack.find(this);}catch(Throwable e){packs=new java.util.ArrayList<>();}
            final java.util.List<String> list=packs;
            list.add(0,"");
            String[] labels=new String[list.size()];
            for(int i=0;i<list.size();i++)labels[i]=Pack.label(this,list.get(i));
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                choose.setEnabled(true);choose.setText(Pack.label(this,selected)+"   ▾");
                new android.app.AlertDialog.Builder(this).setTitle(list.size()==1?"Установите иконпак с appfilter.xml":"Выберите набор")
                    .setSingleChoiceItems(labels,list.indexOf(selected),(dialog,pos)->{
                        dialog.dismiss();selected=list.get(pos);generation++;showPack();
                    }).setNegativeButton("Отмена",null).show();
            });
        },"ZeusSearch").start();
    }
    private void showPack(){
        final int request=++scan;
        String pkg=selected;
        choose.setText(Pack.label(this,pkg)+"   ▾");
        previews.removeAllViews();
        if(pkg.isEmpty()){
            packSummary.setText("Индивидуальные значки имеют приоритет над общим набором.");
            save.setEnabled(true);return;
        }
        packSummary.setText("Проверяю совместимость…");save.setEnabled(false);
        new Thread(()->{
            java.util.ArrayList<Bitmap> sample=new java.util.ArrayList<>();
            String message;
            try{
                Pack pack=new Pack(this,pkg);
                java.util.ArrayList<String> names=pack.matches(this);
                for(String n:names){
                    if(sample.size()>=5)break;
                    try{Bitmap b=pack.render(n,128);if(b!=null)sample.add(b);}catch(Exception ignored){}
                }
                message=sample.isEmpty()?"Нет подходящих значков. Выберите другой набор.":
                    "Совпадений среди приложений — "+names.size()+". Остальные значки и плитки 1×2 сохранят свой вид.";
            }catch(Throwable ex){message="Набор недоступен или нет совместимого appfilter.xml. Выберите другой набор.";}
            final String result=message;
            runOnUiThread(()->{
                if(isDestroyed()||scan!=request)return;
                packSummary.setText(result);
                for(Bitmap b:sample){
                    ImageView img=new ImageView(this);img.setImageBitmap(b);
                    img.setPadding(dp(3),dp(3),dp(3),dp(3));
                    previews.addView(img,new LinearLayout.LayoutParams(0,dp(48),1));
                }
                save.setEnabled(true);
            });
        },"ZeusPreview").start();
    }

    final RadioGroup[] modes=new RadioGroup[2];
    final TextView[] modeHint=new TextView[2];
    void showTab(int which,boolean scrollTop){
        currentTab=Math.max(0,Math.min(2,which));
        for(int i=0;i<3;i++){
            boolean active=i==currentTab;
            pages[i].setVisibility(active?View.VISIBLE:View.GONE);
            tabs[i].setTextColor(active?appearance.onAccent:INK);
            tabs[i].setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(appearance.ripple),shape(active?TEAL:SURFACE,14),null));
            tabs[i].setSelected(active);tabs[i].setContentDescription(tabs[i].getText()+(active?", выбрано":""));
        }
        getPreferences(MODE_PRIVATE).edit().putInt("category",currentTab).apply();
        if(save!=null)save.setText(currentTab==0?"Применить":"Применить и показать");
        if(scrollTop&&mainScroll!=null)mainScroll.post(()->mainScroll.scrollTo(0,0));
    }
    private int selectedMode(boolean isFolder){return isFolder?(freeFolder.isChecked()?1:0):(!freeWidget.isChecked()?0:cropWidget.isChecked()?2:1);}
    private void hint(boolean isFolder){
        int k=isFolder?0:1,m=selectedMode(isFolder);
        if(modeHint[k]!=null)modeHint[k].setText(m==0?"Не перекрывает соседей. Полная ячейка ограничивает рост.":m==1?"Увеличивается от исходного центра. За экраном срезаются только выступающие края; может перекрывать соседей. Касания — внутри старой клетки.":"Сохраняет пропорции и центр изображения. На краях экрана лишняя часть обрезается, раскладка не меняется.");
    }
    private void syncModes(){restoringSizeMode=true;try{for(int k=0;k<2;k++){if(modes[k]!=null)modes[k].check(modes[k].getChildAt(selectedMode(k==0)).getId());hint(k==0);}}finally{restoringSizeMode=false;}}
    private SeekBar sizeEditor(LinearLayout page,boolean isFolder,int percent){
        final int accent=isFolder?TEAL:PURPLE,k=isFolder?0:1;
        add(page,label(isFolder?"Размер папок":"Размер виджетов",22,INK,true),16);
        add(page,label(isFolder?"Выберите масштаб закрытых папок.":"Подходит в том числе для виджетов с фотографиями.",14,MUTED,false),5);
        SeekBar scale=card(page,"Масштаб",accent,percent,true);
        LinearLayout c=(LinearLayout)scale.getParent().getParent();
        LinearLayout presets=group(true);
        for(int x:new int[]{100,125,150,200}){
            Button b=button(x+"%",BG,accent);b.setTextSize(14);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);lp.setMargins(dp(2),0,dp(2),0);presets.addView(b,lp);b.setOnClickListener(v->scale.setProgress(x-1));
        }
        add(c,presets,6);
        TextView feedback=label("Сохранённый запрос: "+percent+"% · нажмите «Применить» для проверки.",14,MUTED,false);
        feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(c,feedback,9);if(isFolder)folderFeedback=feedback;else widgetFeedback=feedback;
        add(page,label("Как увеличивать",18,INK,true),14);
        RadioGroup radio=new RadioGroup(this);radio.setOrientation(RadioGroup.VERTICAL);modes[k]=radio;
        String[] items=isFolder?new String[]{"В пределах клеток","Свободный размер"}:new String[]{"В пределах клеток","Свободный размер","Выше · с обрезкой краёв"};
        for(String text:items){RadioButton b=new RadioButton(this);b.setId(View.generateViewId());b.setText(text);b.setTextSize(16);b.setTextColor(INK);b.setButtonTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{accent,MUTED}));b.setMinHeight(dp(48));radio.addView(b,new RadioGroup.LayoutParams(-1,-2));}
        radio.check(radio.getChildAt(selectedMode(isFolder)).getId());add(page,radio,3);
        modeHint[k]=label("",13,MUTED,false);add(page,modeHint[k],3);hint(isFolder);
        radio.setOnCheckedChangeListener((g,id)->{
            if(restoringSizeMode)return;
            int n=radio.indexOfChild(radio.findViewById(id));if(n<0)return;
            if(isFolder)freeFolder.setChecked(n==1);else{freeWidget.setChecked(n>0);cropWidget.setChecked(n==2);}
            generation++;hint(isFolder);
            feedback.setText("Запрошено "+(scale.getProgress()+1)+"% · ещё не применено");
            if(status!=null)status.setText("Нажмите «Применить», чтобы сохранить.");
        });
        Button nativeSize=button("Изменить клетки",appearance.tint,accent);
        nativeSize.setOnClickListener(v->nativeGrid(isFolder?NativeResize.FOLDERS:NativeResize.WIDGETS));
        add(page,nativeSize,14);
        add(page,label(isFolder?"На рабочем столе выберите папку; дальше — родной редактор размеров.":"Выберите виджет на рабочем столе. Ручки размеров доступны не у всех. Для широких фото выберите свободное увеличение или «Выше».",13,MUTED,false),5);
        return scale;
    }
    private void nativeGrid(int mode){
        Intent i=new Intent(Scales.ACTION).setPackage(Scales.HOME).putExtra(NativeResize.COMMAND,mode).addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        try{sendOrderedBroadcast(i,null,new BroadcastReceiver(){public void onReceive(Context c,Intent ignored){
            if(isDestroyed()||isFinishing())return;
            if(getResultCode()!=RESULT_OK){Toast.makeText(SettingsActivity.this,"Рабочий стол не подтвердил готовность. Проверьте Vector.",Toast.LENGTH_LONG).show();return;}
            Intent home=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(Scales.HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try{startActivity(home);}catch(Exception ex){Toast.makeText(SettingsActivity.this,"Не удалось открыть рабочий стол.",Toast.LENGTH_LONG).show();}
        }},null,RESULT_CANCELED,null,null);}catch(RuntimeException e){Toast.makeText(this,"Не удалось открыть редактор клеток.",Toast.LENGTH_LONG).show();}
    }

    @Override protected void onResume(){
        super.onResume();
        if(folder==null||widget==null)return;
        final Scales saved=ConfigProvider.read(this);
        if(saved.folder!=folder.getProgress()+1||saved.widget!=widget.getProgress()+1||
           saved.freeFolder!=freeFolder.isChecked()||saved.freeWidget!=freeWidget.isChecked()||saved.cropWidget!=cropWidget.isChecked())return;
        final int request=generation;
        Intent i=new Intent(Scales.ACTION).setPackage(Scales.HOME).putExtra("reportOnly",true).addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        try{sendOrderedBroadcast(i,null,new BroadcastReceiver(){public void onReceive(Context c,Intent ignored){
            if(isDestroyed()||generation!=request||getResultCode()!=RESULT_OK)return;
            Bundle b=getResultExtras(false);
            renderMeasured(b,saved.folder,saved.widget,saved.cropWidget,true);
        }},null,RESULT_CANCELED,null,null);}catch(RuntimeException ignored){}
    }
    private String appliedRange(Bundle result,String key,int requested){
        if(result==null||result.getInt(key+"Count",0)==0)return "Запрос: "+requested+"% · измерение пока недоступно";
        int lo=result.getInt(key+"Min",-1),hi=result.getInt(key+"Max",-1);
        if(lo<0||hi<lo)return "Запрос: "+requested+"% · измерение пока недоступно";
        String out="Запрос "+requested+"% → "+(lo==hi?lo+"%":lo+"–"+hi+"%")+" масштаб";
        int wx=result.getInt(key+"VisibleWidthMin",-1),wy=result.getInt(key+"VisibleWidthMax",-1),hx=result.getInt(key+"VisibleHeightMin",-1),hy=result.getInt(key+"VisibleHeightMax",-1);
        if(wx>0&&wy>=wx&&hx>0&&hy>=hx){out+=" · видно шир. "+(wx==wy?wx+"%":wx+"–"+wy+"%")+", выс. "+(hx==hy?hx+"%":hx+"–"+hy+"%");}
        return out;
    }
    private void renderMeasured(Bundle b,int f,int w,boolean crop,boolean last){
        String prefix=last||b!=null&&b.getBoolean("lastMeasured",false)?"Последняя сверка: ":"";
        boolean fm=b!=null&&b.getInt("folderMeasuredRequest",-1)==f&&b.getBoolean("folderMeasuredFree")==freeFolder.isChecked();
        boolean wm=b!=null&&b.getInt("widgetMeasuredRequest",-1)==w&&b.getBoolean("widgetMeasuredFree")==freeWidget.isChecked()&&b.getBoolean("widgetMeasuredCrop")==crop;
        folderFeedback.setText(fm?prefix+appliedRange(b,"folder",f):"Сохранено: "+f+"% · откройте рабочий стол для сверки");
        String tail="";
        if(wm&&crop){if(b.getInt("widgetCropCount",0)>0)tail=" · кадрирование активно";else if(b.getInt("widgetCropPending",0)>0)tail=" · для части ещё нет проверки";}
        widgetFeedback.setText(wm?prefix+appliedRange(b,"widget",w)+tail:"Сохранено: "+w+"% · откройте рабочий стол для сверки");
    }
    private void submit(){
        int a=1+desk.getProgress(),b=1+dock.getProgress(),z=1+tall.getProgress(),r=1+recent.getProgress(),list=follow.isChecked()?0:1+drawer.getProgress();
        final int fo=1+folder.getProgress(),wi=1+widget.getProgress();final boolean ff=freeFolder.isChecked(),fw=freeWidget.isChecked(),cw=fw&&cropWidget.isChecked();
        final String chosen=selected,custom=picker.choices.toString();final boolean loose=free.isChecked();
        int request=++generation;final int requestTab=currentTab;
        status.setText("Сохраняю размеры…");save.setEnabled(false);
        new Thread(()->{
            boolean ok=ConfigProvider.prefs(this).edit().putInt(Scales.DESK,a).putInt(Scales.DOCK,b).putInt(Scales.TALL,z).putInt(Scales.RECENT,r).putInt(Scales.DRAWER,list).putInt(Scales.FOLDER,fo).putInt(Scales.WIDGET,wi).putBoolean(Scales.FREE_FOLDER,ff).putBoolean(Scales.FREE_WIDGET,fw).putBoolean(Scales.CROP_WIDGET,cw).putString(Pack.KEY,chosen).putString(Picker.KEY,custom).putBoolean("free",loose).commit();
            runOnUiThread(()->{
                save.setEnabled(true);
                if(!ok){status.setText("Не удалось сохранить размеры. Повторите попытку.");return;}
                String fallback="Сохранено. MiuiHome не подтвердил получение. Проверьте Vector и перезапустите рабочий стол.";
                if(request==generation)status.setText("Сохранено. Ожидаю ответ MiuiHome…");
                Intent i=new Intent(Scales.ACTION).setPackage(Scales.HOME)
                    .putExtra(Scales.DESK,a).putExtra(Scales.DOCK,b).putExtra(Scales.TALL,z).putExtra(Scales.RECENT,r).putExtra(Scales.DRAWER,list).putExtra(Scales.FOLDER,fo).putExtra(Scales.WIDGET,wi).putExtra(Scales.FREE_FOLDER,ff).putExtra(Scales.FREE_WIDGET,fw).putExtra(Scales.CROP_WIDGET,cw).putExtra(Pack.KEY,chosen).putExtra(Picker.KEY,custom).putExtra("free",loose).addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
                try{
                    sendOrderedBroadcast(i,null,new BroadcastReceiver(){
                        public void onReceive(Context c,Intent ignored){
                            if(request==generation&&!isDestroyed()){
                                Toast.makeText(SettingsActivity.this,getResultCode()==RESULT_OK?"Настройки переданы в MiuiHome":fallback,Toast.LENGTH_LONG).show();
                                Bundle measured=getResultExtras(false);
                                if(getResultCode()==RESULT_OK){
                                    renderMeasured(measured,fo,wi,cw,false);
                                    status.setText("Сохранено. Перейдите на рабочий стол для просмотра.");
                                    if(requestTab>0&&currentTab==requestTab){Intent display=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(Scales.HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);try{startActivity(display);}catch(RuntimeException ignoredDisplay){}}
                                }else{status.setText(fallback);}}
                        }
                    },null,RESULT_CANCELED,null,null);
                }catch(RuntimeException e){if(request==generation)status.setText(fallback);}
            });
        },"ZeusSave").start();
    }
}

