<template>
  <section class="panel" v-loading="loading">
    <div class="toolbar">
      <div class="toolbar-left">
        <el-switch v-model="unreadOnly" active-text="只看未读" @change="load" />
        <el-tag type="danger" effect="plain">未读 {{ unread }} 条</el-tag>
      </div>
      <el-button type="primary" @click="readAll">全部标为已读</el-button>
    </div>

    <el-empty v-if="!records.length" description="暂无通知" />
    <el-timeline v-else>
      <el-timeline-item
        v-for="item in records"
        :key="item.id"
        :timestamp="formatDate(item.createdAt)"
        :type="item.readFlag ? 'info' : 'primary'"
      >
        <div class="notice-card" :class="{ unread: !item.readFlag }">
          <div class="notice-head">
            <div>
              <el-tag size="small" :type="noticeType(item.type)">{{ item.type }}</el-tag>
              <span class="notice-title">{{ item.title }}</span>
            </div>
            <el-button v-if="!item.readFlag" size="small" text type="primary" @click="markRead(item)">标为已读</el-button>
          </div>
          <div class="notice-content">{{ item.content }}</div>
          <div v-if="item.targetType" class="notice-target">关联：{{ item.targetType }} #{{ item.targetId }}</div>
        </div>
      </el-timeline-item>
    </el-timeline>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchNotifications, markAllNotificationsRead, markNotificationRead } from '../api/modules'

const loading = ref(false)
const unreadOnly = ref(false)
const unread = ref(0)
const records = ref([])

const load = async () => {
  loading.value = true
  try {
    const data = await fetchNotifications({ unreadOnly: unreadOnly.value })
    unread.value = data.unread || 0
    records.value = data.records || []
  } finally {
    loading.value = false
  }
}

const markRead = async (item) => {
  await markNotificationRead(item.id)
  ElMessage.success('已标记为已读')
  load()
}

const readAll = async () => {
  await markAllNotificationsRead()
  ElMessage.success('已全部标记为已读')
  load()
}

const noticeType = (type) => ({ OVERDUE: 'danger', APPROVAL: 'warning', REPAIR: 'primary', RETURN: 'success', SCRAP: 'danger' }[type] || 'info')
const formatDate = (value) => (value ? new Date(value).toLocaleString() : '')

onMounted(load)
</script>

<style scoped>
.notice-card {
  border: 1px solid #dfe7ef;
  border-radius: 8px;
  padding: 12px;
  background: #fff;
}

.notice-card.unread {
  border-color: #2563eb;
  background: #eff6ff;
}

.notice-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.notice-title {
  margin-left: 8px;
  font-weight: 700;
  color: #123247;
}

.notice-content {
  margin-top: 8px;
  color: #334155;
}

.notice-target {
  margin-top: 6px;
  color: #64748b;
  font-size: 12px;
}
</style>
