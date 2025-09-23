<template>
  <div>
    <el-table :data="users" border style="width: 100%">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="用户名" />
      <el-table-column prop="role" label="角色" />
      <el-table-column label="操作">
        <template #default>
          <el-button size="small" type="primary">编辑</el-button>
          <el-button size="small" type="danger">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref } from "vue"

const users = ref([
  { id: 1, name: "admin", role: "超级管理员" },
  { id: 2, name: "test", role: "普通用户" }
])
</script>
