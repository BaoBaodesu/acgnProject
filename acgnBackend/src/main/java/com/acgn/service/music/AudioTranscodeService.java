package com.acgn.service.music;

import com.acgn.entity.Music;
import com.acgn.entity.MusicSource;

import java.io.File;
import java.util.List;

public interface AudioTranscodeService {

    List<MusicSource> transcodeAndSave(File sourceFile, Music music);
}
