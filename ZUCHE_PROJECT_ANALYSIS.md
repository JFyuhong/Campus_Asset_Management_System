# 租车系统项目分析

## 1. 项目概述

该项目是一个 Java 租车管理系统，核心目标是管理车辆信息、执行租车/还车流程、计算租赁费用，并保存车辆与租赁记录数据。

当前代码同时保留了三种使用形态：

- 命令行入口：`com.rental.ui.Main`
- 单机 Swing 图形界面：`com.rental.ui.swing.SwingUI`
- 前后端分离版本：`com.rental.server.ServerApp` + `com.rental.client.ui.ClientUI`

从源码结构看，项目已经从早期文件存储演进到 MySQL + JDBC 持久化。`JsonFileStorage`、`data/*.json` 和 `DataMigration` 主要用于兼容旧数据和迁移。

## 2. 项目目录结构

```text
zuche/
├── src/                         # Java 源码和数据库配置
│   ├── db.properties             # JDBC 数据库连接配置
│   └── com/rental/
│       ├── model/                # 数据模型
│       ├── strategy/             # 折扣策略
│       ├── service/              # 业务服务
│       ├── repository/           # 数据持久化和数据库初始化
│       ├── protocol/             # 客户端/服务端通信协议
│       ├── server/               # Socket 服务端
│       ├── client/               # Socket 客户端和客户端 Swing UI
│       └── ui/                   # 命令行入口和单机 Swing UI
├── data/                         # 旧版 JSON/二进制数据文件
├── lib/                          # 第三方 JAR 依赖
├── bin/                          # javac 编译输出
├── out/                          # IDE 编译输出
├── target/                       # 另一套编译输出目录
├── docs/                         # 项目文档
├── diagrams/                     # Mermaid 图和导出的 PNG 图
├── scripts/                      # 文档/图表生成脚本
├── node_modules/                 # 文档脚本依赖
├── compile.bat                   # Windows 编译脚本
└── zuche.iml                     # IntelliJ IDEA 项目文件
```

## 3. 核心源码模块

### 3.1 数据模型层：`model`

- `Vehicle`：车辆实体，字段包括 `id`、`type`、`model`、`dailyRent`、`status`。
- `RentalRecord`：租赁记录实体，字段包括记录 ID、车辆信息、客户姓名、日租金、租赁天数、总费用、租赁时间、归还时间和状态。

主要状态值：

- 车辆状态：`可租赁`、`已租赁`
- 租赁记录状态：`租用中`、`已归还`

### 3.2 折扣策略层：`strategy`

该模块使用策略模式计算不同车型的折扣率。

- `DiscountStrategy`：折扣策略接口。
- `DiscountStrategyFactory`：根据车辆类型返回对应策略。
- `CarDiscountStrategy`：轿车折扣策略。
- `BusDiscountStrategy`：客车折扣策略。
- `TruckDiscountStrategy`：卡车折扣策略。
- `DefaultDiscountStrategy`：未知车型默认不打折。

折扣规则摘要：

| 车型 | 租赁天数规则 | 折扣 |
| --- | --- | --- |
| 轿车 | `> 150` / `> 30` / `> 7` | 7 折 / 8 折 / 9 折 |
| 客车 | `>= 150` / `>= 30` / `>= 7` / `>= 3` | 6 折 / 7 折 / 8 折 / 9 折 |
| 卡车 | `> 30` / `> 15` / `> 7` | 75 折 / 85 折 / 95 折 |

### 3.3 业务服务层：`service`

- `RentalCalculator`：租赁费用计算工具，公式为 `日租金 × 天数 × 折扣率`，结果四舍五入为整数。
- `VehicleManager`：旧版车辆管理服务，保留 `initializeVehicles()`、`getAvailableVehicles()`、`updateVehicleStatus()` 等接口。虽然注释中还提到文件加载，但当前底层实际调用的是 JDBC 仓库兼容方法。
- `VehicleService`：新版车辆业务服务，面向服务端接口，支持查询、添加、更新、删除车辆，以及初始化默认车辆数据。
- `RentalService`：租赁业务服务，负责租车、还车、查询租赁记录，并同步更新车辆状态。

