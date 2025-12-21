package com.acgn.config;

import net.sf.sevenzipjbinding.SevenZip;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;

@Configuration
public class SevenZipInit {

    @PostConstruct
    public void init() {
        SevenZip.initSevenZipFromPlatformJAR();
    }
}
