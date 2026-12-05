# 智能银行营业厅排队叫号系统

> Java 综合实训项目 —— 基于 Swing 的桌面端排队叫号模拟系统
> 开发过程中使用 Claude Code 辅助编码与调试

一个模拟银行营业厅排队叫号全流程的桌面应用：系统按固定比例自动生成三类客户（普通 / 特殊 / VIP）取号排队，6 个业务窗口通过多线程自动（或手动）叫号、语音播报、模拟办理业务，并将取号记录、业务明细、每日统计落库到 MySQL。

---

## 一、功能特性

| 模块 | 说明 |
| --- | --- |
| 客户取号 | 三类客户按 **普通 : 特殊 : VIP = 6 : 3 : 1** 的比例自动生成（每 1s / 3s / 6s 各生成一个），展示号形如 `A001` / `B001` / `V001` |
| 排队队列 | 三条独立线程安全队列实时展示在界面左侧（普通 / 特殊群体 / VIP 通道） |
| 窗口服务 | 6 个窗口：1~4 号普通窗口、5 号特殊窗口、6 号 VIP 窗口；各自按「本类型优先、其余类型兜底」的优先级取号，办理时长随机 2~10 秒 |
| 叫号模式 | **自动叫号**（后台线程循环取号）与**手动叫号**（点击窗口按钮拉取客户）可随时切换 |
| 语音播报 | 调用 Windows SAPI 语音引擎播报「请 A001 号用户到第 1 窗口办理业务」，支持一键静音 |
| LED 大屏 | 顶部仿真 LED 屏滚动提示系统状态 |
| 实时看板 | 各类型「已服务 X 人（等待 Y 人）」+ 今日接待总数，每秒刷新 |
| 数据落库 | 客户取号、业务办理明细、每日汇总统计三张表持久化，日志同时输出到控制台与 `logs/queue-system.log` |

---

## 二、技术栈

| 分类 | 技术 | 版本 / 说明 |
| --- | --- | --- |
| 语言 | Java | JDK 17 |
| 界面 | Java Swing | `JFrame` / `JList` / `JPanel` / `Timer` |
| 数据库 | MySQL | 8.x，驱动 `mysql-connector-j 9.7.0` |
| 数据访问 | 原生 JDBC | `PreparedStatement`，手写 DAO 层 |
| 并发 | JUC | `ThreadPoolExecutor`、`ScheduledExecutorService`、`LinkedBlockingQueue`、`AtomicInteger/AtomicLong`、`ConcurrentHashMap`、`volatile` |
| 日志 | Log4j2 | 2.26.0（api / core） |
| 语音 | Jacob + Windows SAPI | `jacob.jar 1.21` + `jacob-1.21-x64.dll`（仅支持 Windows） |
| 构建 | 无（原生工程） | 依赖 jar 手动置于 `lib/`，由 IDE 管理 |
| 工具 | IntelliJ IDEA、Git | — |

---

## 三、项目结构

