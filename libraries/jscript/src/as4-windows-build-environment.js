var AS4WindowsBuildEnvironment = (function () {
    var fileSystem = new ActiveXObject("Scripting.FileSystemObject");
    var shell = new ActiveXObject("WScript.Shell");

    function trim(value) {
        return value.replace(/^\s+|\s+$/g, "");
    }

    function readVariable(name) {
        if (typeof name !== "string" || !/^[A-Za-z_][A-Za-z0-9_]*$/.test(name)) {
            throw new Error("Environment variable name is invalid.");
        }
        var value = shell.ExpandEnvironmentStrings("%" + name + "%");
        return value === "%" + name + "%" ? "" : value;
    }

    function locateExecutable(name) {
        if (typeof name !== "string" || !/^[A-Za-z0-9_.-]+$/.test(name)) {
            throw new Error("Executable name must not contain a path or shell syntax.");
        }

        var extensions = fileSystem.GetExtensionName(name) ? [""] :
            (readVariable("PATHEXT") || ".COM;.EXE;.BAT;.CMD").split(";");
        var pathEntries = (readVariable("PATH") || "").split(";");
        var index;
        var extensionIndex;
        for (index = 0; index < pathEntries.length; index += 1) {
            var directory = trim(pathEntries[index]).replace(/^"|"$/g, "");
            if (!directory) {
                continue;
            }
            for (extensionIndex = 0; extensionIndex < extensions.length; extensionIndex += 1) {
                var extension = trim(extensions[extensionIndex]);
                var candidate = fileSystem.BuildPath(directory, name + extension);
                if (fileSystem.FileExists(candidate)) {
                    return fileSystem.GetAbsolutePathName(candidate);
                }
            }
        }
        return "";
    }

    function readAs4Settings() {
        return {
            javaHome: readVariable("JAVA_HOME"),
            haxeBin: readVariable("HAXE_BIN"),
            airSdkHome: readVariable("AIR_SDK_HOME"),
            adtBin: readVariable("AS4_ADT_BIN")
        };
    }

    return {
        readVariable: readVariable,
        locateExecutable: locateExecutable,
        readAs4Settings: readAs4Settings
    };
}());
