import { defineStore } from 'pinia'
import { reactive } from 'vue'

export const useBreadcrumbTitlesStore = defineStore('breadcrumbTitles', () => {
  const novelTitles = reactive({})
  const comicTitles = reactive({})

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

  function getNovelTitle(id) {
    if (id == null) return ''
    return novelTitles[String(id)] || ''
  }

  function getComicTitle(id) {
    if (id == null) return ''
    return comicTitles[String(id)] || ''
  }

  return {
    novelTitles,
    comicTitles,
    setNovelTitle,
    setComicTitle,
    getNovelTitle,
    getComicTitle,
  }
})
