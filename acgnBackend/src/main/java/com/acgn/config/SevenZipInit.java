package com.acgn.config;

import javax.annotation.PostConstruct;
import net.sf.sevenzipjbinding.SevenZip;
import net.sf.sevenzipjbinding.SevenZipNativeInitializationException;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SevenZipInit {

    @PostConstruct
    public void init() throws SevenZipNativeInitializationException {
        SevenZip.initSevenZipFromPlatformJAR();
    }
}