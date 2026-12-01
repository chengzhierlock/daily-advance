-- 章节骨架种子数据（全新安装用）
-- 用途：建完 schema.sql 后导入章节树，并把卡片挂到章节
-- 执行：mysql -u root -p123456 daily_advance < sql/seed-chapters.sql
-- 说明：可重复执行（INSERT IGNORE）。已有旧库升级请走 migration-002、migration-003

USE daily_advance;

-- ============================================================
-- 1. 408 章节（王道讲义体系：数据结构8 / 计组7 / OS5 / 计网6）
-- ============================================================
INSERT IGNORE INTO chapter (subject, category, chapter_no, name, sort_order) VALUES
('408','数据结构',1,'绪论',1),
('408','数据结构',2,'线性表',2),
('408','数据结构',3,'栈、队列和数组',3),
('408','数据结构',4,'串',4),
('408','数据结构',5,'树与二叉树',5),
('408','数据结构',6,'图',6),
('408','数据结构',7,'查找',7),
('408','数据结构',8,'排序',8),
('408','计算机组成原理',1,'计算机系统概述',9),
('408','计算机组成原理',2,'数据的表示和运算',10),
('408','计算机组成原理',3,'存储系统',11),
('408','计算机组成原理',4,'指令系统',12),
('408','计算机组成原理',5,'中央处理器',13),
('408','计算机组成原理',6,'总线',14),
('408','计算机组成原理',7,'输入输出系统',15),
('408','操作系统',1,'计算机系统概述',16),
('408','操作系统',2,'进程与线程',17),
('408','操作系统',3,'内存管理',18),
('408','操作系统',4,'文件管理',19),
('408','操作系统',5,'输入输出系统',20),
('408','计算机网络',1,'计算机网络体系结构',21),
('408','计算机网络',2,'物理层',22),
('408','计算机网络',3,'数据链路层',23),
('408','计算机网络',4,'网络层',24),
('408','计算机网络',5,'传输层',25),
('408','计算机网络',6,'应用层',26);

-- ============================================================
-- 2. 数学一章节骨架（统考大纲：高数8 / 线代6 / 概率6）
-- ============================================================
INSERT IGNORE INTO chapter (subject, category, chapter_no, name, sort_order) VALUES
('MATH','高等数学',1,'函数、极限、连续',101),
('MATH','高等数学',2,'一元函数微分学',102),
('MATH','高等数学',3,'一元函数积分学',103),
('MATH','高等数学',4,'向量代数与空间解析几何',104),
('MATH','高等数学',5,'多元函数微分学',105),
('MATH','高等数学',6,'多元函数积分学',106),
('MATH','高等数学',7,'无穷级数',107),
('MATH','高等数学',8,'常微分方程',108),
('MATH','线性代数',1,'行列式',109),
('MATH','线性代数',2,'矩阵',110),
('MATH','线性代数',3,'向量',111),
('MATH','线性代数',4,'线性方程组',112),
('MATH','线性代数',5,'特征值与特征向量',113),
('MATH','线性代数',6,'二次型',114),
('MATH','概率论与数理统计',1,'随机事件与概率',115),
('MATH','概率论与数理统计',2,'随机变量及其分布',116),
('MATH','概率论与数理统计',3,'多维随机变量及其分布',117),
('MATH','概率论与数理统计',4,'数字特征',118),
('MATH','概率论与数理统计',5,'大数定律与中心极限定理',119),
('MATH','概率论与数理统计',6,'数理统计',120);

-- ============================================================
-- 3. 政治章节骨架（统考大纲）
-- ============================================================
INSERT IGNORE INTO chapter (subject, category, chapter_no, name, sort_order) VALUES
('POLITICS','马克思主义基本原理',1,'马克思主义哲学',201),
('POLITICS','马克思主义基本原理',2,'马克思主义政治经济学',202),
('POLITICS','马克思主义基本原理',3,'科学社会主义',203),
('POLITICS','毛泽东思想和中国特色社会主义理论体系概论',1,'毛泽东思想',204),
('POLITICS','毛泽东思想和中国特色社会主义理论体系概论',2,'中国特色社会主义理论体系',205),
('POLITICS','中国近现代史纲要',1,'旧民主主义革命时期',206),
('POLITICS','中国近现代史纲要',2,'新民主主义革命时期',207),
('POLITICS','中国近现代史纲要',3,'社会主义革命与建设时期',208),
('POLITICS','思想道德修养与法律基础',1,'思想道德修养',209),
('POLITICS','思想道德修养与法律基础',2,'法律基础',210),
('POLITICS','形势与政策',1,'形势与政策',211);

