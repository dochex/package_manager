package package_manager.model;

public class JPackageConfig {
    private String type = "app-image";
    private boolean verbose = true;
    private boolean winConsole;
    private boolean winShortcut;
    private boolean winMenu;
    private boolean winDirChooser;
    private String inputDir = "";
    private String outputDir = "";
    private String appName = "";
    private String mainJar = "";
    private String mainClass = "";
    private String modulePath = "";
    private String addModules = "";
    private String icon = "";
    private String javaOptions = "";
    private boolean modularMode;
    private String mainModule = "";

    public boolean isModularMode() { return modularMode; }
    public void setModularMode(boolean modularMode) { this.modularMode = modularMode; }
    public String getMainModule() { return mainModule; }
    public void setMainModule(String mainModule) { this.mainModule = mainModule; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public boolean isVerbose() { return verbose; }
    public void setVerbose(boolean verbose) { this.verbose = verbose; }
    public boolean isWinConsole() { return winConsole; }
    public void setWinConsole(boolean winConsole) { this.winConsole = winConsole; }
    public boolean isWinShortcut() { return winShortcut; }
    public void setWinShortcut(boolean winShortcut) { this.winShortcut = winShortcut; }
    public boolean isWinMenu() { return winMenu; }
    public void setWinMenu(boolean winMenu) { this.winMenu = winMenu; }
    public boolean isWinDirChooser() { return winDirChooser; }
    public void setWinDirChooser(boolean winDirChooser) { this.winDirChooser = winDirChooser; }
    public String getInputDir() { return inputDir; }
    public void setInputDir(String inputDir) { this.inputDir = inputDir; }
    public String getOutputDir() { return outputDir; }
    public void setOutputDir(String outputDir) { this.outputDir = outputDir; }
    public String getAppName() { return appName; }
    public void setAppName(String appName) { this.appName = appName; }
    public String getMainJar() { return mainJar; }
    public void setMainJar(String mainJar) { this.mainJar = mainJar; }
    public String getMainClass() { return mainClass; }
    public void setMainClass(String mainClass) { this.mainClass = mainClass; }
    public String getModulePath() { return modulePath; }
    public void setModulePath(String modulePath) { this.modulePath = modulePath; }
    public String getAddModules() { return addModules; }
    public void setAddModules(String addModules) { this.addModules = addModules; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public String getJavaOptions() { return javaOptions; }
    public void setJavaOptions(String javaOptions) { this.javaOptions = javaOptions; }
}
