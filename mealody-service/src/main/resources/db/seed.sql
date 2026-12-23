-- =============================================================
-- 食序 Mealody · 开发期种子数据 seed.sql（M1.3）
-- 依据：09 §4.6 字典建议、§10.1 种子节奏（M1 联调 ≥8 道，荤素汤都有）
--       12 字段命名；09 §10.1 版权：家常做法原创整理，source=种子
-- 前置：先执行 schema.sql
-- 幂等：字典用 INSERT IGNORE；菜谱按菜名判重，可重复执行
-- =============================================================

USE mealody;

-- -------------------------------------------------------------
-- 1. 字典：菜系（八大菜系）
-- -------------------------------------------------------------
INSERT IGNORE INTO dict_item (type, code, name, sort, enabled) VALUES
    ('cuisine', 'xiang', '湘', 1, 1),
    ('cuisine', 'chuan', '川', 2, 1),
    ('cuisine', 'yue',   '粤', 3, 1),
    ('cuisine', 'lu',    '鲁', 4, 1),
    ('cuisine', 'su',    '苏', 5, 1),
    ('cuisine', 'zhe',   '浙', 6, 1),
    ('cuisine', 'min',   '闽', 7, 1),
    ('cuisine', 'hui',   '徽', 8, 1);

-- -------------------------------------------------------------
-- 2. 字典：菜品类型
-- -------------------------------------------------------------
INSERT IGNORE INTO dict_item (type, code, name, sort, enabled) VALUES
    ('dish_category', 'huncai', '荤菜', 1, 1),
    ('dish_category', 'sucai',  '素菜', 2, 1),
    ('dish_category', 'tang',   '汤',   3, 1),
    ('dish_category', 'xiafan', '下饭', 4, 1),
    ('dish_category', 'kuaishou', '快手', 5, 1);

-- -------------------------------------------------------------
-- 3. 字典：口味（8 个）
-- -------------------------------------------------------------
INSERT IGNORE INTO dict_item (type, code, name, sort, enabled) VALUES
    ('taste', 'qingdan',  '清淡', 1, 1),
    ('taste', 'xianxian', '咸鲜', 2, 1),
    ('taste', 'xiangla',  '香辣', 3, 1),
    ('taste', 'suanla',   '酸辣', 4, 1),
    ('taste', 'suantian', '酸甜', 5, 1),
    ('taste', 'tian',     '甜',   6, 1),
    ('taste', 'wuxiang',  '五香', 7, 1),
    ('taste', 'suanxiang','蒜香', 8, 1);

-- -------------------------------------------------------------
-- 4. 字典：忌口（10 个，与 recipe.avoid_tags 对应）
-- -------------------------------------------------------------
INSERT IGNORE INTO dict_item (type, code, name, sort, enabled) VALUES
    ('avoid', 'zhurou',        '猪肉',   1, 1),
    ('avoid', 'niurou',        '牛肉',   2, 1),
    ('avoid', 'jirou',         '鸡肉',   3, 1),
    ('avoid', 'yuxia',         '鱼虾',   4, 1),
    ('avoid', 'jidan',         '鸡蛋',   5, 1),
    ('avoid', 'naizhipin',     '奶制品', 6, 1),
    ('avoid', 'douzhipin',     '豆制品', 7, 1),
    ('avoid', 'huashengjianguo','花生坚果', 8, 1),
    ('avoid', 'xiaomai',       '小麦',   9, 1),
    ('avoid', 'la',            '辣',    10, 1);

-- -------------------------------------------------------------
-- 5. 菜谱：10 道，湘菜为主；荤 4 + 下饭 1 + 素 3 + 汤 2
--    封面为开发占位 URL，图片文件放入 data/images/recipes/ 后可见
-- -------------------------------------------------------------

