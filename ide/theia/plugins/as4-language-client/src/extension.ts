import { execFile } from 'node:child_process';
import { writeFile } from 'node:fs/promises';
import * as path from 'node:path';
import * as vscode from 'vscode';
import { LanguageClient, ServerOptions } from 'vscode-languageclient/node';

export function activate(context: vscode.ExtensionContext): void {
    const output = vscode.window.createOutputChannel('Xdawn AS4');
    context.subscriptions.push(output);

    const serverPath = context.asAbsolutePath('server/as4-language-server.jar');
    const serverOptions: ServerOptions = {
        command: 'java',
        args: ['-jar', serverPath]
    };
    const client = new LanguageClient(
        'as4LanguageServer',
        'Xdawn AS4 Language Server',
        serverOptions,
        {
            documentSelector: [{ language: 'as4', scheme: 'file' }]
        }
    );
    context.subscriptions.push(client);
    void client.start().catch(async error => {
        output.appendLine(`Unable to start the AS4 language server: ${String(error)}`);
        output.show(true);
        await vscode.window.showErrorMessage(`Unable to start the AS4 language server: ${String(error)}`);
    });

    context.subscriptions.push(
        vscode.commands.registerCommand('as4.checkFile', () =>
            runCompilerCommand(context, output, 'check')),
        vscode.commands.registerCommand('as4.runFile', () =>
            runCompilerCommand(context, output, 'run')),
        vscode.commands.registerCommand('as4.openGeometryWorkbench', () =>
            openGeometryWorkbench(context, output)),
        vscode.commands.registerCommand('as4.packageFxpl', () =>
            packageFxpl(context, output)),
        vscode.commands.registerCommand('as4.packageSwc', () =>
            packageSwc(context, output)),
        vscode.commands.registerCommand('as4.compileSwf', () =>
            compileSwf(context, output)),
        vscode.commands.registerCommand('as4.packageSwz', () =>
            packageSwz(context, output)),
        vscode.commands.registerCommand('as4.packageAir', () =>
            packageAir(context, output)),
        vscode.commands.registerCommand('as4.inspectWorkspace', () =>
            inspectWorkspace(context, output)),
        vscode.commands.registerCommand('as4.createSecurityPolicy', () =>
            createSecurityPolicy(context, output)),
        vscode.commands.registerCommand('as4.generateSecurityKeys', () =>
            generateSecurityKeys(context, output)),
        vscode.commands.registerCommand('as4.compileSecurityPolicy', () =>
            compileSecurityPolicy(context, output)),
        vscode.commands.registerCommand('as4.addSecurityPolicyLayer', () =>
            addSecurityPolicyLayer(context, output)),
        vscode.commands.registerCommand('as4.verifySecurityPolicy', () =>
            verifySecurityPolicy(context, output))
    );
}

