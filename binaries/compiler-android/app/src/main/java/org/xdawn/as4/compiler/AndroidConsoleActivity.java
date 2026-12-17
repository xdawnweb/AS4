package org.xdawn.as4.compiler;

import android.app.Activity;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AndroidConsoleActivity extends Activity {
  private final ExecutorService worker=Executors.newSingleThreadExecutor();
  private TextView output;
  private EditText command;
  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(16,16,16,16);
    TextView title=new TextView(this); title.setText("Xdawn AS4 Compiler Console"); title.setTextSize(20); root.addView(title);
    Button ide=new Button(this); ide.setText("Open offline IDE"); ide.setOnClickListener(v->startActivity(new android.content.Intent(this,AS4IdeActivity.class))); root.addView(ide);
    ScrollView scroll=new ScrollView(this); output=new TextView(this); output.setTextIsSelectable(true); output.setText("AS4 console ready.\n"); scroll.addView(output);
    root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
    command=new EditText(this); command.setSingleLine(true); command.setHint("Compiler command"); root.addView(command);
    Button run=new Button(this); run.setText("Run command"); run.setOnClickListener(v->execute()); root.addView(run);
    setContentView(root);
  }
  private void execute() {
    String line=command.getText().toString().trim(); if(line.isEmpty()) return; command.setText(""); output.append("\n$ "+line+"\n");
    worker.execute(()->{
      ByteArrayOutputStream stdout=new ByteArrayOutputStream(), stderr=new ByteArrayOutputStream(); int code;
      try(PrintStream out=new PrintStream(stdout,true,StandardCharsets.UTF_8); PrintStream err=new PrintStream(stderr,true,StandardCharsets.UTF_8)) {
        code=Main.run(split(line),out,err);
      } catch(Exception e) { code=1; stderr.writeBytes(e.toString().getBytes(StandardCharsets.UTF_8)); }
      final int exit=code; final String text=stdout.toString(StandardCharsets.UTF_8)+stderr.toString(StandardCharsets.UTF_8)+"\n[exit "+exit+"]\n";
      runOnUiThread(()->output.append(text));
    });
  }
  private static String[] split(String s) {
    List<String> out=new ArrayList<>(); StringBuilder b=new StringBuilder(); char quote=0; boolean escape=false;
    for(int i=0;i<s.length();i++){ char c=s.charAt(i);
      if(escape){b.append(c);escape=false;}
      else if(c=='\\'&&quote!=0) escape=true;
      else if((c=='"'||c=='\'')&&(quote==0||quote==c)) quote=quote==0?c:0;
      else if(Character.isWhitespace(c)&&quote==0){if(b.length()>0){out.add(b.toString());b.setLength(0);}}
      else b.append(c);
    }
    if(quote!=0) throw new IllegalArgumentException("Unclosed quote");
    if(b.length()>0) out.add(b.toString());
    return out.toArray(new String[0]);
  }
  @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
