# daily-advance

考研每日推进系统 —— 像背单词那样每天推进，但为 408 / 数学一 / 政治这类"理解型学科"重新设计了打卡机制。

个人自用，移动端优先。

## 核心机制：任务包驱动型打卡

背单词按"数量"打卡（今天背了 100 词），但一个 408 知识点要吃透 3 分钟，数量没有可比性。所以这里采用**任务包驱动**：

- 首页顶部切换科目（408 / 数学一 / 政治），**每科独立任务包、独立打卡、独立连续天数**
- 每天首次打开某科自动生成该科任务包，含三部分：
  - **到期复习**（必做）：按 1/3/7/14/30/60 天间隔到期的卡片
  - **新学卡片**（必做）：按章节顺序推进，默认每天 6 张
  - **练习题**（选做）：从已学卡片中抽取，不影响打卡
- **该科复习全部清空 + 新学达标 → 该科自动打卡**，该科连续天数 +1，日历点亮
- 不用手动点"打卡"按钮，完成标准明确

详细设计见 [`docs/01-产品形态与打卡规则.md`](docs/01-产品形态与打卡规则.md)；科目隔离与 AI 判分见 [`docs/04-科目隔离与AI判分.md`](docs/04-科目隔离与AI判分.md)。

## AI 判分（主观题）

问答题（`card_type='QUESTION'`）不用硬判对错——写下作答后点「AI 判分」，DeepSeek 对照参考答案逐要点评分，返回分数、命中/遗漏要点和改进建议。还可以点「让 AI 讲讲这题 / 追问」辅助理解。

- 模型：`deepseek-flash`（2026-12 官方推荐，旧名 `deepseek-chat` 已弃用）
- **API Key 只从环境变量 `DEEPSEEK_API_KEY` 读取**，不写配置文件、不进仓库
- 没配 key 时 AI 按钮自动隐藏，其余功能照常用

```bash
export DEEPSEEK_API_KEY=sk-你的key   # 启动后端前设置
```

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Spring Boot 3.2 + MyBatis-Plus 3.5.5 + MySQL 8 |
| 前端 | Vue 3 + Vite 5 + Vant 4（移动端优先） |
| AI | DeepSeek API（JDK 17 内置 HttpClient，零新增依赖） |
| 数据库 | MySQL 8，五张表：学习卡 / 卡片进度 / 每日任务 / 打卡记录 / AI 判分记录 |
| JDK | **Java 17**（Spring Boot 3.2 最低要求；服务器默认 JDK 8 不可用，须用 JDK 17 绝对路径） |

## 本地启动

### 1. 初始化数据库

```bash
mysql -u root -p < sql/schema.sql
mysql -u root -p < sql/data-408-batch1.sql
```

`schema.sql` 会建 `daily_advance` 库和五张表；`data-408-batch1.sql` 导入 68 张 408 首批卡片。

> 旧库升级（已有 MVP 数据）用 `mysql -u root -p < sql/migration-002-subject-ai.sql`，不要重复跑 `schema.sql`。

### 2. 配置数据库密码

复制配置模板并填入本机 MySQL 密码：

```bash
cp server/src/main/resources/application-example.yml server/src/main/resources/application.yml
```

`application.yml` 已在 `.gitignore` 中，密码不会进仓库。

### 3. 启动后端

```bash
cd server
mvn spring-boot:run
```

默认运行在 `http://localhost:8080`。

> **JDK 注意**：本机 `JAVA_HOME` 若指向 JDK 8，编译/启动会报 `--release` 无效。必须临时切到 JDK 17：
> ```bash
> JAVA_HOME="C:\Program Files\Java\jdk-17" mvn package -DskipTests
> ```
> 服务器上默认 `/usr/bin/java` 也可能是 JDK 8，务必用绝对路径 `/usr/lib/jvm/java-17-openjdk-amd64/bin/java` 启动。

### 4. 启动前端

```bash
cd web
npm install
npm run dev
```

默认运行在 `http://localhost:5173`，`/api` 已代理到后端 8080。

### 5. 手机访问

开发服务器监听 `0.0.0.0`，手机连同一 WiFi 后访问 `http://<电脑局域网IP>:5173` 即可。

## 目录结构

```
daily-advance/
├── docs/                        产品形态与数据库设计
├── sql/                         建表脚本 + 408 卡片数据
├── server/                      Spring Boot 后端
│   └── src/main/java/com/chengzhi/dailyadvance/
│       ├── controller/          5 个 REST 接口组（含 AI）
│       ├── service/             任务生成、间隔重复、自动打卡、DeepSeek 判分
│       ├── mapper/              MyBatis-Plus Mapper
│       ├── entity/              5 张表的实体
│       └── dto/                 接口出入参
└── web/                         Vue 3 移动端
    └── src/views/
        ├── TodayView.vue        今日任务包（首页）
        ├── ChaptersView.vue     章节地图（按章推进）
        ├── StudyView.vue        全屏卡片学习
        ├── ProgressView.vue     打卡日历与统计
        └── CardsView.vue        卡片浏览与新增
```

> 部署配置（nginx / systemd / 生产配置 / 部署文档）含服务器信息与数据库密码，按约定**不入库**，只保留在本地。

## 接口一览

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/today?subject=408` | 获取该科今日任务包（首次访问自动生成） |
| POST | `/api/today/complete` | 提交 `{taskId, result, userAnswer?, aiScore?, aiFeedback?}`，触发该科自动打卡 |
| GET | `/api/stats?subject=408` | 该科卡片总数 / 已学 / 已掌握 / 连续天数 |
| GET | `/api/checkin/calendar?subject=408&year=&month=` | 该科当月打卡记录 |
| GET | `/api/cards?subject=&category=` | 卡片列表 |
| POST | `/api/cards` | 新增卡片 |
| GET | `/api/ai/status` | AI 是否可用（key 是否配置） |
| POST | `/api/ai/grade` | 主观题判分 `{taskId, userAnswer}` |
| POST | `/api/ai/ask` | AI 讲解/追问 `{cardId, question}` |

`result` 合法值：`AGAIN` / `HARD` / `GOOD`（知识点卡），`WRONG` / `HARD` / `RIGHT`（题目卡）。

## 当前状态与后续

- ✅ 三科隔离：各自任务包 / 打卡 / 连续天数，科目切换器 + localStorage 记忆
- ✅ AI 判分与讲解：DeepSeek 驱动，未配 key 自动降级
- ✅ 408 已接入：68 张首批卡片，覆盖四科核心知识点
- ⏳ 数学一、政治：逻辑与接口已就绪，卡片数据待填充
- ✅ 已部署上线：Spring Boot + MySQL + Nginx 静态托管，移动端可直接访问

版权说明：卡片内容根据公开大纲与开源笔记整理提炼，仅供个人学习，请勿公开传播题库。
