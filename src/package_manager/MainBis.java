package package_manager;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleDescriptor.Exports;
import java.lang.module.ModuleDescriptor.Opens;
import java.lang.module.ModuleDescriptor.Requires;
import java.util.Enumeration;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarInputStream;
import java.util.jar.Manifest;



public class MainBis {

	public static void main(String[] args) {
		try {
			JarFile jar = new JarFile("C:\\Users\\Philippe\\eclipse-workspace2025\\package_manager\\jar\\packagemanager.jar");
			Enumeration<JarEntry> entries =  jar.entries();
			InputStream is = new FileInputStream("C:\\Users\\Philippe\\eclipse-workspace2025\\package_manager\\jar\\packagemanager.jar");
			JarInputStream jarStream = new JarInputStream(is);
		    Manifest mf = jarStream.getManifest();
		    Attributes attributes = mf.getMainAttributes();
		    System.out.println("Manifest-Version: " + attributes.getValue("Manifest-Version"));
		    System.out.println("Manifest-Main class: " + attributes.getValue("Main-Class"));
			while (entries.hasMoreElements()) {
	            JarEntry entry = entries.nextElement();
	            //System.out.println(entry.getName());
				if (entry.getName().equals("META-INF/MANIFEST.MF")) {
					System.out.println("Found manifest");
				}
			}
			var entry = jar.getJarEntry("module-info.class");
		    if (entry != null) {
		        ModuleDescriptor desc = ModuleDescriptor.read(jar.getInputStream(entry));
		        System.out.println(desc.name());
		        Set<Exports> exports = desc.exports();
		        exports.forEach(e -> System.out.println("Exports: " + e.source() + " to " + e.targets()));
		        Set<Requires> requires = desc.requires();
		        requires.forEach(r -> System.out.println("Requires: " + r.name() ));
		        Set<Opens> opens = desc.opens();
		        opens.forEach(o -> System.out.println("Opens: " + o.source() + " to " + o.targets()));
		    }
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

	}

}
