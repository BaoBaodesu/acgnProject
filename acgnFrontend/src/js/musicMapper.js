export const mapTrackSummary = (dto = {}) => ({
  id: dto.contentId ?? dto.id ?? null,
  title: dto.title || '',
  artistName: dto.primaryArtistName || dto.artistName || '',
  albumName: dto.albumTitle || dto.albumName || '',
  coverUrl: dto.coverUrl || '',
  duration: dto.durationSeconds ?? dto.duration ?? 0,
  audioUrl: dto.audioUrl || ''
});

export const mapTrackDetailToPlayable = (detail = {}) => {
  const base = mapTrackSummary(detail);
  return {
    ...base,
    duration: detail.durationSeconds ?? base.duration,
    audioUrl: (detail.sources && detail.sources[0]?.url) || base.audioUrl
  };
};

export const mapPlaylistCard = (dto = {}) => ({
  id: dto.id,
  title: dto.title,
  description: dto.description,
  coverUrl: dto.coverUrl,
  type: 'playlist',
  badge: dto.tagText
});

export const formatDurationText = (seconds = 0) => {
  const totalSeconds = Number(seconds) || 0;
  const hours = Math.floor(totalSeconds / 3600);
  const minutes = Math.floor((totalSeconds % 3600) / 60);
  if (hours > 0) {
    return `${hours} 小时 ${minutes} 分钟`;
  }
  return `${minutes} 分钟`;
};