```
QueueCallingSystem/
├── src/main/java/
│   ├── App.java                      # 程序入口（默认包）
│   ├── view/
│   │   └── BankQueueSystemUI.java    # Swing 主界面：LED屏/队列/窗口卡片/统计/日志
│   ├── thread/
│   │   ├── ThreadPoolManager.java    # 线程池单例（调度池3 + 固定池6）
│   │   ├── ThreadStarter.java        # 线程统一启停入口，生成间隔配置
│   │   ├── CustomerGenerateTask.java # 定时生成客户任务
│   │   └── WindowServiceTask.java    # 窗口后台循环：叫号 → 办理 → 归档
│   ├── service/
│   │   ├── QueueMachineService.java  # 叫号机核心接口（+ ServedCounts / WindowStatusInfo 内部类）
│   │   ├── CustomerService.java / BusinessRecordService.java / DailyStatService.java
│   │   └── impl/                     # 各接口实现
│   ├── dao/
│   │   ├── BaseDao.java              # 通用 executeUpdate
│   │   ├── CustomerDao.java / BusinessRecordDao.java / DailyStatDao.java
│   ├── model/
│   │   ├── Customer.java / BusinessRecord.java / DailyStat.java
│   │   └── enums/BusinessTypeEnum.java  # 普通A / 特殊B / VIP V
│   └── utils/
│       ├── DBUtil.java               # JDBC 连接与资源关闭
│       ├── QueueMachineSingleton.java# 叫号机全局单例
│       ├── VoiceUtil.java            # Jacob 语音播报（自动匹配 x64/x86 DLL）
│       ├── DateUtil.java             # ThreadLocal<SimpleDateFormat> 线程安全格式化
│       └── LogUtil.java              # Log4j2 封装
├── src/main/resources/log4j2.xml     # 控制台 + 按天滚动的文件日志
├── lib/                              # 第三方 jar（MySQL 驱动、Log4j2、Jacob）
├── jacob-1.21-x64.dll / -x86.dll     # Jacob 本地库
├── queue_call_system.sql             # 建库建表脚本
└── QueueCallingSystem.iml            # IDEA 模块配置
```

**分层**：`view`（界面）→ `service`（业务）→ `dao`（数据访问）→ `model`（实体），`thread` 负责并发调度，`utils` 为横切工具。

---

## 四、数据库设计

库名 `queue_call_system`，脚本见 [`queue_call_system.sql`](./queue_call_system.sql)。

| 表 | 说明 | 关键字段 |
| --- | --- | --- |
| `customer` | 客户取号信息 | `customer_serial`(PK，毫秒时间戳+原子序号)、`show_no`(A001/B001/V001)、`business_type` ENUM('普通','特殊','VIP')、`get_no_time` |
| `business_record` | 业务办理明细 | `business_id`(PK)、`window_id`(1~6)、`customer_serial`、`service_duration`(秒)、`call_time`、`finish_time`、`record_date` |
| `daily_stat` | 每日汇总统计 | `stat_date`(唯一)、`total_count`、`normal_count`、`special_count`、`vip_count` |

---

## 五、运行流程

### 1. 环境准备

- **JDK 17**（项目 language level 为 17）
- **MySQL 8.x**，服务已启动
- **Windows 系统**（语音播报依赖 Windows SAPI；非 Windows 下语音会自动静默跳过，不影响其他功能）
- IntelliJ IDEA（推荐）

### 2. 初始化数据库

```bash
mysql -u root -p < queue_call_system.sql
```

脚本会自动创建 `queue_call_system` 库与三张表。

### 3. 修改数据库连接

数据库连接信息**硬编码**在 `src/main/java/utils/DBUtil.java`，运行前按本机情况修改：

```java
private static final String URL = "jdbc:mysql://127.0.0.1:3306/queue_call_system?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8&allowPublicKeyRetrieval=true";
private static final String USER = "root";
private static final String PASSWORD = "131452";   // ← 改成你的密码
```

### 4. 导入并配置工程

1. IDEA 选择 **Open** 打开项目根目录
2. `File → Project Structure → Project`，SDK 选 **17**
3. `Project Structure → Libraries` 中确认 `lib` 已作为项目库引入（`.iml` 已配置好，一般自动识别）
4. 确认 `src/main/java` 为 Source 目录、`src/main/resources` 为 Resources 目录

### 5. 启动

运行 `src/main/java/App.java` 的 `main` 方法（右键 → Run 'App.main()'）。

若使用命令行（工作目录必须是项目根目录，以便找到 DLL 与输出日志）：

```bash
javac -encoding UTF-8 -cp "lib/*" -d out src/main/java/*.java src/main/java/**/*.java
java -cp "out;lib/*;src/main/resources" App
```

### 6. 操作界面