async function createSecurityPolicy(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel
): Promise<void> {
    const format = await vscode.window.showQuickPick([
        { label: 'XSP', description: 'Xdawn Security Policy', value: 'xsp' },
        { label: 'XSPX', description: 'Advanced Xdawn Security Policy', value: 'xspx' }
    ], { title: 'Choose a security policy source format' });
    if (!format) {
        return;
    }
    const level = await vscode.window.showQuickPick([
        { label: 'Basic', description: '256 MiB artifacts; external network allowed', value: 'basic' },
        { label: 'Elevated', description: 'Signed artifacts; 64 MiB limit; external network denied', value: 'elevated' },
        { label: 'Strict', description: 'Signed artifacts; 16 MiB limit; external network denied', value: 'strict' }
    ], { title: 'Choose the security level' });
    if (!level) {
        return;
    }
    const id = await vscode.window.showInputBox({
        prompt: 'Security policy ID',
        placeHolder: 'org.example.production',
        validateInput: value => /^[A-Za-z][A-Za-z0-9._-]{0,79}$/.test(value)
            ? undefined
            : 'Use 1-80 letters, digits, dots, underscores or hyphens; start with a letter.'
    });
    if (id === undefined) {
        return;
    }
    const description = await vscode.window.showInputBox({
        prompt: 'Policy description',
        validateInput: value => value.trim().length > 0 && value.length <= 256
            ? undefined
            : 'Enter a description of 1-256 characters.'
    });
    if (description === undefined) {
        return;
    }
    const extension = format.value;
    const destination = await vscode.window.showSaveDialog({
        filters: { 'Xdawn Security Policy': [extension] }
    });
    if (!destination) {
        return;
    }
    if (path.extname(destination.fsPath).toLowerCase() !== `.${extension}`) {
        await vscode.window.showErrorMessage(`Security policy source must use the .${extension} extension.`);
        return;
    }

    try {
        const toolPath = context.asAbsolutePath('server/fsharp-workspace/As4.Workspace.dll');
        const template = await runFsharpTemplate(toolPath, extension, level.value, id, description);
        await writeFile(destination.fsPath, template, { encoding: 'utf8', flag: 'wx' });
        const document = await vscode.workspace.openTextDocument(destination);
        await vscode.window.showTextDocument(document);
        await vscode.window.showInformationMessage(
            `${format.label} draft created in the IDE. Compile it to a signed XSPB bundle before use.`
        );
    } catch (error) {
        const message = error instanceof Error ? error.message : String(error);
        output.appendLine(`F# policy template creation failed: ${message}`);
        output.show(true);
        await vscode.window.showErrorMessage(`Could not create the policy source: ${message}`);
    }
}

async function generateSecurityKeys(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel
): Promise<void> {
    const privateKey = path.join(context.globalStorageUri.fsPath, 'security-policy-private.pem');
    const publicKey = path.join(context.globalStorageUri.fsPath, 'security-policy-public.pem');
    const succeeded = await runPackagingCommand(context, output, 'policy', [
        'keygen', privateKey, publicKey
    ]);
    if (!succeeded) {
        return;
    }
    const trustKey = await vscode.window.showWarningMessage(
        'Trust the newly generated public key for XSPB policy verification in this IDE?',
        { modal: true },
        'Trust Public Key'
    );
    if (trustKey !== 'Trust Public Key') {
        await vscode.window.showInformationMessage(
            'Signing keys were generated but the public key was not added to trusted IDE settings.'
        );
        return;
    }
    const configuration = vscode.workspace.getConfiguration('as4');
    try {
        await configuration.update('securityPrivateKeyPath', privateKey, vscode.ConfigurationTarget.Global);
        await configuration.update('securityTrustedPublicKeyPath', publicKey, vscode.ConfigurationTarget.Global);
    } catch (error) {
        const message = error instanceof Error ? error.message : String(error);
        output.appendLine(`Could not save policy key configuration: ${message}`);
        output.show(true);
        await vscode.window.showErrorMessage(`Keys were generated but not configured: ${message}`);
        return;
    }
    await vscode.window.showInformationMessage(
        'Policy signing keys created and the public key trusted for this user. Keep the private key secure.'
    );
}

async function compileSecurityPolicy(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel
): Promise<void> {
    const sources = await vscode.window.showOpenDialog({
        canSelectFiles: true,
        canSelectFolders: false,
        canSelectMany: true,
        openLabel: 'Select policy layers',
        filters: { 'Xdawn Policy Sources': ['xsp', 'xspx'] }
    });
    if (!sources?.length) {
        return;
    }
    const signingKeys = getPolicySigningKeys();
    if (!signingKeys) {
        await vscode.window.showErrorMessage('Generate policy signing keys before compiling a policy.');
        return;
    }
    const destination = await vscode.window.showSaveDialog({
        filters: { 'Signed Xdawn Policy Binary': ['xspb'] }
    });
    if (!destination) {
        return;
    }
    if (path.extname(destination.fsPath).toLowerCase() !== '.xspb') {
        await vscode.window.showErrorMessage('Compiled security policies must use the .xspb extension.');
        return;
    }
    await runPackagingCommand(context, output, 'policy', [
        'compile', destination.fsPath, signingKeys.privateKey, signingKeys.publicKey,
        ...sources.map(source => source.fsPath)
    ]);
}

