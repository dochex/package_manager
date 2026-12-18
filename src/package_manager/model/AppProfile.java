package package_manager.model;

public class AppProfile {
    private int activeTab;
    private String jdkHome = "";
    private JPackageConfig jpackageConfig = new JPackageConfig();
    private JLinkConfig jlinkConfig = new JLinkConfig();
    private ModularJarConfig modularJarConfig = new ModularJarConfig();

    public int getActiveTab() { return activeTab; }
    public void setActiveTab(int activeTab) { this.activeTab = activeTab; }
    public String getJdkHome() { return jdkHome; }
    public void setJdkHome(String jdkHome) { this.jdkHome = jdkHome; }
    public JPackageConfig getJpackageConfig() { return jpackageConfig; }
    public void setJpackageConfig(JPackageConfig jpackageConfig) { this.jpackageConfig = jpackageConfig; }
    public JLinkConfig getJlinkConfig() { return jlinkConfig; }
    public void setJlinkConfig(JLinkConfig jlinkConfig) { this.jlinkConfig = jlinkConfig; }
    public ModularJarConfig getModularJarConfig() { return modularJarConfig; }
    public void setModularJarConfig(ModularJarConfig modularJarConfig) { this.modularJarConfig = modularJarConfig; }
}
