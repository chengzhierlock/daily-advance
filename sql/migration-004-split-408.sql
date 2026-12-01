-- ============================================================
-- migration-004：408 拆分为四门独立科目 + 科目配额配置表
-- 执行：mysql -u root -p212448 --default-character-set=utf8mb4 < sql/migration-004-split-408.sql
-- 适用：已有数据的库（服务器现状）。全新安装走 schema.sql + data-408-batch1.sql + seed-chapters.sql 后
--       再跑本脚本的「1. 建配置表」部分即可（章节与卡片脚本已直接使用新科目代号）
-- 说明：重复执行安全（subject='408' 的记录第二次执行时已不存在，UPDATE 影响 0 行）
-- ============================================================

USE daily_advance;

-- ------------------------------------------------------------
-- 1. 科目配额配置表（每日新学数可由用户自定义）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS subject_config (
  subject VARCHAR(20) NOT NULL COMMENT '科目: DS/CO/OS/CN/MATH/POLITICS',
  daily_new INT NOT NULL DEFAULT 4 COMMENT '每日新学知识点数',
  max_review INT NOT NULL DEFAULT 20 COMMENT '每日复习上限',
  practice_count INT NOT NULL DEFAULT 3 COMMENT '每日练习题数',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (subject)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='各科目每日任务配额';

INSERT IGNORE INTO subject_config (subject, daily_new, max_review, practice_count) VALUES
('DS', 4, 20, 3),
('CO', 4, 20, 3),
('OS', 4, 20, 3),
('CN', 4, 20, 3),
('MATH', 4, 20, 3),
('POLITICS', 4, 20, 3);

-- ------------------------------------------------------------
-- 2. 章节拆科：408 → DS / CO / OS / CN
-- ------------------------------------------------------------
UPDATE chapter SET subject = 'DS' WHERE subject = '408' AND category = '数据结构';
UPDATE chapter SET subject = 'CO' WHERE subject = '408' AND category = '计算机组成原理';
UPDATE chapter SET subject = 'OS' WHERE subject = '408' AND category = '操作系统';
UPDATE chapter SET subject = 'CN' WHERE subject = '408' AND category = '计算机网络';
-- 兜底：分类名不规范的残留章节统一归到数据结构，避免出现孤儿科目
UPDATE chapter SET subject = 'DS' WHERE subject = '408';

-- 3. 章节推进顺序在科目内重排为 1..n（原来是 408 内部的 1..26 全局序号）
SET @r = 0;
UPDATE chapter SET sort_order = (@r := @r + 1) WHERE subject = 'DS' ORDER BY chapter_no;
SET @r = 0;
UPDATE chapter SET sort_order = (@r := @r + 1) WHERE subject = 'CO' ORDER BY chapter_no;
SET @r = 0;
UPDATE chapter SET sort_order = (@r := @r + 1) WHERE subject = 'OS' ORDER BY chapter_no;
SET @r = 0;
UPDATE chapter SET sort_order = (@r := @r + 1) WHERE subject = 'CN' ORDER BY chapter_no;

-- ------------------------------------------------------------
-- 4. 卡片拆科：按 category 归属到对应科目
-- ------------------------------------------------------------
UPDATE study_card SET subject = 'DS' WHERE subject = '408' AND category = '数据结构';
UPDATE study_card SET subject = 'CO' WHERE subject = '408' AND category = '计算机组成原理';
UPDATE study_card SET subject = 'OS' WHERE subject = '408' AND category = '操作系统';
UPDATE study_card SET subject = 'CN' WHERE subject = '408' AND category = '计算机网络';
UPDATE study_card SET subject = 'DS' WHERE subject = '408';

-- ------------------------------------------------------------
-- 5. 历史任务与打卡记录跟着迁移
--    daily_task 按卡片的新科目回填；checkin 的 408 记录归到 DS
--    （今天学的首批卡片来自数据结构第 1 章，归 DS 准确）
-- ------------------------------------------------------------
UPDATE daily_task d
  INNER JOIN study_card c ON d.card_id = c.id
SET d.subject = c.subject
WHERE d.subject = '408';

-- 先清掉与目标科目同日的重复打卡（理论上不存在，防止唯一键冲突）
DELETE c1 FROM checkin c1
  INNER JOIN checkin c2
    ON c1.checkin_date = c2.checkin_date
   AND c1.subject = '408'
   AND c2.subject = 'DS';

UPDATE checkin SET subject = 'DS' WHERE subject = '408';

-- ------------------------------------------------------------
-- 6. 自检
-- ------------------------------------------------------------
SELECT '章节按科目分布' AS item, subject, COUNT(*) AS cnt FROM chapter GROUP BY subject ORDER BY subject;
SELECT '卡片按科目分布' AS item, subject, COUNT(*) AS cnt FROM study_card GROUP BY subject ORDER BY subject;
SELECT '残留 408 章节（应为0）' AS item, COUNT(*) AS cnt FROM chapter WHERE subject = '408';
SELECT '残留 408 卡片（应为0）' AS item, COUNT(*) AS cnt FROM study_card WHERE subject = '408';
SELECT '残留 408 任务（应为0）' AS item, COUNT(*) AS cnt FROM daily_task WHERE subject = '408';
SELECT '残留 408 打卡（应为0）' AS item, COUNT(*) AS cnt FROM checkin WHERE subject = '408';
SELECT '科目配额' AS item, subject, daily_new, max_review FROM subject_config ORDER BY subject;