-- ============================================================
-- 4. 把卡片挂到章节（旧章节名 → 权威章节）
-- ============================================================
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='数据结构' AND chapter_no=1) WHERE subject='408' AND category='数据结构' AND chapter='第1章 绪论';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='数据结构' AND chapter_no=2) WHERE subject='408' AND category='数据结构' AND chapter='第2章 线性表';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='数据结构' AND chapter_no=3) WHERE subject='408' AND category='数据结构' AND chapter='第3章 栈和队列';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='数据结构' AND chapter_no=5) WHERE subject='408' AND category='数据结构' AND chapter='第4章 树';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='数据结构' AND chapter_no=6) WHERE subject='408' AND category='数据结构' AND chapter='第5章 图';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='数据结构' AND chapter_no=7) WHERE subject='408' AND category='数据结构' AND chapter='第6章 查找';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='计算机组成原理' AND chapter_no=1) WHERE subject='408' AND category='计算机组成原理' AND chapter='第1章 计算机系统概述';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='计算机组成原理' AND chapter_no=2) WHERE subject='408' AND category='计算机组成原理' AND chapter='第2章 数据的表示';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='计算机组成原理' AND chapter_no=3) WHERE subject='408' AND category='计算机组成原理' AND chapter='第3章 存储系统';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='计算机组成原理' AND chapter_no=4) WHERE subject='408' AND category='计算机组成原理' AND chapter='第4章 指令系统';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='计算机组成原理' AND chapter_no=5) WHERE subject='408' AND category='计算机组成原理' AND chapter='第5章 中央处理器';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='计算机组成原理' AND chapter_no=6) WHERE subject='408' AND category='计算机组成原理' AND chapter='第6章 总线';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='操作系统' AND chapter_no=1) WHERE subject='408' AND category='操作系统' AND chapter='第1章 操作系统引论';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='操作系统' AND chapter_no=2) WHERE subject='408' AND category='操作系统' AND chapter IN ('第2章 进程的描述与控制','第3章 处理机调度与死锁');
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='操作系统' AND chapter_no=3) WHERE subject='408' AND category='操作系统' AND chapter IN ('第4章 存储器管理','第5章 虚拟存储器');
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='操作系统' AND chapter_no=4) WHERE subject='408' AND category='操作系统' AND chapter='第7章 文件管理';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='操作系统' AND chapter_no=5) WHERE subject='408' AND category='操作系统' AND chapter='第6章 输入输出系统';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='计算机网络' AND chapter_no=1) WHERE subject='408' AND category='计算机网络' AND chapter='第1章 概述';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='计算机网络' AND chapter_no=4) WHERE subject='408' AND category='计算机网络' AND chapter='第4章 网络层';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='计算机网络' AND chapter_no=5) WHERE subject='408' AND category='计算机网络' AND chapter='第5章 运输层';
UPDATE study_card SET chapter_id = (SELECT id FROM chapter WHERE subject='408' AND category='计算机网络' AND chapter_no=6) WHERE subject='408' AND category='计算机网络' AND chapter='第6章 应用层';

-- ============================================================
-- 5. 自检输出
-- ============================================================
SELECT '章节总数' AS item, COUNT(*) AS cnt FROM chapter;
SELECT '未挂章卡片数（应为0）' AS item, COUNT(*) AS cnt FROM study_card WHERE status=1 AND chapter_id IS NULL;
SELECT '已挂章卡片数' AS item, COUNT(*) AS cnt FROM study_card WHERE chapter_id IS NOT NULL;
