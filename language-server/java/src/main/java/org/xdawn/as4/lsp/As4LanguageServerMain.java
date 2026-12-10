package org.xdawn.as4.lsp;

import org.eclipse.lsp4j.launch.LSPLauncher;
import org.eclipse.lsp4j.services.LanguageClient;

public final class As4LanguageServerMain {
    private As4LanguageServerMain() {
    }

    public static void main(String[] args) throws Exception {
        As4LanguageServer server = new As4LanguageServer();
        var launcher = LSPLauncher.createServerLauncher(server, System.in, System.out);
        server.connect(launcher.getRemoteProxy());
        launcher.startListening().get();
    }
}
