class AS4LauncherMetadata {
  static function main():Void {
    Sys.println(haxe.Json.stringify({
      applicationId: "xyz.xdawnweb.actionscript4",
      launcher: "Java + Haxe",
      ideHost: "Flutter WebView",
      frontend: "TypeScript + Next.js",
      entryAsset: "assets/ide/index.html",
      offline: true,
      networkRequired: false
    }));
  }
}
