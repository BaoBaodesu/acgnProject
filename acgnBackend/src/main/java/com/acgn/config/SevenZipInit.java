package com.acgn.config;

import javax.annotation.PostConstruct;
import net.sf.sevenzipjbinding.SevenZip;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SevenZipInit {

    @PostConstruct
    public void init() {
        SevenZip.initSevenZipFromPlatformJAR();
    }
}
