<template>
  <section class="panel catalog-page">
    <header class="catalog-header">
      <nav class="catalog-switch" aria-label="分类位置切换">
        <button
          class="catalog-tab"
          :class="{ active: activeTab === 'category' }"
          type="button"
          @click="activeTab = 'category'"
        >
          资产分类
        </button>
        <button
          class="catalog-tab"
          :class="{ active: activeTab === 'location' }"
          type="button"
          @click="activeTab = 'location'"
        >
          存放位置
        </button>
      </nav>
      <div class="catalog-header-actions">
        <el-button v-if="activeTab === 'category'" type="primary" :icon="Plus" @click="openCategory()">新增分类</el-button>
        <el-button v-else type="primary" :icon="Plus" @click="openLocation()">新增位置</el-button>
      </div>
    </header>

    <div class="catalog-content">
      <el-table v-if="activeTab === 'category'" v-loading="loading" :data="categories" border height="620">
        <el-table-column prop="name" label="分类名称" min-width="160" />
        <el-table-column prop="description" label="说明" min-width="220" />
        <el-table-column prop="assetCount" label="资产数量" width="120" />
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button :icon="Edit" circle @click="openCategory(row)" />
              <el-button :icon="Delete" circle type="danger" @click="removeCategory(row)" />
            </div>
          </template>
        </el-table-column>
      </el-table>

      <el-table v-else v-loading="loading" :data="locations" border height="620">
        <el-table-column prop="name" label="位置名称" min-width="160" />
        <el-table-column prop="building" label="楼栋" min-width="130" />
        <el-table-column prop="room" label="房间" min-width="120" />
        <el-table-column prop="manager" label="负责人" min-width="120" />
        <el-table-column prop="assetCount" label="资产数量" width="120" />
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button :icon="Edit" circle @click="openLocation(row)" />
              <el-button :icon="Delete" circle type="danger" @click="removeLocation(row)" />
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="categoryDialog" :title="categoryForm.id ? '编辑分类' : '新增分类'" width="520px">
      <el-form ref="categoryRef" :model="categoryForm" :rules="categoryRules" label-width="86px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="categoryForm.name" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="categoryForm.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveCategory">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="locationDialog" :title="locationForm.id ? '编辑位置' : '新增位置'" width="560px">
      <el-form ref="locationRef" :model="locationForm" :rules="locationRules" label-width="86px">
        <el-form-item label="位置名称" prop="name">
          <el-input v-model="locationForm.name" />
        </el-form-item>
        <el-form-item label="楼栋">
          <el-input v-model="locationForm.building" />
        </el-form-item>
        <el-form-item label="房间">
          <el-input v-model="locationForm.room" />
        </el-form-item>
        <el-form-item label="负责人">
          <el-input v-model="locationForm.manager" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="locationDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveLocation">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, Plus } from '@element-plus/icons-vue'
import {
  createCategory,
  createLocation,
  deleteCategory,
  deleteLocation,
  fetchCategories,
  fetchLocations,
  updateCategory,
  updateLocation
} from '../api/modules'

const activeTab = ref('category')
const loading = ref(false)
const saving = ref(false)
const categories = ref([])
const locations = ref([])
const categoryDialog = ref(false)
const locationDialog = ref(false)
const categoryRef = ref()
const locationRef = ref()
const categoryForm = reactive({ id: null, name: '', description: '' })
const locationForm = reactive({ id: null, name: '', building: '', room: '', manager: '' })
const categoryRules = { name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }] }
const locationRules = { name: [{ required: true, message: '请输入位置名称', trigger: 'blur' }] }

const load = async () => {
  loading.value = true
  try {
    const [categoryRows, locationRows] = await Promise.all([fetchCategories(), fetchLocations()])
    categories.value = categoryRows
    locations.value = locationRows
  } finally {
    loading.value = false
  }
}

const openCategory = (row) => {
  Object.assign(categoryForm, { id: null, name: '', description: '' }, row || {})
  categoryDialog.value = true
}

const saveCategory = async () => {
  await categoryRef.value.validate()
  saving.value = true
  try {
    if (categoryForm.id) await updateCategory(categoryForm.id, categoryForm)
    else await createCategory(categoryForm)
    ElMessage.success('保存成功')
    categoryDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

const removeCategory = async (row) => {
  await ElMessageBox.confirm(`确认删除分类 ${row.name}？`, '二次确认', { type: 'warning' })
  await deleteCategory(row.id)
  ElMessage.success('删除成功')
  load()
}

const openLocation = (row) => {
  Object.assign(locationForm, { id: null, name: '', building: '', room: '', manager: '' }, row || {})
  locationDialog.value = true
}

const saveLocation = async () => {
  await locationRef.value.validate()
  saving.value = true
  try {
    if (locationForm.id) await updateLocation(locationForm.id, locationForm)
    else await createLocation(locationForm)
    ElMessage.success('保存成功')
    locationDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

const removeLocation = async (row) => {
  await ElMessageBox.confirm(`确认删除位置 ${row.name}？`, '二次确认', { type: 'warning' })
  await deleteLocation(row.id)
  ElMessage.success('删除成功')
  load()
}

onMounted(load)
</script>

<style scoped>
.catalog-page {
  padding-top: 0;
}

.catalog-header {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  border-bottom: 1px solid #dfe7ef;
  margin: 0 -16px 16px;
  padding: 0 16px;
}

.catalog-switch {
  height: 64px;
  display: flex;
  align-items: stretch;
  gap: 24px;
}

.catalog-tab {
  position: relative;
  height: 64px;
  padding: 0;
  border: 0;
  background: transparent;
  color: #64748b;
  font: inherit;
  font-size: 15px;
  font-weight: 700;
  cursor: pointer;
}

.catalog-tab.active {
  color: #2563eb;
}

.catalog-tab.active::after {
  content: "";
  position: absolute;
  left: 0;
  right: 0;
  bottom: -1px;
  height: 3px;
  border-radius: 999px;
  background: #2563eb;
}

.catalog-header-actions {
  height: 64px;
  display: flex;
  align-items: center;
}

.catalog-content {
  min-height: 620px;
}

@media (max-width: 640px) {
  .catalog-header {
    height: auto;
    align-items: stretch;
    flex-direction: column;
    padding: 12px 16px;
  }

  .catalog-switch,
  .catalog-tab,
  .catalog-header-actions {
    height: 40px;
  }

  .catalog-header-actions {
    justify-content: flex-end;
  }
}
</style>
