package org.xdawn.as4.compiler;

import android.content.Context;
import android.os.Build;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class ObbIdeAssets {
  private static final String OBB_NAME = "main.1.xyz.xdawnweb.actionscript4.obb";
  private static final long MAX_UNCOMPRESSED = 160L * 1024L * 1024L;
  private ObbIdeAssets() {}

  static File ensureExtracted(Context context) throws IOException {
    File expansion = new File(context.getObbDir(), OBB_NAME);
    if (!expansion.isFile()) {
      throw new IOException("Missing " + OBB_NAME + " in " + context.getObbDir());
    }
    File target = new File(context.getFilesDir(), "offline-ide");
    File marker = new File(target, ".obb-version-1");
    File index = new File(target, "index.html");
    if (marker.isFile() && index.isFile()) return target;
    deleteTree(target);
    if (!target.mkdirs() && !target.isDirectory()) throw new IOException("Cannot create IDE directory");
    long total = 0;
    try (ZipInputStream zip = new ZipInputStream(new FileInputStream(expansion))) {
      ZipEntry entry;
      byte[] buffer = new byte[16 * 1024];
      while ((entry = zip.getNextEntry()) != null) {
        String name = entry.getName().replace('\\', '/');
        if (name.startsWith("/") || name.contains("../") || name.equals("..") || name.contains(":")) {
          throw new IOException("Unsafe OBB entry: " + name);
        }
        File output = new File(target, name);
        String root = target.getCanonicalPath() + File.separator;
        if (!output.getCanonicalPath().startsWith(root)) throw new IOException("OBB path escaped IDE directory");
        if (entry.isDirectory()) {
          if (!output.mkdirs() && !output.isDirectory()) throw new IOException("Cannot create " + name);
        } else {
          File parent = output.getParentFile();
          if (parent != null && !parent.mkdirs() && !parent.isDirectory()) throw new IOException("Cannot create parent");
          try (FileOutputStream stream = new FileOutputStream(output)) {
            int read;
            while ((read = zip.read(buffer)) != -1) {
              total += read;
              if (total > MAX_UNCOMPRESSED) throw new IOException("IDE OBB exceeds extraction limit");
              stream.write(buffer, 0, read);
            }
          }
        }
        zip.closeEntry();
      }
    }
    if (!index.isFile()) throw new IOException("OBB does not contain index.html");
    if (!marker.createNewFile()) throw new IOException("Cannot write IDE extraction marker");
    return target;
  }

  private static void deleteTree(File file) throws IOException {
    if (!file.exists()) return;
    if (file.isDirectory()) {
      File[] children=file.listFiles();
      if (children != null) for (File child:children) deleteTree(child);
    }
    if (!file.delete()) throw new IOException("Cannot remove stale IDE file: " + file);
  }
}
