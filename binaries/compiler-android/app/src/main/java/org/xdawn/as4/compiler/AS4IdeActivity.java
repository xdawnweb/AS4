package org.xdawn.as4.compiler;

import android.os.Bundle;
import androidx.annotation.NonNull;
import io.flutter.embedding.android.FlutterActivity;
import io.flutter.embedding.engine.FlutterEngine;
import io.flutter.plugin.common.MethodChannel;

public final class AS4IdeActivity extends FlutterActivity {
  private static final String CHANNEL = "xyz.xdawnweb.actionscript4/obb";

  @Override public void configureFlutterEngine(@NonNull FlutterEngine engine) {
    super.configureFlutterEngine(engine);
    new MethodChannel(engine.getDartExecutor().getBinaryMessenger(), CHANNEL)
      .setMethodCallHandler((call, result) -> {
        if ("getIdePath".equals(call.method)) {
          try { result.success(ObbIdeAssets.ensureExtracted(this).getAbsolutePath()); }
          catch (Exception error) { result.error("OBB_UNAVAILABLE", error.getMessage(), null); }
        } else result.notImplemented();
      });
  }
}
