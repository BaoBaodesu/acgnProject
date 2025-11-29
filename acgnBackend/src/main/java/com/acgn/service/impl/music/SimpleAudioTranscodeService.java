package com.acgn.service.impl.music;

import com.acgn.entity.Music;
import com.acgn.entity.MusicSource;
import com.acgn.mapper.MusicSourceMapper;
import com.acgn.service.music.AudioTranscodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SimpleAudioTranscodeService implements AudioTranscodeService {

    private final MusicSourceMapper musicSourceMapper;

    @Override
    public List<MusicSource> transcodeAndSave(File sourceFile, Music music) {
        if (music == null || music.getId() == null) {
            return Collections.emptyList();
        }
        MusicSource source = new MusicSource();
        source.setContentId(music.getId());
        source.setFormat("ORIGINAL");
        source.setBitrateKbps(null);
        source.setUrl(sourceFile.getName());
        source.setSizeBytes(sourceFile.length());
        source.setStatus(1);
        musicSourceMapper.insert(source);
        return Collections.singletonList(source);
    }
}
