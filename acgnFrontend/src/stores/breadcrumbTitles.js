import { defineStore } from 'pinia'
import { reactive } from 'vue'

export const useBreadcrumbTitlesStore = defineStore('breadcrumbTitles', () => {
  const animeTitles = reactive({})
  const novelTitles = reactive({})
  const comicTitles = reactive({})

  function setAnimeTitle(id, title) {
    if (id != null && title != null) {
      animeTitles[String(id)] = String(title).trim() || ''
    }
  }

  function setNovelTitle(id, title) {
    if (id != null && title != null) {
      novelTitles[String(id)] = String(title).trim() || ''
    }
  }

  function setComicTitle(id, title) {
    if (id != null && title != null) {
      comicTitles[String(id)] = String(title).trim() || ''
    }
  }

  function getAnimeTitle(id) {
    if (id == null) return ''
    return animeTitles[String(id)] || ''
  }

  function getNovelTitle(id) {
    if (id == null) return ''
    return novelTitles[String(id)] || ''
  }

  function getComicTitle(id) {
    if (id == null) return ''
    return comicTitles[String(id)] || ''
  }

  return {
    animeTitles,
    novelTitles,
    comicTitles,
    setAnimeTitle,
    setNovelTitle,
    setComicTitle,
    getAnimeTitle,
    getNovelTitle,
    getComicTitle,
  }
})
