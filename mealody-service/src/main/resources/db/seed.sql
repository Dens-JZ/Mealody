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

-- -------------------------------------------------------------
-- 6. M2.15 扩充：再补 21 道（共 31 道：荤菜/下饭 13、素菜/快手 12、汤 6，湘菜为主）
--    封面为开发占位 URL（8578 端口），图片放入 data/images/recipes/ 后可见
-- -------------------------------------------------------------

-- 荤菜 · 湘 · 剁椒鱼头
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '剁椒鱼头', 'xiang', 'huncai', 45, '中等',
    '湘菜宴客硬菜：剁椒咸鲜带辣，鱼头蒸得嫩滑，垫底粉丝吸饱了汤汁。',
    'http://127.0.0.1:8578/images/recipes/duojiao-yutou.jpg', '🐟',
    '[{"name":"胖头鱼头","amount":"1个（约750g）","group":"肉蛋水产"},{"name":"剁椒","amount":"3大勺","group":"调料辅料"},{"name":"粉丝","amount":"1小把","group":"蔬菜豆品"},{"name":"生姜","amount":"4片","group":"蔬菜豆品"},{"name":"小葱","amount":"3根","group":"蔬菜豆品"},{"name":"蒸鱼豉油","amount":"2勺","group":"调料辅料"},{"name":"料酒","amount":"2勺","group":"调料辅料"}]',
    '["鱼头从中间劈开洗净，**内里抹料酒和姜片**腌十分钟去腥。","粉丝温水泡软铺在盘底，鱼头摊开摆在粉丝上。","**剁椒均匀铺满鱼头**，水开后大火蒸十二分钟。","倒掉盘中多余汤水，淋蒸鱼豉油撒葱花，**浇一勺热油**激香。"]',
    '水开后再上锅全程大火；蒸出的汤水一定要倒掉，否则发腥。',
    '配一碗米饭和一道清淡时蔬，剁椒拌饭非常下饭。',
    '["xiangla","xianxian"]', '["高蛋白"]', '["yuxia","la"]',
    'published', 68, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '剁椒鱼头');

-- 荤菜 · 湘 · 毛氏红烧肉
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '毛氏红烧肉', 'xiang', 'huncai', 60, '中等',
    '不放一滴酱油的湘式红烧肉，全靠糖色上红，肥而不腻、入口即化。',
    'http://127.0.0.1:8578/images/recipes/maoshi-hongshaorou.jpg', '🍖',
    '[{"name":"五花肉","amount":"500g","group":"肉蛋水产"},{"name":"冰糖","amount":"30g","group":"调料辅料"},{"name":"生姜","amount":"4片","group":"蔬菜豆品"},{"name":"八角","amount":"2颗","group":"调料辅料"},{"name":"干辣椒","amount":"5个","group":"蔬菜豆品"},{"name":"料酒","amount":"3勺","group":"调料辅料"},{"name":"盐","amount":"适量","group":"调料辅料"}]',
    '["五花肉切麻将块，冷水下锅加料酒姜片，**焯水撇沫**捞出沥干。","小火少油下冰糖，**炒到枣红色冒小泡**。","下肉块翻裹糖色，加姜片八角干辣椒和**热水没过肉**。","小火炖四十五分钟，大火收汁，**出锅前加少许盐**。"]',
    '不放酱油才叫毛氏；糖色宁浅勿深，收汁别收太干。',
    '配一份手撕包菜和清汤，肥瘦正好解腻。',
    '["xianxian","tian"]', '["高蛋白"]', '["zhurou"]',
    'published', 66, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '毛氏红烧肉');

-- 下饭 · 湘 · 香干炒肉
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '香干炒肉', 'xiang', 'xiafan', 15, '简单',
    '攸县香干配前腿肉猛火快炒，豆香肉香缠在一起，三碗饭起步。',
    'http://127.0.0.1:8578/images/recipes/xianggan-chaorou.jpg', '🍳',
    '[{"name":"香干","amount":"4块","group":"蔬菜豆品"},{"name":"猪前腿肉","amount":"150g","group":"肉蛋水产"},{"name":"青椒","amount":"2个","group":"蔬菜豆品"},{"name":"小米辣","amount":"3个","group":"蔬菜豆品"},{"name":"大蒜","amount":"3瓣","group":"蔬菜豆品"},{"name":"生抽","amount":"2勺","group":"调料辅料"},{"name":"老抽","amount":"半勺","group":"调料辅料"}]',
    '["香干切条，**热水泡两分钟**去豆腥更软弹。","猪肉肥瘦分开切薄片，青椒小米辣切圈。","肥肉下锅**煸出油**，下瘦肉炒变色，加蒜和小米辣爆香。","倒香干和青椒，加生抽老抽**大火翻炒两分钟**。"]',
    '香干先用热水泡能去豆腥也更入味；老抽只为上色别多放。',
    '配冬瓜排骨汤和一份清炒青菜。',
    '["xiangla","xianxian"]', '["高蛋白"]', '["zhurou","douzhipin","la"]',
    'published', 64, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '香干炒肉');

