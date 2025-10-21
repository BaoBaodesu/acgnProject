<template>
  <div class="playlist">
    <el-tabs v-model="tab">
      <el-tab-pane label="卡片" name="card">
        <div class="scroll-wrap card-scroll" :style="cardScrollStyle">
          <ul class="card-list">
            <li
                v-for="ep in episodes"
                :key="ep.id"
                :class="['card-item', { active: ep.id === activeId }]"
                @click="$emit('select', ep)"
            >
              <el-image
                  :src="ep.cover || 'https://placehold.co/300x160'"
                  fit="cover"
                  class="thumb"
                  lazy
              />
              <div class="meta">
                <div class="title ellipsis-2">{{ ep.title || `第 ${ep.epNo} 话` }}</div>
                <div class="sub">第 {{ ep.epNo }} 话</div>
              </div>
            </li>
          </ul>
        </div>
      </el-tab-pane>

      <!-- 单块（正方形，一行4个；严格只露出 visibleCount 行） -->
      <el-tab-pane label="单块" name="grid">
        <div class="scroll-wrap grid-scroll" :style="gridScrollStyle">
          <div class="block-grid">
            <div
                v-for="ep in episodes"
                :key="ep.id"
                :class="['block-item', { active: ep.id === activeId }]"
                @click="$emit('select', ep)"
                title="点击播放"
            >
              <span class="epno">{{ ep.epNo }}</span>
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  episodes: { type: Array, default: () => [] },
  activeId: [Number, String],
  /** 视口中可见的条数/行数，默认5 */
  visibleCount: { type: Number, default: 5 },
})

defineEmits(['select'])

const tab = ref('card')

/** 精确控制“只显示 N 条（或 N 行）”的高度 */
const CARD_H = 92          // 每条卡片固定高度(px)，包含内边距
const GAP = 12             // 条与条之间间距(px)
const SQUARE = 72          // 单块正方形边长(px)

/** 卡片滚动容器高度：N * 高度 + (N-1)*间距 */
const cardScrollStyle = computed(() => ({
  maxHeight: `calc(${CARD_H}px * ${props.visibleCount} + ${GAP}px * (${props.visibleCount} - 1))`,
}))

/** 单块滚动容器高度：N 行 * (方块+间距) - 最后一行不计间距 */
const gridScrollStyle = computed(() => ({
  maxHeight: `calc((${SQUARE}px + ${GAP}px) * ${props.visibleCount} - ${GAP}px)`,
}))
</script>

<style scoped>
/* 尺寸变量（与脚本常量保持一致，方便统一调整） */
:root {
  --card-h: 92px;   /* 每条卡片高度 */
  --gap: 12px;      /* 行间距 */
  --radius: 12px;   /* 圆角 */
  --square: 72px;   /* 单块边长 */
}

/* 通用滚动容器 */
.scroll-wrap {
  overflow-y: auto;
  padding-right: 6px;
  /* 自定义滚动条（可选） */
  scrollbar-width: thin;
}
.scroll-wrap::-webkit-scrollbar { width: 6px; }
.scroll-wrap::-webkit-scrollbar-thumb {
  background: #ddd; border-radius: 6px;
}

/* ===== 卡片（图片 + 文字） ===== */
.card-list{
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex; flex-direction: column;
  gap: var(--gap);
}
.card-item{
  height: var(--card-h);               /* 固定高度，确保“只露出N条”精准 */
  display: flex; gap: 12px; align-items: center;
  border: 1px solid #ebeef5; border-radius: var(--radius);
  padding: 8px;
  cursor: pointer; background: #fff;
  transition: border-color .2s, background-color .2s, transform .1s;
}
.card-item:hover{ background: #f7f8fa; transform: translateY(-1px); }
.card-item.active{ border-color: #409eff; background:#ecf5ff; }

/* 让缩略图严格 16:9 且充满卡片高度-内边距(≈76px)，宽=高*16/9 */
.thumb{
  width: 50%;
  object-fit: cover;
  aspect-ratio: 16 / 9;
  border-radius: 8px;
  flex: 0 0 auto;
  background: #ddd;
}
.meta{ min-width: 0; display:flex; flex-direction: column; gap:6px; }
.title{ font-size:14px; font-weight:600; line-height:1.3; color:#303133; }
.sub{ font-size:12px; color:#909399; }

/* 两行省略 */
.ellipsis-2{
  display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden;
}

/* ===== 单块（正方形，一行4个） ===== */
.grid-scroll { /* 高度在脚本里通过 style 计算 */ }
.block-grid{
  display:grid; grid-template-columns: repeat(4, 1fr); gap: var(--gap);
}
.block-item{
  border:1px solid #ebeef5; border-radius: 14px; background:#fff;
  cursor:pointer; display:grid; place-items:center;
  aspect-ratio: 1 / 1; min-width:0;
  transition: background-color .2s, border-color .2s, transform .1s;
}
.block-item:hover{ background:#f7f8fa; transform: translateY(-1px); }
.block-item.active{ border-color:#409eff; background:#ecf5ff; }
.epno{ font-weight:600; font-size:16px; color:#303133; }
</style>
