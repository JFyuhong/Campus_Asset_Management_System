<template>
  <RouterView v-if="$route.path === '/login'" />
  <el-container v-else class="app-shell">
    <el-aside class="sidebar" width="232px">
      <div class="brand">
        <div class="brand-mark">CA</div>
        <div>
          <div class="brand-title">校园资产管理</div>
          <div class="brand-subtitle">借还与维修平台</div>
        </div>
      </div>
      <el-menu router :default-active="$route.path" class="nav-menu">
        <el-menu-item v-for="item in visibleNavItems" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="topbar">
        <div>
          <div class="page-title">{{ routeTitle }}</div>
          <div class="page-date">{{ today }}</div>
        </div>
        <div class="user-box">
          <el-badge :value="unread" :hidden="!unread" class="notify-badge">
            <el-button :icon="Bell" circle @click="router.push('/notifications')" />
          </el-badge>
          <el-tag effect="plain">{{ roleText }}</el-tag>
          <span>{{ auth.user?.realName || auth.user?.username }}</span>
          <el-button :icon="SwitchButton" circle @click="handleLogout" />
        </div>
      </el-header>
      <el-main class="main-view">
        <RouterView />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Bell, Box, DataBoard, Delete, Grid, List, Switch, SwitchButton, Tools, TrendCharts, User } from '@element-plus/icons-vue'
import { useAuthStore } from './store/auth'
import { fetchUnreadCount } from './api/modules'
import { roleNames } from './utils/dictionaries'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const unread = ref(0)

const navItems = [
  { path: '/', title: '首页看板', icon: DataBoard },
  { path: '/assets', title: '资产管理', icon: Box },
  { path: '/catalogs', title: '分类位置', icon: Grid, roles: ['ADMIN', 'ASSET_MANAGER'] },
  { path: '/borrows', title: '借用归还', icon: Switch },
  { path: '/repairs', title: '维修工单', icon: Tools, roles: ['ADMIN', 'ASSET_MANAGER', 'REPAIRER'] },
  { path: '/scraps', title: '报废处理', icon: Delete, roles: ['ADMIN', 'ASSET_MANAGER'] },
  { path: '/inventory', title: '资产盘点', icon: List, roles: ['ADMIN', 'ASSET_MANAGER'] },
  { path: '/users', title: '用户权限', icon: User, roles: ['ADMIN'] },
  { path: '/statistics', title: '统计分析', icon: TrendCharts, roles: ['ADMIN', 'ASSET_MANAGER'] }
]

const visibleNavItems = computed(() => navItems.filter((item) => !item.roles || item.roles.includes(auth.user?.roleCode)))
const titleMap = computed(() => Object.fromEntries([...navItems, { path: '/notifications', title: '通知中心' }].map((item) => [item.path, item.title])))
const routeTitle = computed(() => titleMap.value[route.path] || '校园资产管理')
const roleText = computed(() => roleNames[auth.user?.roleCode] || '未登录')
const today = new Intl.DateTimeFormat('zh-CN', { dateStyle: 'full' }).format(new Date())

const loadUnread = async () => {
  if (!auth.token) return
  const data = await fetchUnreadCount().catch(() => ({ count: 0 }))
  unread.value = data.count || 0
}

const handleLogout = async () => {
  await auth.logout()
  router.push('/login')
}

watch(() => route.path, loadUnread)
onMounted(loadUnread)
</script>