-- 荤菜 · 湘 · 腊味合蒸
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '腊味合蒸', 'xiang', 'huncai', 40, '简单',
    '腊肉腊肠层层码好，蒸汽把咸香逼进每一片肉里，冬天餐桌的灵魂。',
    'http://127.0.0.1:8578/images/recipes/lawei-hezheng.jpg', '🥓',
    '[{"name":"腊肉","amount":"200g","group":"肉蛋水产"},{"name":"腊肠","amount":"2根","group":"肉蛋水产"},{"name":"干豆角","amount":"1把","group":"蔬菜豆品"},{"name":"干辣椒","amount":"4个","group":"蔬菜豆品"},{"name":"生姜","amount":"3片","group":"蔬菜豆品"},{"name":"白糖","amount":"半勺","group":"调料辅料"}]',
    '["腊肉温水刷洗后**冷水泡半小时**去多余咸味，切厚片。","腊肠切片；干豆角提前泡软垫在盘底。","腊肉腊肠**紧实码在豆角上**，撒姜丝干辣椒和半勺糖。","水开大火蒸三十分钟，**倒扣装盘**即可。"]',
    '腊制品本身很咸，全程不加盐不加水酱油。垫底换成土豆也很香。',
    '配一份清炒时蔬和大碗米饭。',
    '["wuxiang","xianxian"]', '["高蛋白"]', '["zhurou"]',
    'published', 62, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '腊味合蒸');

-- 荤菜 · 川 · 回锅肉
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '回锅肉', 'chuan', 'huncai', 25, '中等',
    '川菜之首：二刀肉先煮后炒，豆瓣香裹着每一片卷起来的小灯盏窝。',
    'http://127.0.0.1:8578/images/recipes/huiguorou.jpg', '🥩',
    '[{"name":"带皮五花肉","amount":"350g","group":"肉蛋水产"},{"name":"蒜苗","amount":"3根","group":"蔬菜豆品"},{"name":"郫县豆瓣酱","amount":"1.5勺","group":"调料辅料"},{"name":"豆豉","amount":"1小勺","group":"调料辅料"},{"name":"甜面酱","amount":"半勺","group":"调料辅料"},{"name":"生姜","amount":"3片","group":"蔬菜豆品"},{"name":"料酒","amount":"2勺","group":"调料辅料"}]',
    '["五花肉冷水下锅加姜片料酒煮十五分钟，**筷子能轻松插透**关火，放凉切薄片。","少油下肉片，中小火**煸到出油微卷**成灯盏窝。","肉拨到一边，下豆瓣酱豆豉甜面酱**炒出红油**。","下蒜苗段和肉片**大火翻匀**出锅。"]',
    '肉要放凉再切才切得薄；豆瓣酱本身咸，不用另加盐。',
    '配蒜蓉生菜和紫菜蛋花汤正好。',
    '["xiangla","xianxian"]', '["高蛋白"]', '["zhurou","douzhipin","la"]',
    'published', 60, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '回锅肉');