1. 点击 **「启动系统」** —— 客户开始自动取号，6 个窗口自动叫号，LED 屏与日志开始滚动
2. 点击 **「停止自动叫号」** —— 窗口停止自动取号（客户继续排队），6 个「窗口 N 手动叫号」按钮变为可用，可手动为指定窗口分配客户（固定 3 秒办结）
3. **「关闭音量 / 开启音量」** —— 切换语音播报
4. **「隐藏日志 / 显示日志」** —— 折叠底部流水日志面板
5. **「停止系统」** —— 关闭线程池并清空队列；稍等约 5 秒后可再次启动

### 7. 查看运行结果

- 界面底部「叫号流转系统实时日志」面板
- 控制台输出
- 日志文件：`logs/queue-system.log`（按天滚动）
- 数据库：`SELECT * FROM business_record;` / `SELECT * FROM daily_stat;`

---

## 六、核心设计要点

**1. 单例模式**
- `QueueMachineSingleton`：全局唯一叫号机实例，所有线程（生成任务、窗口任务、UI）共享同一份队列与计数器
- `ThreadPoolManager`：全局唯一线程池管理器

**2. 多线程与线程池**

```
ScheduledExecutorService(3)        ThreadPoolExecutor(6)
 ├─ 普通客户生成（每 1s）            ├─ 窗口1  ├─ 窗口4
 ├─ 特殊客户生成（每 3s）            ├─ 窗口2  ├─ 窗口5(特殊)
 └─ VIP 客户生成（每 6s）            ├─ 窗口3  └─ 窗口6(VIP)
```

窗口任务采用**非阻塞取号**（`poll()` 而非 `take()`），队列为空时短暂休眠后重试，避免线程阻塞闲置；支持 `stop()`（中断，立即退出）与 `softStop()`（软停止，办完当前客户后退出）两种停止方式。

**3. 线程安全**
- 队列：`LinkedBlockingQueue`
- 计数器：`AtomicInteger` / `AtomicLong`（流水号 = 毫秒时间戳 + 原子自增序号，杜绝多线程碰撞与重启后主键冲突）
- 窗口状态：`ConcurrentHashMap`
- 运行标志：`volatile`
- 日期格式化：`ThreadLocal<SimpleDateFormat>`
- DAO 全部使用局部变量，无共享连接

**4. 窗口取号优先级**

| 窗口 | 取号顺序 |
| --- | --- |
| 1~4 号（普通） | 普通 → 特殊 → VIP |
| 5 号（特殊） | 特殊 → VIP → 普通 |
| 6 号（VIP） | VIP → 特殊 → 普通 |

**5. 语音播报**
COM 对象 `Sapi.SpVoice` 在**专用单线程执行器**中创建，避免跨线程 STA 编组问题；使用 `SVSFlagsAsync` 异步播报，不阻塞窗口线程；DLL 加载失败时静默降级并打印排查指引。

---

## 七、常见问题

| 现象 | 排查方向 |
| --- | --- |
| 启动报 `MySQL驱动加载失败` | `lib` 未加入 classpath，或 JDK 版本过低 |
| 客户取号全部失败 / 日志「客户入库失败」 | 数据库连接失败：检查 MySQL 是否启动、`DBUtil` 账号密码、库表是否已创建 |
| 没有语音播报 | ① JVM 位数与 DLL 不匹配（`System.getProperty("os.arch")` 为准，64 位需 `jacob-1.21-x64.dll`）；② Windows 未安装 SAPI 语音引擎（控制面板 → 语音识别 → 文本到语音转换）；③ DLL 需放在项目根目录或 `JDK/bin`，或加 VM 参数 `-Djava.library.path=.` |
| 中文乱码 | 确认 IDE 文件编码为 UTF-8，JDBC URL 含 `characterEncoding=UTF-8` |
| 停止系统后立即启动无反应 | 线程池关闭需等待最多 5 秒，界面已做防竞态处理，按钮恢复后即可重启 |

---

## 八、备注

- `lib/log4j-jdbc-dbcp2-2.26.0.jar` 为预留依赖，当前代码未使用连接池。
- 数据库账号密码写在源码中属于实训场景的简化做法，实际项目应抽到配置文件或环境变量。
