# 数据库设计说明

## 1. 核心表

| 表名 | 说明 |
|---|---|
| `roles` | 角色信息 |
| `users` | 用户信息 |
| `asset_categories` | 资产分类 |
| `asset_locations` | 存放位置 |
| `assets` | 资产主表 |
| `borrow_applications` | 借用申请 |
| `borrow_records` | 借用记录 |
| `repair_orders` | 维修工单 |
| `scrap_records` | 报废记录 |
| `operation_logs` | 操作日志 |

## 2. 升级新增表

| 表名 | 说明 | 设计价值 |
|---|---|---|
| `asset_status_events` | 资产生命周期时间线 | 追踪从入库、借用、归还、维修到报废的完整轨迹 |
| `notifications` | 通知中心 | 支持审批结果、逾期、维修、归还等业务提醒 |
| `inventory_tasks` | 盘点任务 | 支持真实资产盘点场景 |
| `inventory_items` | 盘点明细 | 记录每个资产的盘点状态和异常说明 |

## 3. 关键状态枚举

### 资产状态

- `AVAILABLE`：可借用
- `PENDING`：审批中
- `BORROWED`：借用中
- `REPAIRING`：维修中
- `SCRAPPED`：已报废
- `LOST`：已丢失

### 借用记录状态

- `BORROWING`：借用中
- `RETURN_REQUESTED`：已申请归还，待验收
- `RETURNED`：已归还
- `OVERDUE_RETURNED`：逾期归还

### 盘点状态

- `UNCHECKED`：未盘点
- `NORMAL`：正常
- `MISSING`：缺失
- `DAMAGED`：损坏
- `LOCATION_MISMATCH`：位置不符

## 4. 业务闭环

资产主线：

```text
入库 → 借用申请 → 审批通过 → 借出 → 申请归还 → 归还验收
     → 完好恢复可借 / 损坏进入维修 / 无法维修进入报废
```

每次关键状态变化都会写入 `asset_status_events`，用于资产详情页的生命周期展示。
