package package_manager.model;

public class ModularJarConfig {
    private String jarPath = "";
    private String modulePath = "";
    private String multiRelease = "";

    public String getJarPath() { return jarPath; }
    public void setJarPath(String jarPath) { this.jarPath = jarPath; }
    public String getModulePath() { return modulePath; }
    public void setModulePath(String modulePath) { this.modulePath = modulePath; }
    public String getMultiRelease() { return multiRelease; }
    public void setMultiRelease(String multiRelease) { this.multiRelease = multiRelease; }
}
