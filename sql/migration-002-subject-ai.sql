-- 迁移 002：科目隔离 + AI 判分
-- 用途：给已有 daily_advance 库升级（从 MVP 版本升到支持科目切换/AI 判分）
-- 执行：mysql -u root -p < sql/migration-002-subject-ai.sql
-- 说明：本脚本只执行一次（ALTER TABLE 不支持重复加列）；全新安装请直接用 schema.sql
--       已有任务/打卡数据默认归到 408 科目

USE daily_advance;

-- 1. daily_task 加 subject 列（已有数据默认 408）
ALTER TABLE daily_task
  ADD COLUMN subject VARCHAR(20) NOT NULL DEFAULT '408' COMMENT '科目: 408 / MATH / POLITICS' AFTER task_date;

-- 唯一键升级：原来 (task_date, card_id, task_type) → 加上 subject
ALTER TABLE daily_task DROP INDEX uk_date_card_type;
ALTER TABLE daily_task ADD UNIQUE KEY uk_date_subject_card_type (task_date, subject, card_id, task_type);
ALTER TABLE daily_task ADD KEY idx_date_subject (task_date, subject, status);

-- 2. daily_task 加 AI 判分相关列
ALTER TABLE daily_task
  ADD COLUMN user_answer TEXT DEFAULT NULL COMMENT '用户主观题作答' AFTER result,
  ADD COLUMN ai_score TINYINT DEFAULT NULL COMMENT 'AI 判分 0-100' AFTER user_answer,
  ADD COLUMN ai_feedback TEXT DEFAULT NULL COMMENT 'AI 评语与要点解析' AFTER ai_score;

-- 3. checkin 加 subject 列（每科独立打卡与连续天数）
ALTER TABLE checkin
  ADD COLUMN subject VARCHAR(20) NOT NULL DEFAULT '408' COMMENT '科目: 408 / MATH / POLITICS' AFTER id;

ALTER TABLE checkin DROP INDEX uk_checkin_date;
ALTER TABLE checkin ADD UNIQUE KEY uk_date_subject (checkin_date, subject);
ALTER TABLE checkin ADD KEY idx_subject_streak (subject, checkin_date);

-- 4. AI 判分记录表（保留每次判分详情，便于回看）
CREATE TABLE IF NOT EXISTS ai_review (
  id BIGINT NOT NULL AUTO_INCREMENT,
  task_id BIGINT NOT NULL COMMENT '关联 daily_task.id',
  card_id BIGINT NOT NULL COMMENT '关联 study_card.id',
  subject VARCHAR(20) NOT NULL,
  user_answer TEXT NOT NULL COMMENT '用户作答',
  reference_answer TEXT DEFAULT NULL COMMENT '参考答案',
  score TINYINT NOT NULL COMMENT 'AI 评分 0-100',
  verdict VARCHAR(20) NOT NULL COMMENT 'RIGHT / HARD / WRONG',
  feedback TEXT DEFAULT NULL COMMENT 'AI 评语（JSON：得分点/遗漏点/建议）',
  model VARCHAR(50) DEFAULT NULL COMMENT '使用的模型名',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_task (task_id),
  KEY idx_card (card_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 判分记录';

-- 5. 验证
SELECT 'daily_task columns' AS check_item;
SHOW COLUMNS FROM daily_task LIKE 'subject';
SHOW COLUMNS FROM daily_task LIKE 'ai_score';
SELECT 'checkin columns' AS check_item;
SHOW COLUMNS FROM checkin LIKE 'subject';
SELECT 'ai_review table' AS check_item;
SHOW TABLES LIKE 'ai_review';