-- 荤菜 · 川 · 水煮牛肉
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '水煮牛肉', 'chuan', 'huncai', 30, '中等',
    '麻辣鲜香一锅端，牛肉滑嫩垫上豆芽，最后那勺热油是灵魂。',
    'http://127.0.0.1:8578/images/recipes/shuizhu-niurou.jpg', '🌶️',
    '[{"name":"牛里脊","amount":"300g","group":"肉蛋水产"},{"name":"黄豆芽","amount":"200g","group":"蔬菜豆品"},{"name":"郫县豆瓣酱","amount":"2勺","group":"调料辅料"},{"name":"干辣椒","amount":"1把","group":"蔬菜豆品"},{"name":"花椒","amount":"1小勺","group":"调料辅料"},{"name":"大蒜","amount":"5瓣","group":"蔬菜豆品"},{"name":"淀粉","amount":"1勺","group":"调料辅料"},{"name":"生抽","amount":"2勺","group":"调料辅料"}]',
    '["牛肉**逆纹切薄片**，加生抽淀粉和少许水抓匀，封一层油腌十五分钟。","豆芽焯水垫在大碗底。","豆瓣酱炒出红油加水烧开，肉片**逐片下锅滑散**，变色连汤倒进碗里。","表面铺蒜末干辣椒花椒，**浇上滚烫热油**激香。"]',
    '肉片下锅后先别搅动，定型再推散；热油要冒青烟才够香。',
    '配一碗米饭和蒜蓉生菜解辣。',
    '["xiangla","xianxian"]', '["高蛋白"]', '["niurou","la"]',
    'published', 58, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '水煮牛肉');

-- 荤菜 · 鲁 · 糖醋里脊
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '糖醋里脊', 'lu', 'huncai', 35, '中等',
    '外酥里嫩的经典鲁菜，酸甜汁挂得均匀，孩子和女生都抢着吃。',
    'http://127.0.0.1:8578/images/recipes/tangcu-liji.jpg', '🍤',
    '[{"name":"猪里脊","amount":"300g","group":"肉蛋水产"},{"name":"鸡蛋","amount":"1个","group":"肉蛋水产"},{"name":"面粉","amount":"3勺","group":"调料辅料"},{"name":"淀粉","amount":"3勺","group":"调料辅料"},{"name":"番茄酱","amount":"3勺","group":"调料辅料"},{"name":"白糖","amount":"2勺","group":"调料辅料"},{"name":"白醋","amount":"2勺","group":"调料辅料"}]',
    '["里脊切粗条加盐料酒腌十分钟，**加蛋液面粉淀粉**抓成稠糊挂满每条。","油温五成热逐条下锅，**炸到浅黄捞出**；油烧到冒烟复炸二十秒。","锅留底油，白糖白醋番茄酱加两勺水**小火熬到冒大泡**。","倒里脊**翻裹均匀**，撒白芝麻出锅。"]',
    '复炸是酥脆关键；糖醋汁冒大泡才挂得住。',
    '配清淡的丝瓜蛋汤和一份素菜。',
    '["suantian"]', '["高蛋白"]', '["zhurou","xiaomai"]',
    'published', 56, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '糖醋里脊');

-- 荤菜 · 川 · 宫保鸡丁
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '宫保鸡丁', 'chuan', 'huncai', 20, '中等',
    '糊辣香配荔枝味，鸡丁滑嫩花生酥脆，一道菜吃出川菜的层次。',
    'http://127.0.0.1:8578/images/recipes/gongbao-jiding.jpg', '🥜',
    '[{"name":"鸡腿肉","amount":"300g","group":"肉蛋水产"},{"name":"炸花生米","amount":"1小把","group":"调料辅料"},{"name":"干辣椒","amount":"8个","group":"蔬菜豆品"},{"name":"花椒","amount":"1小勺","group":"调料辅料"},{"name":"大葱","amount":"1根","group":"蔬菜豆品"},{"name":"生抽","amount":"2勺","group":"调料辅料"},{"name":"陈醋","amount":"1.5勺","group":"调料辅料"},{"name":"白糖","amount":"1勺","group":"调料辅料"},{"name":"淀粉","amount":"1勺","group":"调料辅料"}]',
    '["鸡腿去骨切丁，加生抽淀粉腌十分钟；大葱切小段。","碗汁：生抽陈醋白糖淀粉加两勺水**调匀备用**。","热油下鸡丁滑到变白盛出，底油小火爆香花椒干辣椒和葱段。","鸡丁回锅，**倒碗汁大火翻到收汁挂糊**，最后下花生米翻两下。"]',
    '花生米最后放才脆；有花生过敏的记得避开。',
    '配番茄蛋汤和清炒藕片。',
    '["xiangla","suantian"]', '["高蛋白"]', '["jirou","huashengjianguo","la"]',
    'published', 54, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '宫保鸡丁');