-- 荤菜 · 湘 · 辣椒炒肉
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '辣椒炒肉', 'xiang', 'huncai', 15, '简单',
    '湘菜下饭头牌：五花肉煸出油，螺丝椒虎皮后吸满肉香，猛火快炒出锅。',
    'http://127.0.0.1:8080/images/recipes/lajiao-chaorou.jpg', '🌶️',
    '[{"name":"猪前腿肉","amount":"250g","group":"肉蛋水产"},{"name":"螺丝椒","amount":"300g","group":"蔬菜豆品"},{"name":"大蒜","amount":"4瓣","group":"蔬菜豆品"},{"name":"豆豉","amount":"1小勺","group":"调料辅料"},{"name":"生抽","amount":"2勺","group":"调料辅料"},{"name":"盐","amount":"适量","group":"调料辅料"}]',
    '["猪肉肥瘦分开，**瘦肉加半勺生抽抓腌**十分钟。","干锅下螺丝椒，加少许盐，**煸到表皮起虎皮**盛出。","余油下肥肉**煸出猪油**，加豆豉蒜片爆香。","下瘦肉炒至变色，回锅青椒，**大火翻匀**即可。"]',
    '怕辣可换普通青椒并去籽；豆豉本身有咸味，盐要少放。',
    '配一碗米饭和一份清淡时蔬，正好压住辣味。',
    '["xiangla","xianxian"]', '["高蛋白"]', '["zhurou","la"]',
    'published', 100, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '辣椒炒肉');

-- 荤菜 · 湘 · 小炒黄牛肉
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '小炒黄牛肉', 'xiang', 'huncai', 18, '中等',
    '牛肉切薄片配小米辣猛火快炒，椒香浓郁，湘菜馆点单王。',
    'http://127.0.0.1:8080/images/recipes/xiaochao-huangniurou.jpg', '🐂',
    '[{"name":"牛里脊","amount":"250g","group":"肉蛋水产"},{"name":"小米辣","amount":"6个","group":"蔬菜豆品"},{"name":"青椒","amount":"2个","group":"蔬菜豆品"},{"name":"香菜","amount":"1小把","group":"蔬菜豆品"},{"name":"大蒜","amount":"4瓣","group":"蔬菜豆品"},{"name":"生抽","amount":"2勺","group":"调料辅料"},{"name":"淀粉","amount":"1勺","group":"调料辅料"}]',
    '["牛肉**逆纹切薄片**，加生抽、淀粉、一点油抓匀腌十分钟。","小米辣、青椒切圈，蒜切片，香菜切段。","锅烧到**冒烟再下油**，牛肉滑炒十秒变色盛出。","底油爆香辣椒蒜片，回锅牛肉，下香菜**大火翻三下**出锅。"]',
    '全程大火、动作要快，牛肉久炒会老。',
    '配米饭或拌粉都合适，再来份紫菜蛋花汤解辣。',
    '["xiangla","xianxian"]', '["高蛋白"]', '["niurou","la"]',
    'published', 95, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '小炒黄牛肉');

-- 荤菜 · 湘 · 红烧排骨
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '红烧排骨', 'xiang', 'huncai', 45, '中等',
    '糖色裹住排骨，咸鲜里带一点回甜，炖得软烂，家常硬菜。',
    'http://127.0.0.1:8080/images/recipes/hongshao-paigu.jpg', '🍖',
    '[{"name":"猪肋排","amount":"500g","group":"肉蛋水产"},{"name":"冰糖","amount":"20g","group":"调料辅料"},{"name":"生姜","amount":"4片","group":"蔬菜豆品"},{"name":"八角","amount":"1颗","group":"调料辅料"},{"name":"生抽","amount":"3勺","group":"调料辅料"},{"name":"料酒","amount":"2勺","group":"调料辅料"}]',
    '["排骨冷水下锅加料酒，**焯水后温水洗净**沥干。","少油下冰糖，**小火炒到琥珀色小泡**。","下排骨翻裹糖色，加姜八角、生抽和热水**没过排骨**。","大火开转小火炖四十分钟，**大火收汁**到挂勺。"]',
    '炒糖色宁浅勿黑；加水一定要加热水，肉才不柴。',
    '配一份手撕包菜和冬瓜汤，一桌正好。',
    '["xianxian","tian"]', '["高蛋白"]', '["zhurou"]',
    'published', 90, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '红烧排骨');

-- 荤菜 · 川 · 辣子鸡
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '辣子鸡', 'chuan', 'huncai', 30, '中等',
    '干辣椒海里找鸡丁，外酥里嫩、麻辣干香，越嚼越香。',
    'http://127.0.0.1:8080/images/recipes/laziji.jpg', '🐔',
    '[{"name":"鸡腿肉","amount":"400g","group":"肉蛋水产"},{"name":"干辣椒","amount":"一大把","group":"蔬菜豆品"},{"name":"花椒","amount":"1小勺","group":"调料辅料"},{"name":"熟白芝麻","amount":"1勺","group":"调料辅料"},{"name":"料酒","amount":"2勺","group":"调料辅料"},{"name":"生抽","amount":"2勺","group":"调料辅料"},{"name":"淀粉","amount":"适量","group":"调料辅料"}]',
    '["鸡腿去骨切小丁，加料酒生抽淀粉**腌二十分钟**。","油温六成热下鸡丁，**炸到金黄捞出**，升高油温复炸三十秒。","少油小火香花椒和干辣椒段。","倒鸡丁撒芝麻**大火翻匀**出锅。"]',
    '复炸是酥脆关键；辣椒煸到棕红别煸黑。',
    '配清淡的蒜蓉西兰花和紫菜蛋花汤平衡麻辣。',
    '["xiangla","wuxiang"]', '["高蛋白"]', '["jirou","la","huashengjianguo"]',
    'published', 85, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '辣子鸡');

