import request from "@/api/request.js"

const unwrap = (res) => {
    if (res && typeof res === "object" && "code" in res) {
        if (res.code !== 200) throw new Error(res.message || "服务器返回异常")
        return res.data
    }
    return res
}

export async function getWeeklySchedule(params = {}) {
    const res = await request.get("/portal/weekly-schedule", {
        params: {
            contentType: params.contentType,
            type: params.type,
        },
    })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
}