-- 素菜 · 川 · 酸辣土豆丝
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '酸辣土豆丝', 'chuan', 'sucai', 10, '简单',
    '酸辣脆爽的国民素菜，土豆丝泡去淀粉，出锅前那一勺醋最提神。',
    'http://127.0.0.1:8578/images/recipes/suanla-tudousi.jpg', '🥔',
    '[{"name":"土豆","amount":"2个","group":"蔬菜豆品"},{"name":"干辣椒","amount":"5个","group":"蔬菜豆品"},{"name":"大蒜","amount":"3瓣","group":"蔬菜豆品"},{"name":"陈醋","amount":"2勺","group":"调料辅料"},{"name":"食盐","amount":"适量","group":"调料辅料"},{"name":"食用油","amount":"适量","group":"调料辅料"}]',
    '["土豆切细丝，**清水泡十分钟**洗去淀粉，沥干。","少油爆香干辣椒段和蒜片。","倒入土豆丝**大火快速翻炒**。","沿锅边淋陈醋加盐翻匀，**一分钟内出锅**。"]',
    '一定要洗掉淀粉、大火短炒，不然会软塌。',
    '配回锅肉和紫菜蛋花汤。',
    '["suanla","xianxian"]', '["低脂高纤"]', '["la"]',
    'published', 52, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '酸辣土豆丝');

-- 素菜 · 粤 · 蒜蓉生菜
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '蒜蓉生菜', 'yue', 'sucai', 8, '简单',
    '广式家庭最常做的绿叶菜：焯水锁翠，蒜蓉热油一浇就香。',
    'http://127.0.0.1:8578/images/recipes/suanrong-shengcai.jpg', '🥬',
    '[{"name":"生菜","amount":"2颗","group":"蔬菜豆品"},{"name":"大蒜","amount":"6瓣","group":"蔬菜豆品"},{"name":"蚝油","amount":"1勺","group":"调料辅料"},{"name":"食盐","amount":"适量","group":"调料辅料"},{"name":"食用油","amount":"适量","group":"调料辅料"}]',
    '["生菜掰开洗净，**沸水加油盐焯二十秒**捞出摆盘。","蒜末备好，一半下锅**小火煸到金黄**。","加蚝油生抽和两勺水**烧开成汁**。","汁连另一半生蒜末**浇在生菜上**。"]',
    '焯水时间要短、水要宽；生蒜末后放更冲香。',
    '配红烧排骨和冬瓜汤。',
    '["qingdan","suanxiang"]', '["低脂高纤"]', '[]',
    'published', 50, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '蒜蓉生菜');

-- 素菜 · 川 · 干煸四季豆
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '干煸四季豆', 'chuan', 'sucai', 20, '中等',
    '四季豆煸到起皱虎皮，配芽菜肉末干香四溢，下饭下酒都对。',
    'http://127.0.0.1:8578/images/recipes/ganbian-sijidou.jpg', '🫛',
    '[{"name":"四季豆","amount":"400g","group":"蔬菜豆品"},{"name":"猪肉末","amount":"50g","group":"肉蛋水产"},{"name":"芽菜","amount":"1勺","group":"调料辅料"},{"name":"干辣椒","amount":"5个","group":"蔬菜豆品"},{"name":"花椒","amount":"半小勺","group":"调料辅料"},{"name":"大蒜","amount":"3瓣","group":"蔬菜豆品"},{"name":"生抽","amount":"1勺","group":"调料辅料"}]',
    '["四季豆撕去老筋掰段，**油中小火慢慢煸**至表皮起皱。","盛出余油，下肉末炒散**炒到微焦**。","加干辣椒花椒蒜末芽菜**炒出香味**。","倒回四季豆淋生抽翻匀，**全程保持干香无水**。"]',
    '四季豆一定要煸熟透，半生有中毒风险；起皱才算到位。',
    '配番茄炒蛋和一碗米饭。',
    '["xiangla","xianxian"]', '["低脂高纤"]', '["zhurou","la"]',
    'published', 48, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '干煸四季豆');

