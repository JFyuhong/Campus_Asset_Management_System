# 测试报告

## 1. 测试环境

- 后端：Spring Boot 3 + Java 21 + H2
- 前端：Vue 3 + Vite
- 测试命令：

```powershell
cd backend
mvn test

cd ..\frontend
npm run build
```

## 2. 自动化测试

已新增测试文件：

`backend/src/test/java/com/campus/asset/CampusAssetFlowTests.java`

覆盖用例：

| 编号 | 测试目标 | 预期结果 | 实际结果 |
|---|---|---|---|
| T01 | 错误密码登录 | 返回业务异常“用户名或密码错误” | 通过 |
| T02 | 普通用户提交借用，管理员审批通过 | 自动生成借用记录，资产变为借用中，用户收到通知 | 通过 |
| T03 | 损坏归还验收 | 资产进入维修中，维修次数增加 | 通过 |

后端测试结果：

```text
BUILD SUCCESSFUL
```

## 3. 前端构建测试

前端构建结果：

```text
npm run build
✓ built
```

说明：构建过程中 Vite 提示 chunk 较大，这是 Element Plus 与 ECharts 后台系统常见体积提示，不影响运行。

## 4. 关键人工验收场景

| 场景 | 操作账号 | 验收点 |
|---|---|---|
| 角色菜单 | admin/asset/student/repair | 不同角色看到不同菜单和按钮 |
| 借用流程 | student + asset | 申请、审批、生成记录、资产状态变化 |
| 归还流程 | student + asset | 用户申请归还，管理员验收 |
| 损坏归还 | asset | 自动生成维修工单，资产进入维修中 |
| 生命周期 | asset/admin | 资产详情可查看时间线 |
| 通知中心 | 四类账号 | 审批、逾期、维修、归还产生通知 |
| 资产标签 | 登录用户 | 资产详情显示二维码标签，可打印 |
| 盘点任务 | asset/admin | 创建盘点任务，登记正常/缺失/损坏/位置不符 |
| 统计分析 | asset/admin | 高风险资产、周转率、维修费用趋势可见 |
