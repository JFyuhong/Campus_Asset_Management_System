# 接口文档（升级版）

统一前缀：`http://localhost:8080/api`

统一响应：

```json
{ "code": 200, "message": "success", "data": {} }
```

除 `/auth/login`、`/auth/register` 外，均需请求头：

```http
Authorization: Bearer <token>
```

## 1. 登录认证

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/auth/login` | 登录，返回 token 和用户信息 |
| POST | `/auth/register` | 注册普通用户 |
| POST | `/auth/logout` | 退出登录 |
| GET | `/auth/me` | 当前登录用户 |

## 2. 资产管理

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/assets` | 登录用户 | 资产列表，支持分页和高级筛选 |
| GET | `/assets/{id}` | 登录用户 | 资产详情，含借用历史、维修历史、生命周期 |
| GET | `/assets/qr/{qrCode}` | 登录用户 | 二维码/资产编号查询资产 |
| POST | `/assets` | ADMIN/ASSET_MANAGER | 新增资产 |
| PUT | `/assets/{id}` | ADMIN/ASSET_MANAGER | 编辑资产 |
| DELETE | `/assets/{id}` | ADMIN/ASSET_MANAGER | 删除资产 |
| POST | `/assets/{id}/lost` | ADMIN/ASSET_MANAGER | 登记丢失 |
| GET | `/assets/export` | 登录用户 | 按筛选条件导出 CSV |
| POST | `/assets/import` | ADMIN/ASSET_MANAGER | CSV 批量导入 |

资产列表新增查询参数：

`keyword,status,categoryId,locationId,healthMin,healthMax,purchaseStart,purchaseEnd,valueMin,valueMax,sortBy,sortOrder,page,pageSize`

## 3. 借用与归还

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/borrow-applications` | 登录用户 | 普通用户只看自己，管理员看全部 |
| POST | `/borrow-applications` | 登录用户 | 提交借用申请 |
| POST | `/borrow-applications/{id}/approval` | ADMIN/ASSET_MANAGER | 审批通过/驳回 |
| POST | `/borrow-applications/{id}/cancel` | 申请人或管理员 | 取消待审批申请 |
| GET | `/borrow-records` | 登录用户 | 普通用户只看自己，管理员看全部 |
| POST | `/borrow-records/{id}/return-request` | 借用人 | 申请归还 |
| POST | `/borrow-records/{id}/return-check` | ADMIN/ASSET_MANAGER | 归还验收 |

## 4. 维修、报废、通知、盘点

| 模块 | 接口 | 说明 |
|---|---|---|
| 维修 | `/repair-orders` | 维修人员只看分配给自己的工单 |
| 报废 | `/scrap-records` | 报废申请与审批 |
| 通知 | `/notifications` | 通知列表、未读数、标记已读 |
| 盘点 | `/inventory/tasks` | 创建盘点任务、查看任务 |
| 盘点 | `/inventory/tasks/{id}/items` | 查看盘点明细 |
| 盘点 | `/inventory/items/{id}` | 登记盘点结果 |

## 5. 统计分析

`GET /statistics/dashboard`

返回资产总览、状态分布、分类统计、借用趋势、维修统计、热门资产、高风险资产、分类价值、维修费用趋势、周转率排行、逾期排行、操作日志。
