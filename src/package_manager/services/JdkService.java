package package_manager.services;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

public class JdkService {

    private static final String OS_NAME = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    public static final boolean IS_WINDOWS = OS_NAME.contains("win");
    public static final boolean IS_MAC = OS_NAME.contains("mac");

    public String detectDefaultJdk() {
        String envJavaHome = System.getenv("JAVA_HOME");
        if (isNotBlank(envJavaHome) && Files.isDirectory(Paths.get(envJavaHome))) {
            return envJavaHome;
        }
        String sysJavaHome = System.getProperty("java.home");
        return isNotBlank(sysJavaHome) ? sysJavaHome : "";
    }

    public Path resolveTool(String jdkHome, String toolName) {
        if (!isNotBlank(jdkHome)) {
            return null;
        }
        String exeName = IS_WINDOWS ? toolName + ".exe" : toolName;
        return Paths.get(jdkHome.trim(), "bin", exeName);
    }

    public Path resolveJmods(String jdkHome) {
        if (!isNotBlank(jdkHome)) {
            return null;
        }
        Path jmods = Paths.get(jdkHome.trim(), "jmods");
        return Files.isDirectory(jmods) ? jmods : null;
    }

    public boolean isValidJdk(String jdkHome) {
        Path jpackage = resolveTool(jdkHome, "jpackage");
        return jpackage != null && Files.isExecutable(jpackage);
    }

    public int detectMajorVersion(String jdkHome) {
        if (!isNotBlank(jdkHome)) {
            return -1;
        }
        Path releaseFile = Paths.get(jdkHome.trim(), "release");
        if (!Files.isRegularFile(releaseFile)) {
            return -1;
        }
        try {
            for (String line : Files.readAllLines(releaseFile, StandardCharsets.UTF_8)) {
                if (line.startsWith("JAVA_VERSION=")) {
                    String ver = line.substring("JAVA_VERSION=".length()).replace("\"", "").trim();
                    int major = Integer.parseInt(ver.split("\\.")[0]);
                    return major == 1 ? 8 : major;
                }
            }
        } catch (Exception ignored) {
        }
        return -1;
    }

    private boolean isNotBlank(String s) {
        return s != null && !s.isBlank();
    }
}