async function addSecurityPolicyLayer(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel
): Promise<void> {
    const currentBundle = await chooseFile('Select the existing signed XSPB policy bundle');
    if (!currentBundle) {
        return;
    }
    const addedLayer = await chooseFile('Select the new XSP or XSPX policy layer');
    if (!addedLayer) {
        return;
    }
    const signingKeys = getPolicySigningKeys();
    if (!signingKeys) {
        await vscode.window.showErrorMessage('Generate policy signing keys before adding a policy layer.');
        return;
    }
    const destination = await vscode.window.showSaveDialog({
        filters: { 'Signed Xdawn Policy Binary': ['xspb'] }
    });
    if (!destination) {
        return;
    }
    if (path.extname(destination.fsPath).toLowerCase() !== '.xspb') {
        await vscode.window.showErrorMessage('Compiled security policies must use the .xspb extension.');
        return;
    }
    await runPackagingCommand(context, output, 'policy', [
        'add', currentBundle.fsPath, addedLayer.fsPath, destination.fsPath,
        signingKeys.privateKey, signingKeys.publicKey
    ]);
}

async function verifySecurityPolicy(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel
): Promise<void> {
    const bundle = await chooseFile('Select a signed XSPB policy bundle');
    if (!bundle) {
        return;
    }
    const trustedPublicKey = vscode.workspace.getConfiguration('as4')
        .get<string>('securityTrustedPublicKeyPath');
    if (!trustedPublicKey) {
        await vscode.window.showErrorMessage(
            'Configure as4.securityTrustedPublicKeyPath or generate a policy key pair in the IDE.'
        );
        return;
    }
    await runPackagingCommand(context, output, 'policy', [
        'verify', bundle.fsPath, path.resolve(trustedPublicKey)
    ]);
}

function getPolicySigningKeys(): { privateKey: string; publicKey: string } | undefined {
    const configuration = vscode.workspace.getConfiguration('as4');
    const privateKey = configuration.get<string>('securityPrivateKeyPath');
    const publicKey = configuration.get<string>('securityTrustedPublicKeyPath');
    if (!privateKey || !publicKey) {
        return undefined;
    }
    return { privateKey: path.resolve(privateKey), publicKey: path.resolve(publicKey) };
}

function runFsharpTemplate(
    toolPath: string,
    format: string,
    level: string,
    id: string,
    description: string
): Promise<string> {
    return new Promise((resolve, reject) => {
        execFile('dotnet', [toolPath, 'policy-template', format, level, id, description], {
            encoding: 'utf8',
            maxBuffer: 1024 * 1024
        }, (error, stdout, stderr) => {
            if (error) {
                reject(new Error(stderr.trim() || error.message));
                return;
            }
            resolve(stdout);
        });
    });
}

async function inspectWorkspace(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel
): Promise<void> {
    const workspaceRoot = vscode.workspace.workspaceFolders?.[0]?.uri.fsPath;
    if (!workspaceRoot) {
        await vscode.window.showErrorMessage('Open an AS4 workspace before inspecting it.');
        return;
    }

    const toolPath = context.asAbsolutePath(
        'server/fsharp-workspace/As4.Workspace.dll'
    );
    output.clear();
    output.appendLine(`$ dotnet ${toolPath} inspect ${workspaceRoot}`);
    execFile('dotnet', [toolPath, 'inspect', workspaceRoot], {
        encoding: 'utf8',
        maxBuffer: 1024 * 1024
    }, async (error, stdout, stderr) => {
        if (stdout) {
            try {
                const report = JSON.parse(stdout) as WorkspaceInspection;
                output.appendLine(JSON.stringify(report, null, 2));
            } catch (parseError) {
                const message = parseError instanceof Error ? parseError.message : String(parseError);
                output.appendLine(`F# workspace tool returned invalid JSON: ${message}`);
                output.append(stdout);
                output.show(true);
                await vscode.window.showErrorMessage('F# workspace inspection returned invalid output.');
                return;
            }
        }
        if (stderr) {
            output.append(stderr);
        }
        output.show(true);
        if (error) {
            await vscode.window.showErrorMessage(`F# workspace inspection failed: ${error.message}`);
            return;
        }
        await vscode.window.showInformationMessage(
            'AS4 workspace inspection completed (F#). See the AS4 output channel for details.'
        );
    });
}

