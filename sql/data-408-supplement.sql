-- 408 补充卡（2026-12）
-- 用途：补齐 2026 大纲中此前遗漏的条目，并加入少量大纲外「了解」卡
-- 依据：2026 年 408 考试大纲原文
--   CO 四(六)1 编译器/汇编器/链接器；五(六)4 超标量和动态流水线；五(七)1 向量处理器；五(七)2 硬件多线程
--   OS 一(四)操作系统结构（外核）；二(二)6 上下文及其切换机制
-- 大纲外（答案内已标注「大纲外，了解即可」）：广义表、RAID、写时复制
-- id 区间：DS 10901+ / CO 20901+ / OS 30901+，脚本可重复执行
-- 执行：mysql -u root -p --default-character-set=utf8mb4 daily_advance < sql/data-408-supplement.sql

USE daily_advance;

DELETE FROM card_progress WHERE card_id BETWEEN 10901 AND 10999;
DELETE FROM card_progress WHERE card_id BETWEEN 20901 AND 20999;
DELETE FROM card_progress WHERE card_id BETWEEN 30901 AND 30999;
DELETE FROM daily_task    WHERE card_id BETWEEN 10901 AND 10999;
DELETE FROM daily_task    WHERE card_id BETWEEN 20901 AND 20999;
DELETE FROM daily_task    WHERE card_id BETWEEN 30901 AND 30999;
DELETE FROM study_card    WHERE id BETWEEN 10901 AND 10999;
DELETE FROM study_card    WHERE id BETWEEN 20901 AND 20999;
DELETE FROM study_card    WHERE id BETWEEN 30901 AND 30999;

-- 数据结构：广义表（大纲外，王道第 3 章）
INSERT INTO study_card (id, subject, category, chapter_id, card_type, chapter, question, answer, difficulty, sort_order) VALUES
(10901,'DS','数据结构',3,'KNOWLEDGE','第3章 栈、队列和数组','广义表与线性表有什么区别？表头和表尾怎么取？','（大纲外，了解即可）广义表的元素可以是原子，也可以是子表，因此是递归结构；线性表要求元素同类型且不可再分。表头 GetHead 取第一个元素，可能是原子也可能是子表；表尾 GetTail 取去掉表头后其余元素组成的表，结果一定是表且不能是空表。长度指最外层元素个数，深度指括号最大嵌套层数。',1,901);

-- 计算机组成原理：指令系统补充
INSERT INTO study_card (id, subject, category, chapter_id, card_type, chapter, question, answer, difficulty, sort_order) VALUES
(20901,'CO','计算机组成原理',12,'KNOWLEDGE','第4章 指令系统','编译器、汇编器和链接器各自完成什么工作？','编译器把高级语言源程序翻译成汇编语言程序；汇编器把汇编程序翻译成机器语言目标模块（.o），此时地址尚未最终确定；链接器把多个目标模块与库函数合并，完成符号解析与重定位，生成可执行文件。静态链接在装入前完成，动态链接推迟到装入或运行时。注意：编译阶段不做地址重定位。',2,901);

-- 计算机组成原理：存储系统补充（大纲外 RAID）
INSERT INTO study_card (id, subject, category, chapter_id, card_type, chapter, question, answer, difficulty, sort_order) VALUES
(20905,'CO','计算机组成原理',11,'KNOWLEDGE','第3章 存储系统','RAID 0、RAID 1、RAID 5 各有什么特点？','（大纲外，了解即可）RAID 0 条带化，数据分散到多盘并行读写，速度快但无冗余，任一块盘坏则全部数据丢失；RAID 1 镜像，两盘存相同内容，可靠性高但空间利用率仅 50%；RAID 5 分布式奇偶校验，校验信息分散在各盘，允许坏一块盘并可重建，兼顾速度、容量与可靠性。',1,901);

