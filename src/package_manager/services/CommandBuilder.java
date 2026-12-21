package package_manager.services;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import package_manager.model.JLinkConfig;
import package_manager.model.JPackageConfig;

public class CommandBuilder {

	private static final Set<String> VALUE_FLAGS = Set.of(
	        "--type", "--input", "--dest", "--name", "--main-jar", "--main-class",
	        "--module", "--module-path", "--add-modules", "--icon", "--java-options",
	        "--launcher", "--output"
	);

	public List<String> buildJPackage(Path jpackageExe, JPackageConfig cfg) {
	    List<String> args = new ArrayList<>();
	    args.add(jpackageExe != null ? jpackageExe.toString() : "jpackage");

	    if (cfg.isVerbose()) args.add("--verbose");
	    addFlag(args, "--type", cfg.getType());
	    addFlag(args, "--dest", cfg.getOutputDir());
	    addFlag(args, "--name", cfg.getAppName());

	    if (cfg.isModularMode()) {
	        addFlag(args, "--module-path", cfg.getModulePath());
	        addFlag(args, "--module", cfg.getMainModule());
	    } else {
	        addFlag(args, "--input", cfg.getInputDir());
	        addFlag(args, "--main-jar", cfg.getMainJar());
	        addFlag(args, "--main-class", cfg.getMainClass());
	        addFlag(args, "--module-path", cfg.getModulePath());
	    }

	    String modules = cfg.getAddModules();
	    if (isNotBlank(modules)) {
	        String cleaned = modules.replaceAll("(?i)\\.jmod\\b", "").replaceAll("\\s*,\\s*", ",");
	        addFlag(args, "--add-modules", cleaned);
	    }
	    addFlag(args, "--icon", cfg.getIcon());
	    addFlag(args, "--java-options", cfg.getJavaOptions());

	    if (JdkService.IS_WINDOWS) {
	        if (cfg.isWinConsole()) args.add("--win-console");
	        if (cfg.isWinShortcut()) args.add("--win-shortcut");
	        if (cfg.isWinMenu()) args.add("--win-menu");
	        if (cfg.isWinDirChooser()) args.add("--win-dir-chooser");
	    }
	    return args;
	}
    public List<String> buildJLink(Path jlinkExe, Path jdkJmods, JLinkConfig cfg) {
        List<String> args = new ArrayList<>();
        args.add(jlinkExe != null ? jlinkExe.toString() : "jlink");
        args.add("--verbose");

        List<String> modPaths = new ArrayList<>();
        if (jdkJmods != null) modPaths.add(jdkJmods.toString());
        if (isNotBlank(cfg.getJmodsPath())) modPaths.add(cfg.getJmodsPath().trim());
        if (isNotBlank(cfg.getOtherModulesDir())) modPaths.add(cfg.getOtherModulesDir().trim());
        if (!modPaths.isEmpty()) {
            args.add("--module-path");
            args.add(String.join(File.pathSeparator, modPaths));
        }

        Set<String> modulesToAdd = new LinkedHashSet<>();
        splitCommaInto(cfg.getMainModule(), modulesToAdd);
        splitCommaInto(cfg.getExtraModules(), modulesToAdd);
        if (!modulesToAdd.isEmpty()) {
            args.add("--add-modules");
            args.add(String.join(",", modulesToAdd));
        }

        if (isNotBlank(cfg.getLauncherName()) && isNotBlank(cfg.getMainModule()) && isNotBlank(cfg.getMainClass())) {
            String mainMod = cfg.getMainModule().split(",")[0].trim();
            args.add("--launcher");
            args.add(cfg.getLauncherName().trim() + "=" + mainMod + "/" + cfg.getMainClass().trim());
        }

        addFlag(args, "--output", cfg.getOutputDir());
        if (cfg.isStripDebug()) args.add("--strip-debug");
        if (isNotBlank(cfg.getCompress())) args.add("--compress=" + cfg.getCompress().trim());
        if (cfg.isNoHeaderFiles()) args.add("--no-header-files");
        if (cfg.isNoManPages()) args.add("--no-man-pages");
        return args;
    }

    public String formatForDisplay(List<String> args) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < args.size(); i++) {
            String token = quoteIfNeeded(args.get(i));
            if (i == 0) {
                sb.append(token).append("\n");
            } else if (VALUE_FLAGS.contains(args.get(i)) && i + 1 < args.size()) {
                sb.append("  ").append(token).append(" ").append(quoteIfNeeded(args.get(++i))).append("\n");
            } else {
                sb.append("  ").append(token).append("\n");
            }
        }
        return sb.toString();
    }

    public List<String> parseCommandLine(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return tokens;
        }
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && inQuotes && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                current.append('"');
                i++;
            } else if (c == '"') {
                inQuotes = !inQuotes;
            } else if (Character.isWhitespace(c) && !inQuotes) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }
        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    private void splitCommaInto(String value, Set<String> target) {
        if (!isNotBlank(value)) return;
        for (String item : value.split(",")) {
            if (isNotBlank(item)) target.add(item.trim());
        }
    }

    private void addFlag(List<String> args, String flag, String value) {
        if (isNotBlank(value)) {
            args.add(flag);
            args.add(value.trim());
        }
    }

    private String quoteIfNeeded(String s) {
        if (s.contains(" ") || s.contains("\t") || s.isEmpty()) {
            return "\"" + s.replace("\"", "\\\"") + "\"";
        }
        return s;
    }

    private boolean isNotBlank(String s) {
        return s != null && !s.isBlank();
    }
}
