package com.gyan.soraai;
import android.*;import android.app.*;import android.content.*;import android.content.pm.*;import android.graphics.*;import android.graphics.drawable.*;
import android.hardware.camera2.*;import android.media.AudioManager;import android.net.Uri;import android.os.*;import android.speech.*;import android.speech.tts.*;
import android.text.InputType;import android.view.*;import android.widget.*;
import org.json.*;
import java.io.*;import java.net.*;import java.nio.charset.StandardCharsets;import java.text.SimpleDateFormat;
import java.util.*;import java.util.regex.*;
public class MainActivity extends Activity{
 SharedPreferences sp;OrbView orb;TextView status,subtitle,yourWorld,callStatus,callTimer;Dialog callDialog;long callStart;boolean muted=false;LinearLayout chat;ScrollView chatScroll;EditText input;
 TextToSpeech tts;SpeechRecognizer sr;boolean ttsReady=false,callMode=false,listening=false,torch=false;
 final Handler ui=new Handler(Looper.getMainLooper());
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable glass(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 TextView tv(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 Button btn(String s){Button b=new Button(this);b.setText(s);b.setTextColor(0xFFFFFFFF);b.setTextSize(13);b.setAllCaps(false);b.setBackground(glass(0xCC16213E,20,0x5522D3EE));b.setPadding(dp(14),dp(6),dp(14),dp(6));return b;}
 protected void onCreate(Bundle b){super.onCreate(b);sp=getSharedPreferences("sora",MODE_PRIVATE);
  ScrollView page=new ScrollView(this);page.setFillViewport(true);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xFF02040A,0xFF071026,0xFF12082B,0xFF02040A});root.setBackground(bg);
  root.setPadding(dp(14),dp(12),dp(14),dp(14));page.addView(root);
  LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout titles=new LinearLayout(this);titles.setOrientation(LinearLayout.VERTICAL);
  TextView logo=tv("S O R A",27,0xFFFFFFFF,true);logo.setLetterSpacing(0.32f);titles.addView(logo);
  subtitle=tv("YOUR AI CHARACTER",10,0xFF67E8F9,true);subtitle.setLetterSpacing(0.18f);titles.addView(subtitle);
  head.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
  Button set=btn("Setting");set.setOnClickListener(v->showSettings());head.addView(set);root.addView(head);
  // ---- Character stage: wired nodes left, character right ----
  LinearLayout stageRow=new LinearLayout(this);stageRow.setOrientation(LinearLayout.HORIZONTAL);
  LinearLayout nodeCol=new LinearLayout(this);nodeCol.setOrientation(LinearLayout.VERTICAL);nodeCol.setGravity(Gravity.CENTER);
  String[][] nodes={{"MEMORY","◉","memory"},{"SKILLS","✦","skills"},{"CHARACTER","◎","character"},{"SETTING","⚙","setting"}};
  int[] nodeCols={0xFF22D3EE,0xFF4ADE80,0xFFF87171,0xFFCBD5E1};
  for(int i=0;i<4;i++){final String act=nodes[i][2];
   Button c=btn(nodes[i][1]+"  "+nodes[i][0]);c.setTextSize(12);c.setTextColor(0xFFFFFFFF);
   c.setBackground(glass(0xE6081428,10,nodeCols[i]));c.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));lp.topMargin=dp(10);lp.bottomMargin=dp(10);nodeCol.addView(c,lp);
   c.setOnClickListener(v->{if(act.equals("memory"))showList("Memory","memory");else if(act.equals("skills"))showSkills();
    else if(act.equals("character"))showCharacter();else showSettings();});}
  stageRow.addView(nodeCol,new LinearLayout.LayoutParams(0,-1,0.42f));
  FrameLayout stage=new FrameLayout(this);
  ImageView hero=new ImageView(this);hero.setImageResource(R.drawable.sora_character);hero.setScaleType(ImageView.ScaleType.CENTER_CROP);
  stage.addView(hero,new FrameLayout.LayoutParams(-1,-1));
  orb=new OrbView(this);stage.addView(orb,new FrameLayout.LayoutParams(-1,-1));
  TextView chan=tv("●●●  Opening the voice channel…",11,0xFFE2E8F0,false);chan.setGravity(Gravity.CENTER);
  chan.setBackground(glass(0xCC050A18,20,0x5522D3EE));chan.setPadding(dp(12),dp(7),dp(12),dp(7));
  FrameLayout.LayoutParams chlp=new FrameLayout.LayoutParams(-2,-2);chlp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;chlp.bottomMargin=dp(12);stage.addView(chan,chlp);
  stage.setOnClickListener(v->startListening());
  LinearLayout.LayoutParams stg=new LinearLayout.LayoutParams(0,-1,0.58f);stg.leftMargin=dp(6);stageRow.addView(stage,stg);
  LinearLayout.LayoutParams stp=new LinearLayout.LayoutParams(-1,dp(440));stp.topMargin=dp(8);root.addView(stageRow,stp);
  status=tv("Tap Sora or the mic and talk",13,0xFFCBD5E1,false);status.setGravity(Gravity.CENTER);
  status.setBackground(glass(0xB30A1633,16,0x3322D3EE));status.setPadding(dp(10),dp(7),dp(10),dp(7));
  LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,-2);slp.topMargin=dp(8);root.addView(status,slp);
  // ---- Your World ----
  LinearLayout world=panel("YOUR WORLD","Picked from your memories, found on the web today");
  TextView three=tv("Three things for you today",17,0xFFFFFFFF,true);three.setPadding(0,0,0,dp(6));world.addView(three);
  yourWorld=tv("Loading your world…",13,0xFFE2E8F0,false);yourWorld.setLineSpacing(0,1.25f);world.addView(yourWorld);
  LinearLayout wrow=new LinearLayout(this);wrow.setPadding(0,dp(8),0,0);
  Button brief=btn("Daily brief");brief.setOnClickListener(v->respond(dailyBrief(),true));wrow.addView(brief);
  Button refr=btn("Refresh picks");LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-2,-2);rlp.leftMargin=dp(8);
  refr.setOnClickListener(v->refreshYourWorld());wrow.addView(refr,rlp);world.addView(wrow);root.addView(world);
  // ---- Visual Hub ----
  LinearLayout hub=panel("VISUAL HUB","Tap a card, Sora does it");
  HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);
  LinearLayout cards=new LinearLayout(this);
  String[][] hubItems={{"☀","Daily Brief","brief"},{"☁","Weather","weather"},{"▶","YouTube Music","music"},{"⌕","Web Search","search"},{"✎","Notes","notes"},{"◔","Reminders","reminders"}};
  int[] hubCols={0xFF7C3AED,0xFF0891B2,0xFFDB2777,0xFF2563EB,0xFF059669,0xFFD97706};
  for(int i=0;i<hubItems.length;i++){final String act=hubItems[i][2];
   LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setGravity(Gravity.CENTER);
   card.setBackground(glass(0xCC0B1530,20,hubCols[i]));card.setPadding(dp(10),dp(14),dp(10),dp(14));
   TextView ic=tv(hubItems[i][0],26,hubCols[i],true);ic.setGravity(Gravity.CENTER);card.addView(ic);
   TextView lb=tv(hubItems[i][1],12,0xFFF1F5F9,true);lb.setGravity(Gravity.CENTER);card.addView(lb);
   LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(dp(104),dp(96));clp.rightMargin=dp(10);cards.addView(card,clp);
   card.setOnClickListener(v->{if(act.equals("brief"))respond(dailyBrief(),true);else if(act.equals("weather"))fetchWeather("");
    else if(act.equals("music"))handle("lofi gaana chalao");else if(act.equals("search")){input.requestFocus();status.setText("Type or say: search karo …");}
    else if(act.equals("notes"))showList("Notes","notes");else showList("Reminders","reminders");});}
  hs.addView(cards);hub.addView(hs);
  TextView want=tv("What do you want to see?",16,0xFFFFFFFF,true);want.setPadding(0,dp(12),0,dp(2));hub.addView(want);
  hub.addView(tv("Ask out loud. Sora searches and shows it here.",12,0xFF94A3B8,false));
  String[] prompts={"Draw a SpaceX Starship blueprint","Show how a black hole bends light","Look inside a fusion reactor","Plan a crewed mission to Mars"};
  for(int i=0;i<prompts.length;i++){final String q=prompts[i];
   TextView pr=tv("0"+(i+1)+"   "+q,13,0xFFE2E8F0,false);pr.setPadding(dp(6),dp(10),dp(6),dp(10));
   pr.setBackground(glass(0x66081128,10,0x2222D3EE));
   LinearLayout.LayoutParams prlp=new LinearLayout.LayoutParams(-1,-2);prlp.topMargin=dp(6);hub.addView(pr,prlp);
   pr.setOnClickListener(v->handle("search karo "+q));}
  root.addView(hub);
  // ---- Voice chat panel ----
  LinearLayout voice=panel("VOICE  |  NOTES","SYSTEM READY • Hindi • Hinglish • English");
  LinearLayout vrow=new LinearLayout(this);
  Button call=btn("Call mode");call.setOnClickListener(v->toggleCall(call));vrow.addView(call);
  Button cmds=btn("Commands");LinearLayout.LayoutParams cl2=new LinearLayout.LayoutParams(-2,-2);cl2.leftMargin=dp(8);
  cmds.setOnClickListener(v->showCommands());vrow.addView(cmds,cl2);
  Button pers=btn("Personality");LinearLayout.LayoutParams pl2=new LinearLayout.LayoutParams(-2,-2);pl2.leftMargin=dp(8);
  pers.setOnClickListener(v->showPersonality());vrow.addView(pers,pl2);voice.addView(vrow);
  chatScroll=new ScrollView(this);chat=new LinearLayout(this);chat.setOrientation(LinearLayout.VERTICAL);chat.setPadding(dp(2),dp(6),dp(2),dp(6));
  chatScroll.addView(chat);voice.addView(chatScroll,new LinearLayout.LayoutParams(-1,dp(190)));
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
  Button mic=btn("🎙");mic.setTextSize(18);mic.setOnClickListener(v->startListening());row.addView(mic);
  input=new EditText(this);input.setHint("Talk to Sora…");input.setHintTextColor(0xFF64748B);input.setTextColor(0xFFFFFFFF);
  input.setBackground(glass(0xCC111A33,24,0x4422D3EE));input.setPadding(dp(16),dp(10),dp(16),dp(10));input.setSingleLine(false);input.setMaxLines(3);
  LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(0,-2,1);ip.leftMargin=dp(8);ip.rightMargin=dp(8);row.addView(input,ip);
  Button send=btn("Send");send.setBackground(glass(0xFF7C3AED,24,0));send.setOnClickListener(v->{String q=input.getText().toString().trim();if(!q.isEmpty()){input.setText("");handle(q);}});row.addView(send);
  voice.addView(row);root.addView(voice);
  setContentView(page);
  initTts();initSr();
  if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)
   requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO,Manifest.permission.POST_NOTIFICATIONS},7);
  String un=sp.getString("userName","");
  addBubble(false,greeting()+(un.isEmpty()?" Main Sora hoon. Apna naam batao, main yaad rakhungi.":" "+un+", main yahin hoon."));
  updateSubtitle();refreshYourWorld();
 }
 LinearLayout panel(String title,String sub){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);
  v.setBackground(glass(0xB3081128,22,0x4422D3EE));v.setPadding(dp(14),dp(12),dp(14),dp(12));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);v.setLayoutParams(lp);
  TextView t=tv(title,13,0xFF67E8F9,true);t.setLetterSpacing(0.22f);v.addView(t);
  TextView s2=tv(sub,11,0xFF94A3B8,false);s2.setPadding(0,dp(2),0,dp(8));v.addView(s2);return v;}
 void refreshYourWorld(){StringBuilder sb=new StringBuilder();
  sb.append(new SimpleDateFormat("EEEE, d MMMM",Locale.US).format(new Date())).append("  •  ").append(greeting()).append("\n");
  String mem=sp.getString("memory","");sb.append(mem.isEmpty()?"Memory: abhi khaali hai — bolo “yaad rakho …”":"From your memory: "+mem.split("\n")[mem.split("\n").length-1]).append("\n");
  String rem=sp.getString("reminders","");sb.append(rem.isEmpty()?"No reminders set.":"Next reminder: "+rem.split("\n")[rem.split("\n").length-1]).append("\n");
  sb.append("Today's picks: loading headlines…");yourWorld.setText(sb.toString());
  new Thread(()->{try{HttpURLConnection c=(HttpURLConnection)new URL("https://feeds.bbci.co.uk/hindi/rss.xml").openConnection();
    c.setConnectTimeout(8000);c.setReadTimeout(8000);c.setRequestProperty("User-Agent","SoraAI");
    BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8));
    StringBuilder xml=new StringBuilder();String l;while((l=r.readLine())!=null&&xml.length()<200000)xml.append(l);r.close();
    Matcher m=Pattern.compile("<item>.*?<title>(?:<!\\[CDATA\\[)?(.*?)(?:\\]\\]>)?</title>",Pattern.DOTALL).matcher(xml.toString());
    StringBuilder picks=new StringBuilder();int n=0;
    while(m.find()&&n<3){picks.append("\n• ").append(m.group(1).trim());n++;}
    String base=sb.toString().replace("Today's picks: loading headlines…","Today's picks (BBC Hindi):");
    final int nn=n;ui.post(()->yourWorld.setText(nn==0?base+"\n• Headlines abhi nahi mili.":base+picks.toString()));
   }catch(Exception e){ui.post(()->yourWorld.setText(sb.toString().replace("loading headlines…","internet nahi mila, headlines NOT LOADED.")));}}).start();}
 void showSkills(){String msg="● Voice chat — Hindi / Hinglish / English\n● Memory — yaad rakho, naam, pasand\n● Call mode — hands-free baat\n● Open apps — WhatsApp, YouTube, koi bhi app\n● YouTube / music search-play\n● Web search\n● Weather, time, date, battery, storage\n● Notes & reminders with notification\n● Torch & volume control\n● Your World — daily picks from memory + headlines\n● Visual Hub — one-tap cards\n\n"+(hasKey()?"● AI brain: Connected (your Gemini key)":"○ AI brain: NOT CONFIGURED — Setting mein apni Gemini key daalo");
  new AlertDialog.Builder(this).setTitle("Sora Skills").setMessage(msg).setPositiveButton("OK",null).show();}
 void showCharacter(){String[] opts={"Personality: "+sp.getString("personality","Assistant"),"Voice & language (Setting)","Daily brief","What Sora can do"};
  new AlertDialog.Builder(this).setTitle("Character — Sora").setItems(opts,(d,w)->{
   if(w==0)showPersonality();else if(w==1)showSettings();else if(w==2)respond(dailyBrief(),true);else showCommands();}).show();}
 void updateSubtitle(){subtitle.setText((sp.getString("personality","Assistant")+"  •  "+(hasKey()?"AI CONNECTED":"LOCAL COMMANDS • AI NOT CONFIGURED")).toUpperCase(Locale.US));}
 String greeting(){int h=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);return h<12?"Good morning Boss.":h<17?"Good afternoon Boss.":"Good evening Boss.";}
 boolean hasKey(){return !Crypto.dec(sp.getString("apiKeyEnc","")).isEmpty();}
 void addBubble(boolean me,String s){TextView t=tv((me?"You: ":"Sora: ")+s,14,me?0xFFE0F2FE:0xFFF1F5F9,false);
  t.setBackground(glass(me?0xCC164E63:0xCC1E1B4B,16,me?0x3322D3EE:0x33A78BFA));t.setPadding(dp(12),dp(9),dp(12),dp(9));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.topMargin=dp(6);lp.gravity=me?Gravity.END:Gravity.START;lp.setMarginStart(me?dp(48):0);lp.setMarginEnd(me?0:dp(48));
  chat.addView(t,lp);chatScroll.post(()->chatScroll.fullScroll(View.FOCUS_DOWN));}
 void respond(String s,boolean speak){addBubble(false,s);status.setText(s.length()>90?s.substring(0,90)+"…":s);if(speak)speak(s);else orb.setState(OrbView.IDLE);}
 void initTts(){tts=new TextToSpeech(this,st->{if(st==TextToSpeech.SUCCESS){ttsReady=true;applyVoice();
  tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
   public void onStart(String id){ui.post(()->orb.setState(OrbView.SPEAKING));}
   public void onDone(String id){ui.post(()->{orb.setState(OrbView.IDLE);if(callMode)ui.postDelayed(()->startListening(),450);});}
   public void onError(String id){ui.post(()->orb.setState(OrbView.IDLE));}});}});}
 void applyVoice(){if(tts==null)return;String lang=sp.getString("lang","hi");
  int r=tts.setLanguage(lang.equals("en")?Locale.US:new Locale("hi","IN"));if(r==TextToSpeech.LANG_MISSING_DATA||r==TextToSpeech.LANG_NOT_SUPPORTED)tts.setLanguage(Locale.US);
  tts.setPitch(sp.getFloat("pitch",1.05f));tts.setSpeechRate(sp.getFloat("rate",1.0f));}
 void speak(String s){if(!ttsReady){orb.setState(OrbView.IDLE);return;}
  String clean=s.replaceAll("[*#_`>]","");Bundle p=new Bundle();tts.speak(clean,TextToSpeech.QUEUE_FLUSH,p,"sora");}
 void initSr(){if(!SpeechRecognizer.isRecognitionAvailable(this))return;sr=SpeechRecognizer.createSpeechRecognizer(this);
  sr.setRecognitionListener(new RecognitionListener(){
   public void onReadyForSpeech(Bundle p){listening=true;orb.setState(OrbView.LISTENING);status.setText("Listening… bolo Boss");}
   public void onBeginningOfSpeech(){} public void onRmsChanged(float v){} public void onBufferReceived(byte[] b){}
   public void onEndOfSpeech(){listening=false;orb.setState(OrbView.THINKING);status.setText("Thinking…");}
   public void onError(int e){listening=false;orb.setState(OrbView.IDLE);status.setText("Sunai nahi diya, phir try karo");}
   public void onResults(Bundle r){ArrayList<String> a=r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
    if(a!=null&&!a.isEmpty())handle(a.get(0));else{orb.setState(OrbView.IDLE);}}
   public void onPartialResults(Bundle r){ArrayList<String> a=r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
    if(a!=null&&!a.isEmpty())status.setText("“"+a.get(0)+"”");}
   public void onEvent(int t,Bundle p){}});}
 void startListening(){if(tts!=null)tts.stop();
  if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},7);respond("Mic permission do Boss, phir main sunungi.",true);return;}
  if(sr==null){Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
   i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,sp.getString("lang","hi").equals("en")?"en-IN":"hi-IN");try{startActivityForResult(i,9);}catch(Exception e){respond("Voice recognition is phone par available nahi hai.",true);}return;}
  Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
  i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
  i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,sp.getString("lang","hi").equals("en")?"en-IN":"hi-IN");
  i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3);
  try{sr.startListening(i);}catch(Exception e){status.setText("Mic busy hai, ek second ruko");}}
 protected void onActivityResult(int req,int res,Intent d){super.onActivityResult(req,res,d);
  if(req==9&&res==RESULT_OK&&d!=null){ArrayList<String> a=d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(a!=null&&!a.isEmpty())handle(a.get(0));}}
 void toggleCall(Button c){callMode=!callMode;c.setText(callMode?"Call mode ON":"Call mode");c.setBackground(glass(callMode?0xFF059669:0xCC16213E,20,0x5522D3EE));
  if(callMode){showCallScreen();respond("Call mode on hai Boss. Bolo, main sun rahi hoon.",true);}
  else{if(tts!=null)tts.stop();if(sr!=null)sr.cancel();orb.setState(OrbView.IDLE);status.setText("Call mode off");if(callDialog!=null)callDialog.dismiss();}}
 void showCallScreen(){callStart=System.currentTimeMillis();muted=false;
  callDialog=new Dialog(this,android.R.style.Theme_Black_NoTitleBar_Fullscreen);
  LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);v.setGravity(Gravity.CENTER_HORIZONTAL);
  v.setBackgroundColor(0xFF04070D);v.setPadding(dp(24),dp(28),dp(24),dp(24));
  LinearLayout top=new LinearLayout(this);
  TextView link=tv("●  SORA LINK",12,0xFF67E8F9,true);link.setLetterSpacing(0.25f);top.addView(link,new LinearLayout.LayoutParams(0,-2,1));
  callTimer=tv("00:00",16,0xFFFFFFFF,false);top.addView(callTimer);v.addView(top,new LinearLayout.LayoutParams(-1,-2));
  TextView sub=tv("Sora — Android",15,0xFFE2E8F0,false);sub.setPadding(0,dp(4),0,dp(10));v.addView(sub,new LinearLayout.LayoutParams(-1,-2));
  ImageView img=new ImageView(this);img.setImageResource(R.drawable.sora_character);img.setScaleType(ImageView.ScaleType.CENTER_CROP);
  v.addView(img,new LinearLayout.LayoutParams(dp(300),dp(300)));
  TextView name=tv("S O R A",34,0xFFFFFFFF,true);name.setGravity(Gravity.CENTER);name.setPadding(0,dp(18),0,dp(4));v.addView(name);
  callStatus=tv("●  Listening",16,0xFFCBD5E1,false);callStatus.setGravity(Gravity.CENTER);v.addView(callStatus);
  TextView wave=tv("· · · · · · · · · · · · · · ·",14,0xFF22D3EE,false);wave.setGravity(Gravity.CENTER);wave.setPadding(0,dp(14),0,dp(20));v.addView(wave);
  Button spk=btn("🔊  Speaker");spk.setBackground(glass(0xFF0B1220,26,0xFF94A3B8));v.addView(spk);
  TextView keep=tv("Keep this screen open during the call.",12,0xFF94A3B8,false);keep.setGravity(Gravity.CENTER);keep.setPadding(0,dp(12),0,dp(18));v.addView(keep);
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);
  Button mute=btn("🎙\nMute");mute.setBackground(glass(0xFF1A2233,40,0xFF475569));
  mute.setOnClickListener(x->{muted=!muted;mute.setText(muted?"🔇\nMuted":"🎙\nMute");callStatus.setText(muted?"●  Muted":"●  Listening");
   if(muted&&sr!=null)sr.cancel();else if(!muted)startListening();});
  row.addView(mute,new LinearLayout.LayoutParams(dp(92),dp(92)));
  Button pocket=btn("🔒\nPocket");pocket.setBackground(glass(0xFF1A2233,40,0xFF475569));
  LinearLayout.LayoutParams pk=new LinearLayout.LayoutParams(dp(92),dp(92));pk.leftMargin=dp(18);pk.rightMargin=dp(18);
  pocket.setOnClickListener(x->{getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
   Toast.makeText(this,"Pocket mode: screen stays on, Sora keeps listening",Toast.LENGTH_LONG).show();});
  row.addView(pocket,pk);
  Button end=btn("📞\nEnd");end.setBackground(glass(0xFFFF3B4E,40,0));
  end.setOnClickListener(x->{callMode=false;if(tts!=null)tts.stop();if(sr!=null)sr.cancel();orb.setState(OrbView.IDLE);status.setText("Call ended");callDialog.dismiss();});
  row.addView(end,new LinearLayout.LayoutParams(dp(92),dp(92)));v.addView(row);
  callDialog.setContentView(v);callDialog.setCancelable(false);callDialog.show();
  ui.post(new Runnable(){public void run(){if(callDialog!=null&&callDialog.isShowing()&&callMode){
   long sec=(System.currentTimeMillis()-callStart)/1000;callTimer.setText(String.format(Locale.US,"%02d:%02d",sec/60,sec%60));
   ui.postDelayed(this,1000);}}});}
 String low(String s){return s.toLowerCase(Locale.US).trim();}
 void handle(String raw){addBubble(true,raw);orb.setState(OrbView.THINKING);status.setText("Thinking…");
  String s=low(raw);
  // memory capture
  Matcher m=Pattern.compile("(?:mera naam|my name is)\\s+([a-zA-Z]+)").matcher(s);
  if(m.find()){String n=cap(m.group(1));sp.edit().putString("userName",n).apply();addMemory("User name: "+n);respond("Yaad rakh liya Boss, tumhara naam "+n+" hai.",true);return;}
  if(s.contains("yaad rakho")||s.contains("remember")){String mem=raw.replaceAll("(?i)yaad rakho|remember( that)?","").trim();
   if(!mem.isEmpty()){addMemory(mem);respond("Yaad rakh liya: "+mem,true);return;}}
  if(s.contains("pasand hai")||s.contains("i like")){addMemory(raw);respond("Note kar liya Boss, ye tumhe pasand hai. Memory mein save hai.",true);return;}
  if(s.matches(".*(tumhara naam|your name|tum kaun|who are you).*")){respond("Main Sora hoon, tumhari AI character. Main ek AI hoon, insaan nahi, lekin tumhari baat, memory aur roz ke kaam mein saath dungi.",true);return;}
  if(s.matches(".*(mera naam kya|my name|mujhe kya kehte).*")){String un=sp.getString("userName","");respond(un.isEmpty()?"Abhi tumne naam bataya nahi Boss. Bolo, mera naam … main yaad rakhungi.":"Tumhara naam "+un+" hai Boss, yaad hai mujhe.",true);return;}
  if(s.matches("^(hi|hello|hey|namaste|sora|bolo|sun rahi ho).*")&&s.length()<24){respond(greeting()+" Bolo, kya karna hai aaj?",true);return;}
  if(s.contains("time")||s.contains("samay")||s.contains("baje")){respond("Abhi "+new SimpleDateFormat("h:mm a",Locale.US).format(new Date())+" baje hain Boss.",true);return;}
  if(s.contains("date")||s.contains("tarikh")||s.contains("aaj ka din")){respond("Aaj "+new SimpleDateFormat("EEEE, d MMMM yyyy",Locale.US).format(new Date())+" hai.",true);return;}
  if(s.contains("battery")){Intent bi=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
   int lvl=bi==null?-1:bi.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),sc=bi==null?100:bi.getIntExtra(BatteryManager.EXTRA_SCALE,100);
   respond("Battery "+(lvl<0?"check nahi ho payi":(lvl*100/sc)+"% hai")+" Boss.",true);return;}
  if(s.contains("storage")||s.contains("space kitna")){StatFs fs=new StatFs(Environment.getDataDirectory().getPath());
   long free=fs.getAvailableBytes()/1073741824L,total=fs.getTotalBytes()/1073741824L;
   respond("Phone mein "+free+" GB free hai, total "+total+" GB mein se.",true);return;}
  if(s.contains("torch")||s.contains("flashlight")){toggleTorch(s.contains("band")||s.contains("off")?false:true);return;}
  if(s.contains("volume")&&(s.contains("badha")||s.contains("up")||s.contains("kam")||s.contains("down"))){
   AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);am.adjustStreamVolume(AudioManager.STREAM_MUSIC,s.contains("kam")||s.contains("down")?AudioManager.ADJUST_LOWER:AudioManager.ADJUST_RAISE,AudioManager.FLAG_SHOW_UI);
   respond("Volume adjust kar diya Boss.",true);return;}
  // notes
  if(s.startsWith("note")||s.contains("note karo")||s.contains("note likho")){String n=raw.replaceAll("(?i)note( karo| likho|:)?","").trim();
   if(n.isEmpty()){showList("Notes","notes");orb.setState(OrbView.IDLE);}else{appendList("notes",n);respond("Note save ho gaya: "+n,true);}return;}
  if(s.contains("mere notes")||s.contains("notes dikhao")){showList("Notes","notes");orb.setState(OrbView.IDLE);return;}
  if(s.contains("memory dikhao")||s.contains("kya yaad hai")){showList("Memory","memory");orb.setState(OrbView.IDLE);return;}
  // reminder
  Matcher rm=Pattern.compile("(\\d+)\\s*(minute|min|second|sec|hour|ghante)").matcher(s);
  if((s.contains("remind")||s.contains("yaad dilana")||s.contains("alarm"))&&rm.find()){
   int n=Integer.parseInt(rm.group(1));String unit=rm.group(2);long ms=n*(unit.startsWith("sec")?1000L:unit.startsWith("hour")||unit.startsWith("ghante")?3600000L:60000L);
   String what=raw.replaceAll("(?i)remind( me)?|yaad dilana|alarm|\\d+\\s*(minute|min|second|sec|hour|ghante)( baad| mein| me)?","").trim();
   if(what.isEmpty())what="Reminder";scheduleReminder(what,ms);appendList("reminders",what+" • "+new SimpleDateFormat("d MMM h:mm a",Locale.US).format(new Date(System.currentTimeMillis()+ms)));
   respond("Reminder set hai Boss, "+n+" "+unit+" baad: "+what,true);return;}
  // weather
  if(s.contains("weather")||s.contains("mausam")){String city="";Matcher cm=Pattern.compile("(?:weather|mausam)(?: in| of| ka| ki)?\\s+([a-z ]+)").matcher(s);
   if(cm.find())city=cm.group(1).replaceAll("kaisa hai|batao|hai","").trim();fetchWeather(city);return;}
  // youtube / music
  if(s.contains("youtube")||s.contains("video chalao")||s.contains("gaana")||s.contains("gana")||s.contains("music")||s.contains("song")){
   String q=raw.replaceAll("(?i)youtube( par| pe)?|video chalao|gaana|gana|music|song|chalao|play|lagao|suno","").trim();
   if(q.isEmpty())q="lofi music";openUrl("https://www.youtube.com/results?search_query="+Uri.encode(q));
   respond("YouTube par "+q+" khol diya Boss.",true);return;}
  // search
  if(s.startsWith("search")||s.contains("google karo")||s.contains("dhundho")||s.contains("search karo")){
   String q=raw.replaceAll("(?i)search( karo)?|google karo|dhundho","").trim();if(q.isEmpty())q=raw;
   openUrl("https://www.google.com/search?q="+Uri.encode(q));respond(q+" search kar diya Boss.",true);return;}
  // open app
  if(s.contains("kholo")||s.contains("open")||s.contains("chalu karo")){
   String name=s.replaceAll("kholo|open|chalu karo|app|please","").trim();
   if(openApp(name)){respond(cap(name)+" khol diya Boss.",true);}else respond(name+" app phone mein mila nahi Boss. Naam check karke bolo.",true);return;}
  if(s.contains("daily brief")||s.contains("aaj ka brief")||s.contains("briefing")){respond(dailyBrief(),true);return;}
  if(s.contains("commands")||s.contains("kya kya kar sakti")||s.contains("help")){showCommands();orb.setState(OrbView.IDLE);return;}
  // AI or honest fallback
  if(hasKey())askGemini(raw);
  else respond("Boss, ye general sawal hai. Iske liye AI brain NOT CONFIGURED hai — Settings mein apni Gemini API key daal do, phir main proper jawab dungi. Abhi main app kholna, YouTube/music, search, weather, time, battery, notes, reminder aur memory kar sakti hoon.",true);
 }
 String cap(String s){return s.isEmpty()?s:Character.toUpperCase(s.charAt(0))+s.substring(1);}
 void toggleTorch(boolean on){try{CameraManager cm=(CameraManager)getSystemService(CAMERA_SERVICE);
  for(String id:cm.getCameraIdList()){Boolean fl=cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
   if(fl!=null&&fl){cm.setTorchMode(id,on);torch=on;respond(on?"Torch on kar di Boss.":"Torch band kar di.",true);return;}}
  respond("Is phone mein torch control nahi mila.",true);}catch(Exception e){respond("Torch on nahi ho payi Boss.",true);}}
 boolean openApp(String name){Map<String,String> known=new HashMap<>();
  known.put("youtube","com.google.android.youtube");known.put("whatsapp","com.whatsapp");known.put("instagram","com.instagram.android");
  known.put("chrome","com.android.chrome");known.put("telegram","org.telegram.messenger");known.put("spotify","com.spotify.music");
  known.put("camera","com.android.camera");known.put("settings","com.android.settings");known.put("free fire","com.dts.freefiremax");
  known.put("freefire","com.dts.freefiremax");known.put("gmail","com.google.android.gm");known.put("maps","com.google.android.apps.maps");
  for(Map.Entry<String,String> e:known.entrySet())if(name.contains(e.getKey())){Intent i=getPackageManager().getLaunchIntentForPackage(e.getValue());
   if(i!=null){startActivity(i);return true;}}
  Intent main=new Intent(Intent.ACTION_MAIN);main.addCategory(Intent.CATEGORY_LAUNCHER);
  for(ResolveInfo ri:getPackageManager().queryIntentActivities(main,0)){
   String label=ri.loadLabel(getPackageManager()).toString().toLowerCase(Locale.US);
   if(label.contains(name)||name.contains(label)){Intent i=getPackageManager().getLaunchIntentForPackage(ri.activityInfo.packageName);
    if(i!=null){startActivity(i);return true;}}}
  return false;}
 void openUrl(String u){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}catch(Exception e){respond("Browser khul nahi paya Boss.",true);}}
 void scheduleReminder(String what,long ms){AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);
  Intent i=new Intent(this,ReminderReceiver.class);i.putExtra("text",what);
  PendingIntent pi=PendingIntent.getBroadcast(this,(int)(System.currentTimeMillis()%100000),i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,System.currentTimeMillis()+ms,pi);}
 void fetchWeather(String city){new Thread(()->{try{
   String u="https://wttr.in/"+Uri.encode(city.isEmpty()?"":city)+"?format=%l:+%C+%t,+feels+%f,+humidity+%h";
   HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setConnectTimeout(8000);c.setReadTimeout(8000);
   BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream()));String line=r.readLine();r.close();
   ui.post(()->respond(line==null||line.isEmpty()?"Mausam abhi mil nahi paya Boss.":"Mausam: "+line,true));
  }catch(Exception e){ui.post(()->respond("Mausam abhi mil nahi paya Boss, internet check karo.",true));}}).start();}
 String dailyBrief(){StringBuilder sb=new StringBuilder();sb.append(greeting()).append(" ");
  sb.append(new SimpleDateFormat("EEEE, d MMMM, h:mm a",Locale.US).format(new Date())).append(". ");
  String mem=sp.getString("memory","");if(!mem.isEmpty()){String[] a=mem.split("\n");sb.append("Yaad hai: ").append(a[a.length-1]).append(". ");}
  String rem=sp.getString("reminders","");if(!rem.isEmpty()){String[] a=rem.split("\n");sb.append("Reminder: ").append(a[a.length-1]).append(". ");}
  sb.append(hasKey()?"AI brain connected hai, kuch bhi puchho.":"AI brain NOT CONFIGURED hai, Settings mein Gemini key daalo to main aur smart ho jaungi.");
  return sb.toString();}
 void appendList(String key,String item){String old=sp.getString(key,"");sp.edit().putString(key,old.isEmpty()?item:old+"\n"+item).apply();}
 void addMemory(String item){String old=sp.getString("memory","");if(!old.contains(item))appendList("memory",item);}
 String personalityPrompt(){String p=sp.getString("personality","Assistant");
  if(p.equals("Mentor"))return "You are Sora, a wise warm mentor. Guide clearly, encourage, give practical next steps.";
  if(p.equals("Best Friend"))return "You are Sora, a loving playful best friend. Warm Hinglish, light teasing, caring.";
  if(p.equals("Custom"))return "You are Sora. Personality: "+sp.getString("customTrait","warm and helpful");
  return "You are Sora, a sharp warm loyal assistant. Short clear helpful replies.";}
 void askGemini(String q){new Thread(()->{try{
   String key=Crypto.dec(sp.getString("apiKeyEnc",""));String model=sp.getString("model","gemini-2.0-flash");
   JSONObject body=new JSONObject();
   JSONObject sys=new JSONObject();JSONArray sparts=new JSONArray();sparts.put(new JSONObject().put("text",
    personalityPrompt()+" Reply in the user's language: Hindi/Hinglish (Roman) if user uses it, else English. Call user Boss sometimes. You are an AI character, never claim to be human. Keep voice replies short (2-4 sentences) unless asked for detail. Memory about user:\n"+sp.getString("memory","(none)")));
   sys.put("parts",sparts);body.put("systemInstruction",sys);
   JSONArray contents=new JSONArray();JSONObject turn=new JSONObject();turn.put("role","user");
   JSONArray parts=new JSONArray();parts.put(new JSONObject().put("text",q));turn.put("parts",parts);contents.put(turn);body.put("contents",contents);
   URL url=new URL("https://generativelanguage.googleapis.com/v1beta/models/"+model+":generateContent");
   HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setRequestMethod("POST");c.setConnectTimeout(15000);c.setReadTimeout(30000);
   c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("x-goog-api-key",key);c.setDoOutput(true);
   OutputStream os=c.getOutputStream();os.write(body.toString().getBytes(StandardCharsets.UTF_8));os.close();
   int code=c.getResponseCode();InputStream is=code>=400?c.getErrorStream():c.getInputStream();
   BufferedReader r=new BufferedReader(new InputStreamReader(is));StringBuilder sb=new StringBuilder();String l;
   while((l=r.readLine())!=null)sb.append(l);r.close();
   if(code>=400){ui.post(()->respond("AI brain se jawab nahi aaya Boss (error "+code+"). Settings mein key aur model check karo.",true));return;}
   JSONObject resp=new JSONObject(sb.toString());
   String text=resp.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
   ui.post(()->respond(text.trim(),true));
  }catch(Exception e){ui.post(()->respond("AI brain connect nahi ho paya Boss. Internet aur Settings mein key check karo.",true));}}).start();}
 EditText field(String hint,String val,boolean password){EditText e=new EditText(this);e.setHint(hint);e.setText(val);e.setTextColor(0xFF111827);
  if(password)e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);return e;}
 void showSettings(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);v.setPadding(dp(20),dp(10),dp(20),dp(4));
  v.addView(tv(hasKey()?"AI brain: Connected (Gemini key saved on this phone, encrypted)":"AI brain: NOT CONFIGURED — add your Gemini API key",13,0xFF374151,true));
  EditText key=field("Gemini API key (only here, never in chat)","",true);v.addView(key);
  EditText model=field("Model",sp.getString("model","gemini-2.0-flash"),false);v.addView(model);
  EditText uname=field("Your name",sp.getString("userName",""),false);v.addView(uname);
  String[] langs={"Hindi / Hinglish voice","English voice"};Spinner lang=new Spinner(this);
  lang.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,langs));
  lang.setSelection(sp.getString("lang","hi").equals("en")?1:0);v.addView(lang);
  v.addView(tv("Voice pitch",12,0xFF6B7280,false));SeekBar pitch=new SeekBar(this);pitch.setMax(100);pitch.setProgress((int)(sp.getFloat("pitch",1.05f)*50));v.addView(pitch);
  v.addView(tv("Voice speed",12,0xFF6B7280,false));SeekBar rate=new SeekBar(this);rate.setMax(100);rate.setProgress((int)(sp.getFloat("rate",1.0f)*50));v.addView(rate);
  ScrollView sv=new ScrollView(this);sv.addView(v);
  new AlertDialog.Builder(this).setTitle("Sora Settings").setView(sv)
   .setPositiveButton("Save",(d,w)->{SharedPreferences.Editor e=sp.edit();
    String k=key.getText().toString().trim();if(!k.isEmpty())e.putString("apiKeyEnc",Crypto.enc(k));
    e.putString("model",model.getText().toString().trim().isEmpty()?"gemini-2.0-flash":model.getText().toString().trim());
    e.putString("userName",uname.getText().toString().trim());
    e.putString("lang",lang.getSelectedItemPosition()==1?"en":"hi");
    e.putFloat("pitch",Math.max(0.5f,pitch.getProgress()/50f));e.putFloat("rate",Math.max(0.5f,rate.getProgress()/50f));e.apply();
    applyVoice();updateSubtitle();respond("Settings save ho gayi Boss."+(hasKey()?" AI brain connected hai.":""),true);})
   .setNeutralButton("Remove key",(d,w)->{sp.edit().remove("apiKeyEnc").apply();updateSubtitle();respond("API key hata di Boss. AI brain ab NOT CONFIGURED hai.",true);})
   .setNegativeButton("Cancel",null).show();}
 void showPersonality(){String[] opts={"Assistant","Mentor","Best Friend","Custom"};
  new AlertDialog.Builder(this).setTitle("Sora personality").setItems(opts,(d,w)->{
   if(opts[w].equals("Custom")){EditText e=field("Describe Sora personality",sp.getString("customTrait",""),false);
    new AlertDialog.Builder(this).setTitle("Custom personality").setView(e)
     .setPositiveButton("Save",(dd,ww)->{sp.edit().putString("personality","Custom").putString("customTrait",e.getText().toString()).apply();updateSubtitle();
      respond("Ho gaya Boss, ab main tumhari custom Sora hoon.",true);}).setNegativeButton("Cancel",null).show();}
   else{sp.edit().putString("personality",opts[w]).apply();updateSubtitle();
    respond(opts[w].equals("Mentor")?"Theek hai Boss, ab main tumhari mentor Sora hoon. Seedha raasta dikhaungi.":
     opts[w].equals("Best Friend")?"Yay Boss! Ab main tumhari best friend Sora. Batao, aaj kya scene hai?":
     "Assistant mode on hai Boss. Bolo, kya kaam hai?",true);}}).show();}
 void showList(String title,String keyName){String data=sp.getString(keyName,"");
  String[] items=data.isEmpty()?new String[]{"(empty)"}:data.split("\n");
  new AlertDialog.Builder(this).setTitle(title).setItems(items,(d,w)->{
   if(data.isEmpty())return;
   new AlertDialog.Builder(this).setTitle("Delete this?").setMessage(items[w])
    .setPositiveButton("Delete",(dd,ww)->{List<String> l=new ArrayList<>(Arrays.asList(items));l.remove(w);
     sp.edit().putString(keyName,String.join("\n",l)).apply();respond("Delete kar diya Boss.",false);})
    .setNegativeButton("Keep",null).show();})
   .setPositiveButton("Add",(d,w)->{EditText e=field("Write here","",false);
    new AlertDialog.Builder(this).setTitle("Add to "+title).setView(e)
     .setPositiveButton("Save",(dd,ww)->{String s=e.getText().toString().trim();if(!s.isEmpty())appendList(keyName,s);})
     .setNegativeButton("Cancel",null).show();})
   .setNegativeButton("Close",null).show();}
 void showCommands(){String msg="Try saying:\n\n• Mera naam Gyan hai\n• Yaad rakho mera exam Friday hai\n• YouTube kholo / lofi gaana chalao\n• WhatsApp kholo\n• Mausam kaisa hai / weather in Delhi\n• Time kya hai • Battery kitni hai\n• Note karo doodh lena hai\n• 10 minute baad remind karo paani peena\n• Torch on karo • Volume badhao\n• Search karo best phone under 20000\n• Daily brief\n\nGeneral questions need your Gemini API key in Settings. Without it, AI brain is NOT CONFIGURED and Sora will say so honestly.";
  new AlertDialog.Builder(this).setTitle("What Sora can do").setMessage(msg).setPositiveButton("OK",null).show();}
 protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}if(sr!=null)sr.destroy();super.onDestroy();}
}
