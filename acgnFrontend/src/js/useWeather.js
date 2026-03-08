import { ref, onMounted } from 'vue'

// WMO 天气代码 → 中文描述 + heroicon 建议
const WMO_MAP = {
    0:  { text: '晴天',   icon: 'sun' },
    1:  { text: '晴间多云', icon: 'sun' },
    2:  { text: '多云',   icon: 'cloud' },
    3:  { text: '阴天',   icon: 'cloud' },
    45: { text: '雾',     icon: 'cloud' },
    48: { text: '浓雾',   icon: 'cloud' },
    51: { text: '小毛毛雨', icon: 'cloud' },
    53: { text: '毛毛雨',  icon: 'cloud' },
    55: { text: '大毛毛雨', icon: 'cloud' },
    61: { text: '小雨',   icon: 'rain' },
    63: { text: '中雨',   icon: 'rain' },
    65: { text: '大雨',   icon: 'rain' },
    71: { text: '小雪',   icon: 'snow' },
    73: { text: '中雪',   icon: 'snow' },
    75: { text: '大雪',   icon: 'snow' },
    80: { text: '阵雨',   icon: 'rain' },
    81: { text: '中阵雨',  icon: 'rain' },
    82: { text: '强阵雨',  icon: 'rain' },
    95: { text: '雷阵雨',  icon: 'thunder' },
    96: { text: '雷阵雨夹冰雹', icon: 'thunder' },
    99: { text: '强雷阵雨夹冰雹', icon: 'thunder' },
}

function resolveWmo(code) {
    return WMO_MAP[code] ?? { text: '未知', icon: 'cloud' }
}

export function useWeather() {
    const temperature = ref(null)   // 数字，℃
    const weatherText = ref('')     // 中文天气描述
    const weatherIcon = ref('sun')  // sun / cloud / rain / snow / thunder
    const city = ref('')            // 城市名
    const loading = ref(true)
    const error = ref('')

    async function fetchWeather(lat, lon) {
        // 1. 天气数据
        const weatherUrl =
            `https://api.open-meteo.com/v1/forecast` +
            `?latitude=${lat}&longitude=${lon}` +
            `&current=temperature_2m,weather_code` +
            `&timezone=auto`

        const res = await fetch(weatherUrl)
        if (!res.ok) throw new Error('天气接口请求失败')
        const data = await res.json()

        const current = data.current
        temperature.value = Math.round(current.temperature_2m)
        const wmo = resolveWmo(current.weather_code)
        weatherText.value = wmo.text
        weatherIcon.value = wmo.icon

        // 2. 反地理编码（Nominatim，OpenStreetMap）
        try {
            const geoRes = await fetch(
                `https://nominatim.openstreetmap.org/reverse` +
                `?lat=${lat}&lon=${lon}&format=json&accept-language=zh`,
                { headers: { 'Accept-Language': 'zh' } }
            )
            const geoData = await geoRes.json()
            // 优先取 city > town > county > state
            const addr = geoData.address || {}
            city.value =
                addr.city || addr.town || addr.county || addr.state || ''
        } catch {
            city.value = ''
        }
    }

    onMounted(() => {
        if (!navigator.geolocation) {
            error.value = '浏览器不支持定位'
            loading.value = false
            return
        }
        navigator.geolocation.getCurrentPosition(
            async (pos) => {
                try {
                    await fetchWeather(pos.coords.latitude, pos.coords.longitude)
                } catch (e) {
                    error.value = '天气获取失败'
                } finally {
                    loading.value = false
                }
            },
            () => {
                error.value = '定位权限被拒绝'
                loading.value = false
            },
            { timeout: 8000 }
        )
    })

    return { temperature, weatherText, weatherIcon, city, loading, error }
}