-- 下饭 · 川 · 麻婆豆腐
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '麻婆豆腐', 'chuan', 'xiafan', 20, '简单',
    '麻、辣、烫、嫩，肉末裹着豆腐咕嘟冒泡，米饭杀手。',
    'http://127.0.0.1:8080/images/recipes/mapo-doufu.jpg', '🥡',
    '[{"name":"嫩豆腐","amount":"1盒","group":"蔬菜豆品"},{"name":"猪肉末","amount":"80g","group":"肉蛋水产"},{"name":"郫县豆瓣酱","amount":"1.5勺","group":"调料辅料"},{"name":"蒜苗","amount":"2根","group":"蔬菜豆品"},{"name":"花椒粉","amount":"半小勺","group":"调料辅料"},{"name":"水淀粉","amount":"适量","group":"调料辅料"}]',
    '["豆腐切块**盐水焯一分钟**去豆腥，捞出沥干。","炒香肉末，下豆瓣酱**炒出红油**。","加水烧开放豆腐，**小火推煮**三分钟。","分两次勾芡，撒蒜苗和**花椒粉**出锅。"]',
    '推豆腐用勺背别用铲，一翻就碎；花椒粉起锅后再放才麻。',
    '配一碗米饭和一份清炒时蔬。',
    '["xiangla","xianxian"]', '["高蛋白"]', '["zhurou","douzhipin","la"]',
    'published', 88, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '麻婆豆腐');

-- 素菜 · 湘 · 手撕包菜
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '手撕包菜', 'xiang', 'sucai', 10, '简单',
    '不用刀全用手撕，酸辣脆爽，十分钟上桌的国民素菜。',
    'http://127.0.0.1:8080/images/recipes/shousi-baocai.jpg', '🥬',
    '[{"name":"包菜","amount":"半颗","group":"蔬菜豆品"},{"name":"五花肉片","amount":"50g","group":"肉蛋水产"},{"name":"干辣椒","amount":"4个","group":"蔬菜豆品"},{"name":"大蒜","amount":"3瓣","group":"蔬菜豆品"},{"name":"陈醋","amount":"1勺","group":"调料辅料"},{"name":"生抽","amount":"1勺","group":"调料辅料"}]',
    '["包菜**用手撕成片**，硬梗丢掉，洗净沥干。","少油煸香肉片、干辣椒和蒜片。","大火下包菜**快速翻炒**到断生变软。","沿锅边淋陈醋，加生抽翻匀出锅。"]',
    '一定要沥干水分，火要猛，炒久了出水就不脆了。',
    '配辣椒炒肉和一份汤，就是标准湘菜三件套。',
    '["suanla","xianxian"]', '["低脂高纤"]', '["zhurou","la"]',
    'published', 80, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '手撕包菜');

-- 素菜 · 湘 · 擂辣椒皮蛋
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '擂辣椒皮蛋', 'xiang', 'sucai', 12, '简单',
    '青椒烧出虎皮和焦香，和皮蛋一起擂碎，拌饭一绝。',
    'http://127.0.0.1:8080/images/recipes/leilajiao-pidan.jpg', '🥚',
    '[{"name":"线椒","amount":"4根","group":"蔬菜豆品"},{"name":"皮蛋","amount":"3个","group":"肉蛋水产"},{"name":"大蒜","amount":"3瓣","group":"蔬菜豆品"},{"name":"生抽","amount":"2勺","group":"调料辅料"},{"name":"香醋","amount":"半勺","group":"调料辅料"},{"name":"香油","amount":"几滴","group":"调料辅料"}]',
    '["干锅下青椒，**压着煸到满皮虎皮焦斑**，撕去表皮。","皮蛋剥壳切块，和辣椒蒜末一起放擂钵。","加生抽香醋，**边擂边压**到喜欢的粗细。","淋香油拌匀即可。"]',
    '没有擂钵用深碗加擀面杖压也行；喜欢蛋香留大块别擂太碎。',
    '配红烧排骨和冬瓜排骨汤，荤素刚好。',
    '["xiangla","xianxian"]', '["低碳水"]', '["la","jidan"]',
    'published', 75, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '擂辣椒皮蛋');

