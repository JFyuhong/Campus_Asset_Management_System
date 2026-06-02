# 校园资产借还与维修管理系统

这是一个 Java 全栈自主开发实践项目，采用前后端分离架构：

- 后端：Spring Boot 3 + Java 21 + Maven + JdbcTemplate + MySQL/H2
- 前端：Vue 3 + Vite + Element Plus + ECharts
- 数据库：默认使用 MySQL，同时保留 H2 配置便于临时演示

## 目录结构

```text
.
├── backend/                  # Spring Boot 后端
├── frontend/                 # Vue 3 前端
├── sql/init_mysql.sql        # MySQL 初始化脚本
├── docs/PROJECT_DESIGN.md    # 项目设计说明
└── requirements.md           # 课程任务书
```

## 演示账号

| 角色 | 用户名 | 密码 |
| --- | --- | --- |
| 系统管理员 | admin | admin123 |
| 资产管理员 | asset | 123456 |
| 普通用户 | student | 123456 |
| 维修人员 | repair | 123456 |

## 后端启动（默认 MySQL）

当前默认激活 `mysql` profile。首次启动前请先在 MySQL 中执行：

```powershell
mysql -u root -p < sql/init_mysql.sql
```

如果你的 MySQL 用户名/密码不是 `root/root`，请修改：

`backend/src/main/resources/application.yml`

默认连接配置：

- 数据库：`campus_asset`
- 地址：`localhost:3306`
- 用户名：`root`
- 密码：`root`

启动后端：

```powershell
cd backend
mvn spring-boot:run
```

接口地址：`http://localhost:8080/api`

## 临时使用 H2

如果没有 MySQL，也可以临时覆盖 profile 使用 H2：

```powershell
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

H2 控制台：`http://localhost:8080/h2-console`

- JDBC URL：`jdbc:h2:mem:campus_asset`
- 用户名：`sa`
- 密码：留空

## 前端启动

```powershell
cd frontend
npm install
npm run dev
```

前端地址默认是 `http://localhost:5173`。

## 构建验证

```powershell
cd backend
mvn test

cd ..\frontend
npm run build
```

> 注意：后端要求 Java 21。若 `mvn -version` 显示 Java 8，请先在当前 PowerShell 设置：
>
> ```powershell
> $env:JAVA_HOME="C:\Program Files\Java\jdk-21"
> $env:Path="$env:JAVA_HOME\bin;$env:Path"
> ```

## 已实现功能

- 用户注册登录、token 登录状态、角色区分
- 用户列表、角色分配、启用禁用
- 资产新增、编辑、删除、查询、详情、丢失登记
- 分类与位置 CRUD，并统计关联资产数量
- 借用申请、审批通过/驳回、取消申请
- 审批通过后自动生成借用记录并更新资产状态
- 归还验收、逾期天数计算、损坏后自动生成维修工单
- 维修工单创建、派单、状态更新、完成维修恢复资产状态
- 报废申请、审批通过/驳回，报废后资产不可借用
- 首页数据看板、状态占比、分类统计、借用趋势、维修统计、热门资产排行
- 表单校验、接口统一响应、业务异常提示、重要操作二次确认
