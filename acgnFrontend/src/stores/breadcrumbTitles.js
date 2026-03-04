import { defineStore } from 'pinia'
import { reactive } from 'vue'

export const useBreadcrumbTitlesStore = defineStore('breadcrumbTitles', () => {
  const animeTitles = reactive({})
  const novelTitles = reactive({})
  const comicTitles = reactive({})
  const gameTitles = reactive({})
  const gameNewsTitles = reactive({})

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

  function setGameTitle(id, title) {
    if (id != null && title != null) {
      gameTitles[String(id)] = String(title).trim() || ''
    }
  }

  function setGameNewsTitle(id, title) {
    if (id != null && title != null) {
      gameNewsTitles[String(id)] = String(title).trim() || ''
    }
  }

  function getGameTitle(id) {
    if (id == null) return ''
    return gameTitles[String(id)] || ''
  }

  function getGameNewsTitle(id) {
    if (id == null) return ''
    return gameNewsTitles[String(id)] || ''
  }

  return {
    animeTitles,
    novelTitles,
    comicTitles,
    gameTitles,
    gameNewsTitles,
    setAnimeTitle,
    setNovelTitle,
    setComicTitle,
    setGameTitle,
    setGameNewsTitle,
    getAnimeTitle,
    getNovelTitle,
    getComicTitle,
    getGameTitle,
    getGameNewsTitle,
  }
})
