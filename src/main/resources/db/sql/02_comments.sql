-- 数据库注释脚本：补充 PostgreSQL 表和字段注释，不改变任何表结构。
-- 应在建表脚本之后手工执行，也可根据部署需要单独执行。

-- ============================== 用户 ==============================
COMMENT ON TABLE sys_user IS '系统用户表，保存登录账号、角色、状态和基础资料';
COMMENT ON COLUMN sys_user.id IS '用户主键，由 identity 自动生成';
COMMENT ON COLUMN sys_user.username IS '登录用户名，未删除用户中唯一';
COMMENT ON COLUMN sys_user.password_hash IS 'BCrypt 密码哈希；微信用户可为空';
COMMENT ON COLUMN sys_user.wechat_openid IS '小程序微信 openid，仅用于服务端身份绑定';
COMMENT ON COLUMN sys_user.nickname IS '用户显示昵称';
COMMENT ON COLUMN sys_user.email IS '电子邮箱，可为空';
COMMENT ON COLUMN sys_user.phone IS '手机号，可为空';
COMMENT ON COLUMN sys_user.avatar_url IS '头像访问地址，可为空';
COMMENT ON COLUMN sys_user.role IS '角色：USER 普通用户，ADMIN 管理员';
COMMENT ON COLUMN sys_user.status IS '账号状态：ACTIVE 正常，DISABLED 停用';
COMMENT ON COLUMN sys_user.created_at IS '创建时间，UTC 时间戳';
COMMENT ON COLUMN sys_user.updated_at IS '最后更新时间，UTC 时间戳';
COMMENT ON COLUMN sys_user.deleted IS '逻辑删除标记：false 有效，true 已删除';

-- ============================== 题库 ==============================
COMMENT ON TABLE question_bank IS '题库表，保存题库名称、说明、封面和发布状态';
COMMENT ON COLUMN question_bank.id IS '题库主键';
COMMENT ON COLUMN question_bank.name IS '题库名称';
COMMENT ON COLUMN question_bank.description IS '题库简介';
COMMENT ON COLUMN question_bank.cover_url IS '题库封面地址';
COMMENT ON COLUMN question_bank.status IS '生命周期状态：DRAFT 草稿，PUBLISHED 已发布，ARCHIVED 已归档';
COMMENT ON COLUMN question_bank.sort_order IS '题库展示排序值，数值越小越靠前';
COMMENT ON COLUMN question_bank.created_at IS '创建时间';
COMMENT ON COLUMN question_bank.updated_at IS '最后更新时间';
COMMENT ON COLUMN question_bank.deleted IS '逻辑删除标记';

-- ============================== 分类与章节 ==============================
COMMENT ON TABLE question_category IS '题库分类章节表，通过 parent_id 组成分类与章节树';
COMMENT ON COLUMN question_category.id IS '分类章节主键';
COMMENT ON COLUMN question_category.bank_id IS '所属题库主键';
COMMENT ON COLUMN question_category.parent_id IS '父分类主键；为空表示题库下的一级分类';
COMMENT ON COLUMN question_category.name IS '分类或章节名称';
COMMENT ON COLUMN question_category.code IS '题库内可选业务编码，用于外部识别';
COMMENT ON COLUMN question_category.sort_order IS '同级节点展示排序值';
COMMENT ON COLUMN question_category.created_at IS '创建时间';
COMMENT ON COLUMN question_category.updated_at IS '最后更新时间';
COMMENT ON COLUMN question_category.deleted IS '逻辑删除标记';

