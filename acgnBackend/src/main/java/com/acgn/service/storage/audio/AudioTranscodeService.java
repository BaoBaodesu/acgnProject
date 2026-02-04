package com.acgn.service.storage.audio;

import com.acgn.entity.MusicSource;
import com.acgn.entity.enums.AudioQualityLevel;

import java.io.File;
import java.io.IOException;
import java.util.List;

public interface AudioTranscodeService {

    List<MusicSource> generateSources(Long musicId,
                                      File masterFile,
                                      AudioQualityLevel masterLevel,
                                      String fileNameHint) throws IOException;
}
