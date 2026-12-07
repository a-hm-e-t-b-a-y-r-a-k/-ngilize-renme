package com.damla.lingo;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.speech.tts.TextToSpeech;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

/** Offline English lessons for Turkish speakers. */
public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout page;
    private int lesson=-1, question=0, selected=-1, correct=0;
    private boolean finished=false, quickMode=false, listenMode=false, reviewMode=false, flashRevealed=false;
    private int quickRound=0, reviewRound=0, flashIndex=0;
    private final int[] quickDeck=new int[5];
    private int[] reviewDeck=new int[0];
    private TextToSpeech tts;
    private final int[] sentenceDeck=new int[5];
    private ArrayList<Integer> sentenceWords=new ArrayList<>();
    private boolean[] sentenceUsed=new boolean[10];
    private String[] shuffledWords=new String[0];
    private int sentenceRound=0, sentenceCorrect=0;
    private boolean sentenceChecked=false, sentenceRight=false;
    private final int ink=Color.rgb(28,38,66), muted=Color.rgb(119,128,151), paper=Color.rgb(247,248,252), purple=Color.rgb(104,82,232), green=Color.rgb(36,153,111);

    private static final String[][] LESSONS={
        {"Selamlaşma","Merhaba, nasılsın?","Hello, how are you?","İyiyim, teşekkürler.","I am fine, thank you.","Günaydın","Good morning"},
        {"Kendini tanıt","Benim adım Ece.","My name is Ece.","Tanıştığıma memnun oldum.","Nice to meet you.","Nerelisin?","Where are you from?"},
        {"Sayılar ve renkler","Bir, iki, üç","One, two, three","Mavi bir çanta","A blue bag","Kırmızı","Red"},
        {"Günlük rutin","Her gün su içerim.","I drink water every day.","Okula giderim.","I go to school.","Saat kaç?","What time is it?"},
        {"Yemek ve içecek","Bir kahve istiyorum.","I would like a coffee.","Acıktım.","I am hungry.","Hesabı alabilir miyim?","Can I have the bill?"},
        {"Yol tarifi","Tuvalet nerede?","Where is the restroom?","Sola dön.","Turn left.","Düz devam et.","Go straight"},
        {"Geçmiş zaman","Dün film izledim.","I watched a movie yesterday.","Seni aradım.","I called you.","Geçen hafta","Last week"},
        {"Gelecek planları","Yarın çalışacağım.","I will study tomorrow.","Hafta sonu buluşalım.","Let's meet at the weekend.","Planın ne?","What is your plan?"},
        {"Fikir belirtme","Bence bu iyi bir fikir.","I think this is a good idea.","Katılıyorum.","I agree.","Emin değilim.","I am not sure."}
    };
    private static final String[] LEVELS={"BAŞLANGIÇ","TEMEL","ORTA"};
    private static final String[] LEVEL_INFO={"Kelimelerden ilk cümlelerine","Günlük hayatta İngilizce kullan","Daha akıcı konuşmaya başla"};

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("english_course",MODE_PRIVATE);
        tts=new TextToSpeech(this,status->{if(status==TextToSpeech.SUCCESS)tts.setLanguage(Locale.US);});
        getWindow().setStatusBarColor(paper); getWindow().setNavigationBarColor(paper);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        showHome();
    }
    @Override protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private GradientDrawable gradient(int a,int b,int radius){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});d.setCornerRadius(dp(radius));return d;}
    private TextView label(String s,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void pad(View v,int l,int t,int r,int b){v.setPadding(dp(l),dp(t),dp(r),dp(b));}
    private LinearLayout.LayoutParams lp(int width,int height){return new LinearLayout.LayoutParams(width<0?width:dp(width),height<0?height:dp(height));}
    private TextView addText(LinearLayout parent,String s,int size,int color,boolean bold){TextView v=label(s,size,color,bold);parent.addView(v);return v;}
    private void gap(LinearLayout parent,int h){View v=new View(this);parent.addView(v,lp(1,h));}
    private void startPage(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(paper);
        page=column();pad(page,20,16,20,28);scroll.addView(page,new ScrollView.LayoutParams(-1,-2));setContentView(scroll);
    }
    private int doneCount(){int n=0;for(int i=0;i<9;i++)if(prefs.getBoolean("done"+i,false))n++;return n;}
    private String today(){return new SimpleDateFormat("yyyyMMdd",Locale.US).format(Calendar.getInstance().getTime());}
    private void recordStudyDay(){
        String now=today(),last=prefs.getString("lastStudyDay","");
        int streak=prefs.getInt("streak",0);
        if(!now.equals(last)){
            Calendar yesterday=Calendar.getInstance();yesterday.add(Calendar.DAY_OF_YEAR,-1);
            String previous=new SimpleDateFormat("yyyyMMdd",Locale.US).format(yesterday.getTime());
            streak=now.equals(previous)?streak+1:1;
        }
        int count=prefs.getString("dailyDate","").equals(now)?prefs.getInt("dailyCount",0):0;
        prefs.edit().putString("lastStudyDay",now).putInt("streak",streak).putString("dailyDate",now).putInt("dailyCount",count+1).apply();
    }
    private int dailyCount(){return prefs.getString("dailyDate","").equals(today())?prefs.getInt("dailyCount",0):0;}
    private int badgeCount(){int n=doneCount();return (n>=1?1:0)+(n>=3?1:0)+(n>=6?1:0)+(n>=9?1:0);}
    private boolean unlocked(int level){return level==0||doneCount()>=level*3;}
    private String questionKey(int lesson,int q){return lesson+":"+q;}
    private Set<String> wrongQuestions(){return new HashSet<>(prefs.getStringSet("wrongQuestions",new HashSet<>()));}
    private void saveWrongQuestion(int lesson,int q,boolean wrong){Set<String> set=wrongQuestions();String key=questionKey(lesson,q);if(wrong)set.add(key);else set.remove(key);prefs.edit().putStringSet("wrongQuestions",set).apply();}
    private void speak(String text){if(tts!=null)tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"english_phrase");}
    private int nextLesson(){for(int i=0;i<9;i++)if(!prefs.getBoolean("done"+i,false))return i;return 0;}
    private void showHome(){
        lesson=-1;startPage();
        LinearLayout top=row();page.addView(top,lp(-1,42));
        TextView logo=label("✦  LINGO",15,purple,true);top.addView(logo,new LinearLayout.LayoutParams(0,dp(42),1));
        TextView streak=label("🔥  "+(prefs.getInt("streak",0))+" günlük seri",12,ink,true);pad(streak,12,0,12,0);streak.setBackground(shape(Color.WHITE,18));top.addView(streak,lp(-2,36));
        gap(page,20);addText(page,"Selam! Hazır mısın? 👋",25,ink,true);gap(page,4);addText(page,"Bugün İngilizcen için güzel bir gün.",14,muted,false);
        gap(page,18);

        LinearLayout hero=column();pad(hero,20,20,20,18);hero.setBackground(gradient(Color.rgb(108,91,239),Color.rgb(74,113,232),24));page.addView(hero,lp(-1,-2));
        TextView eyebrow=label("BUGÜNÜN HEDEFİ",11,Color.rgb(222,222,255),true);hero.addView(eyebrow);
        gap(hero,8);TextView title=label("Bugün 2 çalışma\nhedefine ulaş!",23,Color.WHITE,true);hero.addView(title);
        gap(hero,15);LinearLayout stat=row();hero.addView(stat,lp(-1,25));
        TextView count=label(dailyCount()+" / 2 çalışma tamamlandı",12,Color.WHITE,true);stat.addView(count,new LinearLayout.LayoutParams(0,dp(25),1));
        TextView percent=label(Math.min(100,dailyCount()*50)+"%",12,Color.WHITE,true);stat.addView(percent);
        ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(2);progress.setProgress(Math.min(2,dailyCount()));progress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(255,218,101)));progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0x55ffffff));
        LinearLayout.LayoutParams pp=lp(-1,7);pp.topMargin=dp(5);hero.addView(progress,pp);
        Button begin=button("Derse devam et   →",Color.WHITE,purple);LinearLayout.LayoutParams bp=lp(-1,48);bp.topMargin=dp(16);hero.addView(begin,bp);begin.setOnClickListener(v->openLesson(nextLesson()));

        gap(page,19);LinearLayout stats=row();page.addView(stats,lp(-1,76));
        addStat(stats,"⚡",""+prefs.getInt("xp",doneCount()*30)+" XP","Toplam puan");addStat(stats,"🎯",""+dailyCount()+" / 2","Bugünkü hedef");addStat(stats,"🏆",""+badgeCount(),"Kazanılan rozet");
        gap(page,22);addText(page,"Nasıl çalışmak istersin?",19,ink,true);gap(page,10);
        LinearLayout modes=row();page.addView(modes,lp(-1,116));
        modeCard(modes,"⚡","Hızlı Quiz","5 soruda kendini sına",Color.rgb(255,243,218),0xffffa928,()->openQuickQuiz());
        modeCard(modes,"🃏","Kelime kartları","Çevir, hatırla, öğren",Color.rgb(235,232,255),purple,()->openFlashCards());
        LinearLayout moreModes=row();LinearLayout.LayoutParams mm=lp(-1,116);mm.topMargin=dp(8);page.addView(moreModes,mm);
        modeCard(moreModes,"🔊","Dinle ve seç","İngilizceyi dinle",Color.rgb(224,244,239),green,()->openListeningQuiz());
        modeCard(moreModes,"🧩","Cümle kur","Kelimeleri sırala",Color.rgb(255,231,235),0xffdb5870,()->openSentenceMode());
        Set<String> errors=wrongQuestions();
        wideModeCard("🔁","Yanlışlarımı tekrar et",errors.isEmpty()?"Şimdilik yanlışın yok":""+errors.size()+" soru tekrar çalış",()->openReviewQuiz());
        addBadges();
        gap(page,23);addText(page,"Öğrenme yolun",20,ink,true);gap(page,3);addText(page,"Temelinden başlayıp adım adım ilerle.",13,muted,false);gap(page,13);
        for(int level=0;level<3;level++){
            LinearLayout header=row();page.addView(header,lp(-1,38));TextView name=label(LEVELS[level],11,purple,true);header.addView(name,new LinearLayout.LayoutParams(0,dp(38),1));addText(header,level==0?"A1":level==1?"A2":"B1",11,muted,true);
            addText(page,LEVEL_INFO[level],12,muted,false);gap(page,8);
            for(int i=level*3;i<level*3+3;i++)lessonCard(i,unlocked(level));
            gap(page,8);
        }
    }
    private void addStat(LinearLayout row,String icon,String value,String caption){
        LinearLayout box=column();pad(box,11,10,6,8);box.setBackground(shape(Color.WHITE,16));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(76),1);p.setMargins(0,0,dp(7),0);row.addView(box,p);
        addText(box,icon+"  "+value,14,ink,true);gap(box,4);addText(box,caption,10,muted,false);
    }
    private void modeCard(LinearLayout parent,String icon,String title,String subtitle,int tint,int accent,Runnable action){
        LinearLayout card=column();pad(card,12,12,8,8);card.setBackground(shape(Color.WHITE,17));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,dp(116),1);cp.setMargins(0,0,dp(8),0);parent.addView(card,cp);
        TextView badge=label(icon,18,accent,true);badge.setGravity(Gravity.CENTER);badge.setBackground(shape(tint,12));card.addView(badge,lp(34,32));
        gap(card,7);addText(card,title,13,ink,true);gap(card,2);addText(card,subtitle,10,muted,false);card.setOnClickListener(v->action.run());
    }
    private void wideModeCard(String icon,String title,String subtitle,Runnable action){
        LinearLayout card=row();pad(card,13,9,13,9);card.setBackground(shape(Color.WHITE,16));LinearLayout.LayoutParams p=lp(-1,64);p.topMargin=dp(8);page.addView(card,p);
        TextView badge=label(icon,18,0xffc47a24,true);badge.setGravity(Gravity.CENTER);badge.setBackground(shape(0xffffefdc,12));card.addView(badge,lp(42,42));
        LinearLayout text=column();LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,-2,1);tp.leftMargin=dp(12);card.addView(text,tp);addText(text,title,13,ink,true);gap(text,2);addText(text,subtitle,10,muted,false);
        TextView arrow=label("›",22,muted,true);card.addView(arrow);card.setOnClickListener(v->action.run());
    }
    private void lessonCard(int index,boolean accessible){
        boolean done=prefs.getBoolean("done"+index,false);LinearLayout card=row();pad(card,13,9,12,9);card.setBackground(shape(Color.WHITE,16));LinearLayout.LayoutParams cp=lp(-1,66);cp.bottomMargin=dp(7);page.addView(card,cp);
        TextView number=label(done?"✓":(accessible?String.format("%02d",index+1):"🔒"),13,purple,true);number.setGravity(Gravity.CENTER);number.setBackground(shape(Color.rgb(241,239,255),13));card.addView(number,lp(43,43));
        LinearLayout words=column();LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(0,-2,1);wp.leftMargin=dp(12);card.addView(words,wp);addText(words,LESSONS[index][0],14,accessible?ink:muted,true);gap(words,3);addText(words,!accessible?"Önce önceki seviyeyi tamamla":done?"Tamamlandı · yeniden çalış":"3 kısa soru · yaklaşık 5 dk",11,muted,false);
        TextView arrow=label(done?"↻":(accessible?"›":"🔒"),21,muted,true);card.addView(arrow,lp(24,42));card.setOnClickListener(v->{if(accessible)openLesson(index);else Toast.makeText(this,"Bu seviyeyi açmak için önceki dersleri tamamla.",Toast.LENGTH_SHORT).show();});
    }
    private void addBadges(){
        gap(page,18);addText(page,"Rozetlerin",18,ink,true);gap(page,9);
        LinearLayout badges=row();page.addView(badges,lp(-1,66));
        badgeCard(badges,"🌱","İlk adım",doneCount()>=1);badgeCard(badges,"⭐","3 ders",doneCount()>=3);badgeCard(badges,"🏅","6 ders",doneCount()>=6);badgeCard(badges,"👑","Uzman",doneCount()>=9);
    }
    private void badgeCard(LinearLayout parent,String icon,String title,boolean earned){
        LinearLayout item=column();item.setGravity(Gravity.CENTER);item.setBackground(shape(earned?0xfff1efff:0xffeceef3,14));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(66),1);p.setMargins(0,0,dp(6),0);parent.addView(item,p);
        TextView symbol=label(earned?icon:"🔒",16,earned?purple:muted,true);symbol.setGravity(Gravity.CENTER);item.addView(symbol);TextView caption=label(title,9,earned?ink:muted,true);caption.setGravity(Gravity.CENTER);item.addView(caption);
    }
    private Button button(String title,int fill,int foreground){Button b=new Button(this);b.setText(title);b.setTextColor(foreground);b.setTextSize(14);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setAllCaps(false);b.setBackground(shape(fill,15));b.setElevation(dp(1));return b;}
    private String[] options(int q){
        int answerIndex=listenMode?1:2;
        String answer=LESSONS[lesson][q*2+answerIndex];
        String a=LESSONS[lesson][((q+1)%3)*2+answerIndex];
        String b=LESSONS[lesson][((q+2)%3)*2+answerIndex];
        String[] out=new String[3];int pos=(lesson+q)%3;
        out[pos]=answer;out[(pos+1)%3]=a;out[(pos+2)%3]=b;return out;
    }
    private int answerIndex(){return listenMode?1:2;}
    private boolean sequenceMode(){return quickMode||listenMode||reviewMode;}
    private int sequenceLength(){return reviewMode?reviewDeck.length:5;}
    private int sequenceRound(){return reviewMode?reviewRound:quickRound;}
    private void setSequenceQuestion(){if(reviewMode){int item=reviewDeck[reviewRound];lesson=item/3;question=item%3;selected=-1;}else{quickRound=sequenceRound();setQuickQuestion();}}
    private void openLesson(int index){quickMode=false;listenMode=false;reviewMode=false;lesson=index;question=0;selected=-1;correct=0;finished=false;showQuiz();}
    private void openQuickQuiz(){
        quickMode=true;listenMode=false;reviewMode=false;question=0;selected=-1;correct=0;finished=false;quickRound=0;
        boolean[] used=new boolean[27];Random random=new Random();
        for(int i=0;i<quickDeck.length;i++){int pick;do{pick=random.nextInt(27);}while(used[pick]);used[pick]=true;quickDeck[i]=pick;}
        setQuickQuestion();showQuiz();
    }
    private void openListeningQuiz(){quickMode=false;listenMode=true;reviewMode=false;quickRound=0;question=0;selected=-1;correct=0;finished=false;boolean[] used=new boolean[27];Random random=new Random();for(int i=0;i<5;i++){int pick;do{pick=random.nextInt(27);}while(used[pick]);used[pick]=true;quickDeck[i]=pick;}setQuickQuestion();showQuiz();}
    private void openReviewQuiz(){
        Set<String> mistakes=wrongQuestions();if(mistakes.isEmpty()){Toast.makeText(this,"Tekrar edilecek yanlış cevap yok. Önce bir derste pratik yap!",Toast.LENGTH_SHORT).show();return;}
        ArrayList<Integer> items=new ArrayList<>();for(String key:mistakes){String[] pair=key.split(":");if(pair.length==2)try{items.add(Integer.parseInt(pair[0])*3+Integer.parseInt(pair[1]));}catch(NumberFormatException ignored){}}
        if(items.isEmpty())return;Collections.sort(items);reviewDeck=new int[items.size()];for(int i=0;i<items.size();i++)reviewDeck[i]=items.get(i);
        quickMode=false;listenMode=false;reviewMode=true;reviewRound=0;correct=0;finished=false;setSequenceQuestion();showQuiz();
    }
    private void setQuickQuestion(){lesson=quickDeck[quickRound]/3;question=quickDeck[quickRound]%3;selected=-1;}
    private void openSentenceMode(){
        boolean[] used=new boolean[27];Random random=new Random();for(int i=0;i<5;i++){int pick;do{pick=random.nextInt(27);}while(used[pick]);used[pick]=true;sentenceDeck[i]=pick;}
        sentenceRound=0;sentenceCorrect=0;setSentenceQuestion();showSentenceMode();
    }
    private void setSentenceQuestion(){int item=sentenceDeck[sentenceRound];lesson=item/3;question=item%3;sentenceWords.clear();sentenceChecked=false;sentenceRight=false;shuffledWords=LESSONS[lesson][question*2+2].trim().split("\\s+");sentenceUsed=new boolean[shuffledWords.length];ArrayList<String> words=new ArrayList<>();Collections.addAll(words,shuffledWords);Collections.shuffle(words);shuffledWords=words.toArray(new String[0]);sentenceUsed=new boolean[shuffledWords.length];}
    private void showSentenceMode(){
        startPage();LinearLayout bar=row();page.addView(bar,lp(-1,45));TextView back=label("‹",32,ink,false);back.setGravity(Gravity.CENTER);back.setBackground(shape(Color.WHITE,14));bar.addView(back,lp(44,42));back.setOnClickListener(v->showHome());bar.addView(label("   CÜMLE KUR  ·  "+(sentenceRound+1)+" / 5",11,purple,true));
        gap(page,19);ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(5);progress.setProgress(sentenceRound+1);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(purple));progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffe5e6ee));page.addView(progress,lp(-1,7));
        gap(page,24);addText(page,"Kelimeleri doğru sıraya koy",22,ink,true);gap(page,7);addText(page,"Türkçe cümleyi İngilizce olarak oluştur.",13,muted,false);gap(page,20);
        LinearLayout prompt=column();pad(prompt,18,17,18,17);prompt.setBackground(gradient(0xfff0edff,0xfff8f6ff,18));page.addView(prompt,lp(-1,-2));addText(prompt,"TÜRKÇE",10,purple,true);gap(prompt,8);addText(prompt,LESSONS[lesson][question*2+1],18,ink,true);
        gap(page,15);addText(page,"SENİN CÜMLEN",10,muted,true);LinearLayout answer=column();pad(answer,14,14,14,14);answer.setBackground(shape(Color.WHITE,14));LinearLayout.LayoutParams ap=lp(-1,65);ap.topMargin=dp(7);page.addView(answer,ap);StringBuilder formed=new StringBuilder();for(int index:sentenceWords){if(formed.length()>0)formed.append(' ');formed.append(shuffledWords[index]);}addText(answer,formed.length()==0?"Kelimelere dokunarak başla":formed.toString(),15,ink,formed.length()>0);
        gap(page,13);LinearLayout choices=column();page.addView(choices,lp(-1,-2));for(int i=0;i<shuffledWords.length;i++){final int n=i;TextView word=label((sentenceUsed[i]?"✓   ":"＋   ")+shuffledWords[i],14,sentenceUsed[i]?muted:ink,true);pad(word,14,0,12,0);word.setBackground(shape(sentenceUsed[i]?0xffeceef3:Color.WHITE,13));LinearLayout.LayoutParams wp=lp(-1,44);wp.bottomMargin=dp(6);choices.addView(word,wp);word.setOnClickListener(v->{if(!sentenceChecked&&!sentenceUsed[n]){sentenceUsed[n]=true;sentenceWords.add(n);showSentenceMode();}});}
        if(sentenceChecked){gap(page,7);LinearLayout feedback=column();pad(feedback,13,12,13,12);feedback.setBackground(shape(sentenceRight?0xffe8f7ef:0xffffefec,14));page.addView(feedback,lp(-1,-2));addText(feedback,sentenceRight?"Doğru cümle! Harika 🎉":"Bir daha dene — doğru cümle:",13,sentenceRight?green:0xffbd594f,true);if(!sentenceRight){gap(feedback,4);addText(feedback,LESSONS[lesson][question*2+2],13,ink,false);}
            Button next=button(sentenceRight?"Devam et  →":"Cümleyi yeniden kur",purple,Color.WHITE);LinearLayout.LayoutParams np=lp(-1,50);np.topMargin=dp(12);page.addView(next,np);next.setOnClickListener(v->{if(!sentenceRight){sentenceWords.clear();sentenceUsed=new boolean[shuffledWords.length];sentenceChecked=false;showSentenceMode();}else if(sentenceRound<4){sentenceRound++;setSentenceQuestion();showSentenceMode();}else{prefs.edit().putInt("xp",prefs.getInt("xp",doneCount()*30)+sentenceCorrect*10).apply();recordStudyDay();showSentenceFinish();}});
        }else if(sentenceWords.size()==shuffledWords.length){sentenceChecked=true;StringBuilder result=new StringBuilder();for(int n:sentenceWords){if(result.length()>0)result.append(' ');result.append(shuffledWords[n]);}sentenceRight=result.toString().equalsIgnoreCase(LESSONS[lesson][question*2+2]);if(sentenceRight){sentenceCorrect++;saveWrongQuestion(lesson,question,false);}else saveWrongQuestion(lesson,question,true);showSentenceMode();}
    }
    private void showSentenceFinish(){startPage();gap(page,110);TextView done=label("Cümle turu tamamlandı!",24,ink,true);done.setGravity(Gravity.CENTER);page.addView(done);gap(page,12);TextView score=label(sentenceCorrect+" / 5 doğru  ·  +"+(sentenceCorrect*10)+" XP",15,purple,true);score.setGravity(Gravity.CENTER);page.addView(score);gap(page,25);Button back=button("Ana sayfaya dön",purple,Color.WHITE);page.addView(back,lp(-1,54));back.setOnClickListener(v->showHome());}
    private void openFlashCards(){flashIndex=0;flashRevealed=false;showFlashCards();}
    private void showFlashCards(){
        startPage();LinearLayout bar=row();page.addView(bar,lp(-1,45));TextView back=label("‹",32,ink,false);back.setGravity(Gravity.CENTER);back.setBackground(shape(Color.WHITE,14));bar.addView(back,lp(44,42));back.setOnClickListener(v->showHome());
        TextView heading=label("   KELİME KARTLARI",11,purple,true);bar.addView(heading);gap(page,22);
        TextView title=label("Kelimeleri hatırla",24,ink,true);page.addView(title);gap(page,5);addText(page,"Önce düşün, sonra karta dokun.",13,muted,false);gap(page,18);
        ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(27);progress.setProgress(flashIndex);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(purple));progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffe5e6ee));page.addView(progress,lp(-1,7));gap(page,8);
        addText(page,"KART  "+(flashIndex+1)+" / 27   ·   "+LESSONS[flashIndex/3][0],11,purple,true);gap(page,12);
        LinearLayout card=column();card.setGravity(Gravity.CENTER);pad(card,20,25,20,25);card.setBackground(gradient(0xfff0edff,0xfff8f6ff,22));LinearLayout.LayoutParams cp=lp(-1,270);page.addView(card,cp);
        TextView side=label(flashRevealed?"İNGİLİZCE":"TÜRKÇE",11,purple,true);card.addView(side);gap(card,18);
        String front=LESSONS[flashIndex/3][1+(flashIndex%3)*2], backText=LESSONS[flashIndex/3][2+(flashIndex%3)*2];
        TextView word=label(flashRevealed?backText:front,flashRevealed?23:22,ink,true);word.setGravity(Gravity.CENTER);card.addView(word,lp(-1,-2));gap(card,14);
        TextView instruction=label(flashRevealed?front:"Dokunarak çevir  ↻",13,muted,false);instruction.setGravity(Gravity.CENTER);card.addView(instruction);card.setOnClickListener(v->{flashRevealed=!flashRevealed;showFlashCards();});
        if(flashRevealed){Button listen=button("🔊  İngilizceyi dinle",0xffe8e4ff,purple);LinearLayout.LayoutParams sp=lp(-1,44);sp.topMargin=dp(10);page.addView(listen,sp);listen.setOnClickListener(v->speak(backText));}
        gap(page,20);Button action=button(flashRevealed?(flashIndex==26?"Kartları bitir  ✓":"Sonraki kart  →"):"Cevabı göster",purple,Color.WHITE);page.addView(action,lp(-1,54));action.setOnClickListener(v->{if(!flashRevealed){flashRevealed=true;}else if(flashIndex<26){flashIndex++;flashRevealed=false;}else{prefs.edit().putInt("xp",prefs.getInt("xp",doneCount()*30)+10).apply();recordStudyDay();showHome();return;}showFlashCards();});
    }
    private void showQuiz(){
        startPage();
        LinearLayout bar=row();page.addView(bar,lp(-1,45));TextView back=label("‹",32,ink,false);back.setGravity(Gravity.CENTER);back.setBackground(shape(Color.WHITE,14));bar.addView(back,lp(44,42));back.setOnClickListener(v->showHome());
        int round=sequenceRound(),length=sequenceMode()?sequenceLength():3;
        String modeTitle=reviewMode?"YANLIŞLARINLA TEKRAR":listenMode?"DİNLE VE SEÇ":"HIZLI QUIZ";
        TextView heading=label(sequenceMode()?"   "+modeTitle+"  ·  "+(round+1)+" / "+length:"   "+LEVELS[lesson/3]+"  ·  DERS "+(lesson+1),11,purple,true);bar.addView(heading);
        gap(page,18);ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(length);progress.setProgress(finished?length:(sequenceMode()?round+1:question));progress.setProgressTintList(android.content.res.ColorStateList.valueOf(purple));progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffe5e6ee));page.addView(progress,lp(-1,7));
        if(finished){showFinish();return;}
        gap(page,24);addText(page,LESSONS[lesson][0],25,ink,true);gap(page,5);addText(page,"Her soruda bir adım daha!",14,muted,false);gap(page,28);
        LinearLayout prompt=column();pad(prompt,20,20,20,22);prompt.setBackground(gradient(0xfff0edff,0xfff8f6ff,20));page.addView(prompt,lp(-1,-2));addText(prompt,listenMode?"DİNLE VE ANLAMINI SEÇ":"İNGİLİZCESİNİ BUL",10,purple,true);gap(prompt,11);
        if(listenMode){TextView listen=label("🔊  İngilizce cümleyi dinle",17,ink,true);listen.setGravity(Gravity.CENTER);prompt.addView(listen,lp(-1,48));listen.setOnClickListener(v->speak(LESSONS[lesson][question*2+2]));gap(prompt,6);TextView hint=label("İstersen tekrar dinleyebilirsin",12,muted,false);hint.setGravity(Gravity.CENTER);prompt.addView(hint);}
        else {TextView phrase=label(LESSONS[lesson][question*2+1],22,ink,true);phrase.setGravity(Gravity.CENTER);prompt.addView(phrase,lp(-1,-2));gap(prompt,6);TextView hint=label("Doğru çeviriyi seç",12,muted,false);hint.setGravity(Gravity.CENTER);prompt.addView(hint);}
        gap(page,24);String[] choices=options(question);for(int i=0;i<3;i++)optionCard(i,choices[i]);
        if(selected>=0){gap(page,12);boolean isRight=options(question)[selected].equals(LESSONS[lesson][question*2+answerIndex()]);LinearLayout feedback=column();pad(feedback,14,12,14,12);feedback.setBackground(shape(isRight?0xffe8f7ef:0xffffefec,15));page.addView(feedback,lp(-1,-2));addText(feedback,isRight?"Harika! Doğru cevap 🎉":"Bir daha deneyerek öğrenirsin 💪",14,isRight?green:0xffbd594f,true);if(!isRight){gap(feedback,4);addText(feedback,"Doğrusu: "+LESSONS[lesson][question*2+answerIndex()],12,ink,false);}
            if(listenMode){Button replay=button("🔊  Tekrar dinle",0xffe8e4ff,purple);LinearLayout.LayoutParams rp=lp(-1,44);rp.topMargin=dp(8);page.addView(replay,rp);replay.setOnClickListener(v->speak(LESSONS[lesson][question*2+2]));}
            String nextLabel=sequenceMode()?(round==length-1?"Sonucu gör  ✓":"Sonraki soru  →"):(question==2?"Dersi bitir  ✓":"Devam et  →");
            Button next=button(nextLabel,purple,Color.WHITE);LinearLayout.LayoutParams np=lp(-1,52);np.topMargin=dp(15);page.addView(next,np);next.setOnClickListener(v->{if(sequenceMode()){int current=sequenceRound();if(current<length-1){if(reviewMode){reviewRound++;setSequenceQuestion();}else{quickRound++;setQuickQuestion();}}else{finished=true;prefs.edit().putInt("xp",prefs.getInt("xp",doneCount()*30)+correct*10).apply();recordStudyDay();}}else if(question<2){question++;selected=-1;}else{finished=true;prefs.edit().putBoolean("done"+lesson,true).putInt("xp",prefs.getInt("xp",doneCount()*30)+30).apply();recordStudyDay();}showQuiz();});}
    }
    private void optionCard(int index,String value){
        TextView option=label("     "+(char)('A'+index)+"     "+value,15,ink,selected==index);pad(option,10,0,12,0);option.setBackground(shape(selected==index?0xffeeeaff:Color.WHITE));LinearLayout.LayoutParams p=lp(-1,61);p.bottomMargin=dp(10);page.addView(option,p);option.setOnClickListener(v->{if(selected<0){selected=index;boolean right=options(question)[index].equals(LESSONS[lesson][question*2+answerIndex()]);if(right)correct++;saveWrongQuestion(lesson,question,!right);showQuiz();}});
    }
    private void showFinish(){gap(page,90);TextView emoji=label("🎉",58,ink,true);emoji.setGravity(Gravity.CENTER);page.addView(emoji,lp(-1,75));gap(page,10);String title=reviewMode?"Tekrar turu tamamlandı!":listenMode?"Dinleme turu tamamlandı!":quickMode?"Hızlı tur tamamlandı!":"Ders tamamlandı!";TextView done=label(title,25,ink,true);done.setGravity(Gravity.CENTER);page.addView(done);gap(page,9);int earned=sequenceMode()?correct*10:30;TextView score=label(correct+" / "+(sequenceMode()?sequenceLength():3)+" doğru  ·  +"+earned+" XP",15,purple,true);score.setGravity(Gravity.CENTER);page.addView(score);gap(page,28);Button back=button("Ana sayfaya dön",purple,Color.WHITE);page.addView(back,lp(-1,54));back.setOnClickListener(v->showHome());}
}