-- 素菜 · 湘 · 凉拌黄瓜（快手）
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '凉拌黄瓜', 'xiang', 'kuaishou', 8, '简单',
    '拍碎才入味的蒜香凉拌黄瓜，夏天餐桌的常驻清爽位。',
    'http://127.0.0.1:8578/images/recipes/liangban-huanggua.jpg', '🥒',
    '[{"name":"黄瓜","amount":"2根","group":"蔬菜豆品"},{"name":"大蒜","amount":"4瓣","group":"蔬菜豆品"},{"name":"小米辣","amount":"2个","group":"蔬菜豆品"},{"name":"香醋","amount":"2勺","group":"调料辅料"},{"name":"生抽","amount":"1勺","group":"调料辅料"},{"name":"香油","amount":"几滴","group":"调料辅料"},{"name":"白糖","amount":"半勺","group":"调料辅料"}]',
    '["黄瓜洗净**用刀背拍裂**再切块，更易入味。","加少许盐腌五分钟，**倒掉多余汁水**。","蒜末小米辣生抽香醋白糖香油调成汁。","**充分拌匀**，冷藏十分钟风味更佳。"]',
    '拍而不切是灵魂；腌出的水要倒掉否则味道稀。',
    '配辣椒炒肉和冬瓜汤，解辣刚刚好。',
    '["suanxiang","qingdan"]', '["低脂高纤"]', '["la"]',
    'published', 46, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '凉拌黄瓜');

-- 素菜 · 湘 · 剁椒蒸茄子
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '剁椒蒸茄子', 'xiang', 'sucai', 15, '简单',
    '茄子软糯吸味，铺一层剁椒上锅一蒸，懒人版的湘味。',
    'http://127.0.0.1:8578/images/recipes/duojiao-zhengqiezi.jpg', '🍆',
    '[{"name":"长茄子","amount":"2根","group":"蔬菜豆品"},{"name":"剁椒","amount":"2大勺","group":"调料辅料"},{"name":"大蒜","amount":"4瓣","group":"蔬菜豆品"},{"name":"小葱","amount":"2根","group":"蔬菜豆品"},{"name":"生抽","amount":"1勺","group":"调料辅料"},{"name":"香油","amount":"几滴","group":"调料辅料"}]',
    '["茄子切长条，**淡盐水泡五分钟**防氧化，摆盘。","蒜末和剁椒铺在茄子上。","水开上锅**大火蒸八分钟**至软烂。","淋生抽香油，**撒葱花**即可。"]',
    '紫皮茄子不用去皮，营养都在皮里。',
    '配红烧排骨和紫菜蛋花汤。',
    '["xiangla","xianxian"]', '["低脂高纤"]', '["la"]',
    'published', 44, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '剁椒蒸茄子');

-- 快手 · 湘 · 番茄炒蛋
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '番茄炒蛋', 'xiang', 'kuaishou', 10, '简单',
    '国民下饭王：酸甜的番茄汁裹住金黄蛋块，怎么炒都不会出错。',
    'http://127.0.0.1:8578/images/recipes/fanqie-chaodan.jpg', '🍅',
    '[{"name":"番茄","amount":"2个","group":"蔬菜豆品"},{"name":"鸡蛋","amount":"3个","group":"肉蛋水产"},{"name":"小葱","amount":"2根","group":"蔬菜豆品"},{"name":"白糖","amount":"1小勺","group":"调料辅料"},{"name":"食盐","amount":"适量","group":"调料辅料"},{"name":"食用油","amount":"适量","group":"调料辅料"}]',
    '["番茄切块，鸡蛋加少许盐打散。","油热倒蛋液，**凝固后划散盛出**。","底油下番茄块，**炒出汁水**后加白糖和少许盐。","倒回鸡蛋**翻炒均匀**，撒葱花出锅。"]',
    '番茄去皮口感更顺滑；一小勺糖提鲜解酸。',
    '配青椒肉丝或任意荤菜都能搭。',
    '["suantian","xianxian"]', '["高蛋白"]', '["jidan"]',
    'published', 42, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '番茄炒蛋');

