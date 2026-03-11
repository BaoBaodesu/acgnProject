import { createRouter, createWebHistory } from "vue-router";
import { clearAuth, isAdminRole, isTokenValid } from "@/js/auth";
import { ElMessage } from "element-plus";
import { useMusicPlayerStore } from "@/stores/useMusicPlayerStore";
import { useAdminStore } from "@/stores/admin";

// Page components
import LoginRegister from "@/views/LoginRegister.vue";
import AdminLogin from "@/views/AdminLogin.vue";

const routes = [
    {
        path: "/",
        // // Dynamic redirect based on login status
        // redirect: () => {
        //     if (!isTokenValid()) return "/login";
        //     return isAdminRole() ? "/admin" : "/home";
        // },
        // Temporarily disable login check and default to home
        redirect: () => "/home",
        meta: { requiresAuth: false, breadcrumb: false, hideBreadcrumb: true },
    },
    {
        path: "/login",
        name: "LoginRegister",
        component: LoginRegister,
        meta: { hideNavbar: true, hideFooter: true, requiresAuth: false, breadcrumb: false, hideBreadcrumb: true },
    },
    {
        path: "/admin-login",
        name: "AdminLogin",
        component: AdminLogin,
        meta: { hideNavbar: true, hideFooter: true, requiresAuth: false, breadcrumb: false, hideBreadcrumb: true },
    },
    {
        path: "/home",
        name: "Home",
        component: () => import("@/views/Home.vue"),
        meta: { requiresAuth: true, breadcrumb: "首页", breadcrumbRoot: true, breadcrumbLevel: 1 },
    },
    {
        path: "/latest",
        name: "Latest",
        component: () => import("@/views/Latest.vue"),
        meta: { requiresAuth: false, breadcrumb: "最近更新", breadcrumbParent: "Home", breadcrumbLevel: 1 },
    },
    {
        path: "/ranking",
        name: "Ranking",
        component: () => import("@/views/Ranking.vue"),
        meta: { requiresAuth: true, breadcrumb: "排行榜", breadcrumbRoot: true, breadcrumbLevel: 1 },
    },
    {
        path: "/history",
        name: "History",
        component: () => import("@/views/History.vue"),
        meta: { requiresAuth: true, breadcrumb: "历史记录", breadcrumbParent: "Home", breadcrumbLevel: 1 },
    },
    {
        path: "/notify",
        name: "NotifyCenter",
        component: () => import("@/views/notify/NotifyCenter.vue"),
        meta: { requiresAuth: true, breadcrumb: "消息中心", breadcrumbParent: "Home", breadcrumbLevel: 1 },
    },
    {
        path: "/admin",
        name: "Admin",
        component: () => import("@/views/Admin.vue"),
        meta: { hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
        redirect: "/admin/dashboard",
        children: [
            {
                path: "dashboard",
                component: () => import("@/views/AdminDashboard.vue"),
                meta: { title: "仪表盘", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "home",
                redirect: "/admin/home/carousel",
                meta: { hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "home/carousel",
                component: () => import("@/components/home/CarouselManagePanel.vue"),
                meta: { title: "轮播图管理", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "home/today-album",
                component: () => import("@/components/adminList/HomeManage.vue"),
                meta: { title: "今日推荐专辑", section: "today-album", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "home/fortune-date",
                component: () => import("@/components/adminList/HomeManage.vue"),
                meta: { title: "每日一签 + 日期", section: "fortune-date", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "home/recommend",
                component: () => import("@/components/adminList/HomeManage.vue"),
                meta: { title: "今日推荐", section: "recommend", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "home/latest",
                component: () => import("@/components/adminList/HomeManage.vue"),
                meta: { title: "最新更新", section: "latest", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "home/hot-anime",
                component: () => import("@/components/adminList/HomeManage.vue"),
                meta: { title: "热门动画", section: "hot-anime", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "home/hot-comic",
                component: () => import("@/components/adminList/HomeManage.vue"),
                meta: { title: "热门漫画", section: "hot-comic", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "home/hot-novel",
                component: () => import("@/components/adminList/HomeManage.vue"),
                meta: { title: "热门小说", section: "hot-novel", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "home/game-center",
                component: () => import("@/components/adminList/HomeManage.vue"),
                meta: { title: "游戏中心", section: "game-center", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "home/news",
                component: () => import("@/components/adminList/HomeManage.vue"),
                meta: { title: "最新资讯", section: "news", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "home/ranking",
                component: () => import("@/components/adminList/HomeManage.vue"),
                meta: { title: "热门排行", section: "ranking", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "users",
                component: () => import("@/components/adminList/UserList.vue"),
                meta: { title: "用户列表", requiredPermission: "PERM_USER_WRITE", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "admins",
                component: () => import("@/components/adminList/AdminManage.vue"),
                meta: { title: "管理员管理", requiredPermission: "PERM_USER_WRITE", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "member-plans",
                component: () => import("@/components/adminList/VipPlanManage.vue"),
                meta: { title: "会员套餐管理", requiredPermission: "PERM_CONTENT_WRITE", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "pay-orders",
                component: () => import("@/components/adminList/AdminPayOrderManage.vue"),
                meta: { title: "支付订单管理", requiredPermission: "PERM_CONTENT_WRITE", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "videos",
                component: () => import("@/components/adminList/VideoManage.vue"),
                meta: { title: "视频列表", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "videos/upload",
                component: () => import("@/components/video/VideoUpload.vue"),
                meta: { title: "视频上传", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "anime",
                component: () => import("@/components/adminList/AnimeManage.vue"),
                meta: { title: "番剧列表", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "anime/new-season",
                component: () => import("@/components/adminList/NewAnimeManage.vue"),
                meta: { title: "新番管理", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "comics",
                component: () => import("@/components/adminList/ComicManage.vue"),
                meta: { title: "漫画列表", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "games",
                component: () => import("@/components/adminList/GameManage.vue"),
                meta: { title: "游戏列表", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "games/news",
                component: () => import("@/components/adminList/GameNewsManage.vue"),
                meta: { title: "游戏新闻管理", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "games/home-config",
                component: () => import("@/components/adminList/GameHomeConfig.vue"),
                meta: { title: "首页游戏区配置", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "music/tracks",
                component: () => import("@/components/adminList/MusicTrackManage.vue"),
                meta: { title: "歌曲管理", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "music/playlists",
                component: () => import("@/components/adminList/MusicPlaylistManage.vue"),
                meta: { title: "歌单管理", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "music/albums",
                component: () => import("@/components/adminList/MusicAlbumManage.vue"),
                meta: { title: "专辑管理", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "music/artists",
                component: () => import("@/components/adminList/MusicArtistManage.vue"),
                meta: { title: "艺人管理", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "novels",
                component: () => import("@/components/adminList/NovelManage.vue"),
                meta: { title: "小说列表", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "novel",
                redirect: "/admin/novels",
                meta: { hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "tags",
                component: () => import("@/components/adminList/TagManage.vue"),
                meta: { title: "标签管理", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },

            {
                path: "ranking",
                component: () => import("@/components/adminList/RankingManage.vue"),
                meta: { title: "榜单管理", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "notify",
                component: () => import("@/components/adminList/NotifyManage.vue"),
                meta: { title: "系统公告", hideNavbar: true, hideFooter: true, requiresAuth: true, requiresAdmin: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "settings",
                component: () => import("@/components/adminList/AdminSetting.vue"),
                meta: { title: "后台偏好设置", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
            {
                path: "comments",
                component: () => import("@/components/adminList/CommentManage.vue"),
                meta: { title: "评论管理", requiredPermission: "PERM_CONTENT_WRITE", hideNavbar: true, hideFooter: true, requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
            },
        ],
    },
    {
        path: "/anime",
        name: "Anime",
        component: () => import("@/views/anime/AnimeLayout.vue"),
        meta: { requiresAuth: true, breadcrumb: "番剧", breadcrumbParent: "Home", breadcrumbLevel: 1 },
        children: [
            {
                path: "",
                name: "AnimeHome",
                component: () => import("@/views/anime/Anime.vue"),
                meta: { breadcrumb: "番剧", breadcrumbParent: "Home", breadcrumbLevel: 1 },
            },
            {
                path: "list",
                name: "AnimeList",
                component: () => import("@/views/anime/AnimeList.vue"),
                meta: { breadcrumb: "番剧列表", breadcrumbParent: "Anime", breadcrumbLevel: 2 },
            },
            {
                path: "new",
                name: "NewAnime",
                component: () => import("@/views/anime/NewAnime.vue"),
                meta: { requiresAuth: true, breadcrumb: "新番速览", breadcrumbParent: "Anime", breadcrumbLevel: 2 },
            },
            {
                path: "update",
                name: "NewAnimeUpdate",
                component: () => import("@/views/anime/NewAnimeUpdate.vue"),
                meta: { requiresAuth: true, breadcrumb: "新番更新表", breadcrumbParent: "Anime", breadcrumbLevel: 2 },
            },
            {
                path: "my-follow",
                name: "MyFollowAnime",
                component: () => import("@/views/anime/MyFollowAnime.vue"),
                meta: { requiresAuth: true, breadcrumb: "我的追番", breadcrumbParent: "Anime", breadcrumbLevel: 2 },
            },
            {
                path: ":id",
                name: "AnimeDetail",
                component: () => import("@/views/anime/AnimeDetail.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) =>
                        route.params?.title ||
                        route.params?.name ||
                        route.query?.title ||
                        route.query?.name ||
                        "番剧详情",
                    breadcrumbParent: "Anime",
                    breadcrumbLevel: 2,
                },
            },
        ],
    },
    {
        path: "/anime-list",
        redirect: "/anime/list",
        meta: { hideBreadcrumb: true },
    },
    {
        path: "/new-anime",
        redirect: (to) => ({ path: "/anime/new", query: to.query }),
        meta: { hideBreadcrumb: true },
    },
    {
        path: "/comic/:id/read",
        name: "ReaderModule",
        component: () => import("@/views/comic/ComicReader.vue"),
        props: true,
        alias: "/comic-reader",
        meta: {
            breadcrumb: "漫画阅读器",
            breadcrumbParent: "Comic",
            breadcrumbLevel: 2,
            requiresAuth: false,
            hideNavbar: true,
            hideFooter: true,
            pageTransition: false,
        },
    },
    {
        path: "/comic",
        name: "Comic",
        component: () => import("@/views/comic/ComicLayout.vue"),
        meta: { breadcrumb: "漫画", breadcrumbParent: "Home", breadcrumbLevel: 1 },
        children: [
            {
                path: "",
                name: "ComicHome",
                component: () => import("@/views/comic/Comic.vue"),
                meta: { breadcrumb: "漫画", breadcrumbParent: "Home", breadcrumbLevel: 1 },
            },
            {
                path: "list",
                name: "ComicList",
                component: () => import("@/views/comic/ComicList.vue"),
                meta: { breadcrumb: "漫画列表", breadcrumbParent: "Comic", breadcrumbLevel: 2 },
            },
            {
                path: ":id",
                name: "ComicDetail",
                component: () => import("@/views/comic/ComicDetail.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) =>
                        route.params?.title ||
                        route.query?.title ||
                        `漫画 ${route.params.id || ""}` ||
                        "漫画详情",
                    breadcrumbParent: "Comic",
                    breadcrumbLevel: 2,
                },
            },
        ],
    },
    {
        path: "/comic-list",
        redirect: "/comic/list",
        meta: { hideBreadcrumb: true },
    },
    {
        path: "/new-rank",
        redirect: "/ranking",
        meta: { hideBreadcrumb: true },
    },
    {
        path: "/hot-rank",
        redirect: "/ranking",
        meta: { hideBreadcrumb: true },
    },
    {
        path: "/comic-new-rank",
        redirect: "/comic/list",
        meta: { hideBreadcrumb: true },
    },
    {
        path: "/comic-hot-rank",
        redirect: "/comic/list",
        meta: { hideBreadcrumb: true },
    },
    {
        path: "/game",
        component: () => import("@/views/game/Game.vue"), // layout with sidebar
        meta: { hideNavbar: false, hideFooter: false, hideBreadcrumb: true },
        children: [
            {
                path: "",
                name: "GameHome",
                component: () => import("@/views/game/GameHome.vue"), // game home content
                meta: { breadcrumb: "游戏", breadcrumbParent: "Home", breadcrumbLevel: 1 },
            },
            {
                path: "list",
                name: "GameList",
                component: () => import("@/views/game/GameList.vue"),
                meta: { breadcrumb: "全部游戏", breadcrumbParent: "GameHome", breadcrumbLevel: 2 },
            },
            {
                path: "news",
                name: "GameNewsHome",
                component: () => import("@/views/game/GameNewsHome.vue"),
                meta: { breadcrumb: "游戏新闻", breadcrumbParent: "GameHome", breadcrumbLevel: 2 },
            },
            {
                path: "news/:id",
                name: "GameNewsDetail",
                component: () => import("@/views/game/GameNewsDetail.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) =>
                        route.params?.title || `新闻 ${route.params.id || ""}`,
                    breadcrumbParent: "GameNewsHome",
                    breadcrumbLevel: 3,
                },
            },
            {
                path: ":id",
                name: "GameDetail",
                component: () => import("@/views/game/GameDetail.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) =>
                        route.params?.title || `游戏 ${route.params.id || ""}`,
                    breadcrumbParent: "GameHome",
                    breadcrumbLevel: 2,
                },
            },
        ],
    },
    {
        path: "/novel",
        name: "Novel",
        component: () => import("@/views/novel/Novel.vue"),
        meta: { requiresAuth: false, breadcrumb: "轻小说", breadcrumbParent: "Home", breadcrumbLevel: 1 },
    },
    {
        path: "/novels",
        redirect: "/novel",
        meta: { requiresAuth: false, breadcrumb: false, hideBreadcrumb: true },
    },
    {
        path: "/novel/all",
        name: "NovelList",
        component: () => import("@/views/novel/NovelList.vue"),
        meta: { requiresAuth: false, breadcrumb: "全部小说", breadcrumbParent: "Novel", breadcrumbLevel: 2 },
    },
    {
        path: "/novels/all",
        redirect: "/novel/all",
        meta: { requiresAuth: true, breadcrumb: false, hideBreadcrumb: true },
    },
    {
        path: "/novel/:id",
        name: "NovelDetail",
        component: () => import("@/views/novel/NovelDetail.vue"),
        props: true,
        meta: {
            requiresAuth: false,
            breadcrumb: (route) => route.params?.title || `小说 ${route.params.id || ""}` || "小说详情",
            breadcrumbParent: "Novel",
            breadcrumbLevel: 2,
        },
    },
    {
        path: "/novel/:id/read",
        name: "NovelReader",
        component: () => import("@/views/novel/NovelReader.vue"),
        props: true,
        meta: { requiresAuth: true, breadcrumb: "阅读", breadcrumbParent: "NovelDetail", breadcrumbLevel: 3, hideNavbar: true, hideFooter: true, pageTransition: false },
    },
    {
        path: "/user/:uid",
        name: "UserProfile",
        component: () => import("@/views/UserProfile.vue"),
        props: true,
        meta: { requiresAuth: true, breadcrumb: (route) => `用户 ${route.params.uid}`, breadcrumbParent: "Home", breadcrumbLevel: 2 }, // protected
    },
    {
        path: "/member-center",
        name: "MembershipCenter",
        component: () => import("@/views/MembershipCenter.vue"),
        meta: { requiresAuth: true, breadcrumb: "会员中心", breadcrumbParent: "Home", breadcrumbLevel: 2 },
    },
    {
        path: "/member/orders",
        name: "MyMembershipOrders",
        component: () => import("@/views/MyMembershipOrders.vue"),
        meta: { requiresAuth: true, breadcrumb: "我的会员订单", breadcrumbParent: "MembershipCenter", breadcrumbLevel: 3 },
    },
    {
        path: "/member/points-logs",
        name: "MyPointsLogs",
        component: () => import("@/views/MyPointsLogs.vue"),
        meta: { requiresAuth: true, breadcrumb: "点数记录", breadcrumbParent: "MembershipCenter", breadcrumbLevel: 3 },
    },
    {
        path: "/member/wechat-coming-soon",
        name: "WechatPayComingSoon",
        component: () => import("@/views/WechatPayComingSoon.vue"),
        meta: { requiresAuth: true, breadcrumb: "微信支付", breadcrumbParent: "MembershipCenter", breadcrumbLevel: 3 },
    },
    {
        path: "/member/pay-result",
        name: "MemberPayResult",
        component: () => import("@/views/MemberPayResult.vue"),
        meta: { requiresAuth: true, breadcrumb: "支付结果", breadcrumbParent: "MembershipCenter", breadcrumbLevel: 3 },
    },
    {
        path: "/user/:uid/edit",
        name: "EditUser",
        component: () => import("@/views/EditUser.vue"),
        meta: { requiresAuth: true, breadcrumb: "编辑资料", breadcrumbParent: "UserProfile", breadcrumbLevel: 3 }, // protected
    },
    // Player page
    {
        path: "/player/:id",
        name: "Player",
        component: () => import("@/views/Player.vue"),
        props: true,
        meta: {
            breadcrumb: "播放",
            breadcrumbParent: "AnimeDetail",
            breadcrumbLevel: 3,
            pageTransition: false,
        },
    },

    {
        path: "/music",
        component: () => import("@/components/music/MusicLayout.vue"),
        meta: { hideNavbar: false, hideFooter: false, hideBreadcrumb: true, requiresAuth: true },
        children: [
            { path: "", redirect: { name: "music-home" } },
            {
                path: "home",
                name: "music-home",
                component: () => import("@/views/music/Music.vue"),
                meta: { breadcrumb: "音乐", breadcrumbParent: "Home", breadcrumbLevel: 1 },
            },
            {
                path: "discover",
                name: "music-discover",
                component: () => import("@/views/music/MusicDiscover.vue"),
                meta: { breadcrumb: "音乐发现", breadcrumbParent: "music-home", breadcrumbLevel: 2 },
            },
            {
                path: "library",
                name: "music-library",
                component: () => import("@/views/music/MusicLibrary.vue"),
                meta: { breadcrumb: "音乐资料库", breadcrumbParent: "music-home", breadcrumbLevel: 2 },
            },
            {
                path: "recent",
                name: "music-recent-play",
                component: () => import("@/views/music/MusicRecentPlay.vue"),
                meta: { breadcrumb: "最近播放", breadcrumbParent: "music-home", breadcrumbLevel: 2 },
            },
            {
                path: "albums",
                name: "music-albums",
                component: () => import("@/views/music/MusicAlbums.vue"),
                meta: { breadcrumb: "全部专辑", breadcrumbParent: "music-home", breadcrumbLevel: 2 },
            },
            {
                path: "artists",
                name: "music-artists",
                component: () => import("@/views/music/MusicArtists.vue"),
                meta: { breadcrumb: "全部艺人", breadcrumbParent: "music-home", breadcrumbLevel: 2 },
            },
            {
                path: "search",
                name: "music-search",
                component: () => import("@/views/music/MusicSearchResult.vue"),
                meta: { breadcrumb: "音乐搜索", breadcrumbParent: "music-home", breadcrumbLevel: 2 },
            },
            {
                path: "mix",
                name: "music-mix",
                component: () => import("@/views/music/MusicMix.vue"),
                meta: {
                    breadcrumb: (route) => route.query?.title || "精选",
                    breadcrumbParent: "music-home",
                    breadcrumbLevel: 2,
                },
            },
            {
                path: "playlist/:id",
                name: "playlist-detail",
                component: () => import("@/views/music/PlaylistDetail.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) => route.params?.title || `歌单 ${route.params.id || ""}` || "歌单详情",
                    breadcrumbParent: "music-home",
                    breadcrumbLevel: 2,
                },
            },
            {
                path: "artist/:id",
                name: "artist-detail",
                component: () => import("@/views/music/ArtistDetail.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) => route.params?.title || `艺人 ${route.params.id || ""}` || "艺人详情",
                    breadcrumbParent: "music-home",
                    breadcrumbLevel: 2,
                },
            },
            {
                path: "album/:id",
                name: "musicAlbumDetail",
                component: () => import("@/views/music/PlaylistDetail.vue"),
                props: true,
                meta: {
                    breadcrumb: (route) => route.params?.title || `专辑 ${route.params.id || ""}` || "专辑详情",
                    breadcrumbParent: "music-home",
                    breadcrumbLevel: 2,
                },
            },
        ],
    },
    {
        path: "/search",
        name: "SearchResult",
        component: () => import("@/views/SearchResult.vue"),
        meta: { hideNavbar: false, hideFooter: false, hideBreadcrumb: true },
    },
];

const router = createRouter({
    history: createWebHistory(),
    routes,
    scrollBehavior(to, from, savedPosition) {
        if (savedPosition) return savedPosition;
        if (to.hash) {
            return {
                el: to.hash,
                top: 80,
                behavior: "auto",
            };
        }
        return { top: 0, left: 0, behavior: "auto" };
    },
});

const contentAuthRoutes = new Set([
    "Player",
    "ReaderModule",
    "NovelReader",
    "MembershipCenter",
    "MemberPayResult",
    "MyMembershipOrders",
    "MyPointsLogs",
    "WechatPayComingSoon",
]);

const routeRequiresPermission = (to, adminStore) => {
    const required = to.meta?.requiredPermission;
    if (!required) return true;
    return adminStore.hasPermission(required);
};

router.beforeEach(async (to, from, next) => {
    const authed = isTokenValid();
    const isAdminRoute = to.path.startsWith("/admin") && to.name !== "AdminLogin";
    const needsContentAuth = contentAuthRoutes.has(to.name);

    if (authed && (to.name === "LoginRegister" || to.name === "AdminLogin")) {
        return next({ path: isAdminRole() ? "/admin" : "/home" });
    }

    if (isAdminRoute) {
        if (!authed) {
            if (from.name) ElMessage.warning("请先登录");
            return next({ name: "AdminLogin", query: { redirect: to.fullPath } });
        }
        if (!isAdminRole()) {
            if (from.name) ElMessage.warning("无权限访问管理后台");
            return next({ path: "/home" });
        }
        const adminStore = useAdminStore();
        try {
            await adminStore.loadProfile();
        } catch (_) {
            if (from.name) ElMessage.warning("管理员身份校验失败，请重新登录");
            clearAuth();
            adminStore.clearToken();
            return next({ name: "AdminLogin", query: { redirect: to.fullPath } });
        }
        if (!routeRequiresPermission(to, adminStore)) {
            if (from.name) ElMessage.warning("无权限访问该页面");
            return next({ path: "/admin/dashboard" });
        }
        return next();
    }

    if (needsContentAuth) {
        if (authed) return next();
        if (from.name) ElMessage.warning("请先登录");
        return next({ name: "LoginRegister", query: { redirect: to.fullPath } });
    }

    next();
});

const BREADCRUMB_CACHE_KEY = "__acgn_breadcrumb_referrer__";

const loadReferrerMap = () => {
    if (typeof window === "undefined") return {};
    const raw = window.sessionStorage.getItem(BREADCRUMB_CACHE_KEY);
    if (!raw) return {};
    try {
        const parsed = JSON.parse(raw);
        return typeof parsed === "object" && parsed !== null ? parsed : {};
    } catch (err) {
        console.warn("Failed to parse breadcrumb cache", err);
        return {};
    }
};

const saveReferrerMap = (map) => {
    if (typeof window === "undefined") return;
    window.sessionStorage.setItem(BREADCRUMB_CACHE_KEY, JSON.stringify(map));
};

router.afterEach((to, from) => {
    if (typeof window === "undefined") return;
    if (!to.name || !from.name) return;
    if (from.path.startsWith("/music") && to.path.startsWith("/admin")) {
        try {
            const playerStore = useMusicPlayerStore();
            if (playerStore?.isPlaying) playerStore.pause();
        } catch (_) { /* store may not be ready */ }
    }
    const referrerMap = loadReferrerMap();
    referrerMap[to.name] = {
        name: from.name,
        path: from.fullPath,
        label: typeof from.meta?.breadcrumb === "function"
            ? from.meta.breadcrumb(from)
            : from.meta?.breadcrumb || from.meta?.title || from.name,
    };
    saveReferrerMap(referrerMap);
});

export default router;