async function packageFxpl(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel
): Promise<void> {
    const source = await chooseSourceDirectory('Select the framework source directory');
    if (!source) {
        return;
    }
    const name = await vscode.window.showInputBox({
        prompt: 'Framework package name',
        value: path.basename(source.fsPath),
        validateInput: value => /^[A-Za-z][A-Za-z0-9._-]{0,79}$/.test(value)
            ? undefined
            : 'Use 1-80 letters, digits, dots, underscores or hyphens; start with a letter.'
    });
    if (name === undefined) {
        return;
    }
    const version = await vscode.window.showInputBox({
        prompt: 'Framework package version',
        value: '0.1.0',
        validateInput: value => /^[A-Za-z0-9][A-Za-z0-9.+_-]{0,63}$/.test(value)
            ? undefined
            : 'Use 1-64 letters, digits, dots, pluses, underscores or hyphens.'
    });
    if (version === undefined) {
        return;
    }
    const destination = await vscode.window.showSaveDialog({
        defaultUri: vscode.Uri.file(path.join(path.dirname(source.fsPath), `${name}-${version}.fxpl`)),
        filters: { 'AS4 Framework Package': ['fxpl'] }
    });
    if (!destination) {
        return;
    }

    await runPackagingCommand(context, output, 'package-fxpl', [
        name, version, source.fsPath, destination.fsPath
    ]);
}

async function packageSwc(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel
): Promise<void> {
    const swf = await chooseFile('Select the compiled SWF library');
    if (!swf) {
        return;
    }
    const catalog = await chooseFile('Select the SWC catalog.xml file');
    if (!catalog) {
        return;
    }
    const source = await chooseSourceDirectory('Select the library source directory');
    if (!source) {
        return;
    }
    const destination = await vscode.window.showSaveDialog({
        defaultUri: vscode.Uri.file(path.join(path.dirname(swf.fsPath), `${path.basename(swf.fsPath, '.swf')}.swc`)),
        filters: { 'AS4 Library Package': ['swc'] }
    });
    if (!destination) {
        return;
    }

    await runPackagingCommand(context, output, 'package-swc', [
        swf.fsPath, catalog.fsPath, source.fsPath, destination.fsPath
    ]);
}

async function compileSwf(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel
): Promise<void> {
    const editor = vscode.window.activeTextEditor;
    if (!editor || editor.document.languageId !== 'as4' || editor.document.uri.scheme !== 'file') {
        await vscode.window.showErrorMessage('Open a saved AS4 file before compiling to SWF.');
        return;
    }
    if (editor.document.isDirty && !(await editor.document.save())) {
        await vscode.window.showErrorMessage('Save the AS4 file before compiling to SWF.');
        return;
    }
    const destination = await vscode.window.showSaveDialog({
        defaultUri: vscode.Uri.file(
            path.join(path.dirname(editor.document.uri.fsPath), `${path.basename(editor.document.uri.fsPath, '.as4')}.swf`)
        ),
        filters: { 'SWF Movie': ['swf'] }
    });
    if (!destination) {
        return;
    }
    await runPackagingCommand(context, output, 'compile-swf', [
        editor.document.uri.fsPath, destination.fsPath
    ]);
}

