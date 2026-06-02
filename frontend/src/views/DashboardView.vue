<template>
  <div v-loading="loading" class="dashboard-page">
    <section class="metric-grid">
      <div v-for="item in metrics" :key="item.label" class="metric-card">
        <div class="metric-label">{{ item.label }}</div>
        <div class="metric-value">{{ item.value }}</div>
        <div class="metric-foot">{{ item.foot }}</div>
      </div>
    </section>

    <section class="dashboard-grid charts-grid">
      <article class="dashboard-card chart-card">
        <header class="dashboard-card-title">资产状态占比</header>
        <div class="dashboard-card-body">
          <BaseChart :option="statusOption" />
        </div>
      </article>
      <article class="dashboard-card chart-card">
        <header class="dashboard-card-title">分类资产数量</header>
        <div class="dashboard-card-body">
          <BaseChart :option="categoryOption" />
        </div>
      </article>
      <article class="dashboard-card chart-card">
        <header class="dashboard-card-title">近 7 日借用趋势</header>
        <div class="dashboard-card-body">
          <BaseChart :option="trendOption" />
        </div>
      </article>
      <article class="dashboard-card chart-card">
        <header class="dashboard-card-title">维修状态统计</header>
        <div class="dashboard-card-body">
          <BaseChart :option="repairOption" />
        </div>
      </article>
    </section>

    <section class="dashboard-grid lists-grid">
      <article class="dashboard-card list-card">
        <header class="dashboard-card-title">热门资产</header>
        <div class="dashboard-card-body">
          <el-table :data="dashboard.popularAssets || []" height="100%">
            <el-table-column prop="name" label="资产名称" min-width="150" />
            <el-table-column prop="assetCode" label="编号" min-width="150" />
            <el-table-column prop="value" label="借用次数" width="100" />
            <el-table-column prop="healthScore" label="健康度" width="120">
              <template #default="{ row }">
                <el-progress :percentage="Number(row.healthScore || 0)" :stroke-width="8" />
              </template>
            </el-table-column>
          </el-table>
        </div>
      </article>

      <article class="dashboard-card list-card">
        <header class="dashboard-card-title">高风险资产预警</header>
        <div class="dashboard-card-body">
          <el-table :data="dashboard.riskAssets || []" height="100%">
            <el-table-column prop="name" label="资产名称" min-width="150" />
            <el-table-column prop="assetCode" label="编号" min-width="150" />
            <el-table-column prop="value" label="健康度" width="120">
              <template #default="{ row }">
                <el-progress :percentage="Number(row.value || 0)" :stroke-width="8" :status="Number(row.value || 0) < 60 ? 'exception' : undefined" />
              </template>
            </el-table-column>
            <el-table-column prop="repairCount" label="维修" width="80" />
          </el-table>
        </div>
      </article>

      <article class="dashboard-card list-card">
        <header class="dashboard-card-title">操作日志</header>
        <div class="dashboard-card-body log-body">
          <el-timeline>
            <el-timeline-item
              v-for="log in dashboard.operationLogs || []"
              :key="log.id"
              :timestamp="formatDate(log.createdAt)"
            >
              {{ log.operatorName || '系统' }} {{ log.action }}：{{ log.detail || log.module }}
            </el-timeline-item>
          </el-timeline>
        </div>
      </article>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { fetchDashboard } from '../api/modules'
import BaseChart from '../components/BaseChart.vue'
import { assetStatuses, repairStatuses } from '../utils/dictionaries'

const loading = ref(false)
const dashboard = ref({})

const load = async () => {
  loading.value = true
  try {
    dashboard.value = await fetchDashboard()
    await nextTick()
    window.dispatchEvent(new Event('resize'))
  } finally {
    loading.value = false
  }
}

const overview = computed(() => dashboard.value.overview || {})
const metrics = computed(() => [
  { label: '资产总数', value: overview.value.assetTotal || 0, foot: '覆盖全部登记资产' },
  { label: '可借资产', value: overview.value.available || 0, foot: '可直接发起借用申请' },
  { label: '借用中', value: overview.value.borrowed || 0, foot: '已审批并借出' },
  { label: '维修中', value: overview.value.repairing || 0, foot: '维修工单处理中' },
  { label: '逾期数量', value: overview.value.overdue || 0, foot: '超过预计归还日期' }
])

