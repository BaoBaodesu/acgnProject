import { ref } from 'vue';
import { ElMessage } from 'element-plus';
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore';
import { fetchPlaylistDetail, fetchTrackDetail, recordMusicPlay } from '@/api/music';
import { mapPlaylistCard, mapTrackDetailToPlayable, mapTrackSummary } from './musicMapper';

export function useMusicPlayback() {
  const playerStore = useMusicPlayerStore();
  const loadingTrackId = ref(null);

  const playTrackById = async (contentId, queue = null) => {
    if (!contentId) return null;
    loadingTrackId.value = contentId;
    try {
      const res = await fetchTrackDetail(contentId);
      if (res?.code === 200 && res.data) {
        const playable = mapTrackDetailToPlayable(res.data);
        const queueList = Array.isArray(queue) ? queue.map(mapTrackSummary) : null;
        playerStore.play(playable, queueList);
        recordMusicPlay(contentId).catch(() => {});
        return playable;
      }
      ElMessage.error(res?.message || '无法获取歌曲信息');
    } catch (err) {
      console.error('playTrackById error', err);
      ElMessage.error('加载歌曲失败');
    } finally {
      loadingTrackId.value = null;
    }
    return null;
  };

  const playPlaylistFirst = async (playlistId) => {
    if (!playlistId) return;
    const res = await fetchPlaylistDetail(playlistId);
    if (res?.code === 200 && res.data?.tracks?.length) {
      const queue = res.data.tracks.map(mapTrackSummary);
      await playTrackById(queue[0].id, queue);
    } else {
      ElMessage.warning('该歌单暂无歌曲');
    }
  };

  return {
    playTrackById,
    playPlaylistFirst,
    mapPlaylistItems,
    mapTrackItems,
    loadingTrackId
  };
}

export const mapPlaylistItems = (list = []) => list.map(mapPlaylistCard);

export const mapTrackItems = (list = []) => list.map(mapTrackSummary);