async function packageSwz(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel
): Promise<void> {
    const swf = await chooseFile('Select the SWF to include in the AS4 cache');
    if (!swf) {
        return;
    }
    const destination = await vscode.window.showSaveDialog({
        defaultUri: vscode.Uri.file(
            path.join(path.dirname(swf.fsPath), `${path.basename(swf.fsPath, '.swf')}.swz`)
        ),
        filters: { 'AS4 SWF Cache': ['swz'] }
    });
    if (!destination) {
        return;
    }
    await runPackagingCommand(context, output, 'package-swz', [
        swf.fsPath, destination.fsPath
    ]);
}

async function packageAir(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel
): Promise<void> {
    const editor = vscode.window.activeTextEditor;
    if (!editor || editor.document.languageId !== 'as4' || editor.document.uri.scheme !== 'file') {
        await vscode.window.showErrorMessage('Open an AS4 file before packaging an AIR application.');
        return;
    }
    if (editor.document.isDirty && !(await editor.document.save())) {
        await vscode.window.showErrorMessage('Save the AS4 file before packaging the AIR application.');
        return;
    }
    const certificate = await chooseFile('Select the PKCS#12 signing certificate');
    if (!certificate) {
        return;
    }
    const destination = await vscode.window.showSaveDialog({
        defaultUri: vscode.Uri.file(
            path.join(path.dirname(editor.document.uri.fsPath), `${path.basename(editor.document.uri.fsPath, '.as4')}.air`)
        ),
        filters: { 'Adobe AIR Application': ['air'] }
    });
    if (!destination) {
        return;
    }
    const password = await vscode.window.showInputBox({
        prompt: 'PKCS#12 certificate password (used for this build only)',
        password: true,
        ignoreFocusOut: true,
        validateInput: value => value.length > 0 ? undefined : 'The certificate password is required.'
    });
    if (password === undefined) {
        return;
    }
    const airSdkPath = vscode.workspace.getConfiguration('as4').get<string>('airSdkPath');
    await runPackagingCommand(context, output, 'package-air', [
        editor.document.uri.fsPath, destination.fsPath, certificate.fsPath
    ], {
        AS4_AIR_CERT_PASSWORD: password,
        ...(airSdkPath ? { AIR_SDK_HOME: path.resolve(airSdkPath) } : {})
    });
}

async function chooseSourceDirectory(prompt: string): Promise<vscode.Uri | undefined> {
    const selected = await vscode.window.showOpenDialog({
        canSelectFiles: false,
        canSelectFolders: true,
        canSelectMany: false,
        openLabel: 'Select source directory',
        title: prompt
    });
    return selected?.[0];
}

async function chooseFile(prompt: string): Promise<vscode.Uri | undefined> {
    const selected = await vscode.window.showOpenDialog({
        canSelectFiles: true,
        canSelectFolders: false,
        canSelectMany: false,
        openLabel: 'Select file',
        title: prompt
    });
    return selected?.[0];
}

async function runPackagingCommand(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel,
    command: 'package-fxpl' | 'package-swc' | 'compile-swf' | 'package-swz' | 'package-air' | 'policy',
    args: string[],
    extraEnvironment: NodeJS.ProcessEnv = {}
): Promise<boolean> {
    const compilerPath = context.asAbsolutePath('server/as4-compiler.jar');
    const workspaceRoot = vscode.workspace.workspaceFolders?.[0]?.uri.fsPath;
    const configuredHaxeSourcePath = vscode.workspace.getConfiguration('as4')
        .get<string>('haxeSourcePath');
    const haxeSourcePath = configuredHaxeSourcePath ||
        (workspaceRoot ? path.join(workspaceRoot, 'modules', 'haxe', 'src') : undefined);
    if (command === 'package-swz' && !haxeSourcePath) {
        await vscode.window.showErrorMessage(
            'Open the AS4 repository as a workspace or configure as4.haxeSourcePath.'
        );
        return false;
    }
    output.clear();
    output.appendLine(`$ java -jar ${compilerPath} ${command} ${args.join(' ')}`);
    const environment: NodeJS.ProcessEnv = {
        ...process.env,
        ...extraEnvironment
    };
    if (haxeSourcePath) {
        environment.AS4_HAXE_SOURCE_PATH = path.resolve(haxeSourcePath);
    }
    return new Promise(resolve => {
        execFile('java', ['-jar', compilerPath, command, ...args], {
            encoding: 'utf8',
            maxBuffer: 1024 * 1024,
            env: environment
        }, async (error, stdout, stderr) => {
            if (stdout) {
                output.append(stdout);
            }
            if (stderr) {
                output.append(stderr);
            }
            output.show(true);
            if (error) {
                await vscode.window.showErrorMessage(`AS4 ${command} failed: ${error.message}`);
                resolve(false);
            } else {
                await vscode.window.showInformationMessage(`AS4 ${command} completed.`);
                resolve(true);
            }
        });
    });
}

