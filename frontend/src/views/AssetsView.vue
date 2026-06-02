<template>
  <div>
    <section class="panel">
      <div class="asset-filter-bar">
        <div class="filter-grid">
          <label class="filter-item filter-keyword">
            <span>关键词</span>
            <el-input v-model="filters.keyword" :prefix-icon="Search" clearable placeholder="资产名称、编号、型号" @keyup.enter="load" />
          </label>
          <label class="filter-item">
            <span>状态</span>
            <el-select v-model="filters.status" clearable placeholder="全部状态">
              <el-option v-for="(item, key) in assetStatuses" :key="key" :label="item.text" :value="key" />
            </el-select>
          </label>
          <label class="filter-item">
            <span>分类</span>
            <el-select v-model="filters.categoryId" clearable placeholder="全部分类">
              <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </label>
          <label class="filter-item">
            <span>位置</span>
            <el-select v-model="filters.locationId" clearable placeholder="全部位置">
              <el-option v-for="item in locations" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </label>
          <label class="filter-item">
            <span>最低健康度</span>
            <el-input-number v-model="filters.healthMin" :min="0" :max="100" controls-position="right" />
          </label>
          <label class="filter-item">
            <span>最高价值</span>
            <el-input-number v-model="filters.valueMax" :min="0" :precision="2" controls-position="right" />
          </label>
          <label class="filter-item">
            <span>购置起始</span>
            <el-date-picker v-model="filters.purchaseStart" value-format="YYYY-MM-DD" type="date" placeholder="选择日期" />
          </label>
          <label class="filter-item">
            <span>排序字段</span>
            <el-select v-model="filters.sortBy" clearable placeholder="排序字段">
              <el-option label="更新时间" value="updatedAt" />
              <el-option label="资产价值" value="assetValue" />
              <el-option label="购置日期" value="purchaseDate" />
              <el-option label="健康度" value="healthScore" />
              <el-option label="借用次数" value="borrowCount" />
            </el-select>
          </label>
          <label class="filter-item qr-filter">
            <span>二维码查询</span>
            <el-input v-model="qrKeyword" clearable placeholder="输入二维码编号" @keyup.enter="searchQr" />
          </label>
        </div>
        <div class="asset-actions">
          <el-button type="primary" plain :icon="Search" @click="load">查询</el-button>
          <el-button :icon="Search" @click="searchQr">扫码查询</el-button>
          <el-button :icon="Download" @click="handleExport">导出CSV</el-button>
          <el-upload :auto-upload="false" :show-file-list="false" accept=".csv" :on-change="handleImport">
            <el-button :icon="Upload" type="success" plain>导入CSV</el-button>
          </el-upload>
          <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
          <el-button v-if="canManage" type="primary" :icon="Plus" @click="openAsset()">新增资产</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="assets" border height="560">
        <el-table-column prop="assetCode" label="资产编号" min-width="150" fixed />
        <el-table-column prop="assetName" label="资产名称" min-width="180" />
        <el-table-column prop="categoryName" label="分类" width="110" />
        <el-table-column prop="locationName" label="位置" min-width="140" />
        <el-table-column prop="brandModel" label="品牌型号" min-width="160" />
        <el-table-column prop="assetValue" label="价值" width="110" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="tag(assetStatuses, row.status).type">{{ tag(assetStatuses, row.status).text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="healthScore" label="健康度" width="130">
          <template #default="{ row }">
            <el-progress :percentage="Number(row.healthScore || 0)" :stroke-width="8" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-tooltip content="详情">
                <el-button :icon="View" circle @click="openDetail(row)" />
              </el-tooltip>
              <el-tooltip content="借用申请">
                <el-button v-if="canBorrow" :icon="Tickets" circle :disabled="row.status !== 'AVAILABLE'" @click="openBorrow(row)" />
              </el-tooltip>
              <el-tooltip content="资产标签">
                <el-button :icon="Printer" circle @click="openQrLabel(row)" />
              </el-tooltip>
              <el-tooltip content="编辑">
                <el-button v-if="canManage" :icon="Edit" circle @click="openAsset(row)" />
              </el-tooltip>
              <el-tooltip content="丢失">
                <el-button v-if="canManage" :icon="Warning" circle :disabled="row.status === 'SCRAPPED'" @click="handleLost(row)" />
              </el-tooltip>
              <el-tooltip content="删除">
                <el-button v-if="canManage" :icon="Delete" circle type="danger" @click="handleDelete(row)" />
              </el-tooltip>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :total="total"
        layout="total, sizes, prev, pager, next"
        class="table-pagination"
        @current-change="load"
        @size-change="handleSizeChange"
      />
    </section>

    <el-dialog v-model="assetDialog" :title="assetForm.id ? '编辑资产' : '新增资产'" width="760px">
      <el-form ref="assetFormRef" :model="assetForm" :rules="assetRules" label-width="92px">
        <div class="form-grid">
          <el-form-item label="资产编号" prop="assetCode">
            <el-input v-model="assetForm.assetCode" />
          </el-form-item>
          <el-form-item label="资产名称" prop="assetName">
            <el-input v-model="assetForm.assetName" />
          </el-form-item>
          <el-form-item label="分类" prop="categoryId">
            <el-select v-model="assetForm.categoryId">
              <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="位置" prop="locationId">
            <el-select v-model="assetForm.locationId">
              <el-option v-for="item in locations" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="品牌型号">
            <el-input v-model="assetForm.brandModel" />
          </el-form-item>
          <el-form-item label="购置日期">
            <el-date-picker v-model="assetForm.purchaseDate" value-format="YYYY-MM-DD" type="date" />
          </el-form-item>
          <el-form-item label="价值" prop="assetValue">
            <el-input-number v-model="assetForm.assetValue" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="assetForm.status">
              <el-option v-for="(item, key) in assetStatuses" :key="key" :label="item.text" :value="key" />
            </el-select>
          </el-form-item>
          <el-form-item label="备注" class="full-row">
            <el-input v-model="assetForm.description" type="textarea" :rows="3" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="assetDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveAsset">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="borrowDialog" title="提交借用申请" width="520px">
      <el-form ref="borrowFormRef" :model="borrowForm" :rules="borrowRules" label-width="110px">
        <el-form-item label="资产">
          <el-input :model-value="borrowAsset?.assetName" disabled />
        </el-form-item>
        <el-form-item label="借用开始" prop="startDate">
          <el-date-picker v-model="borrowForm.startDate" value-format="YYYY-MM-DD" type="date" />
        </el-form-item>
        <el-form-item label="预计归还" prop="expectedReturnDate">
          <el-date-picker v-model="borrowForm.expectedReturnDate" value-format="YYYY-MM-DD" type="date" />
        </el-form-item>
        <el-form-item label="借用原因" prop="reason">
          <el-input v-model="borrowForm.reason" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="borrowDialog = false">取消</el-button>
        <el-button type="primary" :icon="Tickets" :loading="saving" @click="submitBorrow">提交</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailDrawer" title="资产详情" size="560px">
      <div class="qr-card">
        <img v-if="detailQrUrl" class="qr-image" :src="detailQrUrl" :alt="`${displayQrCode(detail)} 二维码`" />
        <div v-else class="qr-placeholder">二维码生成中</div>
        <div>
          <div class="qr-title">{{ detail.assetName }}</div>
          <div class="qr-code">{{ displayQrCode(detail) }}</div>
          <el-button size="small" :icon="Printer" @click="openQrLabel(detail)">打印资产标签</el-button>
        </div>
      </div>
      <el-descriptions :column="1" border>
        <el-descriptions-item label="资产编号">{{ detail.assetCode }}</el-descriptions-item>
        <el-descriptions-item label="资产名称">{{ detail.assetName }}</el-descriptions-item>
        <el-descriptions-item label="二维码编号">{{ detail.qrCode }}</el-descriptions-item>
        <el-descriptions-item label="借用次数">{{ detail.borrowCount }}</el-descriptions-item>
        <el-descriptions-item label="维修次数">{{ detail.repairCount }}</el-descriptions-item>
        <el-descriptions-item label="备注">{{ detail.description }}</el-descriptions-item>
      </el-descriptions>
      <div class="drawer-title">借用历史</div>
      <el-table :data="detail.borrowRecords || []" size="small" max-height="220">
        <el-table-column prop="borrowerName" label="借用人" />
        <el-table-column prop="borrowDate" label="借用日期" />
        <el-table-column prop="returnStatus" label="状态" />
      </el-table>
      <div class="drawer-title">维修历史</div>
      <el-table :data="detail.repairOrders || []" size="small" max-height="220">
        <el-table-column prop="problemDescription" label="问题" min-width="180" />
        <el-table-column prop="status" label="状态" width="100" />
      </el-table>
      <div class="drawer-title">生命周期时间线</div>
      <el-timeline>
        <el-timeline-item
          v-for="event in detail.statusEvents || []"
          :key="event.id"
          :timestamp="formatDate(event.createdAt)"
        >
          <div class="event-title">{{ eventTypes[event.eventType] || event.eventType }}</div>
          <div class="event-meta">
            {{ event.operatorName || '系统' }}
            <span v-if="event.oldStatus || event.newStatus">
              ：{{ tag(assetStatuses, event.oldStatus).text }} → {{ tag(assetStatuses, event.newStatus).text }}
            </span>
          </div>
          <div class="event-desc">{{ event.description }}</div>
        </el-timeline-item>
      </el-timeline>
    </el-drawer>

    <el-dialog v-model="qrDialog" title="资产二维码标签" width="420px">
      <div id="asset-label" class="asset-label">
        <div class="label-head">校园资产标签</div>
        <img v-if="labelQrUrl" class="qr-image large" :src="labelQrUrl" :alt="`${displayQrCode(qrAsset)} 二维码`" />
        <div v-else class="qr-placeholder large">二维码生成中</div>
        <div class="label-name">{{ qrAsset?.assetName }}</div>
        <div>编号：{{ qrAsset?.assetCode }}</div>
        <div>位置：{{ qrAsset?.locationName }}</div>
        <div>二维码：{{ displayQrCode(qrAsset) }}</div>
      </div>
      <template #footer>
        <el-button @click="qrDialog = false">关闭</el-button>
        <el-button type="primary" :icon="Printer" @click="printLabel">打印</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Download, Edit, Plus, Printer, Refresh, Search, Tickets, Upload, View, Warning } from '@element-plus/icons-vue'
import QRCode from 'qrcode'
import {
  applyBorrow,
  createAsset,
  deleteAsset,
  exportAssets,
  fetchAssetByQr,
  fetchAssetDetail,
  fetchAssets,
  fetchCategories,
  fetchLocations,
  importAssets,
  markAssetLost,
  updateAsset
} from '../api/modules'
import { useAuthStore } from '../store/auth'
import { assetStatuses, eventTypes, tag } from '../utils/dictionaries'

const loading = ref(false)
const saving = ref(false)
const assets = ref([])
const categories = ref([])
const locations = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const filters = reactive({
  keyword: '',
  status: '',
  categoryId: null,
  locationId: null,
  healthMin: null,
  healthMax: null,
  purchaseStart: '',
  purchaseEnd: '',
  valueMin: null,
  valueMax: null,
  sortBy: 'updatedAt',
  sortOrder: 'desc'
})
const qrKeyword = ref('')
const auth = useAuthStore()

const assetDialog = ref(false)
const assetFormRef = ref()
const assetForm = reactive(emptyAsset())
const borrowDialog = ref(false)
const borrowFormRef = ref()
const borrowAsset = ref(null)
const borrowForm = reactive({ assetId: null, startDate: '', expectedReturnDate: '', reason: '' })
const detailDrawer = ref(false)
const detail = ref({})
const qrDialog = ref(false)
const qrAsset = ref(null)
const detailQrUrl = ref('')
const labelQrUrl = ref('')

const canManage = computed(() => ['ADMIN', 'ASSET_MANAGER'].includes(auth.user?.roleCode))
const canBorrow = computed(() => auth.user?.roleCode !== 'REPAIRER')

const assetRules = {
  assetCode: [{ required: true, message: '请输入资产编号', trigger: 'blur' }],
  assetName: [{ required: true, message: '请输入资产名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  locationId: [{ required: true, message: '请选择位置', trigger: 'change' }],
  assetValue: [{ required: true, message: '请输入资产价值', trigger: 'blur' }]
}

const borrowRules = {
  startDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  expectedReturnDate: [{ required: true, message: '请选择归还日期', trigger: 'change' }],
  reason: [{ required: true, message: '请输入借用原因', trigger: 'blur' }]
}

function emptyAsset() {
  return {
    id: null,
    assetCode: '',
    assetName: '',
    categoryId: null,
    brandModel: '',
    purchaseDate: '',
    assetValue: 0,
    locationId: null,
    managerId: null,
    status: 'AVAILABLE',
    description: ''
  }
}

const loadBase = async () => {
  const [categoryRows, locationRows] = await Promise.all([fetchCategories(), fetchLocations()])
  categories.value = categoryRows
  locations.value = locationRows
}

const load = async () => {
  loading.value = true
  try {
    const params = { ...filters, page: page.value, pageSize: pageSize.value }
    const data = await fetchAssets(params)
    assets.value = data.records || data
    total.value = data.total ?? assets.value.length
  } finally {
    loading.value = false
  }
}

const resetFilters = () => {
  Object.assign(filters, {
    keyword: '',
    status: '',
    categoryId: null,
    locationId: null,
    healthMin: null,
    healthMax: null,
    purchaseStart: '',
    purchaseEnd: '',
    valueMin: null,
    valueMax: null,
    sortBy: 'updatedAt',
    sortOrder: 'desc'
  })
  page.value = 1
  load()
}

const handleSizeChange = () => {
  page.value = 1
  load()
}

const openAsset = (row) => {
  Object.assign(assetForm, emptyAsset(), row || {})
  assetDialog.value = true
}

const saveAsset = async () => {
  await assetFormRef.value.validate()
  saving.value = true
  try {
    if (assetForm.id) {
      await updateAsset(assetForm.id, assetForm)
    } else {
      await createAsset(assetForm)
    }
    ElMessage.success('保存成功')
    assetDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

const openBorrow = (row) => {
  borrowAsset.value = row
  Object.assign(borrowForm, { assetId: row.id, startDate: '', expectedReturnDate: '', reason: '' })
  borrowDialog.value = true
}

const submitBorrow = async () => {
  await borrowFormRef.value.validate()
  saving.value = true
  try {
    await applyBorrow(borrowForm)
    ElMessage.success('借用申请已提交')
    borrowDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

const openDetail = async (row) => {
  detail.value = await fetchAssetDetail(row.id)
  detailQrUrl.value = await createQrDataUrl(qrPayload(detail.value), 180)
  detailDrawer.value = true
}

const searchQr = async () => {
  if (!qrKeyword.value) {
    ElMessage.warning('请输入二维码编号或资产编号')
    return
  }
  detail.value = await fetchAssetByQr(qrKeyword.value.trim())
  detailQrUrl.value = await createQrDataUrl(qrPayload(detail.value), 180)
  detailDrawer.value = true
}

const openQrLabel = async (row) => {
  qrAsset.value = row
  labelQrUrl.value = await createQrDataUrl(qrPayload(row), 240)
  qrDialog.value = true
}

const displayQrCode = (asset) => asset?.qrCode || (asset?.assetCode ? `QR-${asset.assetCode}` : '')

const qrPayload = (asset) => displayQrCode(asset)

const createQrDataUrl = async (value, width = 180) => {
  const text = String(value || '').trim()
  if (!text) {
    return ''
  }
  try {
    return await QRCode.toDataURL(text, {
      errorCorrectionLevel: 'M',
      margin: 2,
      width,
      color: {
        dark: '#123247',
        light: '#FFFFFF'
      }
    })
  } catch (error) {
    console.error('生成二维码失败', error)
    ElMessage.error('二维码生成失败')
    return ''
  }
}

const printLabel = async () => {
  await nextTick()
  window.print()
}

const handleExport = async () => {
  const blob = await exportAssets(filters)
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = 'campus-assets.csv'
  link.click()
  URL.revokeObjectURL(url)
}

const handleImport = async (uploadFile) => {
  const result = await importAssets(uploadFile.raw)
  ElMessage.success(`导入完成：成功 ${result.success} 条，失败 ${result.failed} 条`)
  if (result.errors?.length) {
    ElMessageBox.alert(result.errors.join('\n'), '导入失败明细', { type: 'warning' })
  }
  load()
}

const formatDate = (value) => (value ? new Date(value).toLocaleString() : '')

const handleLost = async (row) => {
  await ElMessageBox.confirm(`确认将 ${row.assetName} 登记为丢失？`, '二次确认', { type: 'warning' })
  await markAssetLost(row.id)
  ElMessage.success('已登记丢失')
  load()
}

const handleDelete = async (row) => {
  await ElMessageBox.confirm(`确认删除 ${row.assetName}？`, '二次确认', { type: 'warning' })
  await deleteAsset(row.id)
  ElMessage.success('删除成功')
  load()
}

onMounted(async () => {
  await loadBase()
  await load()
})
</script>

<style scoped>
.asset-filter-bar {
  display: grid;
  grid-template-columns: 1fr;
  gap: 14px;
  margin-bottom: 16px;
  padding: 14px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: linear-gradient(180deg, #f8fafc, #ffffff);
}

.filter-grid {
  display: grid;
  grid-template-columns: minmax(260px, 1.5fr) repeat(4, minmax(150px, 1fr));
  gap: 12px;
  align-items: end;
}

.filter-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.filter-item span {
  color: #64748b;
  font-size: 12px;
  font-weight: 600;
}

.filter-item :deep(.el-select),
.filter-item :deep(.el-input),
.filter-item :deep(.el-input-number),
.filter-item :deep(.el-date-editor) {
  width: 100%;
}

.asset-actions {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  padding-top: 2px;
}

.table-pagination {
  margin-top: 12px;
  justify-content: flex-end;
}

.drawer-title {
  margin: 20px 0 10px;
  font-weight: 700;
  color: #123247;
}

.qr-card {
  display: flex;
  gap: 14px;
  align-items: center;
  padding: 12px;
  border: 1px dashed #9fb3c8;
  border-radius: 8px;
  margin-bottom: 14px;
}

.qr-image,
.qr-placeholder {
  width: 96px;
  height: 96px;
  display: block;
  border: 8px solid #fff;
  border-radius: 6px;
  outline: 1px solid #123247;
  background: #fff;
  image-rendering: pixelated;
}

.qr-placeholder {
  display: grid;
  place-items: center;
  color: #94a3b8;
  font-size: 12px;
  text-align: center;
  background: #f8fafc;
}

.qr-image.large,
.qr-placeholder.large {
  width: 160px;
  height: 160px;
  margin: 12px auto;
}

.qr-title {
  font-size: 16px;
  font-weight: 700;
  color: #123247;
}

.qr-code,
.event-meta,
.event-desc {
  color: #64748b;
  font-size: 13px;
  margin: 4px 0;
}

.event-title {
  font-weight: 700;
  color: #123247;
}

.asset-label {
  text-align: center;
  border: 1px solid #dfe7ef;
  border-radius: 8px;
  padding: 18px;
}

.label-head {
  font-size: 18px;
  font-weight: 800;
  color: #123247;
}

.label-name {
  font-size: 16px;
  font-weight: 700;
  margin-bottom: 6px;
}

@media print {
  body * {
    visibility: hidden;
  }
  #asset-label,
  #asset-label * {
    visibility: visible;
  }
  #asset-label {
    position: fixed;
    left: 20px;
    top: 20px;
    width: 320px;
  }
}

@media (max-width: 1280px) {
  .filter-grid {
    grid-template-columns: repeat(3, minmax(180px, 1fr));
  }

  .filter-keyword,
  .qr-filter {
    grid-column: span 2;
  }
}

@media (max-width: 760px) {
  .filter-grid {
    grid-template-columns: 1fr;
  }

  .filter-keyword,
  .qr-filter {
    grid-column: auto;
  }

  .asset-actions {
    justify-content: flex-start;
  }
}
</style>