-- 计算机组成原理：CPU 补充（向量处理器、硬件多线程、动态流水线）
INSERT INTO study_card (id, subject, category, chapter_id, card_type, chapter, question, answer, difficulty, sort_order) VALUES
(20902,'CO','计算机组成原理',13,'KNOWLEDGE','第5章 中央处理器','向量处理器与 SIMD 有什么不同？','两者都属于数据级并行，都归入 SIMD 类别。向量处理器用向量指令对一组数据连续运算，依靠深流水线的向量功能部件和向量寄存器堆实现，典型如 Cray 向量机；SIMD 通常指一条指令驱动多个并行处理单元（如 SSE、AVX 的多 lane）。408 只要求判断归属类别，不考具体硬件实现。',2,901),
(20903,'CO','计算机组成原理',13,'KNOWLEDGE','第5章 中央处理器','硬件多线程有哪三种实现方式？','①细粒度多线程：每个时钟周期在线程间切换发射，交替执行，用来填补短时停顿；②粗粒度多线程：仅当线程发生长停顿（如 Cache 缺失）时才切换，切换开销较大；③同时多线程 SMT：同一周期内发射多个线程的指令，共享流水线资源，Intel 超线程即属此类。三者目的都是用线程级并行减少流水线空转。',2,902),
(20904,'CO','计算机组成原理',13,'KNOWLEDGE','第5章 中央处理器','超标量与动态流水线的含义分别是什么？','超标量指一个时钟周期内发射并执行多条指令，依靠多条并行流水线提高指令级并行；动态流水线指流水线功能部件可按指令需要动态重组、允许指令乱序执行（动态调度、寄存器重命名），以提高部件利用率。二者不冲突，现代处理器常同时采用超标量加动态调度。408 只考概念辨析，不要求具体实现。',3,903);

-- 操作系统：操作系统结构补充（外核）
INSERT INTO study_card (id, subject, category, chapter_id, card_type, chapter, question, answer, difficulty, sort_order) VALUES
(30901,'OS','操作系统',16,'KNOWLEDGE','第1章 操作系统引论','外核（exokernel）的设计思想是什么？','内核只负责资源的安全分配与保护（如把物理页、磁盘块分配给应用），不向上提供抽象；抽象交由用户态的库操作系统按需实现。优点是避免强制抽象带来的开销、应用可定制；缺点是库之间难以复用、兼容性差。与微内核的区别：微内核仍提供进程、虚拟内存等基本抽象，只把服务移到用户态；外核连抽象本身都不提供。',3,901);

-- 操作系统：进程管理补充（上下文切换）
INSERT INTO study_card (id, subject, category, chapter_id, card_type, chapter, question, answer, difficulty, sort_order) VALUES
(30902,'OS','操作系统',17,'KNOWLEDGE','第2章 进程与线程','什么是上下文切换？需要保存和恢复哪些内容？','CPU 从当前进程或线程切换到另一个时，保存现场并恢复对方的现场。需保存程序计数器、通用寄存器、程序状态字、栈指针等，存放在 PCB（线程为 TCB）中；若切换地址空间还要更换页表基址寄存器，并使 TLB 失效。切换在内核态由调度程序完成，本身有开销且期间不执行用户代码。同一进程内的线程切换不换页表，开销更小。',2,901);

-- 操作系统：内存管理补充（大纲外 写时复制）
INSERT INTO study_card (id, subject, category, chapter_id, card_type, chapter, question, answer, difficulty, sort_order) VALUES
(30903,'OS','操作系统',18,'KNOWLEDGE','第3章 存储器管理','fork 的写时复制（COW）机制是什么？','（大纲外，了解即可）fork 时不复制父进程的物理页，而是让父子共享这些页并标为只读、写时复制；任一方写某页时触发保护性缺页异常，内核此时才复制该页并改为可写。好处是 fork 迅速、节省内存（子进程通常紧接着 exec）。vfork 则让子进程完全共享父进程地址空间，子进程必须先 exec 或 exit。',2,902);