-- 素菜 · 粤 · 蒜蓉粉丝蒸娃娃菜
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '蒜蓉粉丝蒸娃娃菜', 'yue', 'sucai', 20, '简单',
    '娃娃菜清甜、粉丝吸汁，铺蒜蓉上锅一蒸，宴客也拿得出手。',
    'http://127.0.0.1:8578/images/recipes/suanrong-wawacai.jpg', '🥬',
    '[{"name":"娃娃菜","amount":"2颗","group":"蔬菜豆品"},{"name":"龙口粉丝","amount":"1小把","group":"蔬菜豆品"},{"name":"大蒜","amount":"8瓣","group":"蔬菜豆品"},{"name":"小米辣","amount":"2个","group":"蔬菜豆品"},{"name":"蒸鱼豉油","amount":"2勺","group":"调料辅料"},{"name":"食用油","amount":"适量","group":"调料辅料"}]',
    '["粉丝温水泡软铺盘底，娃娃菜纵向切条摆上。","蒜末一半小火**炒到金黄**，和另一半生蒜末拌匀。","蒜蓉均匀铺在娃娃菜上，水开大火蒸八分钟。","淋蒸鱼豉油撒小米辣，**浇热油**激香。"]',
    '半熟蒜加生蒜混合，蒜香更有层次。',
    '配清蒸鱼或白切鸡一类的清淡主菜。',
    '["qingdan","suanxiang"]', '["低脂高纤"]', '[]',
    'published', 40, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '蒜蓉粉丝蒸娃娃菜');

-- 素菜 · 湘 · 虎皮青椒
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '虎皮青椒', 'xiang', 'sucai', 12, '简单',
    '青椒煎出虎皮焦香，蒜末和香醋一拌，朴实却下饭。',
    'http://127.0.0.1:8578/images/recipes/hupi-qingjiao.jpg', '🫑',
    '[{"name":"薄皮青椒","amount":"6个","group":"蔬菜豆品"},{"name":"大蒜","amount":"4瓣","group":"蔬菜豆品"},{"name":"生抽","amount":"2勺","group":"调料辅料"},{"name":"香醋","amount":"1勺","group":"调料辅料"},{"name":"白糖","amount":"半勺","group":"调料辅料"},{"name":"食盐","amount":"少量","group":"调料辅料"}]',
    '["青椒洗净去蒂，**用勺子压扁**。","干锅下青椒加少许盐，**两面煎出虎皮**。","拨到一边下蒜末爆香。","加生抽香醋糖**翻拌收汁**。"]',
    '一定干锅煎，不放油或少油才能起虎皮。',
    '配小炒黄牛肉和一碗热米饭。',
    '["xiangla","suanla"]', '["低脂高纤","低碳水"]', '["la"]',
    'published', 38, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '虎皮青椒');

-- 素菜 · 苏 · 清炒藕片
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '清炒藕片', 'su', 'sucai', 12, '简单',
    '脆嫩藕片配青红椒点缀，急火快炒保持清爽本味。',
    'http://127.0.0.1:8578/images/recipes/qingchao-oupian.jpg', '🪷',
    '[{"name":"莲藕","amount":"1节","group":"蔬菜豆品"},{"name":"青椒","amount":"1个","group":"蔬菜豆品"},{"name":"红椒","amount":"1个","group":"蔬菜豆品"},{"name":"大蒜","amount":"3瓣","group":"蔬菜豆品"},{"name":"白醋","amount":"半勺","group":"调料辅料"},{"name":"食盐","amount":"适量","group":"调料辅料"}]',
    '["莲藕削皮切薄片，**泡加醋的清水**防发黑。","沸水焯三十秒捞出沥干。","热油爆香蒜片，下藕片和青红椒。","**大火快炒一分钟**，加盐沿锅边淋一点醋。"]',
    '藕片泡醋水、焯水不超时，才能又白又脆。',
    '配糖醋里脊一类的菜，清爽解腻。',
    '["qingdan","xianxian"]', '["低脂高纤"]', '[]',
    'published', 36, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '清炒藕片');

-- 汤 · 湘 · 番茄蛋汤
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '番茄蛋汤', 'xiang', 'tang', 10, '简单',
    '番茄煮出沙再打蛋花，酸甜暖胃的一碗家常汤。',
    'http://127.0.0.1:8578/images/recipes/fanqie-dantang.jpg', '🍅',
    '[{"name":"番茄","amount":"2个","group":"蔬菜豆品"},{"name":"鸡蛋","amount":"2个","group":"肉蛋水产"},{"name":"小葱","amount":"2根","group":"蔬菜豆品"},{"name":"食盐","amount":"适量","group":"调料辅料"},{"name":"香油","amount":"几滴","group":"调料辅料"}]',
    '["番茄切小块，鸡蛋打散。","少油下番茄**炒出沙**，加开水煮三分钟。","加盐调味，**沿筷子缓缓淋入蛋液**。","蛋花浮起关火，撒葱花滴香油。"]',
    '番茄先炒再加水，汤色红亮更浓。',
    '配任意荤菜和一份素菜就是完整一桌。',
    '["qingdan","suantian"]', '["低脂高纤"]', '["jidan"]',
    'published', 34, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '番茄蛋汤');