-- ============================== 题目与选项 ==============================
COMMENT ON TABLE question IS '题目主体表，保存题型、题干、解析、难度和发布状态';
COMMENT ON COLUMN question.id IS '题目主键';
COMMENT ON COLUMN question.bank_id IS '所属题库主键';
COMMENT ON COLUMN question.category_id IS '所属分类或章节主键';
COMMENT ON COLUMN question.type IS '题型：SINGLE 单选，MULTIPLE 多选，JUDGE 判断';
COMMENT ON COLUMN question.stem IS '题干正文';
COMMENT ON COLUMN question.analysis IS '答案解析，提交后返回给用户';
COMMENT ON COLUMN question.difficulty IS '难度等级：1 最简单，5 最难';
COMMENT ON COLUMN question.status IS '生命周期状态：DRAFT 草稿，PUBLISHED 已发布，ARCHIVED 已归档';
COMMENT ON COLUMN question.created_by IS '创建该题目的管理员用户主键';
COMMENT ON COLUMN question.created_at IS '创建时间';
COMMENT ON COLUMN question.updated_at IS '最后更新时间';
COMMENT ON COLUMN question.deleted IS '逻辑删除标记';

COMMENT ON TABLE question_option IS '题目选项表，保存选项键、内容、顺序和是否正确';
COMMENT ON COLUMN question_option.id IS '选项主键';
COMMENT ON COLUMN question_option.question_id IS '所属题目主键';
COMMENT ON COLUMN question_option.option_key IS '稳定选项键，如 A、B、C、TRUE、FALSE；判分和答案使用该键';
COMMENT ON COLUMN question_option.content IS '选项展示内容';
COMMENT ON COLUMN question_option.is_correct IS '是否为正确选项；仅后台接口和判分逻辑使用';
COMMENT ON COLUMN question_option.sort_order IS '选项展示顺序';

-- ============================== 练习 ==============================
COMMENT ON TABLE practice_session IS '练习会话表，保存本轮题目顺序、当前进度和答题统计，用于断点继续学习';
COMMENT ON COLUMN practice_session.id IS '练习会话主键';
COMMENT ON COLUMN practice_session.user_id IS '所属用户主键';
COMMENT ON COLUMN practice_session.mode IS '练习模式：SEQUENTIAL 顺序，RANDOM 随机，WRONG 错题，COLLECT 收藏';
COMMENT ON COLUMN practice_session.bank_id IS '开始练习时选择的题库，可为空表示不限定题库';
COMMENT ON COLUMN practice_session.category_id IS '开始练习时选择的分类章节，可为空';
COMMENT ON COLUMN practice_session.status IS '会话状态：ACTIVE 进行中，COMPLETED 已完成，ABANDONED 已放弃';
COMMENT ON COLUMN practice_session.question_ids IS '本轮固定题目主键的有序 JSON 数组';
COMMENT ON COLUMN practice_session.current_index IS '当前待答题目的下标，从 0 开始';
COMMENT ON COLUMN practice_session.total IS '本轮题目总数';
COMMENT ON COLUMN practice_session.answered_count IS '本轮已作答题数';
COMMENT ON COLUMN practice_session.correct_count IS '本轮答对题数';
COMMENT ON COLUMN practice_session.started_at IS '开始练习时间';
COMMENT ON COLUMN practice_session.last_active_at IS '最近答题或进度更新时间，用于计算单题用时和继续学习';
COMMENT ON COLUMN practice_session.finished_at IS '完成或提前结束时间';

COMMENT ON TABLE user_answer IS '练习答题记录表，保存每次单题提交的答案、正确答案和判定结果';
COMMENT ON COLUMN user_answer.id IS '答题记录主键';
COMMENT ON COLUMN user_answer.user_id IS '答题用户主键';
COMMENT ON COLUMN user_answer.question_id IS '被作答题目主键';
COMMENT ON COLUMN user_answer.session_id IS '所属练习会话主键；为空表示非会话式记录';
COMMENT ON COLUMN user_answer.selected_keys IS '用户选择的选项键 JSON 数组';
COMMENT ON COLUMN user_answer.correct_keys IS '提交时题目的正确选项键 JSON 数组快照';
COMMENT ON COLUMN user_answer.is_correct IS '本次作答是否完全正确';
COMMENT ON COLUMN user_answer.elapsed_seconds IS '服务端计算的作答用时秒数，已设置上限';
COMMENT ON COLUMN user_answer.answered_at IS '提交作答时间';

