# daily-advance

考研每日推进系统 —— 像背单词那样每天推进，但为 408 / 数学一 / 政治这类"理解型学科"重新设计了打卡机制。

408 拆成**数据结构 / 计算机组成原理 / 操作系统 / 计算机网络**四门独立科目，加上数学一、政治，共六科，各科进度互不干扰。个人自用，移动端优先。

## 核心机制：任务包驱动型打卡

背单词按"数量"打卡（今天背了 100 词），但一个 408 知识点要吃透 3 分钟，数量没有可比性。所以这里采用**任务包驱动**：

- 首页顶部切换科目（六科），**每科独立任务包、独立打卡、独立连续天数**
- 每天首次打开某科自动生成该科任务包，含三部分：
  - **到期复习**（必做）：按 1/3/7/14/30/60 天间隔到期的卡片
  - **新学卡片**（必做）：按章节顺序推进，默认每天 4 张，可在首页「每日量」里按科目单独改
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
| 数据库 | MySQL 8，七张表：章节 / 学习卡 / 卡片进度 / 每日任务 / 打卡记录 / AI 判分记录 / 科目配额 |
| JDK | **Java 17**（Spring Boot 3.2 最低要求；服务器默认 JDK 8 不可用，须用 JDK 17 绝对路径） |

## 本地启动

### 1. 初始化数据库

```bash
mysql -u root -p < sql/schema.sql
mysql -u root -p < sql/seed-chapters.sql
# 408 四门卡片（顺序执行，共 499 张）
mysql -u root -p < sql/data-408-ds.sql
mysql -u root -p < sql/data-408-co.sql
mysql -u root -p < sql/data-408-co2.sql
mysql -u root -p < sql/data-408-os.sql
mysql -u root -p < sql/data-408-os2.sql
mysql -u root -p < sql/data-408-cn.sql
mysql -u root -p < sql/data-408-cn2.sql
# 补充卡：大纲内 6 条漏项 + 3 条「了解」卡
mysql -u root -p < sql/data-408-supplement.sql
# 练习题：每章 3 道，学完该章知识点后才进入每日任务
mysql -u root -p < sql/data-408-ds-quiz.sql
mysql -u root -p < sql/data-408-co-quiz.sql
mysql -u root -p < sql/data-408-os-quiz.sql
mysql -u root -p < sql/data-408-cn-quiz.sql
```

练习题是 `card_type='QUESTION'`，不出现在「新学」里，而是等某章知识点全部学完后，按 `subject_config.practice_count`（默认 3）进入当天的 `PRACTICE` 任务，作答后由 AI 按得分点判分。

`schema.sql` 会建 `daily_advance` 库和七张表；`seed-chapters.sql` 导入 57 章章节骨架；`data-408-*.sql` 是按 2027 年 408 大纲逐条覆盖的知识卡（DS 140 / CO 126 / OS 115 / CN 109），每张卡都绑定了 `chapter_id`，每日任务按“当前章”推进。

> 卡片文件用固定 id 区间（DS 10001+、CO 20001+、OS 30001+、CN 40001+）写入，脚本开头会清掉本科目旧卡及对应进度，因此**可以重复执行**；重跑只影响卡片本身，不影响 `checkin` 打卡记录。旧的 `sql/archive/data-408-batch1.sql` 已被这七个文件取代，不要再执行。
>
> 旧库升级：408 → 四门的那次结构变更用 `mysql -u root -p < sql/migration-004-split-408.sql`，它会迁移历史任务与打卡、建 `subject_config` 表。不要重复跑 `schema.sql`。

## 资料页

底部「资料」Tab 直接看讲义，不用另找网盘：

- 结构：科目 → 分组（每章 / 思维导图 / 逐节笔记 / 大纲）→ 文件
- PDF 点开用手机自带阅读器；Markdown 已转成带样式的 HTML，手机上直接读
- 清单由 `tools/build_materials.py` 扫描资料目录生成，**加资料不用改代码**：

```bash
python tools/build_materials.py --src "资料根目录" --out "输出目录"
# 产出 manifest.json + files/，整体放到 web/study/daily/materials/ 即可
```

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
├── sql/                         建表脚本 + 章节骨架 + 408 卡片数据 + 迁移脚本
├── tools/
│   └── build_materials.py       扫描资料目录 → manifest.json 与可直读的 HTML
├── server/                      Spring Boot 后端
│   └── src/main/java/com/chengzhi/dailyadvance/
│       ├── controller/          6 个 REST 接口组（含 AI、科目配额）
│       ├── service/             任务生成、间隔重复、自动打卡、DeepSeek 判分
│       ├── mapper/              MyBatis-Plus Mapper
│       ├── entity/              7 张表的实体
│       └── dto/                 接口出入参
└── web/                         Vue 3 移动端
    └── src/views/
        ├── TodayView.vue        今日任务包（首页，含「每日量」设置）
        ├── ChaptersView.vue     章节地图（按章推进）
        ├── MaterialsView.vue    资料浏览（讲义 / 导图 / 大纲）
        ├── StudyView.vue        全屏卡片学习
        ├── ProgressView.vue     打卡日历与统计
        └── CardsView.vue        卡片浏览与新增
```

> 部署配置（nginx / systemd / 生产配置 / 部署文档）含服务器信息与数据库密码，按约定**不入库**，只保留在本地。

## 接口一览

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/today?subject=DS` | 获取该科今日任务包（首次访问自动生成） |
| POST | `/api/today/complete` | 提交 `{taskId, result, userAnswer?, aiScore?, aiFeedback?}`，触发该科自动打卡 |
| POST | `/api/today/refresh?subject=DS` | 按新配额重排今天未完成的任务（改完每日量后调用） |
| GET | `/api/chapters?subject=DS` | 该科章节树 + 每章进度 |
| GET | `/api/stats?subject=DS` | 该科卡片总数 / 已学 / 已掌握 / 连续天数 |
| GET | `/api/checkin/calendar?subject=DS&year=&month=` | 该科当月打卡记录 |
| GET | `/api/config` | 六科每日配额 |
| PUT | `/api/config` | 改某科配额 `{subject, dailyNew?, maxReview?, practiceCount?}` |
| GET | `/api/cards?subject=&category=` | 卡片列表 |
| POST | `/api/cards` | 新增卡片 |
| GET | `/api/ai/status` | AI 是否可用（key 是否配置） |
| POST | `/api/ai/grade` | 主观题判分 `{taskId, userAnswer}` |
| POST | `/api/ai/ask` | AI 讲解/追问 `{cardId, question}` |

`subject` 合法值：`DS` / `CO` / `OS` / `CN` / `MATH` / `POLITICS`（默认 `DS`）。
`result` 合法值：`AGAIN` / `HARD` / `GOOD`（知识点卡），`WRONG` / `HARD` / `RIGHT`（题目卡）。

## 当前状态与后续

- ✅ 六科隔离：408 拆成四门 + 数学一 + 政治，各自任务包 / 打卡 / 连续天数
- ✅ 每日新学量可按科目自定义，保存后当天未完成任务立刻重排
- ✅ 资料页：408 四门讲义按章浏览，大纲、真题考频、思维导图单独归类
- ✅ AI 判分与讲解：DeepSeek 驱动，未配 key 自动降级
- ✅ 408 已接入：68 张首批卡片，覆盖四科核心知识点
- ⏳ 数学一、政治：章节骨架与接口已就绪，卡片与讲义待填充
- ✅ 已部署上线：Spring Boot + MySQL + Nginx 静态托管，移动端可直接访问

版权说明：卡片内容根据公开大纲与开源笔记整理提炼，仅供个人学习，请勿公开传播题库。