默认车辆数据包括 7 辆车：3 辆轿车、2 辆客车、2 辆卡车。

### 3.4 数据访问层：`repository`

- `DBConnectionManager`：数据库连接池管理器，从 `db.properties` 读取 MySQL 连接配置。
- `DatabaseInitializer`：创建 `vehicles` 和 `rental_records` 两张表。
- `VehicleRepository`：车辆表的 CRUD 操作。
- `RentalRepository`：租赁记录表的 CRUD 和当前租赁记录查询。
- `JsonFileStorage`：旧版 JSON 文件读写工具。
- `DataMigration`：将 `data/vehicles.json` 和 `data/rentals.json` 迁移到 MySQL。

当前主要数据表：

- `vehicles`：保存车辆 ID、类型、车型、日租金、状态。
- `rental_records`：保存租赁记录、客户、费用、租赁/归还时间和状态。

### 3.5 通信协议层：`protocol`

客户端和服务端通过 TCP Socket 传输 JSON 消息。

- `MessageType`：定义请求类型，例如查询车辆、租车、还车、查询租赁记录等。
- `Message`：统一消息封装，包含 `type`、`requestId`、`timestamp`、`data`。
- `ApiResponse`：统一响应封装，包含成功状态、响应码、消息、数据和请求 ID。

支持的主要消息类型：

- `QUERY_VEHICLES`
- `GET_VEHICLE`
- `ADD_VEHICLE`
- `UPDATE_VEHICLE`
- `DELETE_VEHICLE`
- `RENT_VEHICLE`
- `RETURN_VEHICLE`
- `QUERY_RENTALS`
- `RESPONSE`

### 3.6 服务端模块：`server`

- `ServerApp`：服务端入口，监听 `8888` 端口，启动时初始化数据库表和默认车辆数据。
- `ClientHandler`：处理单个客户端连接，解析请求并调用 `VehicleService`、`RentalService`。
- `ThreadPoolManager`：固定大小线程池，默认 10 个线程。

服务端主流程：

1. 读取数据库配置。
2. 初始化数据库表。
3. 初始化默认车辆数据。
4. 监听 `8888` 端口。
5. 每个客户端连接交给线程池处理。
6. 返回 JSON 格式响应。

### 3.7 客户端模块：`client`

- `SocketClient`：封装 Socket 请求，提供查询车辆、租车、还车、查询租赁记录等方法。
- `ClientUI`：客户端 Swing 入口。
- `ClientMainFrame`：客户端主窗口，包含车辆列表和租赁记录两个标签页。

客户端核心功能：

- 检查服务端连接状态。
- 查看车辆列表。
- 查看车辆详情。
- 输入客户姓名和租赁天数进行租车。
- 查询租赁记录。
- 对 `租用中` 的记录执行还车。

### 3.8 单机 UI 模块：`ui`

- `Main`：命令行版本入口，支持查看可租赁车辆、选择车辆、输入天数、计算费用。
- `SwingUI`：单机 Swing 入口。
- `MainFrame`：单机主窗口，展示车辆表格，并提供租车、还车、刷新。
- `RentalDialog`：输入租赁天数并计算费用。
- `FeeDetailDialog`：展示费用详情，确认后把车辆状态改为 `已租赁`。
- `TableModel`：Swing 表格数据模型。

需要注意：单机 Swing 版本的租车确认只更新车辆状态，没有写入 `rental_records` 租赁记录表；完整租赁记录能力主要在客户端/服务端版本中实现。

## 4. 核心业务流程

### 4.1 车辆查询流程

1. UI 发起车辆查询。
2. 服务层调用 `VehicleRepository`。
3. 仓库层通过 JDBC 查询 `vehicles` 表。
4. 返回 `Vehicle` 列表。
5. UI 表格刷新显示。

### 4.2 租车流程

1. 用户选择状态为 `可租赁` 的车辆。
2. 输入客户姓名和租赁天数。
3. `RentalCalculator` 根据车型和天数计算折扣后费用。
4. `RentalService` 创建 `RentalRecord`。
5. 租赁记录保存到 `rental_records` 表。
6. 车辆状态更新为 `已租赁`。
7. 客户端刷新车辆列表和租赁记录。

