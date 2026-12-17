package org.xdawn.as4.compiler;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class LicenseGateActivity extends Activity {
  private static final String PREFS = "as4_license";
  private static final String ACCEPTED = "apache_2_0_accepted";
  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
    if (prefs.getBoolean(ACCEPTED, false)) { enterCompiler(); return; }
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(24,24,24,24);
    TextView title = new TextView(this);
    title.setText("Xdawn ActionScript 4 — Apache License 2.0");
    title.setTextSize(20);
    root.addView(title);
    TextView body = new TextView(this);
    body.setText(readLicense());
    ScrollView scroll = new ScrollView(this);
    scroll.addView(body);
    root.addView(scroll, new LinearLayout.LayoutParams(-1,0,1f));
    Button accept = new Button(this);
    accept.setText("Accept");
    accept.setOnClickListener(v -> { prefs.edit().putBoolean(ACCEPTED,true).apply(); enterCompiler(); });
    root.addView(accept);
    Button decline = new Button(this);
    decline.setText("Decline and exit");
    decline.setOnClickListener(v -> finish());
    root.addView(decline);
    setContentView(root);
  }
  private String readLicense() {
    try (InputStream in=getAssets().open("LICENSE.txt"); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
      in.transferTo(out); return out.toString(StandardCharsets.UTF_8);
    } catch (Exception e) { return "Apache License 2.0 text missing. Cannot continue."; }
  }
  private void enterCompiler() {
    startActivity(new Intent(this, AndroidConsoleActivity.class)); finish();
  }
}
