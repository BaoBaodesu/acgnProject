import { ref } from "vue"
import { ElMessage } from "element-plus"
import request from "@/api/request.js"

export function useEmailCode({
                                 sendUrl = "/user/sendEmailCode",
                                 type = "login",  // 你的后端用 type=login/register，这里传 login 即可
                                 total = 60
                             } = {}) {
    const sending = ref(false)
    const coolDown = ref(0)
    let timer = null

    const startCount = (sec = total) => {
        coolDown.value = sec
        clearInterval(timer)
        timer = setInterval(() => {
            coolDown.value -= 1
            if (coolDown.value <= 0) clearInterval(timer)
        }, 1000)
    }

    const send = async (email) => {
        if (sending.value || coolDown.value > 0) return
        if (!email) {
            ElMessage.error("请先填写邮箱")
            return
        }
        sending.value = true
        try {
            const res = await request.post(sendUrl, { email, type })
            if (res.code === 200) {
                ElMessage.success(res.message || "验证码已发送")
                startCount()
            } else {
                ElMessage.error(res.message || "发送失败")
            }
        } catch {
            ElMessage.error("网络异常")
        } finally {
            sending.value = false
        }
    }

    return { sending, coolDown, send }
}