async function openGeometryWorkbench(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel
): Promise<void> {
    const panel = vscode.window.createWebviewPanel(
        'as4GeometryWorkbench',
        'AS4 Geometry Workbench',
        vscode.ViewColumn.Beside,
        {
            enableScripts: true,
            localResourceRoots: [vscode.Uri.joinPath(context.extensionUri, 'media')]
        }
    );
    const scriptUri = panel.webview.asWebviewUri(
        vscode.Uri.joinPath(context.extensionUri, 'media', 'geometry-workbench.js')
    );
    const nonce = createNonce();
    panel.webview.html = `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'nonce-${nonce}'; style-src 'unsafe-inline'; img-src data: ${panel.webview.cspSource};">
  <title>AS4 Geometry Workbench</title>
</head>
<body>
  <script nonce="${nonce}" src="${scriptUri}"></script>
</body>
</html>`;

    panel.webview.onDidReceiveMessage(async (message: GeometryWorkbenchMessage) => {
        if (message.type !== 'analyze-mesh' && message.type !== 'convert-mesh') {
            return;
        }
        const isConversion = message.type === 'convert-mesh';
        try {
            if (!isMeshPayload(message)) {
                throw new Error('The Haxe workbench sent invalid mesh data.');
            }
            const serviceUrl = getJuliaServiceUrl();
            const format = message.format;
            if (isConversion && format !== 'stl') {
                throw new Error('The Haxe workbench requested an unsupported conversion format.');
            }
            if (isConversion && message.faces.length > 10_000) {
                throw new Error('STL conversion is limited to 10,000 triangles per request.');
            }
            const response = await fetch(
                `${serviceUrl}/v1/mesh/${isConversion ? 'convert' : 'analyze'}`,
                {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        ...(isConversion ? { format } : {}),
                        vertices: message.vertices,
                        faces: message.faces
                    }),
                    signal: AbortSignal.timeout(10_000)
                }
            );
            const payload = await response.json() as JuliaMeshResponse | JuliaMeshConversionResponse;
            if (!response.ok) {
                throw new Error(payload.error ?? `Julia service returned HTTP ${response.status}`);
            }
            if (isConversion) {
                if (!('content' in payload) ||
                    typeof payload.content !== 'string' ||
                    payload.format !== format) {
                    throw new Error('Julia service returned an invalid conversion response.');
                }
                await panel.webview.postMessage({
                    type: 'conversion-result',
                    content: payload.content
                });
                return;
            }
            if (!('result' in payload)) {
                throw new Error('Julia service returned an invalid analysis response.');
            }
            const analysisPayload = payload;
            const result = analysisPayload.result;
            await panel.webview.postMessage({
                type: 'analysis-result',
                text: `Julia ${analysisPayload.backend}: ${result.triangleCount} triangles, area ${result.surfaceArea} (saved run ${analysisPayload.runId}).`
            });
        } catch (error) {
            const message = error instanceof Error ? error.message : String(error);
            output.appendLine(`Julia mesh ${isConversion ? 'conversion' : 'analysis'} failed: ${message}`);
            if (isConversion) {
                await panel.webview.postMessage({
                    type: 'conversion-result',
                    content: `Conversion failed: ${message}. Start modules/julia/bin/as4-julia-service.jl and retry.`
                });
            } else {
                await panel.webview.postMessage({
                    type: 'analysis-result',
                    text: `Analysis failed: ${message}. Start modules/julia/bin/as4-julia-service.jl and retry.`
                });
            }
        }
    }, undefined, context.subscriptions);
}

