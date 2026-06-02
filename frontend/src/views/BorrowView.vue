<template>
  <section class="panel">
    <el-tabs v-model="activeTab" @tab-change="load">
      <el-tab-pane label="借用申请" name="applications">
        <el-table v-loading="loading" :data="applications" border height="600">
          <el-table-column prop="assetCode" label="资产编号" min-width="150" />
          <el-table-column prop="assetName" label="资产名称" min-width="160" />
          <el-table-column prop="applicantName" label="申请人" width="110" />
          <el-table-column prop="startDate" label="开始日期" width="120" />
          <el-table-column prop="expectedReturnDate" label="预计归还" width="120" />
          <el-table-column prop="reason" label="原因" min-width="220" show-overflow-tooltip />
          <el-table-column prop="status" label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="tag(applicationStatuses, row.status).type">{{ tag(applicationStatuses, row.status).text }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="approveComment" label="审批意见" min-width="160" show-overflow-tooltip />
          <el-table-column label="操作" width="180" fixed="right">
            <template #default="{ row }">
              <div class="table-actions">
                <el-tooltip v-if="canApprove" content="通过">
                  <el-button :icon="Check" circle type="success" :disabled="row.status !== 'PENDING'" @click="openApproval(row, 'APPROVE')" />
                </el-tooltip>
                <el-tooltip v-if="canApprove" content="驳回">
                  <el-button :icon="Close" circle type="danger" :disabled="row.status !== 'PENDING'" @click="openApproval(row, 'REJECT')" />
                </el-tooltip>
                <el-tooltip content="取消">
                  <el-button :icon="CircleClose" circle :disabled="row.status !== 'PENDING'" @click="cancel(row)" />
                </el-tooltip>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="借用记录" name="records">
        <el-table v-loading="loading" :data="records" border height="600">
          <el-table-column prop="assetCode" label="资产编号" min-width="150" />
          <el-table-column prop="assetName" label="资产名称" min-width="160" />
          <el-table-column prop="borrowerName" label="借用人" width="110" />
          <el-table-column prop="borrowDate" label="借用日期" width="120" />
          <el-table-column prop="expectedReturnDate" label="预计归还" width="120" />
          <el-table-column prop="actualReturnDate" label="实际归还" width="120" />
          <el-table-column prop="overdueDays" label="逾期天数" width="100" />
          <el-table-column label="实时提醒" width="120">
            <template #default="{ row }">
              <el-tag v-if="row.runtimeOverdue" type="danger">已逾期 {{ row.runtimeOverdueDays }} 天</el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column prop="returnStatus" label="状态" width="110">
            <template #default="{ row }">
              <el-tag :type="tag(returnStatuses, row.returnStatus).type">{{ tag(returnStatuses, row.returnStatus).text }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="170" fixed="right">
            <template #default="{ row }">
              <el-tooltip v-if="!canApprove" content="申请归还">
                <el-button :icon="Finished" circle type="primary" :disabled="row.returnStatus !== 'BORROWING'" @click="submitReturnRequest(row)" />
              </el-tooltip>
              <el-tooltip v-if="canApprove" content="归还验收">
                <el-button :icon="Finished" circle type="primary" :disabled="!['BORROWING', 'RETURN_REQUESTED'].includes(row.returnStatus)" @click="openReturn(row)" />
              </el-tooltip>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="approvalDialog" :title="approvalForm.action === 'APPROVE' ? '审批通过' : '审批驳回'" width="520px">
      <el-form :model="approvalForm" label-width="86px">
        <el-form-item label="申请">
          <el-input :model-value="selected?.assetName" disabled />
        </el-form-item>
        <el-form-item label="意见">
          <el-input v-model="approvalForm.comment" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approvalDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitApproval">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="returnDialog" title="归还验收" width="540px">
      <el-form ref="returnRef" :model="returnForm" :rules="returnRules" label-width="96px">
        <el-form-item label="资产">
          <el-input :model-value="selected?.assetName" disabled />
        </el-form-item>
        <el-form-item label="验收结果" prop="checkResult">
          <el-radio-group v-model="returnForm.checkResult">
            <el-radio-button label="GOOD">完好</el-radio-button>
            <el-radio-button label="DAMAGED">损坏</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="损坏说明">
          <el-input v-model="returnForm.damageDescription" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="returnDialog = false">取消</el-button>
        <el-button type="primary" :icon="Finished" :loading="saving" @click="submitReturn">确认归还</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Check, CircleClose, Close, Finished } from '@element-plus/icons-vue'
import {
  approveBorrow,
  cancelBorrow,
  fetchApplications,
  fetchBorrowRecords,
  requestReturn,
  returnCheck
} from '../api/modules'
import { useAuthStore } from '../store/auth'
import { applicationStatuses, returnStatuses, tag } from '../utils/dictionaries'

const activeTab = ref('applications')
const loading = ref(false)
const saving = ref(false)
const applications = ref([])
const records = ref([])
const auth = useAuthStore()
const selected = ref(null)
const approvalDialog = ref(false)
const returnDialog = ref(false)
const returnRef = ref()
const approvalForm = reactive({ action: 'APPROVE', comment: '' })
const returnForm = reactive({ checkResult: 'GOOD', damageDescription: '' })
const returnRules = {
  checkResult: [{ required: true, message: '请选择验收结果', trigger: 'change' }]
}
const canApprove = computed(() => ['ADMIN', 'ASSET_MANAGER'].includes(auth.user?.roleCode))

const load = async () => {
  loading.value = true
  try {
    if (activeTab.value === 'applications') {
      applications.value = await fetchApplications()
    } else {
      records.value = await fetchBorrowRecords()
    }
  } finally {
    loading.value = false
  }
}

const openApproval = (row, action) => {
  selected.value = row
  Object.assign(approvalForm, { action, comment: action === 'APPROVE' ? '同意借用' : '' })
  approvalDialog.value = true
}

const submitApproval = async () => {
  saving.value = true
  try {
    await approveBorrow(selected.value.id, approvalForm)
    ElMessage.success('审批完成')
    approvalDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

const cancel = async (row) => {
  await ElMessageBox.confirm(`确认取消 ${row.assetName} 的借用申请？`, '二次确认', { type: 'warning' })
  await cancelBorrow(row.id)
  ElMessage.success('已取消')
  load()
}

const openReturn = (row) => {
  selected.value = row
  Object.assign(returnForm, { checkResult: 'GOOD', damageDescription: '' })
  returnDialog.value = true
}

const submitReturnRequest = async (row) => {
  await ElMessageBox.confirm(`确认申请归还 ${row.assetName}？`, '申请归还', { type: 'info' })
  await requestReturn(row.id)
  ElMessage.success('已提交归还申请，等待管理员验收')
  load()
}

const submitReturn = async () => {
  await returnRef.value.validate()
  saving.value = true
  try {
    await returnCheck(selected.value.id, returnForm)
    ElMessage.success('归还验收完成')
    returnDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
