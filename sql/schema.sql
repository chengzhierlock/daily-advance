-- daily-advance 建表脚本（全新安装）
-- 执行：mysql -u root -p < sql/schema.sql
-- 个人自用，单用户，无 user 表
-- 已有旧库升级请用 sql/migration-002-subject-ai.sql

CREATE DATABASE IF NOT EXISTS daily_advance
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE daily_advance;

-- 1. 章节骨架（按讲义/大纲，按章推进的依据）
CREATE TABLE IF NOT EXISTS chapter (
  id BIGINT NOT NULL AUTO_INCREMENT,
  subject VARCHAR(20) NOT NULL COMMENT '科目: DS/CO/OS/CN/MATH/POLITICS',
  category VARCHAR(50) NOT NULL COMMENT '分类: 数据结构/操作系统/... 或 高等数学/线性代数/...',
  chapter_no INT NOT NULL COMMENT '分类内章序号',
  name VARCHAR(100) NOT NULL COMMENT '章节名',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '科目内全局推进顺序',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sub_cat_no (subject, category, chapter_no),
  KEY idx_subject_order (subject, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='章节骨架（按讲义/大纲）';

-- 2. 学习卡（三科共用，subject 区分，挂到章节）
CREATE TABLE IF NOT EXISTS study_card (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '卡片ID',
  subject VARCHAR(20) NOT NULL COMMENT '科目: DS/CO/OS/CN/MATH/POLITICS',
  category VARCHAR(50) DEFAULT NULL COMMENT '科目内分类: 数据结构/计组/OS/计网',
  chapter_id BIGINT DEFAULT NULL COMMENT '归属章节 chapter.id',
  card_type VARCHAR(20) NOT NULL DEFAULT 'KNOWLEDGE' COMMENT 'KNOWLEDGE知识点 / QUESTION问答题（需AI判分）',
  chapter VARCHAR(100) DEFAULT NULL COMMENT '章节',
  question TEXT NOT NULL COMMENT '问题或题干',
  answer TEXT NOT NULL COMMENT '答案或详解（AI判分时的参考答案）',
  options JSON DEFAULT NULL COMMENT '选择题选项JSON数组',
  difficulty TINYINT NOT NULL DEFAULT 2 COMMENT '1易 2中 3难',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '章节内顺序',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_subject_category (subject, category),
  KEY idx_chapter (chapter_id),
  KEY idx_sort (subject, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习卡';

-- 2. 卡片进度（单用户，每卡一行；卡片自带 subject，不需要冗余）
CREATE TABLE IF NOT EXISTS card_progress (
  id BIGINT NOT NULL AUTO_INCREMENT,
  card_id BIGINT NOT NULL COMMENT '关联study_card.id',
  familiarity TINYINT NOT NULL DEFAULT 0 COMMENT '熟悉度0-5',
  next_review_at DATE DEFAULT NULL COMMENT '下次复习日期，NULL为未学过的新卡',
  review_count INT NOT NULL DEFAULT 0,
  wrong_count INT NOT NULL DEFAULT 0,
  last_review_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_card_id (card_id),
  KEY idx_next_review (next_review_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卡片学习进度';

-- 3. 每日任务包明细（按科目隔离）
CREATE TABLE IF NOT EXISTS daily_task (
  id BIGINT NOT NULL AUTO_INCREMENT,
  task_date DATE NOT NULL COMMENT '任务日期',
  subject VARCHAR(20) NOT NULL DEFAULT 'DS' COMMENT '科目: DS/CO/OS/CN/MATH/POLITICS',
  card_id BIGINT NOT NULL,
  task_type VARCHAR(20) NOT NULL COMMENT 'REVIEW / NEW / PRACTICE',
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / DONE',
  result VARCHAR(20) DEFAULT NULL COMMENT 'AGAIN / HARD / GOOD / RIGHT / WRONG',
  user_answer TEXT DEFAULT NULL COMMENT '用户主观题作答',
  ai_score TINYINT DEFAULT NULL COMMENT 'AI 判分 0-100',
  ai_feedback TEXT DEFAULT NULL COMMENT 'AI 评语与要点解析',
  completed_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_date_subject_card_type (task_date, subject, card_id, task_type),
  KEY idx_date_subject (task_date, subject, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日任务包';

-- 4. 打卡记录（每科每天一行，独立连续天数）
CREATE TABLE IF NOT EXISTS checkin (
  id BIGINT NOT NULL AUTO_INCREMENT,
  checkin_date DATE NOT NULL COMMENT '打卡日期',
  subject VARCHAR(20) NOT NULL DEFAULT 'DS' COMMENT '科目: DS/CO/OS/CN/MATH/POLITICS',
  new_count INT NOT NULL DEFAULT 0,
  review_count INT NOT NULL DEFAULT 0,
  practice_count INT NOT NULL DEFAULT 0,
  streak INT NOT NULL DEFAULT 1 COMMENT '该科连续打卡天数',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_date_subject (checkin_date, subject),
  KEY idx_subject_streak (subject, checkin_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日打卡记录（按科目）';

-- 5. AI 判分记录（保留每次判分详情，便于回看）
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

-- 6. 各科目每日任务配额（前端「设置」面板可改）
CREATE TABLE IF NOT EXISTS subject_config (
  subject VARCHAR(20) NOT NULL COMMENT '科目: DS/CO/OS/CN/MATH/POLITICS',
  daily_new INT NOT NULL DEFAULT 4 COMMENT '每日新学知识点数',
  max_review INT NOT NULL DEFAULT 20 COMMENT '每日复习上限',
  practice_count INT NOT NULL DEFAULT 3 COMMENT '每日练习题数',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (subject)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='各科目每日任务配额';

INSERT IGNORE INTO subject_config (subject, daily_new, max_review, practice_count) VALUES
('DS', 4, 20, 3), ('CO', 4, 20, 3), ('OS', 4, 20, 3),
('CN', 4, 20, 3), ('MATH', 4, 20, 3), ('POLITICS', 4, 20, 3);
