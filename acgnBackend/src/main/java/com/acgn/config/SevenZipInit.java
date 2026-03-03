package com.acgn.config;

import lombok.extern.slf4j.Slf4j;
import net.sf.sevenzipjbinding.SevenZip;
import net.sf.sevenzipjbinding.SevenZipNativeInitializationException;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Configuration
public class SevenZipInit {

    private static final Object INIT_MONITOR = new Object();
    private static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);

    @PostConstruct
    public void init() {
        try {
            ensureInitialized();
        } catch (RuntimeException | SevenZipNativeInitializationException ex) {
            log.warn("SevenZipJBinding 初始化失败，应用继续启动，将在实际解压时重试", ex);
        }
    }

    public static void ensureInitialized() throws SevenZipNativeInitializationException {
        if (INITIALIZED.get()) {
            return;
        }
        synchronized (INIT_MONITOR) {
            if (INITIALIZED.get()) {
                return;
            }
            SevenZip.initSevenZipFromPlatformJAR();
            INITIALIZED.set(true);
        }
    }
}
