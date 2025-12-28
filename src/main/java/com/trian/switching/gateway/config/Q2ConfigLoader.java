package com.trian.switching.gateway.config;

import org.jpos.q2.Q2;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Component
public class Q2ConfigLoader {
    private static final Logger log = LoggerFactory.getLogger(Q2ConfigLoader.class);
    private Q2 q2;
    private Path tempHome;

    @Value("${gateway.q2.deploy:/deploy/gateway-q2.xml}")
    private String deployPath;

    public synchronized void start() throws IOException {
        if (q2 != null) return;

        // Prepare a temporary jPOS home with deploy + packager resources
        tempHome = Files.createTempDirectory("jpos-home-");
        Path deployDir = Files.createDirectories(tempHome.resolve("deploy"));
        Path packagerDir = Files.createDirectories(tempHome.resolve("packager"));

        copyClasspathResource("/deploy/gateway-q2.xml", deployDir.resolve("gateway-q2.xml"));
        copyClasspathResource("/packager/pos-packager.xml", packagerDir.resolve("pos-packager.xml"));
        copyClasspathResource("/packager/zimswitch-packager.xml", packagerDir.resolve("zimswitch-packager.xml"));

        System.setProperty("jpos.home", tempHome.toAbsolutePath().toString());
        System.setProperty("jpos.deploy.dir", deployDir.toAbsolutePath().toString());

        // Use default constructor; relies on jpos.home we set above
        q2 = new Q2();
        q2.start();
        log.info("jPOS Q2 started with home {}", tempHome);
    }

    private void copyClasspathResource(String classpath, Path target) throws IOException {
        try (InputStream in = Q2ConfigLoader.class.getResourceAsStream(classpath)) {
            if (in == null) throw new IOException("Resource not found: " + classpath);
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    @PreDestroy
    public synchronized void stop() {
        if (q2 != null) {
            log.info("Stopping jPOS Q2");
            q2.stop();
            q2 = null;
        }
        if (tempHome != null) {
            try {
                // Best effort cleanup
                Files.walk(tempHome)
                        .sorted((a, b) -> b.compareTo(a))
                        .forEach(p -> {
                            try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                        });
            } catch (IOException ignored) {}
            tempHome = null;
        }
    }
}