-- 素菜 · 粤 · 蒜蓉西兰花
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '蒜蓉西兰花', 'yue', 'sucai', 12, '简单',
    '焯水保翠绿，蒜香裹着花球，清爽解辣的快手素菜。',
    'http://127.0.0.1:8080/images/recipes/suanrong-xilanhua.jpg', '🥦',
    '[{"name":"西兰花","amount":"1颗","group":"蔬菜豆品"},{"name":"大蒜","amount":"6瓣","group":"蔬菜豆品"},{"name":"蚝油","amount":"1勺","group":"调料辅料"},{"name":"盐","amount":"适量","group":"调料辅料"},{"name":"食用油","amount":"适量","group":"调料辅料"}]',
    '["西兰花掰小朵盐水泡十分钟，**沸水加盐油焯四十秒**捞出。","大蒜全部切成蒜末。","少油**小火煸蒜末到金黄**，下西兰花。","加蚝油少许盐，**大火翻匀**出锅。"]',
    '焯水时间别超一分钟，久了发黄软烂；蒜末分两次放更香。',
    '辣菜太多时的固定解辣位，配紫菜蛋花汤也好。',
    '["qingdan","suanxiang"]', '["低脂高纤"]', '[]',
    'published', 70, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '蒜蓉西兰花');

-- 汤 · 湘 · 冬瓜排骨汤
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '冬瓜排骨汤', 'xiang', 'tang', 60, '简单',
    '排骨炖到骨肉分离，冬瓜吸饱汤汁清甜，一锅稳妥的家常汤。',
    'http://127.0.0.1:8080/images/recipes/donggua-paigu-tang.jpg', '🍲',
    '[{"name":"猪肋排","amount":"400g","group":"肉蛋水产"},{"name":"冬瓜","amount":"500g","group":"蔬菜豆品"},{"name":"生姜","amount":"4片","group":"蔬菜豆品"},{"name":"料酒","amount":"2勺","group":"调料辅料"},{"name":"盐","amount":"适量","group":"调料辅料"},{"name":"小葱","amount":"2根","group":"蔬菜豆品"}]',
    '["排骨冷水下锅加料酒姜片，**焯水撇沫后温水冲洗**。","排骨入砂锅加**足量热水**和姜片，大火开转小火一小时。","后四十分钟下冬瓜块，**炖到冬瓜变透明**。","出锅前加盐，撒葱花。"]',
    '水一次加足，中途加冷水汤会发腥；盐一定最后放。',
    '配辣椒炒肉和手撕包菜，辣配汤最舒服。',
    '["qingdan","xianxian"]', '["低脂高纤","高蛋白"]', '["zhurou"]',
    'published', 78, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '冬瓜排骨汤');

-- 汤 · 粤 · 紫菜蛋花汤
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '紫菜蛋花汤', 'yue', 'tang', 8, '简单',
    '烧水打蛋十分钟不到，蛋花薄如蝉翼，饭桌上的定心丸。',
    'http://127.0.0.1:8080/images/recipes/zicai-danhua-tang.jpg', '🥣',
    '[{"name":"紫菜","amount":"10g","group":"蔬菜豆品"},{"name":"鸡蛋","amount":"2个","group":"肉蛋水产"},{"name":"小葱","amount":"2根","group":"蔬菜豆品"},{"name":"香油","amount":"几滴","group":"调料辅料"},{"name":"盐","amount":"适量","group":"调料辅料"},{"name":"白胡椒粉","amount":"少许","group":"调料辅料"}]',
    '["紫菜撕小块放碗底，鸡蛋打散。","锅中水烧开，**加盐和白胡椒粉**调味。","**沿筷子缓缓淋入蛋液**，蛋花浮起即关火。","冲入碗中，撒葱花滴香油。"]',
    '蛋液一定淋进滚水而不是煮，久煮蛋花就老了。',
    '任何辣菜的固定搭档，十分钟补齐一桌汤位。',
    '["qingdan","xianxian"]', '["低脂高纤"]', '["jidan"]',
    'published', 72, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '紫菜蛋花汤');
