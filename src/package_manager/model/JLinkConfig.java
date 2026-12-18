package package_manager.model;

public class JLinkConfig {
    private String compress = "zip-9";
    private boolean stripDebug = true;
    private boolean noHeaderFiles = true;
    private boolean noManPages = true;
    private String jmodsPath = "";
    private String otherModulesDir = "";
    private String outputDir = "runtime";
    private boolean overwrite;
    private String launcherName = "";
    private String mainModule = "";
    private String extraModules = "";
    private String mainClass = "";

    public String getCompress() { return compress; }
    public void setCompress(String compress) { this.compress = compress; }
    public boolean isStripDebug() { return stripDebug; }
    public void setStripDebug(boolean stripDebug) { this.stripDebug = stripDebug; }
    public boolean isNoHeaderFiles() { return noHeaderFiles; }
    public void setNoHeaderFiles(boolean noHeaderFiles) { this.noHeaderFiles = noHeaderFiles; }
    public boolean isNoManPages() { return noManPages; }
    public void setNoManPages(boolean noManPages) { this.noManPages = noManPages; }
    public String getJmodsPath() { return jmodsPath; }
    public void setJmodsPath(String jmodsPath) { this.jmodsPath = jmodsPath; }
    public String getOtherModulesDir() { return otherModulesDir; }
    public void setOtherModulesDir(String otherModulesDir) { this.otherModulesDir = otherModulesDir; }
    public String getOutputDir() { return outputDir; }
    public void setOutputDir(String outputDir) { this.outputDir = outputDir; }
    public boolean isOverwrite() { return overwrite; }
    public void setOverwrite(boolean overwrite) { this.overwrite = overwrite; }
    public String getLauncherName() { return launcherName; }
    public void setLauncherName(String launcherName) { this.launcherName = launcherName; }
    public String getMainModule() { return mainModule; }
    public void setMainModule(String mainModule) { this.mainModule = mainModule; }
    public String getExtraModules() { return extraModules; }
    public void setExtraModules(String extraModules) { this.extraModules = extraModules; }
    public String getMainClass() { return mainClass; }
    public void setMainClass(String mainClass) { this.mainClass = mainClass; }
}
