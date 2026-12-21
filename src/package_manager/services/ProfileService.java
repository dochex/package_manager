package package_manager.services;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import package_manager.model.AppProfile;
import package_manager.model.JLinkConfig;
import package_manager.model.JPackageConfig;
import package_manager.model.ModularJarConfig;

public class ProfileService {

    public void save(Path file, AppProfile profile) throws IOException {
        Properties props = new Properties();
        props.setProperty("activeTab", String.valueOf(profile.getActiveTab()));
        props.setProperty("jdk.home", safe(profile.getJdkHome()));

        JPackageConfig jp = profile.getJpackageConfig();
        props.setProperty("jpackage.type", safe(jp.getType()));
        props.setProperty("jpackage.verbose", String.valueOf(jp.isVerbose()));
        props.setProperty("jpackage.winConsole", String.valueOf(jp.isWinConsole()));
        props.setProperty("jpackage.winShortcut", String.valueOf(jp.isWinShortcut()));
        props.setProperty("jpackage.winMenu", String.valueOf(jp.isWinMenu()));
        props.setProperty("jpackage.winDirChooser", String.valueOf(jp.isWinDirChooser()));
        props.setProperty("jpackage.inputDir", safe(jp.getInputDir()));
        props.setProperty("jpackage.outputDir", safe(jp.getOutputDir()));
        props.setProperty("jpackage.appName", safe(jp.getAppName()));
        props.setProperty("jpackage.mainJar", safe(jp.getMainJar()));
        props.setProperty("jpackage.mainClass", safe(jp.getMainClass()));
        props.setProperty("jpackage.modulePath", safe(jp.getModulePath()));
        props.setProperty("jpackage.addModules", safe(jp.getAddModules()));
        props.setProperty("jpackage.icon", safe(jp.getIcon()));
        props.setProperty("jpackage.javaOptions", safe(jp.getJavaOptions()));
        props.setProperty("jpackage.modularMode", String.valueOf(jp.isModularMode()));
        props.setProperty("jpackage.mainModule", safe(jp.getMainModule()));

        JLinkConfig jl = profile.getJlinkConfig();
        props.setProperty("jlink.compress", safe(jl.getCompress()));
        props.setProperty("jlink.stripDebug", String.valueOf(jl.isStripDebug()));
        props.setProperty("jlink.noHeaderFiles", String.valueOf(jl.isNoHeaderFiles()));
        props.setProperty("jlink.noManPages", String.valueOf(jl.isNoManPages()));
        props.setProperty("jlink.jmodsPath", safe(jl.getJmodsPath()));
        props.setProperty("jlink.otherModulesDir", safe(jl.getOtherModulesDir()));
        props.setProperty("jlink.outputDir", safe(jl.getOutputDir()));
        props.setProperty("jlink.overwrite", String.valueOf(jl.isOverwrite()));
        props.setProperty("jlink.launcherName", safe(jl.getLauncherName()));
        props.setProperty("jlink.mainModule", safe(jl.getMainModule()));
        props.setProperty("jlink.extraModules", safe(jl.getExtraModules()));
        props.setProperty("jlink.mainClass", safe(jl.getMainClass()));

        ModularJarConfig mj = profile.getModularJarConfig();
        props.setProperty("modular.jarPath", safe(mj.getJarPath()));
        props.setProperty("modular.modulePath", safe(mj.getModulePath()));
        props.setProperty("modular.multiRelease", safe(mj.getMultiRelease()));

        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            props.store(writer, "Package Manager Profile");
        }
    }

    public AppProfile load(Path file) throws IOException {
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            props.load(reader);
        }

        AppProfile profile = new AppProfile();
        try {
            profile.setActiveTab(Integer.parseInt(props.getProperty("activeTab", "0")));
        } catch (NumberFormatException ignored) {
            profile.setActiveTab(0);
        }
        profile.setJdkHome(props.getProperty("jdk.home", ""));

        JPackageConfig jp = profile.getJpackageConfig();
        jp.setType(props.getProperty("jpackage.type", "app-image"));
        jp.setVerbose(Boolean.parseBoolean(props.getProperty("jpackage.verbose", "true")));
        jp.setWinConsole(Boolean.parseBoolean(props.getProperty("jpackage.winConsole", "false")));
        jp.setWinShortcut(Boolean.parseBoolean(props.getProperty("jpackage.winShortcut", "false")));
        jp.setWinMenu(Boolean.parseBoolean(props.getProperty("jpackage.winMenu", "false")));
        jp.setWinDirChooser(Boolean.parseBoolean(props.getProperty("jpackage.winDirChooser", "false")));
        jp.setInputDir(props.getProperty("jpackage.inputDir", ""));
        jp.setOutputDir(props.getProperty("jpackage.outputDir", ""));
        jp.setAppName(props.getProperty("jpackage.appName", ""));
        jp.setMainJar(props.getProperty("jpackage.mainJar", ""));
        jp.setMainClass(props.getProperty("jpackage.mainClass", ""));
        jp.setModulePath(props.getProperty("jpackage.modulePath", ""));
        jp.setAddModules(props.getProperty("jpackage.addModules", ""));
        jp.setIcon(props.getProperty("jpackage.icon", ""));
        jp.setJavaOptions(props.getProperty("jpackage.javaOptions", ""));
        jp.setModularMode(Boolean.parseBoolean(props.getProperty("jpackage.modularMode", "false")));
        jp.setMainModule(props.getProperty("jpackage.mainModule", ""));

        JLinkConfig jl = profile.getJlinkConfig();
        jl.setCompress(props.getProperty("jlink.compress", "zip-9"));
        jl.setStripDebug(Boolean.parseBoolean(props.getProperty("jlink.stripDebug", "true")));
        jl.setNoHeaderFiles(Boolean.parseBoolean(props.getProperty("jlink.noHeaderFiles", "true")));
        jl.setNoManPages(Boolean.parseBoolean(props.getProperty("jlink.noManPages", "true")));
        jl.setJmodsPath(props.getProperty("jlink.jmodsPath", ""));
        jl.setOtherModulesDir(props.getProperty("jlink.otherModulesDir", ""));
        jl.setOutputDir(props.getProperty("jlink.outputDir", "runtime"));
        jl.setOverwrite(Boolean.parseBoolean(props.getProperty("jlink.overwrite", "false")));
        jl.setLauncherName(props.getProperty("jlink.launcherName", ""));
        jl.setMainModule(props.getProperty("jlink.mainModule", ""));
        jl.setExtraModules(props.getProperty("jlink.extraModules", ""));
        jl.setMainClass(props.getProperty("jlink.mainClass", ""));

        ModularJarConfig mj = profile.getModularJarConfig();
        mj.setJarPath(props.getProperty("modular.jarPath", ""));
        mj.setModulePath(props.getProperty("modular.modulePath", ""));
        mj.setMultiRelease(props.getProperty("modular.multiRelease", ""));

        return profile;
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }
}