const palette = ['#2a7f62', '#2563eb', '#f59e0b', '#dc2626', '#64748b', '#0f766e']

const named = (list, dict) => (list || []).map((item) => ({
  ...item,
  name: dict[item.name]?.text || item.name
}))

const statusOption = computed(() => ({
  color: palette,
  tooltip: { trigger: 'item' },
  legend: { bottom: 0 },
  series: [{ type: 'pie', radius: ['42%', '68%'], data: named(dashboard.value.assetStatus, assetStatuses) }]
}))

const categoryOption = computed(() => ({
  color: ['#2563eb'],
  tooltip: {},
  grid: { left: 48, right: 20, top: 20, bottom: 36 },
  xAxis: { type: 'category', data: (dashboard.value.categoryAssets || []).map((item) => item.name) },
  yAxis: { type: 'value', minInterval: 1 },
  series: [{ type: 'bar', data: (dashboard.value.categoryAssets || []).map((item) => item.value), barWidth: 28 }]
}))

const trendOption = computed(() => ({
  color: ['#2a7f62'],
  tooltip: { trigger: 'axis' },
  grid: { left: 48, right: 20, top: 20, bottom: 36 },
  xAxis: { type: 'category', data: (dashboard.value.borrowTrend || []).map((item) => String(item.name).slice(5)) },
  yAxis: { type: 'value', minInterval: 1 },
  series: [{ type: 'line', smooth: true, areaStyle: { opacity: 0.12 }, data: (dashboard.value.borrowTrend || []).map((item) => item.value) }]
}))

const repairOption = computed(() => ({
  color: ['#f59e0b', '#2563eb', '#2a7f62', '#dc2626'],
  tooltip: { trigger: 'item' },
  legend: { bottom: 0 },
  series: [{ type: 'pie', radius: '62%', data: named(dashboard.value.repairStatus, repairStatuses) }]
}))

const formatDate = (value) => (value ? new Date(value).toLocaleString() : '')

watch(dashboard, async () => {
  await nextTick()
  window.dispatchEvent(new Event('resize'))
})

onMounted(load)
</script>

<style scoped>
.dashboard-page {
  --dash-gap: 16px;
  --chart-card-height: 392px;
  --list-card-height: 366px;
}

.metric-grid {
  margin-bottom: var(--dash-gap);
}

.dashboard-grid {
  display: grid;
  gap: var(--dash-gap);
  width: 100%;
  margin-bottom: var(--dash-gap);
}

.dashboard-grid:last-child {
  margin-bottom: 0;
}

.charts-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
  grid-auto-rows: var(--chart-card-height);
}

.lists-grid {
  grid-template-columns: repeat(3, minmax(0, 1fr));
  grid-auto-rows: var(--list-card-height);
}

.dashboard-card {
  height: 100%;
  min-width: 0;
  background: #fff;
  border: 1px solid #dfe7ef;
  border-radius: 8px;
  padding: 16px;
  display: grid;
  grid-template-rows: 24px minmax(0, 1fr);
  row-gap: 14px;
  overflow: hidden;
}

.dashboard-card-title {
  height: 24px;
  line-height: 24px;
  font-size: 16px;
  font-weight: 700;
  color: #123247;
}

.dashboard-card-body {
  min-width: 0;
  min-height: 0;
  overflow: hidden;
}

.dashboard-card-body :deep(.chart-box) {
  width: 100%;
  height: 100%;
}

.dashboard-card-body :deep(.el-table) {
  height: 100% !important;
}

.dashboard-card-body :deep(.el-table__inner-wrapper) {
  height: 100%;
}

.log-body {
  overflow: auto;
  padding-right: 8px;
}

@media (max-width: 1280px) {
  .lists-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 860px) {
  .charts-grid,
  .lists-grid {
    grid-template-columns: 1fr;
  }
}
</style>
