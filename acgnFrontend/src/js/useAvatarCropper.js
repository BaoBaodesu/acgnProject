// src/js/useAvatarCropper.js
import { ref, nextTick } from "vue"
import Cropper from "cropperjs"
import "cropperjs/dist/cropper.css"
import request from "@/api/request.js"

/**
 * 头像裁剪与上传通用逻辑
 *
 * @param {Object} options
 * @param {"full"|"crop-only"} [options.mode="full"] - full：裁剪+上传+删旧+回填；crop-only：仅裁剪，返回 Blob
 * @param {Function} [options.getUid]      - full 模式必填：返回当前用户 uid（如：() => form.uid）
 * @param {Function} [options.getOldPath]  - full 模式必填：返回旧头像路径（如：() => oldAvatarPath.value）
 * @param {Function} [options.setNewPath]  - full 模式必填：设置新头像路径（如：url => { form.avatar=url; oldAvatarPath.value=url })
 * @param {String}   [options.uploadUrl="/user/upload/avatar"] - 上传接口（full 模式使用）
 * @param {String}   [options.deleteUrl="/user/delete/avatar"] - 删除接口（full 模式使用）
 * @param {Number}   [options.size=400]    - 导出尺寸（正方形）
 * @param {Boolean}  [options.toPNG=true]  - 是否统一导出为 PNG（保留透明像素）
 * @returns {Object} 组合式 API
 */
export function useAvatarCropper(options = {}) {
    const {
        mode = "full",
        getUid,
        getOldPath,
        setNewPath,
        uploadUrl = "/user/upload/avatar",
        deleteUrl = "/user/delete/avatar",
        requestClient,
        size = 400,
        toPNG = true,
        aspectRatio = 1,
        outputWidth,
        outputHeight
    } = options

    // 仅在 full 模式下强制校验
    if (mode === "full") {
        if (typeof getUid !== "function" || typeof getOldPath !== "function" || typeof setNewPath !== "function") {
            throw new Error("useAvatarCropper: full 模式需要提供 getUid/getOldPath/setNewPath")
        }
    }

    // ====== UI 绑定 ======
    const fileInputRef = ref(null)
    const cropperVisible = ref(false)
    const cropperImgRef = ref(null)
    const cropperPreviewUrl = ref("")
    let cropper = null
    let objectUrlCache = ""

    const triggerSelectFile = () => fileInputRef.value && fileInputRef.value.click()

    const openWithFile = (file) => {
        if (!file) return
        if (objectUrlCache) URL.revokeObjectURL(objectUrlCache)
        objectUrlCache = URL.createObjectURL(file)
        cropperPreviewUrl.value = objectUrlCache
        cropperVisible.value = true
    }

    const onFileChange = (e) => {
        const file = e.target.files && e.target.files[0]
        if (!file) return
        openWithFile(file)
        e.target.value = ""
    }

    const initCropper = async () => {
        await nextTick()
        if (!cropperImgRef.value) return
        if (cropper) {
            cropper.destroy()
            cropper = null
        }
        cropper = new Cropper(cropperImgRef.value, {
            aspectRatio: aspectRatio || 1,
            viewMode: 1,
            dragMode: "move",
            autoCropArea: 1,
            background: false,
            guides: false,
            center: true,
            highlight: false,
            movable: true,
            zoomable: true,
            scalable: false,
            rotatable: false,
            responsive: true
        })
    }

    const destroyCropper = () => {
        if (cropper) {
            cropper.destroy()
            cropper = null
        }
        if (objectUrlCache) {
            URL.revokeObjectURL(objectUrlCache)
            objectUrlCache = ""
        }
        cropperPreviewUrl.value = ""
    }

    const cancelCrop = () => {
        cropperVisible.value = false
    }

    // ====== 工具：将 Canvas 导出为 Blob（默认 PNG）======
    const exportBlob = async (canvas) => {
        const mime = toPNG ? "image/png" : "image/jpeg"
        return await new Promise((resolve) => {
            if (canvas.toBlob) {
                canvas.toBlob((b) => {
                    if (b) return resolve(b)
                    // 兜底：toBlob 为 null，就走 dataURL
                    const dataURL = canvas.toDataURL(mime)
                    const arr = dataURL.split(",")
                    const _mime = arr[0].match(/:(.*?);/)[1]
                    const bstr = atob(arr[1])
                    let n = bstr.length
                    const u8arr = new Uint8Array(n)
                    while (n--) u8arr[n] = bstr.charCodeAt(n)
                    resolve(new Blob([u8arr], { type: _mime }))
                }, mime)
            } else {
                const dataURL = canvas.toDataURL(mime)
                const arr = dataURL.split(",")
                const _mime = arr[0].match(/:(.*?);/)[1]
                const bstr = atob(arr[1])
                let n = bstr.length
                const u8arr = new Uint8Array(n)
                while (n--) u8arr[n] = bstr.charCodeAt(n)
                resolve(new Blob([u8arr], { type: _mime }))
            }
        })
    }

    // ====== API 1：确认裁切并上传（仅 full 模式可用）======
    const confirmCrop = async () => {
        if (mode !== "full") {
            throw new Error("useAvatarCropper: 当前为 crop-only 模式，请使用 getCroppedBlob() 获取 Blob 后自行上传")
        }
        const uid = getUid()
        if (!cropper || !uid) return
        const canvas = cropper.getCroppedCanvas({ width: resolveWidth(), height: resolveHeight() })
        if (!canvas) throw new Error("裁切失败")

        const blob = await exportBlob(canvas)
        const ext = toPNG ? "png" : "jpg"
        const formData = new FormData()
        formData.append("file", blob, `avatar_${uid}.${ext}`)
        formData.append("uid", String(uid))

        // 上传
        const client = requestClient || request
        const uploadRes = await client.post(uploadUrl, formData)
        if (uploadRes.code !== 200) {
            throw new Error(uploadRes.message || "上传失败")
        }
        const newUrl = uploadRes.data

        // 删除旧头像（尽力而为）
        const oldPath = getOldPath()
        if (oldPath && oldPath !== newUrl) {
            try {
                await client.delete(deleteUrl, { params: { path: oldPath } })
            } catch (_) { /* 忽略删除失败 */ }
        }

        // 回填
        setNewPath(newUrl)

        cropperVisible.value = false
        return newUrl
    }

    // ====== API 2：仅获取裁剪后的 Blob（两种模式均可用）======
    const getCroppedBlob = async () => {
        if (!cropper) return null
        const canvas = cropper.getCroppedCanvas({ width: resolveWidth(), height: resolveHeight() })
        if (!canvas) return null
        return await exportBlob(canvas)
    }

    const resolveWidth = () => {
        if (outputWidth) return outputWidth
        return size
    }

    const resolveHeight = () => {
        if (outputHeight) return outputHeight
        if (outputWidth && aspectRatio) {
            return Math.round(outputWidth / aspectRatio)
        }
        if (aspectRatio && aspectRatio !== 1) {
            return Math.round(size / aspectRatio)
        }
        return size
    }

    return {
        // refs（用于模板绑定）
        fileInputRef,
        cropperVisible,
        cropperImgRef,
        cropperPreviewUrl,
        // methods（用于交互）
        triggerSelectFile,
        onFileChange,
        openWithFile,
        initCropper,
        destroyCropper,
        cancelCrop,
        // 上传 or 仅裁剪
        confirmCrop,     // full 模式可用；crop-only 模式会抛出友好提示
        getCroppedBlob   // 两种模式都可用
    }
}
