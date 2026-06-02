<template>
  <section class="panel">
    <el-table v-loading="loading" :data="users" border height="640">
      <el-table-column prop="username" label="用户名" min-width="120" />
      <el-table-column prop="realName" label="姓名" min-width="120" />
      <el-table-column prop="phone" label="手机号" min-width="140" />
      <el-table-column prop="email" label="邮箱" min-width="180" />
      <el-table-column prop="roleCode" label="角色" width="130">
        <template #default="{ row }">{{ roleNames[row.roleCode] || row.roleCode }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ENABLED' ? 'success' : 'danger'">{{ row.status === 'ENABLED' ? '启用' : '禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="110" fixed="right">
        <template #default="{ row }">
          <el-tooltip content="编辑">
            <el-button :icon="Edit" circle type="primary" @click="openEdit(row)" />
          </el-tooltip>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" title="编辑用户" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" />
        </el-form-item>
        <el-form-item label="角色" prop="roleCode">
          <el-select v-model="form.roleCode" style="width: 100%">
            <el-option v-for="role in roles" :key="role.code" :label="role.name" :value="role.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio-button label="ENABLED">启用</el-radio-button>
            <el-radio-button label="DISABLED">禁用</el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Edit } from '@element-plus/icons-vue'
import { fetchRoles, fetchUsers, updateUser } from '../api/modules'
import { roleNames } from '../utils/dictionaries'

const loading = ref(false)
const saving = ref(false)
const users = ref([])
const roles = ref([])
const dialog = ref(false)
const formRef = ref()
const form = reactive({ id: null, realName: '', phone: '', email: '', roleCode: 'USER', status: 'ENABLED' })
const rules = {
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  roleCode: [{ required: true, message: '请选择角色', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const load = async () => {
  loading.value = true
  try {
    const [userRows, roleRows] = await Promise.all([fetchUsers(), fetchRoles()])
    users.value = userRows
    roles.value = roleRows
  } finally {
    loading.value = false
  }
}

const openEdit = (row) => {
  Object.assign(form, row)
  dialog.value = true
}

const save = async () => {
  await formRef.value.validate()
  saving.value = true
  try {
    await updateUser(form.id, form)
    ElMessage.success('保存成功')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