-- ============================== 收藏与错题 ==============================
COMMENT ON TABLE user_collect IS '用户收藏表，同一用户和题目最多保留一条记录';
COMMENT ON COLUMN user_collect.id IS '收藏记录主键';
COMMENT ON COLUMN user_collect.user_id IS '收藏用户主键';
COMMENT ON COLUMN user_collect.question_id IS '被收藏题目主键';
COMMENT ON COLUMN user_collect.created_at IS '收藏时间';

COMMENT ON TABLE user_wrong IS '用户错题表，记录错误次数、连续答对次数和掌握状态';
COMMENT ON COLUMN user_wrong.id IS '错题记录主键';
COMMENT ON COLUMN user_wrong.user_id IS '用户主键';
COMMENT ON COLUMN user_wrong.question_id IS '错题主键';
COMMENT ON COLUMN user_wrong.wrong_count IS '累计答错次数';
COMMENT ON COLUMN user_wrong.consecutive_correct IS '当前连续答对次数，答错时归零';
COMMENT ON COLUMN user_wrong.mastered IS '是否已掌握；连续答对两次后自动置为 true';
COMMENT ON COLUMN user_wrong.last_wrong_at IS '最近一次答错时间';
COMMENT ON COLUMN user_wrong.last_answered_at IS '最近一次作答该题的时间';
COMMENT ON COLUMN user_wrong.created_at IS '首次进入错题集的时间';
COMMENT ON COLUMN user_wrong.updated_at IS '最后更新时间';

-- ============================== 试卷与考试 ==============================
COMMENT ON TABLE exam_paper IS '试卷定义表，支持固定题目试卷和按规则随机抽题试卷';
COMMENT ON COLUMN exam_paper.id IS '试卷主键';
COMMENT ON COLUMN exam_paper.title IS '试卷标题';
COMMENT ON COLUMN exam_paper.description IS '试卷说明';
COMMENT ON COLUMN exam_paper.kind IS '组卷类型：FIXED 固定卷，RANDOM 随机卷';
COMMENT ON COLUMN exam_paper.bank_id IS '随机抽题限定题库；固定卷也可用于标识题目来源';
COMMENT ON COLUMN exam_paper.random_rule IS '随机卷规则 JSON：题型数量、可选难度和每题分值';
COMMENT ON COLUMN exam_paper.duration_minutes IS '考试时长，单位分钟';
COMMENT ON COLUMN exam_paper.total_score IS '试卷总分';
COMMENT ON COLUMN exam_paper.pass_score IS '及格分';
COMMENT ON COLUMN exam_paper.question_count IS '试卷题目数量';
COMMENT ON COLUMN exam_paper.status IS '生命周期状态：DRAFT 草稿，PUBLISHED 已发布，ARCHIVED 已归档';
COMMENT ON COLUMN exam_paper.created_by IS '创建试卷的管理员用户主键';
COMMENT ON COLUMN exam_paper.created_at IS '创建时间';
COMMENT ON COLUMN exam_paper.updated_at IS '最后更新时间';
COMMENT ON COLUMN exam_paper.deleted IS '逻辑删除标记';

COMMENT ON TABLE exam_paper_question IS '固定试卷题目关联表，保存题目在试卷中的分值与顺序';
COMMENT ON COLUMN exam_paper_question.id IS '关联主键';
COMMENT ON COLUMN exam_paper_question.paper_id IS '所属试卷主键';
COMMENT ON COLUMN exam_paper_question.question_id IS '试卷题目主键';
COMMENT ON COLUMN exam_paper_question.score IS '该题在本试卷中的满分';
COMMENT ON COLUMN exam_paper_question.sort_order IS '题目在试卷中的展示顺序';

