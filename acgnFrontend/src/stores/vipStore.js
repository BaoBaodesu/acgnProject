import { defineStore } from "pinia";
import { computed, ref } from "vue";
import dayjs from "dayjs";
import { fetchVipStatus } from "@/api/vip";
import { isTokenValid } from "@/js/auth";
import { ElMessage } from "element-plus";

const emptyStatus = {
  vip: false,
  vipExpireTime: null,
  pointsBalance: 0,
};

export const useVipStore = defineStore("vip", () => {
  const status = ref({ ...emptyStatus });
  const loading = ref(false);
  const error = ref(null);

  const isVip = computed(() => Boolean(status.value.vip));
  const formattedExpireDate = computed(() =>
    status.value.vipExpireTime ? dayjs(status.value.vipExpireTime).format("YYYY-MM-DD") : "—"
  );
  const pointsBalance = computed(() => status.value.pointsBalance || 0);

  const loadStatus = async (force = false) => {
    if (!isTokenValid()) {
      status.value = { ...emptyStatus };
      return;
    }
    if (loading.value && !force) return;

    loading.value = true;
    error.value = null;
    try {
      const res = await fetchVipStatus();
      if (res.code === 200 && res.data) {
        status.value = {
          vip: Boolean(res.data.vip),
          vipExpireTime: res.data.vipExpireTime,
          pointsBalance: res.data.pointsBalance ?? 0,
        };
      } else {
        throw new Error(res.message || "获取会员状态失败");
      }
    } catch (err) {
      error.value = err?.message || "加载会员状态失败";
      ElMessage.error(error.value);
    } finally {
      loading.value = false;
    }
  };

  const reset = () => {
    status.value = { ...emptyStatus };
    error.value = null;
  };

  return {
    status,
    loading,
    error,
    isVip,
    formattedExpireDate,
    pointsBalance,
    loadStatus,
    reset,
  };
});
