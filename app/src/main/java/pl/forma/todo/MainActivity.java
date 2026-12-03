package pl.forma.todo;
import android.app.*;import android.os.*;import android.webkit.*;import android.content.*;import android.content.pm.PackageManager;import android.net.Uri;import org.json.*;
public class MainActivity extends Activity {
 WebView w;
 private android.window.OnBackInvokedCallback backCallback;
 @Override public void onBackPressed(){handleBack();}
 private void handleBack(){if(w==null){super.onBackPressed();return;}w.evaluateJavascript("typeof requestBack === 'function' && requestBack()",result->{if(!"true".equals(result))finish();});}
 boolean fullscreen=false;
 String appearanceMode="light";
 private boolean systemDark(){return (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;}
 private boolean dark(){return "dark".equals(appearanceMode)||("system".equals(appearanceMode)&&systemDark());}
 boolean detailScreen=false;
 private void applyFullscreen(){
  if(w==null)return;
  android.view.Window window=getWindow();
  window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
  int bg=dark()?0xff222529:0xfff3f1ec;
  window.setStatusBarColor(bg);
  w.setBackgroundColor(bg);
  if(w.getParent() instanceof android.view.View)((android.view.View)w.getParent()).setBackgroundColor(bg);
  window.setNavigationBarColor(bg);
  if(Build.VERSION.SDK_INT>=29)window.setNavigationBarContrastEnforced(false);
  if(Build.VERSION.SDK_INT>=30){
   android.view.WindowInsetsController c=window.getInsetsController();
   if(c!=null){
    int light=android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS | android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS;
    c.setSystemBarsAppearance(dark()?0:light,light);
    c.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_DEFAULT);
    c.show(android.view.WindowInsets.Type.systemBars());
   }
  }else{
   int flags=android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR | android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
   window.getDecorView().setSystemUiVisibility(dark()?0:flags);
  }
  if(w.getParent() instanceof android.view.View) ((android.view.View)w.getParent()).requestApplyInsets();
 }
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);}
 @Override protected void onResume(){super.onResume();if(exactAllowed())Boot.restore(this);if(w!=null)w.evaluateJavascript("if(typeof updateAlarmStatus==='function')updateAlarmStatus()",null);}
 ValueCallback<Uri[]> chooser; String backup;
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==10&&chooser!=null){chooser.onReceiveValue(result==RESULT_OK&&data!=null?new Uri[]{data.getData()}:null);chooser=null;}if(request==11){if(result==RESULT_OK&&data!=null&&backup!=null)try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){out.write(backup.getBytes(java.nio.charset.StandardCharsets.UTF_8));android.widget.Toast.makeText(this,"Zapisano kopię",0).show();}catch(Exception e){android.widget.Toast.makeText(this,"Błąd zapisu kopii",1).show();}backup=null;}}

 public void onCreate(Bundle b){super.onCreate(b);Reminder.channel(this);w=new WebView(this);w.setBackgroundColor(0xfff3f1ec);android.widget.FrameLayout root=new android.widget.FrameLayout(this);root.setBackgroundColor(0xfff3f1ec);root.addView(w,new android.widget.FrameLayout.LayoutParams(-1,-1));if(Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets s=i.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());android.graphics.Insets ime=i.getInsets(android.view.WindowInsets.Type.ime());int bottom=Math.max(s.bottom,ime.bottom);if(v.getPaddingLeft()!=s.left||v.getPaddingTop()!=s.top||v.getPaddingRight()!=s.right||v.getPaddingBottom()!=bottom)v.setPadding(s.left,s.top,s.right,bottom);return android.view.WindowInsets.CONSUMED;});fullscreen=false;if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);else root.setFitsSystemWindows(true);if(Build.VERSION.SDK_INT>=28){android.view.WindowManager.LayoutParams lp=getWindow().getAttributes();lp.layoutInDisplayCutoutMode=android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;getWindow().setAttributes(lp);}getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);setContentView(root);if(Build.VERSION.SDK_INT>=33){backCallback=this::handleBack;getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,backCallback);}applyFullscreen();w.getSettings().setSupportZoom(false);w.getSettings().setBuiltInZoomControls(false);w.getSettings().setDisplayZoomControls(false);w.getSettings().setJavaScriptEnabled(true);w.getSettings().setDomStorageEnabled(true);w.setWebChromeClient(new WebChromeClient(){@Override public boolean onJsAlert(WebView v,String url,String message,JsResult result){new AlertDialog.Builder(MainActivity.this,dark()?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert).setMessage(message).setPositiveButton("OK",(d,x)->result.confirm()).setOnCancelListener(d->result.cancel()).show();return true;} @Override public boolean onJsConfirm(WebView v,String url,String message,JsResult result){new AlertDialog.Builder(MainActivity.this,dark()?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert).setMessage(message).setPositiveButton("Tak",(d,x)->result.confirm()).setNegativeButton("Anuluj",(d,x)->result.cancel()).setOnCancelListener(d->result.cancel()).show();return true;}@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams params){if(chooser!=null)chooser.onReceiveValue(null);chooser=cb;try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),10);}catch(Exception e){chooser.onReceiveValue(null);chooser=null;}return true;}});w.addJavascriptInterface(new Bridge(),"Native");w.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);w.clearCache(true);w.loadUrl("file:///android_asset/index.html");}
 private boolean exactAllowed(){return Build.VERSION.SDK_INT<31||getSystemService(AlarmManager.class).canScheduleExactAlarms();}
 private boolean notificationsAllowed(){return Build.VERSION.SDK_INT<33||checkSelfPermission("android.permission.POST_NOTIFICATIONS")==PackageManager.PERMISSION_GRANTED;}
 private void requestReminderPermissions(){if(!notificationsAllowed()){requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);return;}if(!exactAllowed())try{startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}catch(Exception e){android.widget.Toast.makeText(this,"Włącz dokładne alarmy w ustawieniach Androida",1).show();}}
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==1&&notificationsAllowed())requestReminderPermissions();if(request==22&&w!=null)w.evaluateJavascript("calendarPermissionChanged()",null);}
 private boolean calendarAllowed(){return checkSelfPermission(android.Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED;}
 class Bridge {
 @JavascriptInterface public boolean systemDark(){return MainActivity.this.systemDark();}
 @JavascriptInterface public void appearance(String mode){runOnUiThread(()->{if(!mode.equals(appearanceMode)){appearanceMode=mode;applyFullscreen();}});}
 @JavascriptInterface public boolean calendarAllowed(){return MainActivity.this.calendarAllowed();}
 @JavascriptInterface public void calendarPermission(){runOnUiThread(()->requestPermissions(new String[]{android.Manifest.permission.READ_CALENDAR},22));}
 @JavascriptInterface public String calendars(){JSONArray out=new JSONArray();if(!calendarAllowed())return out.toString();try(android.database.Cursor c=getContentResolver().query(android.provider.CalendarContract.Calendars.CONTENT_URI,new String[]{"_id","calendar_displayName","account_name"},null,null,null)){while(c!=null&&c.moveToNext())out.put(new JSONArray().put(c.getString(0)).put(c.getString(1)+" · "+c.getString(2)));}catch(Exception e){}return out.toString();}
 private long historyStart(long start){java.util.Calendar c=java.util.Calendar.getInstance();c.setTimeInMillis(start);c.add(java.util.Calendar.DAY_OF_YEAR,-90);return c.getTimeInMillis();}
 @JavascriptInterface public String events(){JSONArray out=new JSONArray();if(!calendarAllowed())return out.toString();long now=System.currentTimeMillis();java.util.Calendar day=java.util.Calendar.getInstance();day.set(java.util.Calendar.HOUR_OF_DAY,0);day.set(java.util.Calendar.MINUTE,0);day.set(java.util.Calendar.SECOND,0);day.set(java.util.Calendar.MILLISECOND,0);long start=day.getTimeInMillis();day.add(java.util.Calendar.DAY_OF_YEAR,90);Uri.Builder u=android.provider.CalendarContract.Instances.CONTENT_URI.buildUpon();ContentUris.appendId(u,historyStart(start));ContentUris.appendId(u,day.getTimeInMillis());java.text.SimpleDateFormat df=new java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.US),tf=new java.text.SimpleDateFormat("HH:mm",java.util.Locale.US),utc=new java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.US);utc.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));try(android.database.Cursor c=getContentResolver().query(u.build(),new String[]{"event_id","calendar_id","title","begin","end","allDay","eventLocation","description","displayColor"},"eventStatus IS NULL OR eventStatus != 2",null,"begin ASC")){while(c!=null&&c.moveToNext()){long begin=c.getLong(3),end=c.getLong(4);boolean all=c.getInt(5)!=0;boolean ended=all?utc.format(new java.util.Date(end)).compareTo(df.format(new java.util.Date(now)))<=0:end<=now;String date=(all?utc:df).format(new java.util.Date(begin));String today=df.format(new java.util.Date(now));String originalDate=date;if(!ended&&date.compareTo(today)<0)date=today;JSONObject t=new JSONObject();t.put("id","event"+c.getLong(0)+"_"+begin);t.put("eventId",c.getLong(0));t.put("calendar",c.getString(1));t.put("name",c.isNull(2)?"Wydarzenie":c.getString(2));t.put("date",date);t.put("originalDate",originalDate);t.put("ended",ended);t.put("dueHour",all?"":tf.format(new java.util.Date(begin)));t.put("endHour",all?"":tf.format(new java.util.Date(end)));t.put("begin",begin);t.put("end",end);t.put("event",true);t.put("done",false);t.put("location",c.isNull(6)?"":c.getString(6));t.put("desc",c.isNull(7)?"":c.getString(7));if(!c.isNull(8))t.put("color",String.format(java.util.Locale.US,"#%06X",c.getInt(8)&0xffffff));out.put(t);}}catch(Exception e){android.util.Log.w("FORMA","Calendar query failed",e);}return out.toString();}
 @JavascriptInterface public void openEvent(String id,long begin,long end){runOnUiThread(()->{try{Intent i=new Intent(Intent.ACTION_VIEW,ContentUris.withAppendedId(android.provider.CalendarContract.Events.CONTENT_URI,Long.parseLong(id)));i.putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME,begin);i.putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME,end);startActivity(i);}catch(Exception e){android.widget.Toast.makeText(MainActivity.this,"Nie można otworzyć kalendarza",1).show();}});}

 @JavascriptInterface public void haptic(){runOnUiThread(()->w.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK));}
 @JavascriptInterface public void detailScreen(boolean enabled){runOnUiThread(()->{detailScreen=enabled;applyFullscreen();});}
 @JavascriptInterface public void fullscreen(boolean enabled){runOnUiThread(()->{if(fullscreen){fullscreen=false;applyFullscreen();}});}
 @JavascriptInterface public void keyboard(){runOnUiThread(()->{w.requestFocus();w.postDelayed(()->((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(w,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT),100);});}
 @JavascriptInterface public void exportBackup(String json){runOnUiThread(()->{backup=json;startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE,"FORMA-backup.json"),11);});}

 @JavascriptInterface public String load(){return getSharedPreferences("data",0).getString("state","");}
 @JavascriptInterface public void save(String s){getSharedPreferences("data",0).edit().putString("state",s).apply();}
 @JavascriptInterface public String alarmStatus(){NotificationManager n=getSystemService(NotificationManager.class);return "Dokładne alarmy: "+(MainActivity.this.exactAllowed()?"OK":"brak zgody")+" | Powiadomienia: "+(notificationsAllowed()&&n.areNotificationsEnabled()&&Reminder.channel(MainActivity.this).getImportance()!=0?"OK":"zablokowane");} @JavascriptInterface public String testAlarm(){if(!MainActivity.this.exactAllowed()||!notificationsAllowed()){runOnUiThread(()->requestReminderPermissions());return "Przyznaj uprawnienia i ponów test.";}return Reminder.set(MainActivity.this,"test-forma","Test przypomnienia FORMA",System.currentTimeMillis()+15000)?"Test zaplanowany za 15 sekund. Zablokuj ekran.":"Nie udało się zaplanować testu.";} @JavascriptInterface public boolean exactAllowed(){return MainActivity.this.exactAllowed();}
 @JavascriptInterface public void permissions(){runOnUiThread(()->requestReminderPermissions());}
 @JavascriptInterface public String schedule(String id,String title,long time){Reminder.cancel(MainActivity.this,id);if(time<=System.currentTimeMillis())return "Termin przypomnienia minął";boolean scheduled=Reminder.set(MainActivity.this,id,title,time);if(!MainActivity.this.exactAllowed()||!notificationsAllowed()){runOnUiThread(()->requestReminderPermissions());return "Przypomnienie zapisane. Wymaga zgody na dokładne alarmy i powiadomienia.";}return scheduled?"Zapisano przypomnienie":"Błąd planowania dokładnego alarmu";}
 @JavascriptInterface public void cancel(String id){Reminder.cancel(MainActivity.this,id);}
 }
}
