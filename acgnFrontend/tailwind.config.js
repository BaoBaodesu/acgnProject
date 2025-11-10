/** @type {import('tailwindcss').Config} */
export default {
    content: [
        "./index.html",
        "./src/**/*.{vue,js,ts,jsx,tsx}"
    ],
    theme: {
        extend: {},
    },
    plugins: [],
    prefix: "tw-",           // 避免与 Element Plus 样式冲突
    corePlugins: {
        preflight: false       // 关闭默认样式重置
    }
}
