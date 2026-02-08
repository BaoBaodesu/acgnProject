<template>
  <div class="home-config admin-card-page">
    <el-card class="admin-card-panel" shadow="hover">
      <div class="card-header">
        <h3 class="card-title">首页游戏区块配置</h3>
        <el-button type="primary" :icon="Check" @click="saveAll">保存全部配置</el-button>
      </div>

      <div class="config-grid">
        <el-card class="config-card" shadow="never">
          <div class="config-header">首页轮播图（游戏 Banner）</div>
          <div class="config-body">
            <div class="config-item" v-for="(item, index) in config.bannerList" :key="index">
              <el-input-number v-model="item.weight" :min="0" label="排序" />
              <el-input v-model="item.refId" placeholder="游戏ID或资源ID" />
              <el-switch v-model="item.display" active-text="显示" inactive-text="隐藏" />
              <el-button type="danger" text @click="removeItem(config.bannerList, index)">删除</el-button>
            </div>
            <el-button type="primary" plain size="small" :icon="Plus" @click="addItem(config.bannerList)">添加条目</el-button>
          </div>
        </el-card>

        <el-card class="config-card" shadow="never">
          <div class="config-header">热门游戏区配置</div>
          <div class="config-body">
            <div class="config-item" v-for="(item, index) in config.hotGames" :key="index">
              <el-input-number v-model="item.weight" :min="0" label="排序" />
              <el-input v-model="item.refId" placeholder="游戏ID" />
              <el-switch v-model="item.display" active-text="显示" inactive-text="隐藏" />
              <el-button type="danger" text @click="removeItem(config.hotGames, index)">删除</el-button>
            </div>
            <el-button type="primary" plain size="small" :icon="Plus" @click="addItem(config.hotGames)">添加游戏</el-button>
          </div>
        </el-card>

        <el-card class="config-card" shadow="never">
          <div class="config-header">新游推荐区配置</div>
          <div class="config-body">
            <div class="config-item" v-for="(item, index) in config.newGames" :key="index">
              <el-input-number v-model="item.weight" :min="0" label="排序" />
              <el-input v-model="item.refId" placeholder="游戏ID" />
              <el-switch v-model="item.display" active-text="显示" inactive-text="隐藏" />
              <el-button type="danger" text @click="removeItem(config.newGames, index)">删除</el-button>
            </div>
            <el-button type="primary" plain size="small" :icon="Plus" @click="addItem(config.newGames)">添加游戏</el-button>
          </div>
        </el-card>

        <el-card class="config-card" shadow="never">
          <div class="config-header">游戏新闻区配置</div>
          <div class="config-body">
            <div class="config-item" v-for="(item, index) in config.newsList" :key="index">
              <el-input-number v-model="item.weight" :min="0" label="排序" />
              <el-input v-model="item.refId" placeholder="新闻ID" />
              <el-switch v-model="item.display" active-text="显示" inactive-text="隐藏" />
              <el-button type="danger" text @click="removeItem(config.newsList, index)">删除</el-button>
            </div>
            <el-button type="primary" plain size="small" :icon="Plus" @click="addItem(config.newsList)">添加新闻</el-button>
          </div>
        </el-card>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive } from 'vue';
import { ElMessage } from 'element-plus';
import { Check, Plus } from '@element-plus/icons-vue';
import { adminRequest } from '@/api/adminRequest';
import '@/assets/styles/admin-card.css';

const defaultItem = () => ({ refId: '', weight: 0, display: true });

const config = reactive({
  bannerList: [defaultItem()],
  hotGames: [defaultItem()],
  newGames: [defaultItem()],
  newsList: [defaultItem()],
});

const addItem = (list) => {
  list.push(defaultItem());
};

const removeItem = (list, index) => {
  list.splice(index, 1);
};

const loadConfig = async () => {
  try {
    const resp = await adminRequest.get('/game/home-config');
    const data = resp?.data || {};
    Object.assign(config, {
      bannerList: data.bannerList?.length ? data.bannerList : [defaultItem()],
      hotGames: data.hotGames?.length ? data.hotGames : [defaultItem()],
      newGames: data.newGames?.length ? data.newGames : [defaultItem()],
      newsList: data.newsList?.length ? data.newsList : [defaultItem()],
    });
  } catch (error) {
    ElMessage.error(error?.message || '获取配置失败');
  }
};

const saveAll = async () => {
  try {
    await adminRequest.post('/game/home-config', config);
    ElMessage.success('配置已保存');
  } catch (error) {
    ElMessage.error(error?.message || '保存失败');
  }
};

onMounted(() => {
  loadConfig();
});
</script>

<style scoped>
.home-config {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.card-title {
  font-size: 20px;
  font-weight: 600;
}

.config-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: 16px;
}

.config-card {
  border-radius: 10px;
}

.config-header {
  font-weight: 600;
  margin-bottom: 12px;
}

.config-body {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.config-item {
  display: grid;
  grid-template-columns: 120px 1fr 120px 80px;
  gap: 10px;
  align-items: center;
}
</style>