function isMeshPayload(
    message: GeometryWorkbenchMessage
): message is GeometryWorkbenchMessage & { vertices: number[][]; faces: number[][] } {
    const { vertices, faces } = message;
    return Array.isArray(vertices) &&
        Array.isArray(faces) &&
        vertices.length > 0 &&
        vertices.length <= 100_000 &&
        faces.length <= 100_000 &&
        vertices.every(vertex =>
            Array.isArray(vertex) &&
            vertex.length === 3 &&
            vertex.every(value => Number.isFinite(value))) &&
        faces.every(face =>
            Array.isArray(face) &&
            face.length === 3 &&
            face.every(index => Number.isSafeInteger(index) && index >= 1 && index <= vertices.length));
}

interface GeometryWorkbenchMessage {
    type?: 'analyze-mesh' | 'convert-mesh';
    format?: string;
    vertices?: number[][];
    faces?: number[][];
}

interface JuliaMeshResponse {
    backend: string;
    runId: number;
    result: {
        triangleCount: number;
        surfaceArea: number;
    };
    error?: string;
}

interface JuliaMeshConversionResponse {
    format: string;
    content: string;
    error?: string;
}

interface WorkspaceInspection {
    workspaceRoot: string;
    as4SourceFiles: number;
    libraryPackages: number;
    frameworkPackages: number;
    hasTheiaIde: boolean;
}

function getJuliaServiceUrl(): string {
    const configured = vscode.workspace.getConfiguration('as4')
        .get<string>('juliaServiceUrl', 'http://127.0.0.1:8765');
    const url = new URL(configured);
    if (url.protocol !== 'http:' ||
        !['127.0.0.1', 'localhost', '[::1]'].includes(url.hostname)) {
        throw new Error('The Julia analysis service must use HTTP on loopback.');
    }
    return url.toString().replace(/\/+$/, '');
}

function createNonce(): string {
    const alphabet = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789';
    let value = '';
    for (let index = 0; index < 32; index++) {
        value += alphabet.charAt(Math.floor(Math.random() * alphabet.length));
    }
    return value;
}

async function runCompilerCommand(
    context: vscode.ExtensionContext,
    output: vscode.OutputChannel,
    command: 'check' | 'run'
): Promise<void> {
    const editor = vscode.window.activeTextEditor;
    if (!editor || editor.document.languageId !== 'as4' || editor.document.uri.scheme !== 'file') {
        await vscode.window.showErrorMessage('Open a saved AS4 file before running this command.');
        return;
    }

    if (editor.document.isDirty && !(await editor.document.save())) {
        await vscode.window.showErrorMessage('Save the AS4 file before running the compiler.');
        return;
    }

    const compilerPath = context.asAbsolutePath('server/as4-compiler.jar');
    const filePath = editor.document.uri.fsPath;
    output.clear();
    output.appendLine(`$ java -jar ${compilerPath} ${command} ${filePath}`);

    execFile('java', ['-jar', compilerPath, command, filePath], {
        encoding: 'utf8',
        maxBuffer: 1024 * 1024
    }, async (error, stdout, stderr) => {
        if (stdout) {
            output.append(stdout);
        }
        if (stderr) {
            output.append(stderr);
        }
        output.show(true);
        if (error) {
            await vscode.window.showErrorMessage(`AS4 ${command} failed: ${error.message}`);
        }
    });
}