COMMENT ON TABLE exam_record IS '用户考试记录表，保存开考时间、截止时间、状态和最终成绩';
COMMENT ON COLUMN exam_record.id IS '考试记录主键';
COMMENT ON COLUMN exam_record.user_id IS '参加考试的用户主键';
COMMENT ON COLUMN exam_record.paper_id IS '使用的试卷定义主键';
COMMENT ON COLUMN exam_record.paper_title IS '开考时的试卷标题快照';
COMMENT ON COLUMN exam_record.kind IS '本次考试的组卷类型快照';
COMMENT ON COLUMN exam_record.status IS '考试状态：IN_PROGRESS 进行中，GRADED 已评分';
COMMENT ON COLUMN exam_record.started_at IS '实际开考时间';
COMMENT ON COLUMN exam_record.deadline_at IS '服务端计算的交卷截止时间';
COMMENT ON COLUMN exam_record.submitted_at IS '主动或自动交卷时间';
COMMENT ON COLUMN exam_record.duration_seconds IS '最终记录的考试用时秒数';
COMMENT ON COLUMN exam_record.total_score IS '本次考试总分快照';
COMMENT ON COLUMN exam_record.earned_score IS '评分后实际得分';
COMMENT ON COLUMN exam_record.pass_score IS '本次考试及格分快照';
COMMENT ON COLUMN exam_record.passed IS '是否及格；未评分时为空';
COMMENT ON COLUMN exam_record.correct_count IS '答对题目数量';
COMMENT ON COLUMN exam_record.question_count IS '本次考试题目总数';
COMMENT ON COLUMN exam_record.created_at IS '记录创建时间';
COMMENT ON COLUMN exam_record.updated_at IS '最后更新时间';
COMMENT ON COLUMN exam_record.version IS '乐观锁版本号，防止并发的交卷更新互相覆盖';

COMMENT ON TABLE exam_answer IS '考试答题明细表，同时保存本次抽题结果、题目顺序、分值和作答内容';
COMMENT ON COLUMN exam_answer.id IS '考试答题明细主键';
COMMENT ON COLUMN exam_answer.exam_record_id IS '所属考试记录主键';
COMMENT ON COLUMN exam_answer.question_id IS '题目主键';
COMMENT ON COLUMN exam_answer.position IS '题目在本次考试中的顺序，从 1 开始';
COMMENT ON COLUMN exam_answer.full_score IS '该题在本次考试中的满分快照';
COMMENT ON COLUMN exam_answer.selected_keys IS '用户当前选择的选项键 JSON 数组';
COMMENT ON COLUMN exam_answer.correct_keys IS '评分后写入的正确选项键 JSON 数组';
COMMENT ON COLUMN exam_answer.is_correct IS '评分后该题是否完全正确';
COMMENT ON COLUMN exam_answer.earned_score IS '评分后该题实际得分';
COMMENT ON COLUMN exam_answer.answered_at IS '用户最近一次保存该题答案的时间';

-- ============================== 学习统计 ==============================
COMMENT ON TABLE user_study_record IS '用户学习统计表，按用户、自然日和题库聚合答题数与用时';
COMMENT ON COLUMN user_study_record.id IS '统计记录主键';
COMMENT ON COLUMN user_study_record.user_id IS '用户主键';
COMMENT ON COLUMN user_study_record.study_date IS '学习自然日，按 app.study.zone 时区计算';
COMMENT ON COLUMN user_study_record.bank_id IS '题库主键；0 表示跨题库汇总的考试用时';
COMMENT ON COLUMN user_study_record.answer_count IS '当日累计作答题数';
COMMENT ON COLUMN user_study_record.correct_count IS '当日累计答对题数';
COMMENT ON COLUMN user_study_record.duration_seconds IS '当日累计学习用时秒数';
COMMENT ON COLUMN user_study_record.created_at IS '统计记录创建时间';
COMMENT ON COLUMN user_study_record.updated_at IS '统计记录最后更新时间';

