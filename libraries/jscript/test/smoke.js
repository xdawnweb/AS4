function assert(condition, message) {
    if (!condition) {
        throw new Error("Assertion failed: " + message);
    }
}

var fso = new ActiveXObject("Scripting.FileSystemObject");
var source = fso.OpenTextFile("src\\as4-windows-build-environment.js", 1);
eval(source.ReadAll());
source.Close();

assert(AS4WindowsBuildEnvironment.readVariable("PATH").length > 0, "reads PATH");
assert(AS4WindowsBuildEnvironment.locateExecutable("cscript.exe").length > 0, "locates cscript");
assert(AS4WindowsBuildEnvironment.readAs4Settings().hasOwnProperty("haxeBin"), "returns AS4 host settings");

var rejected = false;
try {
    AS4WindowsBuildEnvironment.locateExecutable("cmd.exe & whoami");
} catch (error) {
    rejected = true;
}
assert(rejected, "rejects shell syntax");
WScript.Echo("JScript Windows build-environment tests passed.");
