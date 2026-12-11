package org.xdawn.as4.lsp;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.eclipse.lsp4j.DidChangeTextDocumentParams;
import org.eclipse.lsp4j.DidCloseTextDocumentParams;
import org.eclipse.lsp4j.DidOpenTextDocumentParams;
import org.eclipse.lsp4j.DidSaveTextDocumentParams;
import org.eclipse.lsp4j.PublishDiagnosticsParams;
import org.eclipse.lsp4j.services.LanguageClient;
import org.eclipse.lsp4j.services.TextDocumentService;
import org.xdawn.as4.compiler.As4Diagnostic;
import org.xdawn.as4.compiler.As4LanguageService;

final class As4TextDocumentService implements TextDocumentService {
    private final As4LanguageService languageService = new As4LanguageService();
    private final Map<String, String> documents = new ConcurrentHashMap<>();
    private volatile LanguageClient client;

    void connect(LanguageClient languageClient) {
        client = languageClient;
    }

    @Override
    public void didOpen(DidOpenTextDocumentParams params) {
        String uri = params.getTextDocument().getUri();
        String text = params.getTextDocument().getText();
        documents.put(uri, text);
        publish(uri, text);
    }

    @Override
    public void didChange(DidChangeTextDocumentParams params) {
        String uri = params.getTextDocument().getUri();
        if (params.getContentChanges().isEmpty()) {
            return;
        }
        String text = params.getContentChanges().getLast().getText();
        documents.put(uri, text);
        publish(uri, text);
    }

    @Override
    public void didClose(DidCloseTextDocumentParams params) {
        String uri = params.getTextDocument().getUri();
        documents.remove(uri);
        client.publishDiagnostics(new PublishDiagnosticsParams(uri, List.of()));
    }

    @Override
    public void didSave(DidSaveTextDocumentParams params) {
        String uri = params.getTextDocument().getUri();
        String text = params.getText() == null ? documents.get(uri) : params.getText();
        if (text != null) {
            documents.put(uri, text);
            publish(uri, text);
        }
    }

    private void publish(String uri, String text) {
        List<As4Diagnostic> diagnostics = languageService.validate(text);
        client.publishDiagnostics(new PublishDiagnosticsParams(uri,
                DiagnosticMapper.toLspDiagnostics(text, diagnostics)));
    }
}