### 4.3 还车流程

1. 用户选择状态为 `租用中` 的租赁记录。
2. `RentalService` 查找车辆当前租赁记录。
3. 更新租赁记录状态为 `已归还`，写入归还时间。
4. 更新车辆状态为 `可租赁`。
5. 客户端刷新数据。

## 5. 数据与依赖

项目未使用 Maven 或 Gradle 管理 Java 依赖，当前依赖手动放在 `lib/` 目录：

- `gson-2.10.1.jar`：JSON 序列化与反序列化。
- `mysql-connector-j-8.0.33.jar`：MySQL JDBC 驱动。

数据库配置位于 `src/db.properties`，当前配置连接本机 MySQL：

```properties
jdbc.url=jdbc:mysql://localhost:3306/zuche?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false
jdbc.username=root
jdbc.password=root
```

运行时 `db.properties` 必须位于 classpath 根目录，例如 `bin/db.properties`。当前仓库中已经存在 `bin/db.properties`，但如果清空后重新编译，需要额外复制该配置文件。

## 6. 编译与运行入口

### 6.1 编译

Windows 下可以使用：

```bat
compile.bat
```

或手动执行类似命令：

```bat
javac -encoding UTF-8 -cp "lib/*" -d bin src\com\rental\...\*.java
```

### 6.2 推荐运行方式：客户端/服务端

先创建数据库：

```sql
CREATE DATABASE IF NOT EXISTS zuche CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

启动服务端：

```bat
java -cp "bin;lib/*" com.rental.server.ServerApp
```

启动客户端：

```bat
java -cp "bin;lib/*" com.rental.client.ui.ClientUI
```

### 6.3 其他入口

命令行版本：

```bat
java -cp "bin;lib/*" com.rental.ui.Main
```

单机 Swing 版本：

```bat
java -cp "bin;lib/*" com.rental.ui.swing.SwingUI
```

数据迁移工具：

```bat
java -cp "bin;lib/*" com.rental.repository.DataMigration
```

## 7. 当前项目特点

- 分层结构清晰，包含模型层、策略层、服务层、仓库层、协议层、服务端和客户端 UI。
- 租金计算使用策略模式，扩展新车型折扣规则较方便。
- 新版主路径采用 MySQL 持久化，支持车辆和租赁记录长期保存。
- 客户端/服务端通过 Socket + JSON 通信，具备基础前后端分离形态。
- 服务端使用线程池处理客户端连接，支持一定并发访问。
- 保留旧版命令行和单机 Swing 入口，便于演示基础流程。

## 8. 需要注意的问题

- `docs/RUN_INSTRUCTIONS.md` 写的是 JDK 1.8 或更高，但源码中 `VehicleService`、`DataMigration` 使用了 `List.of(...)`，实际需要 JDK 9+；如果必须兼容 JDK 8，需要改为 `Arrays.asList(...)` 等写法。
- `VehicleManager` 的注释仍描述为文件加载，但底层 `VehicleRepository` 已改为 JDBC，存在文档和实现不完全一致的问题。
- 单机 Swing 版本租车只更新车辆状态，不创建租赁记录；如果需要完整业务闭环，应优先使用客户端/服务端版本。
- `compile.bat` 只编译 Java 文件，不会自动复制 `src/db.properties` 到 `bin/`；干净环境运行前需要手动处理资源文件。
- `DatabaseInitializer.tableExists()` 中数据库名写死为 `zuche`，如果修改连接到其他库，需要同步调整。
- 服务端 `while (true)` 持续监听，当前没有优雅关闭机制。
- 仓库中同时存在 `bin/`、`out/`、`target/` 多套编译产物，容易造成运行时版本不一致；开发时建议明确使用一套输出目录。

## 9. 总结

该项目是一个面向课程设计或小型演示场景的租车管理系统。核心功能已经覆盖车辆查询、车辆状态管理、租金计算、租车、还车、租赁记录保存和客户端/服务端通信。推荐以 `ServerApp` + `ClientUI` 作为主运行路径，因为这条路径的数据记录最完整，也最符合当前项目的 MySQL 持久化设计。