-- 汤 · 湘 · 玉米排骨汤
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '玉米排骨汤', 'xiang', 'tang', 70, '简单',
    '甜玉米和排骨慢炖，汤清带甜，老少皆宜的国民靓汤。',
    'http://127.0.0.1:8578/images/recipes/yumi-paigu-tang.jpg', '🌽',
    '[{"name":"猪肋排","amount":"400g","group":"肉蛋水产"},{"name":"甜玉米","amount":"1根","group":"蔬菜豆品"},{"name":"胡萝卜","amount":"1根","group":"蔬菜豆品"},{"name":"生姜","amount":"4片","group":"蔬菜豆品"},{"name":"料酒","amount":"2勺","group":"调料辅料"},{"name":"食盐","amount":"适量","group":"调料辅料"}]',
    '["排骨冷水下锅加料酒姜片，**焯水撇沫**捞出。","玉米胡萝卜切段，和排骨一起入锅加**足量热水**。","大火烧开转小火**炖一小时**。","出锅前再加盐。"]',
    '中途不加水；选甜玉米汤更清甜。',
    '配辣椒炒肉和手撕包菜。',
    '["qingdan","xianxian"]', '["低脂高纤","高蛋白"]', '["zhurou"]',
    'published', 32, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '玉米排骨汤');

-- 汤 · 湘 · 香菇炖鸡汤
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '香菇炖鸡汤', 'xiang', 'tang', 80, '简单',
    '土鸡配干香菇慢炖，汤金黄醇厚，秋冬最暖的一锅。',
    'http://127.0.0.1:8578/images/recipes/xianggu-jitang.jpg', '🍄',
    '[{"name":"土鸡","amount":"半只","group":"肉蛋水产"},{"name":"干香菇","amount":"8朵","group":"蔬菜豆品"},{"name":"生姜","amount":"4片","group":"蔬菜豆品"},{"name":"红枣","amount":"4颗","group":"蔬菜豆品"},{"name":"料酒","amount":"2勺","group":"调料辅料"},{"name":"食盐","amount":"适量","group":"调料辅料"}]',
    '["干香菇提前温水泡发，**泡菇水留着**。","鸡块冷水下锅焯水，**撇沫后温水洗净**。","鸡块、香菇、姜片、红枣入锅，倒入**泡菇水和热水**。","大火开转小火炖七十分钟，**出锅前加盐**。"]',
    '泡香菇的水沉淀后倒进汤里，鲜味不浪费。',
    '配清炒藕片和一碗饭。',
    '["xianxian","qingdan"]', '["高蛋白"]', '["jirou"]',
    'published', 30, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '香菇炖鸡汤');

-- 汤 · 粤 · 丝瓜蛋汤
INSERT INTO recipe (name, cuisine_code, dish_type, minutes, difficulty, intro,
    cover_image_url, emoji, ingredients, steps, tips, pairing,
    taste_tags, health_tags, avoid_tags, status, sort_weight, source)
SELECT '丝瓜蛋汤', 'yue', 'tang', 10, '简单',
    '丝瓜清甜滑嫩，蛋花点缀，夏天最爱的快手清汤。',
    'http://127.0.0.1:8578/images/recipes/sigua-dantang.jpg', '🥒',
    '[{"name":"丝瓜","amount":"1根","group":"蔬菜豆品"},{"name":"鸡蛋","amount":"2个","group":"肉蛋水产"},{"name":"生姜","amount":"2片","group":"蔬菜豆品"},{"name":"食盐","amount":"适量","group":"调料辅料"},{"name":"香油","amount":"几滴","group":"调料辅料"}]',
    '["丝瓜去皮切滚刀块，姜片切丝。","少油下姜丝和丝瓜**翻炒一分钟**。","加开水烧滚，**煮到丝瓜变软**。","淋入蛋液成蛋花，加盐滴香油出锅。"]',
    '丝瓜别煮太久，变软即可，久煮发黑。',
    '配蒜蓉粉丝蒸娃娃菜，清淡不腻。',
    '["qingdan","xianxian"]', '["低脂高纤"]', '["jidan"]',
    'published', 28, '种子'
WHERE NOT EXISTS (SELECT 1 FROM recipe WHERE name = '丝瓜蛋汤');
