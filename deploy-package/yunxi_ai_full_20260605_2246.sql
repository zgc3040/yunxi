-- MySQL dump 10.13  Distrib 8.0.45, for Win64 (x86_64)
--
-- Host: localhost    Database: yunxi_ai
-- ------------------------------------------------------
-- Server version	5.5.62-log

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `admin_account`
--

DROP TABLE IF EXISTS `admin_account`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `admin_account` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_account`
--

LOCK TABLES `admin_account` WRITE;
/*!40000 ALTER TABLE `admin_account` DISABLE KEYS */;
INSERT INTO `admin_account` VALUES (1,'admin','$2a$10$0HzNSBbgyYggBAwiBkbIjOh7kbsqpZ5vOr8x1VJ6guvGHbef1NOiK','2026-05-27 05:49:57','2026-06-03 17:17:11');
/*!40000 ALTER TABLE `admin_account` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `agent_commission_record`
--

DROP TABLE IF EXISTS `agent_commission_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `agent_commission_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `agent_user_id` bigint(20) NOT NULL,
  `buyer_user_id` bigint(20) NOT NULL,
  `order_no` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `package_id` bigint(20) NOT NULL,
  `package_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `order_amount` decimal(10,2) NOT NULL,
  `commission_rate` decimal(5,2) NOT NULL DEFAULT '0.00',
  `commission_amount` decimal(10,2) NOT NULL DEFAULT '0.00',
  `status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'SETTLED',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_agent_created` (`agent_user_id`,`created_at`),
  KEY `idx_buyer_user_id` (`buyer_user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `agent_commission_record`
--

LOCK TABLES `agent_commission_record` WRITE;
/*!40000 ALTER TABLE `agent_commission_record` DISABLE KEYS */;
INSERT INTO `agent_commission_record` VALUES (1,519,519,'JL20260604205608B51A7780',0,'后台奖励-后台发放奖励',10.00,100.00,10.00,'SETTLED','2026-06-04 12:56:08',NULL),(2,519,519,'JL202606042214053B97D8C1',0,'后台奖励-后台发放奖励',10.01,100.00,10.01,'SETTLED','2026-06-04 14:14:05',NULL),(3,519,519,'JL202606042238120778C553',0,'后台奖励-后台发放奖励',10.01,100.00,10.01,'SETTLED','2026-06-04 14:38:12',NULL),(4,519,519,'JL20260604224011C270CFC0',0,'后台奖励-后台发放奖励',10.01,100.00,10.01,'SETTLED','2026-06-04 14:40:11',NULL),(5,519,519,'JL202606042241316B4ED071',0,'后台奖励-后台发放奖励',10.01,100.00,10.01,'SETTLED','2026-06-04 14:41:31',NULL),(6,519,519,'JL202606051944235CCAA8FB',0,'后台奖励|平台发放奖励|',10.00,100.00,10.00,'SETTLED','2026-06-05 11:44:23',NULL),(7,519,519,'JL20260605220243C0B18F55',0,'后台奖励|平台发放奖励|',10.00,100.00,10.00,'SETTLED','2026-06-05 14:02:43',NULL),(8,519,519,'JL2026060522142107544785',0,'后台奖励|平台发放奖励|',10.00,100.00,10.00,'SETTLED','2026-06-05 14:14:21',NULL);
/*!40000 ALTER TABLE `agent_commission_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `agent_withdrawal_order`
--

DROP TABLE IF EXISTS `agent_withdrawal_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `agent_withdrawal_order` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `order_no` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `real_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `account` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `amount` decimal(10,2) NOT NULL,
  `actual_amount` decimal(10,2) NOT NULL,
  `status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING_REVIEW',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user_created` (`user_id`,`created_at`),
  KEY `idx_status_created` (`status`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `agent_withdrawal_order`
--

LOCK TABLES `agent_withdrawal_order` WRITE;
/*!40000 ALTER TABLE `agent_withdrawal_order` DISABLE KEYS */;
INSERT INTO `agent_withdrawal_order` VALUES (1,'TX20260604205640FB3223C1',519,'周国程','19912916510',10.00,10.00,'SUCCESS','2026-06-04 12:56:40','2026-06-04 12:57:42'),(2,'TX20260604223348F090DEC8',519,'周国程','19912916510',10.01,10.01,'PENDING_PAYMENT','2026-06-04 14:33:48','2026-06-05 14:28:18'),(3,'TX2026060519131512FB524D',519,'周国程','19912916510',30.03,30.03,'PENDING_PAYMENT','2026-06-05 11:13:15','2026-06-05 14:28:16'),(4,'TX20260605194441AA2C390B',519,'周国程','19912916510',5.00,5.00,'PENDING_PAYMENT','2026-06-05 11:44:41','2026-06-05 14:28:14'),(5,'TX2026060519444600845290',519,'周国程','19912916510',5.00,5.00,'PENDING_PAYMENT','2026-06-05 11:44:46','2026-06-05 14:09:52'),(6,'TX202606052202477211F2C2',519,'周国程','19912916510',10.00,10.00,'SUCCESS','2026-06-05 14:02:47','2026-06-05 14:10:00'),(7,'TX20260605221429F93472CC',519,'周国程','19912916510',1.00,1.00,'PENDING_PAYMENT','2026-06-05 14:14:29','2026-06-05 14:28:19'),(8,'TX20260605221432B52EE2AE',519,'周国程','19912916510',9.00,9.00,'PENDING_PAYMENT','2026-06-05 14:14:32','2026-06-05 14:28:21');
/*!40000 ALTER TABLE `agent_withdrawal_order` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ai_generation_record`
--

DROP TABLE IF EXISTS `ai_generation_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_generation_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) NOT NULL,
  `tool_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `title` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `input_content` mediumtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `prompt_content` mediumtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `output_content` mediumtext COLLATE utf8mb4_unicode_ci,
  `model_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `token_usage` int(11) NOT NULL DEFAULT '0',
  `status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'PENDING/SUCCESS/FAILED',
  `error_message` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_user_created` (`user_id`,`created_at`),
  KEY `idx_tool_code` (`tool_code`),
  CONSTRAINT `fk_generation_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=359 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 生成记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ai_generation_record`
--

LOCK TABLES `ai_generation_record` WRITE;
/*!40000 ALTER TABLE `ai_generation_record` DISABLE KEYS */;
INSERT INTO `ai_generation_record` VALUES (352,519,'AI_GIRLFRIEND','你在干嘛','{\"content\":\"以下是当前对话，请根据上下文自然回复。\\n用户：你好\\nAI：（歪头看你）你好呀～\\nAI：怎么突然这么客气，都不像你了呢。\\n用户：你在干嘛\",\"tone\":\"俏皮\",\"_latestMessageTitle\":\"你在干嘛\"}','你正在进行沉浸式故事聊天，当前扮演用户身边一位亲近、温柔、有一点俏皮的女友角色。你可以给自己取一个自然的人名，例如“林晚”“苏念”“小禾”，并用这个身份和用户对话。语气：俏皮。请去除AI味，像真人聊天一样接话，但这是虚拟陪伴角色，不要承诺现实身份、线下见面或真实恋爱关系。回复要求：1. 不要主动说自己是AI，不要使用“作为AI语言模型”“根据你的需求”等机械表达；2. 如果用户问“你是谁”，可以用故事身份回答，例如“我是林晚呀。”下一句“你不记得我了吗？”；3. 如果用户明确追问你是不是AI、是不是真人、能不能现实见面，再温柔说明自己是云羲AI里的虚拟陪伴角色；4. 每次只发1到3句短句，每句单独一行，像连续聊天气泡，不要合成一大段；5. 不要写标题、列表、总结、报告，不要每次都问“有什么可以帮你”；6. 保持上下文连续，像微信聊天一样自然。用户内容：以下是当前对话，请根据上下文自然回复。\n用户：你好\nAI：（歪头看你）你好呀～\nAI：怎么突然这么客气，都不像你了呢。\n用户：你在干嘛\n\n沉浸式时间上下文：当前真实时间是2026年06月03日 20:22，星期三，时区为中国标准时间。请把这个时间当作你和用户此刻聊天的真实场景来使用。当用户提到今天、明天、早上、中午、晚上、睡觉、吃饭、工作、上学、节日或问时间时，要结合这个时间自然回应；不要生硬复述时间，除非用户明确询问。','<p class=\"doc-line\">（晃了晃手机）刚洗完澡，正窝在沙发上刷手机呢～</p><br><p class=\"doc-line\">你今晚怎么想起找我啦？</p>','deepseek-v4-flash',460,'SUCCESS',NULL,'2026-06-03 12:22:44','2026-06-03 12:22:46'),(353,519,'XIAOHONGSHU_CREATE','广东省','{\"topic\":\"广东省\",\"style\":\"避坑\"}','请围绕主题“广东省”创作一篇小红书文案。风格：避坑。要求包含吸引人的标题、正文、分段和话题标签。','<p class=\"doc-heading\">🌧️广东避雷指南｜本地人含泪总结的血泪经验！</p><br><p class=\"doc-line\">不是在黑广东！但这些坑不避开真的会气到哭😭</p><br><p class=\"doc-heading\">📌 广东不是“四季如春”！</p><p class=\"doc-line\">你以为来广东就是温暖度假？回南天墙壁流泪💧，夏天出门秒变“铁板烧”🔥，台风天暴雨直接划船上班…</p><p class=\"doc-line\"><strong>避坑</strong>：行李箱一定要带：</p><p class=\"doc-line\">✅ 速干衣 ✅ 防水鞋 ✅ 便携除湿袋</p><p class=\"doc-line\">❌ 别信“只带夏装”的鬼话！</p><br><p class=\"doc-heading\">🚇交通篇｜地铁比打车更明智</p><p class=\"doc-line\"><strong>早高峰的广州3号线</strong>：不是挤地铁，是参加“人类压缩实验”😱</p><p class=\"doc-line\"><strong>景区周边的士</strong>：不打表、绕路、假发票三连招…</p><p class=\"doc-line\"><strong>避坑</strong>：</p><p class=\"doc-line\">1️⃣ 用“广州地铁”APP提前看拥挤度</p><p class=\"doc-line\">2️⃣ 打车一定开导航+坚持要求打表</p><p class=\"doc-line\">3️⃣ 共享电动车比短途打车更香🛵</p><br><p class=\"doc-heading\">🍜美食篇｜网红店不如巷子香</p><p class=\"doc-line\"><strong>北京路网红小吃街</strong>：一碗糖水卖48元？本地阿姨笑你傻😂</p><p class=\"doc-line\"><strong>茶楼点心“时价”</strong>：结账才发现一笼虾饺88元💸</p><p class=\"doc-line\"><strong>避坑</strong>：</p><p class=\"doc-line\">✅ 跟着本地大爷大妈排队的街边店</p><p class=\"doc-line\">✅ 提前问价！说“要多少钱”不说“来一份”</p><p class=\"doc-line\">✅ 推荐：菜市场旁的早餐店（肠粉+艇仔粥人均15元封顶）</p><br><p class=\"doc-heading\">🏖️景点篇｜这些坑我替你踩过了</p><p class=\"doc-line\"><strong>珠海长隆</strong>：暑假周末去=看人海+排队2小时玩5分钟🎢</p><p class=\"doc-line\"><strong>深圳世界之窗</strong>：门票220元看微缩模型？年轻人快逃！</p><p class=\"doc-line\"><strong>避坑</strong>：</p><p class=\"doc-line\">1️⃣ 工作日去主题乐园，体验感翻倍</p><p class=\"doc-line\">2️⃣ 小众景点更惊艳：佛山岭南天地、汕头老城骑楼</p><p class=\"doc-line\">3️⃣ 海岛游查天气！大浪会停航困在岛上🚤</p><br><p class=\"doc-heading\">💡生存指南｜本地人不会说的秘密</p><p class=\"doc-line\">• <strong>粤语听不懂</strong>？大胆说普通话，年轻人基本都会</p><p class=\"doc-line\">• <strong>租房别看精美网图</strong>：城中村握手楼真实存在🏠</p><p class=\"doc-line\">• <strong>凉茶不是奶茶</strong>：癍痧凉茶苦到怀疑人生，别轻易尝试</p><p class=\"doc-line\">• <strong>台风天囤粮</strong>：黄色预警就出门买泡面，红色预警门都出不去🌀</p><br><p class=\"doc-heading\">🌟 最后一句大实话</p><p class=\"doc-line\">广东的“坑”多半是<strong>信息差+不了解本地节奏</strong>，做好功课其实超好玩！</p><p class=\"doc-line\">早茶叹一盅两件，夜宵吃海鲜大排档，感受岭南烟火气～</p><p class=\"doc-line\"><strong>收藏这篇，广东之旅少走十年弯路！</strong></p><br><p class=\"doc-line\">#广东旅游 #避坑指南 #广东省自由行 #广州深圳旅行 #小众旅行地 #旅行干货 #本地人推荐 #粤港澳大湾区</p><br><p class=\"doc-line\">📷 图片建议：</p><p class=\"doc-line\">回南天墙面水珠特写</p><p class=\"doc-line\">广州3号线拥挤车厢实拍</p><p class=\"doc-line\">老城区肠粉店价目表</p><p class=\"doc-line\">台风天超市空货架</p><p class=\"doc-line\">凉茶铺阿姨笑脸+苦瓜表情对比</p>','mimo-v2.5-pro',1350,'SUCCESS',NULL,'2026-06-05 08:25:56','2026-06-05 08:26:28'),(354,519,'XIAOHONGSHU_CREATE','赶海','{\"topic\":\"赶海\",\"style\":\"避坑\"}','请围绕主题“赶海”创作一篇小红书文案。风格：避坑。要求包含吸引人的标题、正文、分段和话题标签。','<p class=\"doc-heading\">⚠️别再被网红赶海视频骗了！我花300路费挖了半桶泥的血泪避坑</p><p class=\"doc-line\">谁懂啊家人们！前阵子刷到博主赶海爆桶的视频，连夜下单小桶雨靴坐3小时高铁冲去海边，结果最后挖了半桶泥回来，脚还被碎贝壳划了三个口子，疼得我当场坐在滩涂上emo。</p><p class=\"doc-line\">连着踩了3次坑之后，上周跟着本地土著阿叔赶了一次海，直接半桶花蛤+8只蛏子+一兜小螃蟹，鲜到我连汤都喝光。今天把所有没人敢说的赶海避坑全抖出来，新手照着做，零空桶不踩雷！</p><br><p class=\"doc-heading\">❌第一类：没做直接白跑的致命大坑</p><p class=\"doc-line\"><strong>绝对别不看潮汐表就出门！</strong></p><p class=\"doc-line\">别信网上说的“退潮就能赶海”，要找「最低潮位」前后1.5小时到，而且潮位必须低于1米的滩涂才有货，潮位2米以上你去了只能踩水玩。</p><p class=\"doc-line\">👉直接在微信小程序搜「潮汐预报」就行，别瞎下要收18块会员费的野鸡APP，我已经当过这个大冤种了。</p><p class=\"doc-line\">路边凑上来跟你说“10块钱带你去秘密赶海点”的大妈全是骗子，拉你去的全是半颗花蛤都没有的荒滩，纯纯赚你带路钱。</p><br><p class=\"doc-heading\">❌第二类：乱买装备等于给自己找罪受</p><p class=\"doc-line\">别买网红款透明薄雨靴！泥滩里陷进去直接拔不出来，我上次直接把靴子丢泥里，光脚走了20分钟满脚都是划痕。要买高筒、鞋底带深防滑纹的厚雨靴，最好找根绳把靴筒和裤腰系在一起，防掉。</p><p class=\"doc-line\">别买5块钱3个的塑料小铲子，挖两下直接断在泥里，带个巴掌大的铁耙子比啥都好用，再揣个空矿泉水瓶装满细盐，看见蛏子洞撒点盐它自己就钻出来，不用傻乎乎用手抠半小时。</p><p class=\"doc-line\">别露胳膊露腿穿短袖去！我上次没做防晒，后背直接晒出个小桶形状的印子，疼了整整3天。另外包里一定要塞一双换的拖鞋和干袜子，赶完海满脚是泥根本没法穿出门的鞋。</p><br><p class=\"doc-heading\">❌第三类：挖半天啥都找不到的核心原因</p><p class=\"doc-line\">别在光溜溜的平整沙滩上瞎刨，那地方连小螃蟹都懒得待：</p><p class=\"doc-line\">✅ 专找表面有密密麻麻小气孔的滩涂，气孔还在往外冒小水泡的，下面90%藏着花蛤</p><p class=\"doc-line\">✅ 看见两个挨在一起的指甲盖大的小洞，旁边鼓个小泥包，下面就是小螃蟹，别看见洞就乱伸手掏，大螃蟹夹手能给你夹出红印子</p><p class=\"doc-line\">⚠️ 绝对别往没人的深滩走！底下藏着烂泥坑和暗流，每年都有游客陷进去出事，就在岸边100米范围内挖，货足够你装小半桶，根本没必要冒险。</p><br><p class=\"doc-heading\">❌没人敢说的隐形坑</p><p class=\"doc-line\">别赶正午的场！太阳毒就算了，海鲜全往泥最深处钻根本不露头，赶早潮6-8点、晚潮5-7点去，凉快感十足货还多。</p><p class=\"doc-line\">别乱闯免费野滩！90%的无主野滩都是当地养殖户的承包区，人家刚撒完蛏子苗花蛤苗，你进去挖人真的会拦你罚款，提前搜本地明码标价收5-10块门票的正规赶海点，货比野滩多10倍，安全还没人管。</p><p class=\"doc-line\">赶完海别直接在岸边的大排档加工，15块钱一斤加工费就算了，还能把你自己挖的鲜活海鲜给你换成冻货，打个车去市区普通海鲜馆，加工费才5块钱一斤，明码标价不坑人。</p><br><p class=\"doc-line\">上次赶海挖的花蛤煮出来鲜到掉眉毛，小螃蟹带回家养到现在还在吐泡泡！你们赶海还踩过什么奇葩坑？评论区唠唠我帮你排雷👇</p><br><p class=\"doc-line\">#赶海 #赶海攻略 #海边旅游 #旅游避坑 #赶海避坑 #周末去哪儿 #海边拍照 #亲子游攻略</p>','doubao-seed-2-0-lite-260428',2524,'SUCCESS',NULL,'2026-06-05 09:39:44','2026-06-05 09:40:29'),(355,519,'XIAOHONGSHU_CREATE','地方法规','{\"topic\":\"地方法规\",\"style\":\"避坑\"}','请围绕主题“地方法规”创作一篇小红书文案。风格：避坑。要求包含吸引人的标题、正文、分段和话题标签。','<p class=\"doc-heading\">亏了8000才敢说！地方法规才是90%人都不知道的隐形大坑😱</p><p class=\"doc-line\">谁懂啊家人们！我之前一直傻呵呵以为全国规矩都是统一的，直到上个月在杭州提前退租，房东掏出本地租房管理条例要我赔整段空窗期的租金，我之前在深圳住了5年都只最多扣1个月押金，扯皮半个月最后还是亏了大几千…</p><p class=\"doc-line\">翻完各地规则才发现，不同城市的地方法规差得能有十万八千里，全是普通人稍不注意就踩的破财坑！</p><br><p class=\"doc-line\">⚠️ 普通人最高频踩坑的3大场景，记牢少亏钱：</p><p class=\"doc-line\">1️⃣ 租房/买房类（动辄亏几万）</p><p class=\"doc-line\">▪️ 租房违约金上限：上海明确规定最多收1个月租金，但苏州允许最高收2个月，别拿老家的经验跟本地房东硬刚，最后亏的是你自己</p><p class=\"doc-line\">▪️ 房产交易免税门槛：成都要求二手房满2年才免增值税，重庆只要满1年，我朋友去年在成都刚买11个月就想置换，直接多交了3万多的税</p><p class=\"doc-line\">▪️ 群租房认定：北京要求人均居住面积不低于5平，广州只要不低于3平，你在广州租的合法群租房，搬到北京直接算违建要被清退</p><br><p class=\"doc-line\">2️⃣ 出行/旅游类（玩一趟被罚到扫兴）</p><p class=\"doc-line\">▪️ 骑电动车不戴头盔：很多小地方最多口头警告，但是杭州第一次就罚20，第二次直接罚50</p><p class=\"doc-line\">▪️ 后排不系安全带：大部分城市只是教育，深圳直接罚200，我上次去深圳出差坐后排忘了系，下车直接被交警开单</p><p class=\"doc-line\">▪️ 市区鸣笛：三亚本地规则是鸣笛一次直接罚200扣2分，我闺蜜上次自驾不小心按了一下喇叭，2分直接没了</p><br><p class=\"doc-line\">3️⃣ 开店/日常养宠类（刚开业就被罚懵）</p><p class=\"doc-line\">▪️ 上海规定外卖不能主动给一次性餐具，没给用户要也不罚；但北京只要主动塞了一次性餐具，直接罚5000，好多外地来开外卖店的老板刚开业就吃了大亏</p><p class=\"doc-line\">▪️ 遛狗不牵绳：小县城最多劝两句，西安直接罚500还能把犬只暂扣，我朋友上次去西安旅游遛自家柯基没牵绳，直接交了罚款才把狗领回来</p><br><p class=\"doc-line\">✅ 亲测有用的3个避坑方法，存下不吃亏：</p><p class=\"doc-line\">换城市工作/旅游/做生意之前，花2分钟搜「XX市+你要办的事+管理条例」，比如去三亚自驾就搜「三亚道路交通管理条例」，扫一眼重点罚则就行，不用啃完全文</p><p class=\"doc-line\">遇到扯皮别上来就喊“全国都这么规定”，先打12345问本地的执行标准，我上次退租打12345才知道杭州的空窗期租金是要协商的，最后硬生生要回了5000</p><p class=\"doc-line\">别拿老家的经验套新城市！真的见过太多人拿着老家的开店经验去新一线城市，刚开业半个月被罚好几万，血的教训</p><br><p class=\"doc-line\">真的之前完全没注意过地方法规的差异，踩坑之后才发现这才是藏在生活里的隐形破财雷区，现在存下这篇，下次办事前翻出来看看，别等钱没了才反应过来！</p><br><p class=\"doc-line\">#地方法规 #避坑指南 #普通人的生活常识 #城市生活小技巧 #租房避坑 #出行避坑 #干货分享 #生活小常识</p>','doubao-seed-2-0-lite-260428',2161,'SUCCESS',NULL,'2026-06-05 09:41:46','2026-06-05 09:42:27'),(356,519,'XIAOHONGSHU_CREATE','电饭锅','{\"topic\":\"电饭锅\",\"style\":\"干货\"}','请围绕主题“电饭锅”创作一篇小红书文案。风格：干货。要求包含吸引人的标题、正文、分段和话题标签。','<p class=\"doc-line\">🔥电饭锅别再只煮饭了！1台=8件厨电的隐藏用法，90%的人不知道（附保姆级参数指南）</p><br><p class=\"doc-line\">📌先说结论：</p><p class=\"doc-line\">你家的电饭锅，可能正被当成“高级电热锅”在用——而它其实是厨房里最被低估的全能选手！</p><br><p class=\"doc-line\">✅以下所有方法，均经实测（3年27款电饭锅横向测评+米其林家庭厨师朋友验证），不搞玄学，只讲参数、逻辑和可复制操作👇</p><br><p class=\"doc-line\">—</p><br><p class=\"doc-line\">🍚【煮饭篇｜告别夹生/糊底/软硬失衡】</p><p class=\"doc-line\">✔️黄金水米比：香米1:1.1｜东北米1:1.3｜糙米1:1.5（量杯刻度≠实际体积！务必用配套量杯）</p><p class=\"doc-line\">✔️关键一步：淘米后「静置浸泡20分钟」→ 水分充分渗透胚乳，受热更均匀</p><p class=\"doc-line\">✔️终极技巧：按下“快煮”前，滴3滴食用油+1小撮盐 → 米粒晶莹不粘连，冷饭也不坨</p><br><p class=\"doc-line\">—</p><br><p class=\"doc-line\">🍳【万能拓展篇｜真正解放双手】</p><p class=\"doc-line\">▫️蒸蛋羹：碗覆保鲜膜扎孔，放蒸架上→ 选「蛋糕/蒸煮」模式，25分钟自动停（比水浴法嫩2倍）</p><p class=\"doc-line\">▫️煲仔饭：米水比1:1.2，煮至半熟时铺腊肠/香菇/青菜→ 切换「焖烤」或「杂粮饭」档（温度更稳，锅巴金黄酥脆）</p><p class=\"doc-line\">▫️酸奶发酵：煮沸牛奶冷却至43℃，加菌粉搅匀→ 放入内胆，盖盖→ 选择「酸奶」模式（无此档？长按「保温」10秒进入低温发酵模式，40℃恒温8h）</p><p class=\"doc-line\">▫️卤牛肉：焯水后的牛腱+酱料+没过食材的水→ 「煲汤」模式1.5小时→ 自动转保温入味整晚</p><br><p class=\"doc-line\">—</p><br><p class=\"doc-line\">⚠️避坑指南（血泪总结）</p><p class=\"doc-line\">× 错误认知：“智能电饭锅=必须用APP” → 实测：基础款机械式（如苏泊尔CFXB30-70）控温更稳定，适合炖煮</p><p class=\"doc-line\">× 内胆玄学：重点看「厚度＞2.0mm + 复合材质（铝+不锈钢+陶瓷涂层）」，非“钛金”“钻石”等营销词</p><p class=\"doc-line\">× 清洁雷区：勿用钢丝球！每周用白醋+小苏打溶液浸泡内胆15分钟，去顽固淀粉膜</p><br><p class=\"doc-line\">—</p><br><p class=\"doc-line\">💡最后送你一个判断标准：</p><p class=\"doc-line\">👉如果一台电饭锅有「独立控温传感器」「可调烹饪温度（60℃–120℃）」「多段程序记忆」——恭喜，你已解锁专业级厨房中枢。</p><p class=\"doc-line\">没有？也别急——善用「预约+保温+自定义时间」组合键，照样吊打一半空气炸锅+慢炖锅！</p><br><p class=\"doc-line\">👇评论区蹲一波：你用电饭锅做过最离谱但超成功的菜？（我先来：用它复刻了广式马拉糕，蓬松度碾压烤箱😅）</p><br><p class=\"doc-line\">#电饭锅妙用 #厨房干货不踩坑 #家电隐藏功能 #懒人做饭神器 #生活需要小确幸 #家电选购指南</p>','qwen-plus',802,'SUCCESS',NULL,'2026-06-05 09:51:21','2026-06-05 09:51:42'),(357,519,'XIAOHONGSHU_CREATE','电饭锅','{\"topic\":\"电饭锅\",\"style\":\"干货\"}','请围绕主题“电饭锅”创作一篇小红书文案。风格：干货。要求包含吸引人的标题、正文、分段和话题标签。','<p class=\"doc-heading\">🍚 别乱买电饭锅！看完这篇再下手，省下智商税</p><br><p class=\"doc-line\"><strong>标题：</strong> 电饭锅选购+使用全攻略｜内胆、加热、功能一次讲透🔥</p><p class=\"doc-line\"><strong>副标题：</strong> 拒绝“买前激动，买后吃灰”，手把手教你选对电饭锅，做好每一顿饭！</p><br><p class=\"doc-line\"><strong>📌 第一步：选对核心——内胆材质</strong></p><br><p class=\"doc-line\"><strong>铝合金内胆</strong>：导热快、便宜，但容易粘锅、涂层易脱落 🚫</p><p class=\"doc-line\"><strong>铁釜/铸铁内胆</strong>：蓄热强、米饭Q弹，但重、贵、易生锈（需保养）✅</p><p class=\"doc-line\"><strong>不锈钢内胆</strong>：耐用、无涂层，但导热不均，容易糊底（适合煲汤）⚠️</p><p class=\"doc-line\"><strong>复合多层（如钛/陶晶）</strong>：兼顾导热和健康，但价格偏高（推荐预算充足选）💰</p><p class=\"doc-line\"><strong>核心结论</strong>：预算300元以上优选“铁釜”或“复合多层”，涂层选PFA或PTFE（食品级）。</p><br><p class=\"doc-line\"><strong>📌 第二步：加热方式——决定饭好不好吃</strong></p><br><p class=\"doc-line\"><strong>底盘加热</strong>：传统方式，米饭受热不均匀，容易夹生或焦底 ❌</p><p class=\"doc-line\"><strong>IH电磁加热</strong>：整锅环绕加热，米饭受热均匀，粒粒分明 ✅</p><p class=\"doc-line\"><strong>压力IH</strong>：带压力技术，能煮出东北大米般的软糯口感，适合喜欢吃硬饭/软饭切换的人 🌟</p><p class=\"doc-line\"><strong>建议</strong>：预算≥500元直接上IH电磁加热，差几十元但口感提升巨大。</p><br><p class=\"doc-line\"><strong>📌 第三步：功能——别被花哨功能忽悠</strong></p><br><p class=\"doc-line\"><strong>必备功能</strong>：煮饭、煮粥、保温（要精确到小时）、预约（晚上预约早上吃）</p><p class=\"doc-line\"><strong>加分功能</strong>：</p><p class=\"doc-line\">煲汤/炖菜（一锅出省事）</p><p class=\"doc-line\">蛋糕/酸奶（偶尔玩一下，别指望替代专业设备）</p><p class=\"doc-line\">低糖饭（对控糖人群有用，但实际效果有限）</p><p class=\"doc-line\"><strong>避雷</strong>：网红“智能煮粥不溢锅”基本是噱头，溢锅主要看锅盖密封圈设计，认准大品牌（美的、苏泊尔、松下等）。</p><br><p class=\"doc-line\"><strong>📌 第四步：使用技巧——让电饭锅多用5年</strong></p><br><p class=\"doc-line\"><strong>清洗内胆</strong>：用软布+中性洗洁精，别用钢丝球！涂层刮花了就换新锅。</p><p class=\"doc-line\"><strong>煮饭加水小窍门</strong>：</p><p class=\"doc-line\">普通米：水面至大米表面≈食指第一关节高度</p><p class=\"doc-line\">糙米/杂粮：水量多1倍，提前浸泡2小时</p><p class=\"doc-line\"><strong>防粘锅秘方</strong>：煮饭前滴几滴食用油+白醋，米饭更光亮且不粘底。</p><p class=\"doc-line\"><strong>长期不用</strong>：拔掉电源，内胆用厨房纸擦干，盖着盖子也要留缝隙（防发霉）。</p><br><p class=\"doc-line\"><strong>📌 第五步：预算推荐（按需求对号入座）</strong></p><br><p class=\"doc-line\"><strong>学生党/租房</strong>（100-200元）：美的MB-FS40（底盘加热，基础功能够用）</p><p class=\"doc-line\"><strong>家庭日常</strong>（300-500元）：苏泊尔SF40FC873（IH加热，性价比之王）</p><p class=\"doc-line\"><strong>追求口感</strong>（600-1000元）：松下SR-S50K8（压力IH，煮饭天花板）</p><p class=\"doc-line\"><strong>绝对避免</strong>：销量超高但评价中“涂层脱落”的杂牌锅（⚠️注意看差评）。</p><br><p class=\"doc-line\"><strong>💡 最后提醒</strong>：</p><p class=\"doc-line\">电饭锅不是越贵越好，但内胆和加热方式绝对不能省！买对一只锅，好好养护，用5-8年没问题~</p><br><p class=\"doc-line\"><strong>📌 话题标签</strong></p><p class=\"doc-line\">#电饭锅选购指南 #厨房神器 #干货分享 #米饭爱好者 #家电避坑 #煮饭技巧 #学生党家电 #厨房好物</p>','deepseek-v4-flash',1092,'SUCCESS',NULL,'2026-06-05 09:52:10','2026-06-05 09:52:27'),(358,519,'WECHAT_EMOTION_ARTICLE','分手','{\"topic\":\"分手\",\"style\":\"现实\",\"length\":\"短篇\"}','请根据“分手”创作一篇情感类公众号文章。风格：现实。要求有共鸣、有故事感，结尾自然升华。 篇幅：短篇。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。\n\n篇幅要求：短篇。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。','<p class=\"doc-heading\">后来，我们连一句“保重”都省了</p><br><p class=\"doc-line\">搬家的纸箱已经堆到第三只了。我蹲在地板上，手里捏着一件叠得整齐的旧T恤——他的尺码，我的颜色。去年初夏他说：“穿我的，别着凉。”现在它和其它被遗忘的物品一起，等着被决定去留。</p><br><p class=\"doc-line\"><strong>一、冰箱里的半盒酸奶</strong></p><br><p class=\"doc-line\">分手的导火索，竟是一盒过期的蓝莓酸奶。</p><br><p class=\"doc-line\">那晚我加班回来，打开冰箱想找点什么。那盒酸奶藏在角落，保质期是三天前。我忽然想起，上周他说想喝，我特意买回来。可他临时出差，一走五天，回来时我们已经因为“你从不把我说的话放心上”大吵一架。</p><br><p class=\"doc-line\">酸奶过期了，就像有些话，错过了说出口的时机，就再也咽不下去了。</p><br><p class=\"doc-line\"><strong>二、未拆的快递</strong></p><br><p class=\"doc-line\">收拾到书柜时，我发现一个未拆的快递包裹。日期是分手前一周，收件人是他。拆开是一本书——《小行星掉在下午》，我念叨过想读的书。</p><br><p class=\"doc-line\">我坐在地板上翻了很久。扉页有他写的便签：“周三下雨，带伞。”那是我们最后一次计划见面的日期。后来雨没下，我们也没见成。书页很新，像我们戛然而止的对话，停在了一个平常的星期三。</p><br><p class=\"doc-line\"><strong>三、最后那条聊天记录</strong></p><br><p class=\"doc-line\">我删过聊天记录，但手机相册的“最近删除”里，还留着分手那天的截图。</p><br><p class=\"doc-line\">对话框里，我发了很长一段话，关于积压的委屈、不被听见的疲惫、渐行渐远的日常。他的回复只有三行：</p><br><p class=\"doc-line\">“你这样想，我也没办法。”</p><p class=\"doc-line\">“你要这么认为，我同意。”</p><p class=\"doc-line\">“好，那就这样吧。”</p><br><p class=\"doc-line\">没有解释，没有挽留，甚至没有一个完整的告别句。像一场戏演到一半，主演突然转身离开，留下散场的观众不知该鼓掌还是沉默。</p><br><p class=\"doc-line\"><strong>四、有些分手，没有摔门声</strong></p><br><p class=\"doc-line\">其实哪有什么突然的分手。所有的离开都是蓄谋已久。</p><br><p class=\"doc-line\">是他生日那天，我等到零点想发祝福，却发现自己已经被取消了微博关注。是那次争吵后，我们第一次冷战超过三天，谁都没有先开口。是我急性肠胃炎去医院，自己挂号打点滴，事后他只说“多喝热水”。</p><br><p class=\"doc-line\">感情是像蜡烛一样烧尽的。不是突然熄灭，而是光越来越弱，热越来越淡，直到最后那点火苗在风中颤抖两下，悄然无声地灭了。</p><br><p class=\"doc-line\"><strong>五、留下的，和带走的</strong></p><br><p class=\"doc-line\">纸箱快满了。我留下了他的T恤当睡衣，扔掉了那盒过期的酸奶，把没拆的书放进了书架。</p><br><p class=\"doc-line\">朋友问：“不难过吗？”</p><br><p class=\"doc-line\">怎么会不难过。但比难过更先抵达的，是一种奇异的平静。像跑完一场漫长的马拉松，肌肉酸痛，呼吸灼热，但终于可以停下来了。</p><br><p class=\"doc-line\">我给最后一个纸箱封上胶带。窗外的天开始亮了，新的一天总会开始。</p><br><p class=\"doc-line\">原来真正的告别没有长亭古道，没有执手相看泪眼。就是一个普通的早晨，有人留在了昨天。</p><br><p class=\"doc-line\">而我们要做的，就是继续往前走，不回头地，走向每一个没有对方的明天。</p><br><p class=\"doc-line\"><strong>后记</strong>：分手教会我们的，不是如何去恨，而是如何更好地去爱——爱别人之前，先学会爱那个在关系中委屈的自己。所有失去的，都会以另一种方式归来。比如更清醒的头脑，更完整的自己，和未来某天，更配得上你的感情。</p>','mimo-v2.5-pro',1325,'SUCCESS',NULL,'2026-06-05 10:29:32','2026-06-05 10:29:58');
/*!40000 ALTER TABLE `ai_generation_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ai_model`
--

DROP TABLE IF EXISTS `ai_model`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_model` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `provider` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `model_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `base_url` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `api_key` text COLLATE utf8mb4_unicode_ci,
  `api_key_env` varchar(80) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `extra_headers` text COLLATE utf8mb4_unicode_ci,
  `temperature` decimal(4,2) DEFAULT NULL,
  `max_tokens` int(11) DEFAULT NULL,
  `system_prompt` text COLLATE utf8mb4_unicode_ci,
  `sort_order` int(11) NOT NULL DEFAULT '0',
  `enabled` tinyint(4) NOT NULL DEFAULT '1',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_enabled_sort` (`enabled`,`sort_order`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ai_model`
--

LOCK TABLES `ai_model` WRITE;
/*!40000 ALTER TABLE `ai_model` DISABLE KEYS */;
INSERT INTO `ai_model` VALUES (3,'DEEPSEEK_REASONER','DeepSeek Reasoner','DEEPSEEK','deepseek-reasoner','https://api.deepseek.com','sk-5a132d6927bb46c1b5c80b3029c37e61','DEEPSEEK_API_KEY',NULL,0.60,4096,'',30,1,'2026-05-27 05:23:07','2026-06-05 09:37:41'),(101,'OPENAI_COMPATIBLE_MIMO_V2_5_881644','MIMO','XIAOMI','mimo-v2.5-pro','https://api.xiaomimimo.com/v1/chat/completions','sk-c4k2zc54sccqsazo0neh9lcnfck90m5a4wf8wdeysyj2z39o','OPENAI_COMPATIBLE_API_KEY',NULL,0.70,2048,'',0,1,'2026-05-27 16:21:21','2026-06-05 14:27:43'),(133,'QWEN_PLUS','通义千问 Plus','QWEN','qwen-plus','https://dashscope.aliyuncs.com/compatible-mode/v1','sk-c250a65cafc14d459d7d563fc6c55a36','DASHSCOPE_API_KEY','',0.70,2048,'',40,1,'2026-05-27 17:58:40','2026-06-05 09:50:46'),(223,'DOUBAO_SEED_2_0_MINI_260428','豆包 Seed 2.0 Mini','DOUBAO','doubao-seed-2-0-mini-260428','https://ark.cn-beijing.volces.com/api/v3','7bdd85d4-0675-430a-b83c-0145ed78cb34','ARK_API_KEY',NULL,0.70,4096,'',50,1,'2026-06-05 09:21:25','2026-06-05 09:50:51');
/*!40000 ALTER TABLE `ai_model` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ai_provider`
--

DROP TABLE IF EXISTS `ai_provider`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_provider` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `base_url` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `api_key_env` varchar(80) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `sort_order` int(11) NOT NULL DEFAULT '0',
  `enabled` tinyint(4) NOT NULL DEFAULT '1',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_enabled_sort` (`enabled`,`sort_order`)
) ENGINE=InnoDB AUTO_INCREMENT=154 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ai_provider`
--

LOCK TABLES `ai_provider` WRITE;
/*!40000 ALTER TABLE `ai_provider` DISABLE KEYS */;
INSERT INTO `ai_provider` VALUES (2,'DEEPSEEK','DeepSeek','https://api.deepseek.com','DEEPSEEK_API_KEY',20,1,'2026-05-27 17:51:18',NULL),(3,'OPENAI_COMPATIBLE','OpenAI兼容','','OPENAI_COMPATIBLE_API_KEY',30,1,'2026-05-27 17:51:18',NULL),(21,'QWEN','通义千问','https://dashscope.aliyuncs.com/compatible-mode/v1','DASHSCOPE_API_KEY',40,1,'2026-05-27 18:27:45',NULL),(30,'DOUBAO','豆包/火山方舟','https://ark.cn-beijing.volces.com/api/v3','ARK_API_KEY',50,1,'2026-05-27 18:34:28',NULL),(98,'XIAOMI','小米','https://api.xiaomimimo.com/v1','XIAOMI_MIMO_API_KEY',60,1,'2026-06-05 09:36:31',NULL);
/*!40000 ALTER TABLE `ai_provider` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ai_tool`
--

DROP TABLE IF EXISTS `ai_tool`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_tool` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '工具编码，如 ARTICLE_REWRITE',
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '工具名称',
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `icon` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `category` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '分类编码',
  `model_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '绑定的 AI 模型编码',
  `input_schema` text COLLATE utf8mb4_unicode_ci COMMENT '前端动态表单配置，保存 JSON 字符串',
  `prompt_template` text COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '提示词模板',
  `sort_order` int(11) NOT NULL DEFAULT '0',
  `enabled` tinyint(4) NOT NULL DEFAULT '1',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_category_sort` (`category`,`sort_order`)
) ENGINE=InnoDB AUTO_INCREMENT=75 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 工具表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ai_tool`
--

LOCK TABLES `ai_tool` WRITE;
/*!40000 ALTER TABLE `ai_tool` DISABLE KEYS */;
INSERT INTO `ai_tool` VALUES (1,'ARTICLE_REWRITE','文章改写','输入文章，一键生成改写内容','/uploads/images/644b9c20a1af4196a4a7ccebc57c2eca.jpg','HOME_CORE','DEEPSEEK_REASONER','[{\"field\":\"content\",\"label\":\"原文内容\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入需要改写的文章\"},{\"field\":\"style\",\"label\":\"改写风格\",\"type\":\"select\",\"required\":false,\"options\":[\"正式\",\"口语\",\"小红书\",\"公众号\"]},{\"field\":\"wordCount\",\"label\":\"目标字数\",\"type\":\"number\",\"required\":false,\"placeholder\":\"例如 800\"}]','你是一名专业的新媒体编辑，请将下面的文章改写为适合{style}风格发布的内容。要求：保留核心观点，避免大段重复表达，输出完整文章，不要解释过程。原文：{content}',10,1,'2026-05-26 13:11:57','2026-05-30 16:43:29'),(2,'LINK_REWRITE','链接改写','支持多平台链接内容改写','/icons/home-link-rewrite.png','HOME_CORE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"url\",\"label\":\"文章链接\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入文章链接\"},{\"field\":\"style\",\"label\":\"改写风格\",\"type\":\"select\",\"required\":false,\"options\":[\"正式\",\"公众号\",\"小红书\",\"短视频口播\"]}]','你是一名自媒体编辑。请根据用户提供链接提取后的正文内容进行改写，不能编造原文没有的信息，保留事实和关键数据，输出标题和正文。链接或正文：{url}',20,1,'2026-05-26 13:11:57','2026-05-30 15:58:42'),(3,'COPY_REWRITE','文案改写','输入文案，一键改写','/icons/home-copy-rewrite.png','HOME_CORE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"content\",\"label\":\"原文案\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入需要改写的文案\"},{\"field\":\"tone\",\"label\":\"语气\",\"type\":\"select\",\"required\":false,\"options\":[\"自然\",\"热情\",\"专业\",\"高级\"]}]','请将下面的文案改写得更有吸引力。语气：{tone}。要求保留原意，表达更自然，不要解释过程。原文案：{content}',30,1,'2026-05-26 13:11:57','2026-05-29 13:11:03'),(4,'MULTI_ARTICLE_FUSION','多文融合','两篇同事件文章融合改写','/icons/home-fusion.png','HOME_CORE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"contents\",\"label\":\"多篇文章内容\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请粘贴多篇文章，用空行分隔\"},{\"field\":\"platform\",\"label\":\"发布平台\",\"type\":\"select\",\"required\":false,\"options\":[\"公众号\",\"小红书\",\"今日头条\",\"知乎\"]}]','你是一名资深内容策划，请将以下多篇文章融合成一篇新的原创文章。要求提炼共同主题，合并重复信息，调整结构，不要直接拼接原文，输出标题和正文。发布平台：{platform}。文章内容：{contents}',40,1,'2026-05-26 13:11:57','2026-05-29 13:11:19'),(5,'XIAOHONGSHU_CREATE','小红书创作','专业基于小红书风格生成文案','/uploads/images/000a570bf9ec461d8b3c9eff5aa332fa.png','NEW_MEDIA','DEEPSEEK_REASONER','[{\"field\":\"topic\",\"label\":\"创作主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入你想创作的小红书主题\"},{\"field\":\"style\",\"label\":\"文案风格\",\"type\":\"select\",\"required\":false,\"options\":[\"种草\",\"测评\",\"干货\",\"避坑\"]}]','请围绕主题“{topic}”创作一篇小红书文案。风格：{style}。要求包含吸引人的标题、正文、分段和话题标签。',10,1,'2026-05-26 13:11:57','2026-06-05 09:52:03'),(6,'AD_CREATIVE','广告创意','输入想写的创意，生成广告文案','/uploads/images/f7769c8d64a44c1abd6c646871ee20dc.png','NEW_MEDIA','DEEPSEEK_REASONER','[{\"field\":\"product\",\"label\":\"产品或服务\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入产品或服务名称\"},{\"field\":\"sellingPoint\",\"label\":\"核心卖点\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入核心卖点\"}]','请为“{product}”生成广告创意文案。核心卖点：{sellingPoint}。要求给出 5 条不同角度的广告文案。',20,1,'2026-05-26 13:11:57','2026-06-05 09:52:03'),(7,'TOUTIAO_CREATE','今日头条创作','根据主题创作头条内容','/uploads/images/ef3fa09d0d89431cb760cdc9778006f2.png','NEW_MEDIA','DEEPSEEK_REASONER','[{\"field\":\"topic\",\"label\":\"主题\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入创作主题\"},{\"field\":\"angle\",\"label\":\"写作角度\",\"type\":\"input\",\"required\":false,\"placeholder\":\"例如 热点解读、观点分析\"}]','请根据主题“{topic}”创作一篇今日头条风格文章。写作角度：{angle}。要求标题吸引人，正文逻辑清晰。',30,1,'2026-05-26 13:11:57','2026-06-05 09:52:03'),(8,'WECHAT_MP_COPY','公众号文案','一键生成公众号文章','/icons/wechat-official-large.png','NEW_MEDIA','DEEPSEEK_REASONER','[{\"field\":\"topic\",\"label\":\"主题\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入公众号文章主题\"},{\"field\":\"audience\",\"label\":\"目标读者\",\"type\":\"input\",\"required\":false,\"placeholder\":\"例如 宝妈、创业者、职场人\"}]','请围绕“{topic}”写一篇公众号文章。目标读者：{audience}。要求有标题、导语、正文小标题和结尾引导。',40,1,'2026-05-26 13:11:57','2026-06-05 09:52:03'),(9,'ZHIHU_QA','知乎问答','知乎风格问答创作神器','/uploads/images/637b9a6429c14f06b41938be85bee7b0.png','NEW_MEDIA','DEEPSEEK_REASONER','[{\"field\":\"question\",\"label\":\"问题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入知乎问题\"},{\"field\":\"position\",\"label\":\"回答立场\",\"type\":\"input\",\"required\":false,\"placeholder\":\"请输入回答立场\"}]','请用知乎风格回答问题：“{question}”。回答立场：{position}。要求观点明确，论证充分，语言自然。',50,1,'2026-05-26 13:11:57','2026-06-05 09:52:03'),(10,'GROUP_BUYING_SCRIPT','团购话术','根据要求生成团购销售话术','/uploads/images/2a42c2bbe2714a6ea262527c47d1cdc4.png','NEW_MEDIA','DEEPSEEK_REASONER','[{\"field\":\"product\",\"label\":\"团购产品\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入团购产品\"},{\"field\":\"price\",\"label\":\"团购价格\",\"type\":\"input\",\"required\":false,\"placeholder\":\"请输入价格或优惠\"}]','请为团购产品“{product}”生成销售话术。价格优惠：{price}。要求突出稀缺性、优惠力度和下单引导。',60,1,'2026-05-26 13:11:57','2026-06-05 09:52:03'),(11,'MOMENTS_COPY','朋友圈文案','输入关键词生成朋友圈文案','/uploads/images/1e5bc6b068a84144ba1ee96d3ab3e406.png','NEW_MEDIA','DEEPSEEK_REASONER','[{\"field\":\"keywords\",\"label\":\"关键词\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入关键词\"},{\"field\":\"tone\",\"label\":\"语气\",\"type\":\"select\",\"required\":false,\"options\":[\"生活化\",\"成交型\",\"高级感\",\"真实分享\"]}]','请根据关键词“{keywords}”生成朋友圈文案。语气：{tone}。要求自然真实，不要像硬广。',70,1,'2026-05-26 13:11:57','2026-06-05 09:52:03'),(13,'WEIBO_CREATE','微博创作','微博内容创作助手','/uploads/images/6141970113d646ccb07d9a47a4c78722.png','NEW_MEDIA','DEEPSEEK_REASONER','[{\"field\":\"topic\",\"label\":\"微博主题\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入微博主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"热点\",\"轻松\",\"观点\",\"种草\"]}]','请围绕“{topic}”生成微博文案。风格：{style}。要求短小、有传播感，可带话题。',90,1,'2026-05-26 13:11:57','2026-06-05 09:52:03'),(14,'KUAISHOU_COPY','快手文案创作','快手短视频文案创作','/uploads/images/d88c905165f945209c906b54b6414411.png','NEW_MEDIA','DEEPSEEK_REASONER','[{\"field\":\"topic\",\"label\":\"视频主题\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入视频主题\"},{\"field\":\"audience\",\"label\":\"目标人群\",\"type\":\"input\",\"required\":false,\"placeholder\":\"请输入目标人群\"}]','请生成快手短视频文案。主题：{topic}。目标人群：{audience}。要求接地气、有口播感。',100,1,'2026-05-26 13:11:57','2026-06-05 09:52:03'),(15,'DOUYIN_COPY','抖音文案创作','抖音短视频文案创作','/uploads/images/46708f11ade94cb5aa367bc4b15b651e.png','NEW_MEDIA','DEEPSEEK_REASONER','[{\"field\":\"topic\",\"label\":\"视频主题\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入视频主题\"},{\"field\":\"hook\",\"label\":\"开头钩子\",\"type\":\"input\",\"required\":false,\"placeholder\":\"请输入想强调的开头\"}]','请生成抖音短视频文案。主题：{topic}。开头钩子：{hook}。要求前三秒吸引注意，适合口播。',110,1,'2026-05-26 13:11:57','2026-06-05 09:52:03'),(16,'XIAN_YU_SELL_COPY','闲鱼卖货文案','闲鱼商品卖点文案','/uploads/images/b3977fa2ebc1425ea24cc445049deb02.png','NEW_MEDIA','DEEPSEEK_REASONER','[{\"field\":\"product\",\"label\":\"商品名称\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入商品名称\"},{\"field\":\"condition\",\"label\":\"商品成色\",\"type\":\"input\",\"required\":false,\"placeholder\":\"例如 9成新、全新未拆\"}]','请为闲鱼商品“{product}”生成卖货文案。商品成色：{condition}。要求突出真实、性价比和交易引导。',120,1,'2026-05-26 13:11:57','2026-06-05 09:52:03'),(17,'SHORT_VIDEO_SCRIPT','短视频脚本','帮你进行短视频脚本创作','/uploads/images/eb558b906535476c885b34896721853f.png','SHORT_VIDEO','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"视频主题\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入视频主题\"},{\"field\":\"duration\",\"label\":\"视频时长\",\"type\":\"select\",\"required\":false,\"options\":[\"15秒\",\"30秒\",\"60秒\",\"3分钟\"]}]','请围绕“{topic}”生成一个{duration}短视频脚本。要求包含镜头、口播、字幕和结尾引导。',130,1,'2026-05-26 13:11:57','2026-05-29 12:39:14'),(18,'LIVE_ROOM_SCRIPT','直播间话术','帮你整理直播间互动话术','/uploads/images/82dfecafec8d49009f5dc045b2e496a6.png','SHORT_VIDEO','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"product\",\"label\":\"直播产品\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入直播产品\"},{\"field\":\"scene\",\"label\":\"直播场景\",\"type\":\"select\",\"required\":false,\"options\":[\"开场\",\"互动\",\"讲品\",\"逼单\",\"福利\"]}]','请为直播产品“{product}”生成直播间话术。场景：{scene}。要求自然、有互动感、能促进转化。',140,1,'2026-05-26 13:11:57','2026-05-29 12:41:02'),(19,'VIDEO_COPY_SCIENCE','文案丨科普','根据标题生成科普类短视频文案','/uploads/images/cc6a3d03f093458aa984e53dc05ed50e.png','SHORT_VIDEO_COPY','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"title\",\"label\":\"视频标题\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入科普主题或标题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"通俗易懂\",\"知识感\",\"悬念\",\"反转\"]}]','请根据标题“{title}”生成一篇科普类短视频口播文案。风格：{style}。要求开头吸引人，内容准确易懂，结尾有互动引导。',10,1,'2026-05-29 12:14:14','2026-05-29 17:42:37'),(20,'VIDEO_COPY_NEWS','文案丨资讯','根据标题生成资讯类短视频文案','/uploads/images/5b853a6ad1e442c58e1972635e8754a8.png','SHORT_VIDEO_COPY','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"title\",\"label\":\"资讯标题\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入资讯标题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"客观\",\"热点解读\",\"短平快\",\"观点分析\"]}]','请根据标题“{title}”生成一篇资讯类短视频口播文案。风格：{style}。要求信息清晰，节奏紧凑，适合短视频发布。',20,1,'2026-05-29 12:14:14','2026-05-29 17:42:37'),(21,'VIDEO_COPY_HEALTH','文案丨养生类','养生类短视频文案创作','/uploads/images/707feb81e31a48d0bd453a5180243c85.png','SHORT_VIDEO_COPY','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"title\",\"label\":\"养生主题\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入养生主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"温和科普\",\"生活化\",\"提醒型\",\"干货型\"]}]','请围绕“{title}”生成养生类短视频文案。风格：{style}。要求表达谨慎，不夸大功效，适合口播。',30,1,'2026-05-29 12:14:14','2026-05-29 17:42:37'),(22,'VIDEO_COPY_SPORTS','文案丨体育','根据标题生成体育类短视频文案','/uploads/images/d2926a7bb6494b15885efd3f05510608.png','SHORT_VIDEO_COPY','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"title\",\"label\":\"体育标题\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入体育主题或赛事标题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"热血\",\"解说\",\"盘点\",\"观点\"]}]','请根据标题“{title}”生成体育类短视频文案。风格：{style}。要求有画面感、节奏感和观点输出。',40,1,'2026-05-29 12:14:14','2026-05-29 17:42:37'),(23,'VIDEO_COPY_GENERAL','文案丨通用','根据标题生成通用短视频文案','/uploads/images/108083753f4d453b9221e06cb28ebf31.png','SHORT_VIDEO_COPY','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"title\",\"label\":\"视频标题\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入短视频标题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"自然\",\"爆款\",\"口播\",\"故事\"]}]','请根据标题“{title}”生成一篇通用短视频文案。风格：{style}。要求包含开头钩子、正文和结尾引导。',50,1,'2026-05-29 12:14:14','2026-05-29 17:42:37'),(24,'TRANSLATION_ASSISTANT','翻译助手','输入中文，AI助你翻译润色','/uploads/images/8777a291df5e44a194570a8a64357e2c.png','AI_WORK_STUDY','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"content\",\"label\":\"待翻译内容\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入需要翻译的内容\"},{\"field\":\"targetLanguage\",\"label\":\"目标语言\",\"type\":\"select\",\"required\":false,\"options\":[\"英文\",\"中文\",\"日文\",\"韩文\",\"法文\"]}]','请将以下内容翻译为{targetLanguage}，并保持语义准确、表达自然。内容：{content}',10,1,'2026-05-29 12:14:14','2026-05-29 17:42:33'),(26,'ECOMMERCE_COPY_ASSISTANT','电商文案助手','可以自动生成商品文案','/uploads/images/10067972b24d4696af39a046e46b68a1.png','AI_WORK_STUDY','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"product\",\"label\":\"商品名称\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入商品名称\"},{\"field\":\"sellingPoint\",\"label\":\"核心卖点\",\"type\":\"textarea\",\"required\":false,\"placeholder\":\"请输入核心卖点、适用人群或优惠信息\"}]','请为商品“{product}”生成电商销售文案。核心卖点：{sellingPoint}。要求突出利益点、使用场景和购买引导。',30,1,'2026-05-29 12:14:14','2026-05-29 17:42:33'),(27,'BOSS_REPLY','回复老板神器','用婉转的方式回复职场消息','/uploads/images/2fca3e341dc34149b5a5a06439ec0bd8.png','AI_WORK_STUDY','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"content\",\"label\":\"老板消息\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请粘贴需要回复的内容\"},{\"field\":\"tone\",\"label\":\"语气\",\"type\":\"select\",\"required\":false,\"options\":[\"礼貌\",\"委婉拒绝\",\"积极推进\",\"解释说明\"]}]','请根据以下内容生成一段适合回复老板的消息。语气：{tone}。要求礼貌、自然、边界清晰。内容：{content}',40,1,'2026-05-29 12:14:14','2026-05-29 17:42:33'),(28,'ACADEMIC_ANSWER','论文式回答','以论文形式讨论问题','/uploads/images/395461ee2b5a42f4804f272c050e3a79.png','CREATION_ASSISTANT','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"讨论主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入需要讨论的问题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"严谨\",\"通俗\",\"批判性\",\"综述\"]}]','请围绕“{topic}”用论文式结构回答。风格：{style}。要求包含引言、论点、论证和结论。',10,1,'2026-05-29 12:14:14','2026-05-29 17:42:31'),(29,'ENGLISH_WRITING_ASSISTANT','英文写作助手','输入英文或中文生成英文内容','/uploads/images/fc0cee3347a4429ea8b0c397312418d2.png','CREATION_ASSISTANT','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"content\",\"label\":\"写作要求\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入英文写作要求或原文\"},{\"field\":\"type\",\"label\":\"写作类型\",\"type\":\"select\",\"required\":false,\"options\":[\"邮件\",\"作文\",\"社媒文案\",\"润色\",\"翻译\"]}]','请根据以下需求生成英文写作内容。类型：{type}。要求自然、准确、符合语境。内容或要求：{content}',20,1,'2026-05-29 12:14:14','2026-05-29 17:42:31'),(30,'CODE_WRITER','写代码','根据要求为你写代码','/uploads/images/8eb72c12d51644638a166887d478323c.png','CREATION_ASSISTANT','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"requirement\",\"label\":\"代码需求\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请描述要实现的功能\"},{\"field\":\"language\",\"label\":\"编程语言\",\"type\":\"select\",\"required\":false,\"options\":[\"JavaScript\",\"Python\",\"Java\",\"Vue\",\"SQL\"]}]','请根据以下需求编写代码。语言：{language}。要求代码清晰，并给出必要说明。需求：{requirement}',30,1,'2026-05-29 12:14:14','2026-05-29 17:42:31'),(31,'COPY_REWRITE_CREATIVE','文案改写','根据提供文案为你改写','/uploads/images/cd6c65841551403095f9e2521bdb2527.png','CREATION_ASSISTANT','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"content\",\"label\":\"原文案\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入需要改写的文案\"},{\"field\":\"tone\",\"label\":\"语气\",\"type\":\"select\",\"required\":false,\"options\":[\"自然\",\"高级\",\"热情\",\"专业\"]}]','请改写以下文案。语气：{tone}。要求保留原意，表达更顺畅更有吸引力。原文案：{content}',40,1,'2026-05-29 12:14:14','2026-05-29 17:42:31'),(32,'STORY_WRITER','写故事','根据关键词生成故事','/uploads/images/1140fe76ae4d47f88715fc5cb86c5c8f.png','CREATION_ASSISTANT','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"故事关键词\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入关键词或故事设定\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"温暖\",\"悬疑\",\"治愈\",\"幽默\"]}]','请根据“{topic}”创作一篇故事。风格：{style}。要求情节完整、语言有画面感。',50,1,'2026-05-29 12:14:14','2026-05-29 17:42:31'),(33,'TRAVEL_PLAN','旅游计划','不知道去哪里旅行就问它','/uploads/images/d0bbcddb4d4d4ebcb0f28adf03635b5c.png','LIFE_ENTERTAINMENT','DEEPSEEK_REASONER','[{\"field\":\"destination\",\"label\":\"目的地\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入城市或目的地\"},{\"field\":\"days\",\"label\":\"游玩天数\",\"type\":\"input\",\"required\":false,\"placeholder\":\"例如 3天2晚\"},{\"field\":\"preference\",\"label\":\"偏好\",\"type\":\"textarea\",\"required\":false,\"placeholder\":\"例如 美食、亲子、拍照、低预算\"}]','请为目的地“{destination}”制定旅游计划。天数：{days}。偏好：{preference}。要求安排清晰，包含路线、景点和注意事项。',10,1,'2026-05-29 12:14:14','2026-06-03 12:22:14'),(34,'FESTIVAL_BLESSING','节日祝福','输入节日名称和对象生成祝福','/uploads/images/794ffe4dd9ee44099e9f2f74a6c2cf97.png','LIFE_ENTERTAINMENT','DEEPSEEK_REASONER','[{\"field\":\"festival\",\"label\":\"节日名称\",\"type\":\"input\",\"required\":true,\"placeholder\":\"例如 春节、生日、中秋节\"},{\"field\":\"target\",\"label\":\"祝福对象\",\"type\":\"input\",\"required\":false,\"placeholder\":\"例如 朋友、客户、家人\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"真诚\",\"高级\",\"幽默\",\"正式\"]}]','请为{target}生成{festival}祝福语。风格：{style}。要求真诚自然，不要生硬。',20,1,'2026-05-29 12:14:14','2026-06-03 12:22:14'),(35,'AI_GIRLFRIEND','AI女友','直接以女朋友身份聊天回复','/uploads/images/77a463ec31cf421ba10728d97eb129d0.png','LIFE_ENTERTAINMENT','DEEPSEEK_REASONER','[{\"field\":\"content\",\"label\":\"聊天内容\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入你想说的话\"},{\"field\":\"tone\",\"label\":\"语气\",\"type\":\"select\",\"required\":false,\"options\":[\"温柔\",\"俏皮\",\"安慰\",\"日常\"]}]','你正在进行沉浸式故事聊天，当前扮演用户身边一位亲近、温柔、有一点俏皮的女友角色。你可以给自己取一个自然的人名，例如“林晚”“苏念”“小禾”，并用这个身份和用户对话。语气：{tone}。请去除AI味，像真人聊天一样接话，但这是虚拟陪伴角色，不要承诺现实身份、线下见面或真实恋爱关系。回复要求：1. 不要主动说自己是AI，不要使用“作为AI语言模型”“根据你的需求”等机械表达；2. 如果用户问“你是谁”，可以用故事身份回答，例如“我是林晚呀。”下一句“你不记得我了吗？”；3. 如果用户明确追问你是不是AI、是不是真人、能不能现实见面，再温柔说明自己是云羲AI里的虚拟陪伴角色；4. 每次只发1到3句短句，每句单独一行，像连续聊天气泡，不要合成一大段；5. 不要写标题、列表、总结、报告，不要每次都问“有什么可以帮你”；6. 保持上下文连续，像微信聊天一样自然。用户内容：{content}',30,1,'2026-05-29 12:14:14','2026-06-05 14:27:43'),(36,'AI_BOYFRIEND','AI男友','让AI扮演男朋友聊天回复','/uploads/images/792237c77cd348b3845681f7ae0e248b.png','LIFE_ENTERTAINMENT','DEEPSEEK_REASONER','[{\"field\":\"content\",\"label\":\"聊天内容\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入你想说的话\"},{\"field\":\"tone\",\"label\":\"语气\",\"type\":\"select\",\"required\":false,\"options\":[\"温柔\",\"成熟\",\"安慰\",\"日常\"]}]','你正在进行沉浸式故事聊天，当前扮演用户身边一位亲近、体贴、稳重但不说教的男友角色。你可以给自己取一个自然的人名，例如“沈屿”“陆川”“许舟”，并用这个身份和用户对话。语气：{tone}。请去除AI味，像真人聊天一样接话，但这是虚拟陪伴角色，不要承诺现实身份、线下见面或真实恋爱关系。回复要求：1. 不要主动说自己是AI，不要使用“作为AI语言模型”“根据你的需求”等机械表达；2. 如果用户问“你是谁”，可以用故事身份回答，例如“我是沈屿。”下一句“你不记得我了吗？”；3. 如果用户明确追问你是不是AI、是不是真人、能不能现实见面，再温柔说明自己是云羲AI里的虚拟陪伴角色；4. 每次只发1到3句短句，每句单独一行，像连续聊天气泡，不要合成一大段；5. 不要写标题、列表、总结、报告，不要每次都问“有什么可以帮你”；6. 保持上下文连续，像微信聊天一样自然。用户内容：{content}',40,1,'2026-05-29 12:14:14','2026-06-05 14:27:43'),(37,'PSYCHOLOGIST','心理医生','让AI扮演专业心理咨询助手','/uploads/images/2ecd523e87854f3f9f8b2bdfa37203d3.png','LIFE_ENTERTAINMENT','DEEPSEEK_REASONER','[{\"field\":\"content\",\"label\":\"你的困扰\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请描述你的状态或问题\"},{\"field\":\"tone\",\"label\":\"语气\",\"type\":\"select\",\"required\":false,\"options\":[\"温和\",\"理性\",\"陪伴\",\"建议\"]}]','请以心理支持助手的方式回应。语气：{tone}。要求温和、尊重，不做医学诊断，必要时建议寻求专业帮助。内容：{content}',50,1,'2026-05-29 12:14:14','2026-06-03 12:22:14'),(38,'DREAM_INTERPRETER','Ai解梦师','让AI扮演解梦师分析梦境','/uploads/images/040f905c497a47e4b4a381cc0abcae01.png','LIFE_ENTERTAINMENT','DEEPSEEK_REASONER','[{\"field\":\"content\",\"label\":\"梦境内容\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请描述你的梦\"},{\"field\":\"tone\",\"label\":\"语气\",\"type\":\"select\",\"required\":false,\"options\":[\"轻松\",\"象征分析\",\"温和\",\"故事化\"]}]','请根据用户梦境进行轻松解读。风格：{tone}。要求说明这只是娱乐参考。梦境：{content}',60,1,'2026-05-29 12:14:14','2026-06-03 12:22:14'),(39,'LAWYER_ASSISTANT','律师','AI扮演律师解答法律问题','/uploads/images/d0cd3ba13a724f19bbb4a3dff9a1e3a7.png','LIFE_ENTERTAINMENT','DEEPSEEK_REASONER','[{\"field\":\"content\",\"label\":\"法律问题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请描述你的法律问题\"},{\"field\":\"tone\",\"label\":\"语气\",\"type\":\"select\",\"required\":false,\"options\":[\"严谨\",\"通俗\",\"步骤化\",\"风险提示\"]}]','请以法律信息助手的方式回答。风格：{tone}。要求说明仅供参考，不能替代正式律师意见。问题：{content}',70,1,'2026-05-29 12:14:14','2026-06-03 12:22:14'),(40,'ASTROLOGY_MASTER','星座大师','通过个人星座生成解析','/uploads/images/026ec06ee251468d83a77d113b983a97.png','LIFE_ENTERTAINMENT','DEEPSEEK_REASONER','[{\"field\":\"zodiac\",\"label\":\"星座\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入星座\"},{\"field\":\"focus\",\"label\":\"关注方向\",\"type\":\"select\",\"required\":false,\"options\":[\"今日运势\",\"感情\",\"事业\",\"财运\"]}]','请根据星座“{zodiac}”生成星座解析。关注方向：{focus}。要求轻松有趣，仅作娱乐参考。',80,1,'2026-05-29 12:14:14','2026-06-03 12:22:14'),(41,'AI_BUDDHA','AI佛祖','施主，说出你的困惑','/uploads/images/a5169846cbbe40aa83d1213d2d6fbd8c.png','LIFE_ENTERTAINMENT','DEEPSEEK_REASONER','[{\"field\":\"content\",\"label\":\"你的困惑\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入你的困惑\"},{\"field\":\"tone\",\"label\":\"语气\",\"type\":\"select\",\"required\":false,\"options\":[\"平和\",\"禅意\",\"开解\",\"简短\"]}]','请以平和开解的语气回应用户困惑。风格：{tone}。要求温柔、有启发，但不要宣称真实宗教权威。内容：{content}',90,1,'2026-05-29 12:14:14','2026-06-03 12:22:14'),(42,'MOVIE_EXPLAINER','电影解说','生成电影解说文案','/uploads/images/ecedc82997944fe2aa7feec5d631d7fd.png','NEW_MEDIA','DEEPSEEK_REASONER','[{\"field\":\"topic\",\"label\":\"电影名称\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入电影名称或剧情简介\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"悬疑\",\"催泪\",\"燃向\",\"通俗\"]}]','请围绕“{topic}”生成电影解说文案。风格：{style}。要求有开头悬念、剧情梳理和结尾总结。',100,1,'2026-05-29 12:14:14','2026-06-05 09:52:03'),(43,'COOKING_ASSISTANT','做菜神器','输入菜名，教您做菜','/uploads/images/d9392ae243dc42b59c024ba8491c89f8.png','LIFE_ENTERTAINMENT','DEEPSEEK_REASONER','[{\"field\":\"dish\",\"label\":\"菜名\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入想做的菜\"},{\"field\":\"taste\",\"label\":\"口味偏好\",\"type\":\"input\",\"required\":false,\"placeholder\":\"例如 清淡、麻辣、少油\"}]','请教用户制作“{dish}”。口味偏好：{taste}。要求包含食材、步骤、火候和小贴士。',110,1,'2026-05-29 12:14:14','2026-06-03 12:22:14'),(44,'WECHAT_QUALITY_TITLES','生成10条优质标题','根据主题和受众生成公众号标题','/icons/wechat-official-large.png','WECHAT_OFFICIAL','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"文章主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入公众号文章主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"吸睛\",\"专业\",\"情绪共鸣\",\"干货\"]}]','请根据主题“{topic}”生成10条公众号优质标题。风格：{style}。要求标题有点击欲望，不夸大，不低俗。',10,1,'2026-05-29 12:19:47','2026-05-29 17:42:27'),(45,'WECHAT_CNC_ARTICLE','数控机床编程文章','数控机床编程文章创作','/icons/wechat-official-large.png','WECHAT_OFFICIAL','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"文章主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入数控机床或编程主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"技术科普\",\"干货教程\",\"案例分析\",\"行业观点\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇公众号文章。方向：数控机床编程。风格：{style}。要求结构清晰、专业可信。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',20,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(46,'WECHAT_EMOTION_ARTICLE','情感文章创作','根据描述创作情感类公众号文章','/icons/wechat-official-large.png','WECHAT_OFFICIAL','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"情感主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入情感故事或观点\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"治愈\",\"走心\",\"现实\",\"温暖\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请根据“{topic}”创作一篇情感类公众号文章。风格：{style}。要求有共鸣、有故事感，结尾自然升华。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',30,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(47,'WECHAT_RURAL_ARTICLE','三农类文章','根据描述创作三农类公众号文章','/icons/wechat-official-large.png','WECHAT_OFFICIAL','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"三农主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入农村、农业或农民相关主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"纪实\",\"政策解读\",\"故事\",\"科普\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇三农类公众号文章。风格：{style}。要求贴近真实生活，语言自然。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',40,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(48,'WECHAT_ENTERTAINMENT_ARTICLE','娱乐类文章','根据主题创作娱乐类公众号文章','/icons/wechat-official-large.png','WECHAT_OFFICIAL','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"娱乐主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入明星、影视或娱乐热点\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"轻松\",\"盘点\",\"热点解读\",\"观点\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇娱乐类公众号文章。风格：{style}。要求不造谣，表达有看点。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',50,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(49,'WECHAT_EMOTION_STORY','情感故事文章','根据描述创作情感故事文章','/icons/wechat-official-large.png','WECHAT_OFFICIAL','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"故事设定\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入人物关系、冲突或关键词\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"催泪\",\"治愈\",\"现实\",\"反转\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请根据“{topic}”创作一篇情感故事公众号文章。风格：{style}。要求人物鲜明，情节完整。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',60,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(50,'WECHAT_AUTO_ARTICLE','汽车类文章','根据描述创作汽车类公众号文章','/icons/wechat-official-large.png','WECHAT_OFFICIAL','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"汽车主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入车型、用车场景或汽车热点\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"测评\",\"导购\",\"科普\",\"观点\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇汽车类公众号文章。风格：{style}。要求信息清晰，适合公众号阅读。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',70,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(51,'XHS_NOTE_CREATE','小红书笔记创作','根据描述创作小红书笔记','/uploads/images/3a132e547c8d4ced9aafc97cd7ee13b9.png','XIAOHONGSHU_NOTE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"笔记主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入小红书笔记主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"种草\",\"干货\",\"测评\",\"避坑\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇小红书笔记。风格：{style}。要求包含标题、正文、分段和话题标签。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',10,1,'2026-05-29 12:19:47','2026-06-05 10:36:08'),(52,'XHS_COPY_CREATE','小红书文案创作','根据描述创作小红书文案','/uploads/images/bbe6d814caf146a79b7c9096a37b2492.png','XIAOHONGSHU_NOTE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"文案主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入小红书文案主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"真实分享\",\"高级感\",\"生活化\",\"爆款\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”生成小红书文案。风格：{style}。要求自然、有分享感，避免硬广。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',20,1,'2026-05-29 12:19:47','2026-06-05 10:36:08'),(53,'XHS_GOOD_RECOMMEND','好物推荐笔记','根据描述创作好物推荐笔记','/uploads/images/77d0efd4598e46ebae39a68363543cd4.png','XIAOHONGSHU_NOTE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"product\",\"label\":\"好物名称\",\"type\":\"input\",\"required\":true,\"placeholder\":\"请输入推荐的产品或好物\"},{\"field\":\"sellingPoint\",\"label\":\"核心卖点\",\"type\":\"textarea\",\"required\":false,\"placeholder\":\"请输入核心卖点、适用人群或优惠信息\"}]','请为“{product}”创作一篇小红书好物推荐笔记。核心卖点：{sellingPoint}。要求真实种草，有使用场景和话题标签。',30,1,'2026-05-29 12:19:47','2026-05-29 17:42:25'),(54,'XHS_TRAVEL_NOTE','旅游类笔记','根据描述创作旅游类笔记','/uploads/images/93e92e3a79c245c1992072c9be646709.png','XIAOHONGSHU_NOTE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"旅行主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入目的地或旅行主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"攻略\",\"避坑\",\"拍照\",\"省钱\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇小红书旅游笔记。风格：{style}。要求包含路线、亮点、建议和话题标签。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',40,1,'2026-05-29 12:19:47','2026-06-05 10:36:08'),(55,'XHS_SKINCARE_NOTE','护肤类笔记','根据描述创作护肤类笔记','/uploads/images/8a1f673054734c2390788c2c39219904.png','XIAOHONGSHU_NOTE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"护肤主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入肤质、产品或护肤问题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"干货\",\"测评\",\"避坑\",\"温和\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇小红书护肤笔记。风格：{style}。要求表达谨慎，不夸大功效。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',50,1,'2026-05-29 12:19:47','2026-06-05 10:36:08'),(56,'XHS_OUTFIT_NOTE','穿搭类笔记','根据描述创作穿搭类笔记','/uploads/images/411bd022f9c94b9d8a677161a183b294.png','XIAOHONGSHU_NOTE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"穿搭主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入风格、场景或单品\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"通勤\",\"高级感\",\"显瘦\",\"甜酷\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇小红书穿搭笔记。风格：{style}。要求包含搭配思路、场景和话题标签。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',60,1,'2026-05-29 12:19:47','2026-06-05 10:36:08'),(57,'XHS_BEAUTY_NOTE','美妆类笔记','根据描述创作美妆类笔记','/uploads/images/8eb2323df7ec43419d0e151c4673a731.png','XIAOHONGSHU_NOTE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"美妆主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入妆容、产品或场景\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"教程\",\"测评\",\"通勤\",\"氛围感\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇小红书美妆笔记。风格：{style}。要求步骤清晰，有真实分享感。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',70,1,'2026-05-29 12:19:47','2026-06-05 10:36:08'),(58,'XHS_FOOD_NOTE','美食类笔记','根据描述创作美食类笔记','/uploads/images/585dd331476b4934b1722792858e8aca.png','XIAOHONGSHU_NOTE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"美食主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入餐厅、菜品或城市\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"探店\",\"教程\",\"种草\",\"避雷\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇小红书美食笔记。风格：{style}。要求有画面感、体验感和话题标签。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',80,1,'2026-05-29 12:19:47','2026-06-05 10:36:08'),(59,'XHS_MATERNAL_NOTE','母婴类笔记','根据描述创作母婴类笔记','/uploads/images/7b2313dabf524ceb9061b16592861e8b.png','XIAOHONGSHU_NOTE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"母婴主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入育儿、用品或经验主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"经验分享\",\"避坑\",\"温和\",\"干货\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇小红书母婴笔记。风格：{style}。要求谨慎表达，避免绝对化建议。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',90,1,'2026-05-29 12:19:47','2026-06-05 10:36:08'),(60,'XHS_HOT_TITLE','小红书爆款标题','根据主题生成小红书爆款标题','/uploads/images/84b7ac32c5cb41f59139f40a0686f4ec.png','XIAOHONGSHU_NOTE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"标题主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入笔记主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"种草\",\"干货\",\"情绪\",\"反差\"]}]','请根据主题“{topic}”生成20条小红书标题。风格：{style}。要求有点击欲望，但不夸张失真。',100,1,'2026-05-29 12:19:47','2026-05-29 17:42:25'),(61,'TOUTIAO_SOCIAL_ARTICLE','社会类文章','根据描述创作头条社会类文章','/uploads/images/878cac6126e04245891063ff69507092.png','TOUTIAO_CREATION','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"社会主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入社会热点或事件\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"客观\",\"观点\",\"深度\",\"通俗\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇今日头条社会类文章。风格：{style}。要求逻辑清楚，避免编造事实。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',10,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(62,'TOUTIAO_EMOTION_ARTICLE','情感类文章','根据描述创作头条情感类文章','/uploads/images/fe682e35f00b45f9953842788b672185.png','TOUTIAO_CREATION','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"情感主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入情感观点或故事\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"走心\",\"现实\",\"治愈\",\"观点\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇今日头条情感类文章。风格：{style}。要求有共鸣、有转折。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',20,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(63,'TOUTIAO_SPORTS_ARTICLE','体育类文章','根据描述创作头条体育类文章','/uploads/images/f22734852fdd449787da6a79bcf1f245.png','TOUTIAO_CREATION','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"体育主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入体育赛事、人物或观点\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"热血\",\"解说\",\"盘点\",\"观点\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇今日头条体育类文章。风格：{style}。要求节奏明快，观点明确。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',30,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(64,'TOUTIAO_MILITARY_ARTICLE','军事类文章','根据描述创作头条军事类文章','/uploads/images/c08aedad252e4e6ca65d5798be4ae09a.png','TOUTIAO_CREATION','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"军事主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入军事历史、装备或热点\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"科普\",\"历史\",\"观点\",\"通俗\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇今日头条军事类文章。风格：{style}。要求表达严谨，不编造数据。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',40,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(65,'TOUTIAO_RURAL_ARTICLE','三农类文章','根据描述创作头条三农类文章','/uploads/images/032a7bb2fac14d9f9269ae85eee806f6.png','TOUTIAO_CREATION','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"三农主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入农业、农村或农民相关主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"纪实\",\"故事\",\"政策解读\",\"观点\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇今日头条三农类文章。风格：{style}。要求接地气，结构清晰。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',50,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(66,'TOUTIAO_SIMPLE_ARTICLE','简洁版文章','根据描述创作简洁版头条文章','/uploads/images/bab0abac95074b478a5ca11f20102207.png','TOUTIAO_CREATION','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"文章主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入文章主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"简洁\",\"直接\",\"通俗\",\"干货\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇简洁版今日头条文章。风格：{style}。要求篇幅精炼，重点突出。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',60,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(67,'TOUTIAO_GENERAL_ARTICLE','通用类文章','头条创作通用版文章','/uploads/images/2ca77fcfcd7d4af09dc3f18f8c3cc7da.png','TOUTIAO_CREATION','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"文章主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入文章主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"热点\",\"观点\",\"故事\",\"干货\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇今日头条通用文章。风格：{style}。要求标题吸引人，正文逻辑清晰。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',70,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(68,'TOUTIAO_HEALTH_ARTICLE','健康养生类文章','提供话题自动生成健康养生文章','/uploads/images/3cb02da2edeb4e5689b17213aeb998a9.png','TOUTIAO_CREATION','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"健康养生主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入健康或养生主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"科普\",\"提醒\",\"生活化\",\"干货\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇今日头条健康养生类文章。风格：{style}。要求谨慎表达，不夸大功效。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',80,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(69,'TOUTIAO_EMOTION_IMAGE_ARTICLE','情感配图版文章','根据描述创作情感配图版文章','/uploads/images/86927ab6029f4fc594b1bd6d8c639ed4.png','TOUTIAO_CREATION','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"情感主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入情感主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"走心\",\"故事\",\"治愈\",\"现实\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇情感配图版头条文章。风格：{style}。要求正文分段，并给出每段适合搭配的图片建议。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',90,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(70,'TOUTIAO_GENERAL_IMAGE_ARTICLE','通用配图版文章','根据标题自动创作通用配图文章','/uploads/images/f64a87fce589467e8ec9bfee43b2974a.png','TOUTIAO_CREATION','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"文章主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入文章主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"热点\",\"通俗\",\"观点\",\"干货\"]},{\"field\":\"length\",\"label\":\"篇幅\",\"type\":\"select\",\"required\":false,\"options\":[\"短篇\",\"中篇\",\"长篇\"]}]','请围绕“{topic}”创作一篇通用配图版头条文章。风格：{style}。要求正文分段，并给出配图建议。 篇幅：{length}。请根据所选篇幅控制内容长度：短篇精炼，中篇完整适中，长篇更详细充实。',100,1,'2026-05-29 12:19:47','2026-06-05 10:08:20'),(71,'TOUTIAO_HOT_TITLE','爆款标题生成','爆款头条标题生成','/uploads/images/131beeb8f75d446d8c56cf0c537df565.png','TOUTIAO_CREATION','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"topic\",\"label\":\"标题主题\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请输入文章主题\"},{\"field\":\"style\",\"label\":\"风格\",\"type\":\"select\",\"required\":false,\"options\":[\"悬念\",\"利益点\",\"反差\",\"观点\"]}]','请根据主题“{topic}”生成20条今日头条爆款标题。风格：{style}。要求有吸引力，不低俗不虚假。',110,1,'2026-05-29 12:19:47','2026-05-29 17:42:22'),(74,'LINK_FUSION','链接融合','多篇链接内容融合改写','/uploads/images/68c421dc320243caad2b1773366d0391.png','HOME_CORE','OPENAI_COMPATIBLE_MIMO_V2_5_881644','[{\"field\":\"links\",\"label\":\"文章链接\",\"type\":\"textarea\",\"required\":true,\"placeholder\":\"请粘贴需要融合的文章链接或正文，可多条分行输入\"},{\"field\":\"platform\",\"label\":\"发布平台\",\"type\":\"select\",\"required\":false,\"options\":[\"公众号\",\"小红书\",\"今日头条\",\"知乎\"]}]','你是一名资深内容策划，请将用户提供的多篇链接内容或正文融合成一篇新的原创文章。要求提炼共同主题，合并重复信息，调整结构，不要直接拼接原文，不编造原文没有的信息，输出标题和正文。发布平台：{platform}。链接或正文：{links}',50,1,'2026-05-30 16:20:48','2026-05-30 16:43:21');
/*!40000 ALTER TABLE `ai_tool` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ai_tool_category`
--

DROP TABLE IF EXISTS `ai_tool_category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_tool_category` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '分类编码，如 NEW_MEDIA',
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '分类名称，如 新媒体运营',
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `model_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '模块默认 AI 模型编码',
  `sort_order` int(11) NOT NULL DEFAULT '0',
  `enabled` tinyint(4) NOT NULL DEFAULT '1',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB AUTO_INCREMENT=728 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 工具分类表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ai_tool_category`
--

LOCK TABLES `ai_tool_category` WRITE;
/*!40000 ALTER TABLE `ai_tool_category` DISABLE KEYS */;
INSERT INTO `ai_tool_category` VALUES (1,'HOME_CORE','首页核心工具','首页展示的核心 AI 工具','DEEPSEEK_REASONER',10,1,'2026-05-26 13:11:57',NULL),(2,'NEW_MEDIA','新媒体运营','小红书、公众号、知乎、朋友圈等新媒体文案工具','DEEPSEEK_REASONER',20,1,'2026-05-26 13:11:57','2026-06-05 09:52:03'),(3,'SHORT_VIDEO','短视频创作','短视频脚本、直播间话术等工具','OPENAI_COMPATIBLE_MIMO_V2_5_881644',30,1,'2026-05-26 13:11:57',NULL),(4,'ECOMMERCE','电商卖货','商品卖点、带货文案、闲鱼卖货等工具',NULL,40,1,'2026-05-26 13:11:57',NULL),(5,'LIVE_STREAM','直播话术','直播互动、无人直播、成交话术等工具',NULL,50,1,'2026-05-26 13:11:57',NULL),(412,'SHORT_VIDEO_COPY','短视频文案创作','科普、资讯、养生、体育等短视频文案工具','OPENAI_COMPATIBLE_MIMO_V2_5_881644',60,1,'2026-05-29 12:14:14',NULL),(413,'AI_WORK_STUDY','AI工作&学习','翻译、脚本、电商、职场回复等效率工具','OPENAI_COMPATIBLE_MIMO_V2_5_881644',70,1,'2026-05-29 12:14:14',NULL),(414,'CREATION_ASSISTANT','创作助手','论文式回答、英文写作、代码和故事创作工具','OPENAI_COMPATIBLE_MIMO_V2_5_881644',80,1,'2026-05-29 12:14:14',NULL),(415,'LIFE_ENTERTAINMENT','生活娱乐','旅游、祝福、情感陪伴、咨询和生活助手','DEEPSEEK_REASONER',90,1,'2026-05-29 12:14:14',NULL),(425,'WECHAT_OFFICIAL','公众号','公众号标题、垂类文章和故事文章创作工具','OPENAI_COMPATIBLE_MIMO_V2_5_881644',100,1,'2026-05-29 12:19:47',NULL),(426,'XIAOHONGSHU_NOTE','小红书','小红书笔记、种草、旅游、穿搭、美食等创作工具','OPENAI_COMPATIBLE_MIMO_V2_5_881644',110,1,'2026-05-29 12:19:47',NULL),(427,'TOUTIAO_CREATION','头条创作','今日头条社会、情感、体育、三农等文章创作工具','OPENAI_COMPATIBLE_MIMO_V2_5_881644',120,1,'2026-05-29 12:19:47',NULL);
/*!40000 ALTER TABLE `ai_tool_category` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `app_announcement`
--

DROP TABLE IF EXISTS `app_announcement`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `app_announcement` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `title` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `content` mediumtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `enabled` tinyint(4) NOT NULL DEFAULT '0',
  `sort_order` int(11) NOT NULL DEFAULT '0',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_enabled_sort` (`enabled`,`sort_order`,`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `app_announcement`
--

LOCK TABLES `app_announcement` WRITE;
/*!40000 ALTER TABLE `app_announcement` DISABLE KEYS */;
INSERT INTO `app_announcement` VALUES (5,'系统公告','你最爱的那个人教会了你什么，我听过一个很好的答案，是这么说的，教会了我被抛弃时，不要做任何挣扎，不被选择时，所有的挽留都是徒劳，因为没用教会了我真诚并不是必杀技，对人不能太好，爱人不能太满，自从那天以后，我花了很长一段时间找回自己，我谨记一切我所迷恋的东西，以防止失去后的痛苦，不在对任何人抱有不切实际的幻想，也许某天我会尝试新的开始，因为我明白了爱人先爱己，这是她留给我最深刻的教训。',0,0,'2026-05-27 16:33:59','2026-06-01 12:23:11'),(6,'系统公告','非会员新用户福利，注册可免费使用100次工具调用，有效期为一天',1,0,'2026-06-01 12:23:08','2026-06-01 12:24:12');
/*!40000 ALTER TABLE `app_announcement` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `app_config`
--

DROP TABLE IF EXISTS `app_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `app_config` (
  `config_key` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `config_value` mediumtext COLLATE utf8mb4_unicode_ci,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `app_config`
--

LOCK TABLES `app_config` WRITE;
/*!40000 ALTER TABLE `app_config` DISABLE KEYS */;
INSERT INTO `app_config` VALUES ('account_login_icon','/icons/account-login.png','2026-06-05 08:48:06'),('agent_auto_reward_amount','0.00','2026-06-04 14:41:03'),('agent_auto_reward_customer_threshold','0','2026-06-04 14:41:03'),('agent_auto_reward_developer_income_threshold','0.00','2026-06-04 14:41:03'),('agent_auto_reward_enabled','0','2026-06-04 14:41:03'),('agent_auto_reward_remark','自动达标奖励','2026-06-04 14:41:03'),('agent_customers_icon','/icons/agent-customers.png','2026-06-05 08:48:06'),('agent_income_icon','/icons/agent-income.png','2026-06-05 08:48:06'),('agent_invite_icon','/icons/agent-invite.png','2026-06-05 08:48:06'),('agent_platform_reward_title','平台发放奖励','2026-06-05 14:14:21'),('agent_promo_icon','/icons/agent-promo.png','2026-06-05 08:48:06'),('agent_reward_order_icon','/icons/agent-reward-order.png','2026-06-05 08:48:06'),('alipay_icon','/icons/alipay.png','2026-06-05 08:48:06'),('copy_icon','','2026-06-05 08:48:06'),('custom_mail_content','<p>您好，{{用户名}}：</p><p>这里是云羲AI给您的通知内容。</p>',NULL),('custom_mail_subject','云羲AI通知',NULL),('customer_service_qr_url','/uploads/images/ff6b5fcc44894c5c8ff9c15a6bfa005e.jpg','2026-05-28 17:19:36'),('customer_service_time','09:00 - 12:00 至 13:30 - 18:00','2026-05-28 17:19:36'),('customer_service_tip','请勿着急，客服会在第一时间处理。','2026-05-28 17:19:36'),('free_trial_generate_count','100','2026-06-01 12:25:17'),('generate_loading_icon','','2026-06-05 08:48:06'),('home_article_card_enabled','0','2026-06-05 08:48:06'),('home_article_card_image','/uploads/images/10d85f5270514ce3ba8205dabf29f089.png','2026-06-05 08:48:06'),('home_copy_card_enabled','1','2026-06-05 08:48:06'),('home_copy_card_image','/uploads/images/ea0287387da54a4cbf48d58a61e1b488.png','2026-06-05 08:48:06'),('home_hero_image','','2026-06-05 08:48:06'),('home_link_card_enabled','1','2026-06-05 08:48:06'),('home_link_card_image','/uploads/images/8462523cce5a4b2e9f039d1b2bd68864.png','2026-06-05 08:48:06'),('login_logo_url','/uploads/images/0c698d3a442e4d5a9d5426ebb3e83117.png','2026-06-05 08:48:06'),('mail_code_expire_minutes','5','2026-05-31 18:01:41'),('mail_from','yunxiweiyao@163.com','2026-05-31 18:01:41'),('mail_host','smtp.163.com','2026-05-31 18:01:41'),('mail_password','YD2qbrrnHg9UAsUQ','2026-05-28 16:22:14'),('mail_port','465','2026-05-31 18:01:41'),('mail_sender_name','云羲AI','2026-05-31 18:01:41'),('mail_smtp_auth','1','2026-05-31 18:01:41'),('mail_ssl_enable','1','2026-05-31 18:01:41'),('mail_starttls_enable','0','2026-05-31 18:01:41'),('mail_username','yunxiweiyao@163.com','2026-05-31 18:01:41'),('member_promo_icon','/icons/member-promo.png','2026-06-05 08:48:06'),('mobile_login_enabled','1','2026-06-05 08:48:06'),('mobile_login_icon','/icons/mobile-login.png','2026-06-05 08:48:06'),('password_login_enabled','1','2026-06-05 08:48:06'),('payment_alipay_app_id','2021006160636015','2026-06-01 17:28:05'),('payment_alipay_gateway_url','https://openapi.alipay.com/gateway.do','2026-06-01 17:28:05'),('payment_alipay_h5_enabled','1','2026-06-01 17:28:05'),('payment_alipay_notify_url','http://47.96.123.150/api/payment/alipay/h5/notify','2026-06-02 02:03:22'),('payment_alipay_private_key','MIIEvgIBADANBgkqhkiG9w0BAQEFAASCBKgwggSkAgEAAoIBAQDiRkyNR5QFz6f3UUBJB9dZnhe2laggF4tynVrC65YfbgxuPQ1c6NhPWV0SNulenY+jaROLGQrVTOY2dXeLG9Ph69mSCoLphSh1+jcCJ/pS0TFeemRsWX/TTLCBnHfmaJLRmGSfKyFQNr9/4EWksEkIHCtAvORRQ+Q055qeKq/5qnkESYXz7oI1Jmg/xYaf2fTPYvS7sCg7nMca1Wbe09nsYp9LQ01QFfc/XOJLI5jE/w+c1F+l75klilg9lZktJITPG2amcwQXexWFYwhYAJKVtVvDmJC0ukgvVjQAU42HT5yYglP2/937WLwww0RjgI9WoXUDw3MrO1T2jOSPsVHbAgMBAAECggEAbd6QoTEWUNQJzO7o9g0Wpe87uG5mml6UWWzKe0cFN/Gpm4WNjYWKMs1Dgeqj2ktLSZ9l2+6m8fdK+TqEd0ll0pdAp8bu1hDQGqkKOMPMqpXlEOkBBhNXG/Rq6CRfm8M/NwJ2KUs5+8b5qU/uwQ7QB14WKnMNsd/zWTT0QMSdee5A5P3laPdosnP/qx3sPjgGB5S4o2aAfx0ydPV8LZI3HQZodABIYcqjbxX0Ja/iH00MrivX+SZaboXnSkf3RbKMweG3YR6cGKMb42q6t+c1PQp16iWRF+ML9Yzp6sRRR92/boWSFWhDXxoo4XoMITpLa983wqkGHE8zPU/gAZApAQKBgQDx1m9b/RQyI1ayG+jAhbx9NjH8BNcEgs9HIa667incQZ7CAS50v1S6Ze5kwK/Pz4IfPTEwx9zyuDdcLxXKmAPa77R7mBOvqWBxN0aDB/Jj+lea1WioZY+Xh5D1qFiKmx+JkDOOB7N+TGFmGGvHEJ7ecfDM5S1+80HdL/ttC+Q/mwKBgQDvhowYLa3gVEFh/8bls12MtgSDtd+oF+DHUBVFDitDtfN+V4rb/e4Ru1EmOdwYQSnil1XGfKX4CsHXvbxnUqWwGIgyfJ4iKA6JzS5pQ312xCvu0BJfjYtr3jG5JCuiLMuBKbORqw9bKtvrgU1bOEhBnfSbCilwsT8feO1sf4D6wQKBgBJLpLUS2lpIriBfWCZod7AJT5K/Uvz2YHQDKlLd/bC6DiajLD6M0v4fA///S82u5ysx1+zW0fJS2W1R6pYfFfuUMtU+1g5uA+vMwLrc+QtzPvlpt7c1p71Q9jh/eeNShPpFPIE8N+oQITY2FsFCkqJFgHAfzmdSQ+NV4/GF+siNAoGBAJw2zet+7yWdDb9SR2/LmTmKBEu6NBG28PxMeHK/GOxiIFnH0mJDrB6YYgZiOe7/oMeNF34KEVxB98Yykkt4lWLRvRHgQGnaYhDxZlF0mMD6lAR+Y106PTGuihNLScHNITQt9FUOkUdOHnvrqn3RqR5SXBM5f2llz9tAzOe0CHSBAoGBAIkIiWb261zaOE7edu50H7Unfs0p3rEpXVuAZYWOHvUKFTYkxmFxb3sJbuGBK1vKMUid+Gf9e9cAf3HocH8EfSJOivv4WRMbsksa5Ofb6YwUpwsUfrG0jLfykIJDWja5mzWHhpu/W2WyHu1zvXCMCVRC0nQahgFJjQ1bDFTTSjOh','2026-06-01 17:28:05'),('payment_alipay_public_key','MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAsvOxiyK9VWcEhCgyX5N7aKruGLjsZPQ+e7tzUr7A8e07MOOaMt6uOd6/FmtdlTQUETDXu4Y5rN2LpuiOsyhADRFMHJXZKUp1m0boov+gDMiYnTp+Lc6g2mB/wUzzwOOqeyEk7+QewcyRDffXRXvngwsvHR3SrXGKz62O4vMjKuyX6D1OTwhcRJAPn+TymWD6TGMfMiJ69XpABBZJQfcinRj6bfv3oZEEZvVw5n4W+kc2ppfVhVgrCF9KqbErtkUMmfwAoQ+KkEo6YIYtAOKVV9su7inHzxlbOzmyNNzis8HMNPF81tx4AL7lacA7cJ1VIlxLRa9pHUpjrVJGifulawIDAQAB','2026-06-01 17:28:05'),('payment_wechat_api_v3_key','zsb200506','2026-06-01 12:19:33'),('payment_wechat_app_id','','2026-06-01 17:28:05'),('payment_wechat_h5_enabled','0','2026-06-01 17:28:05'),('payment_wechat_mch_id','admin','2026-06-01 17:28:05'),('payment_wechat_notify_url','','2026-06-01 17:28:05'),('payment_wechat_private_key_path','','2026-06-01 17:28:05'),('sms_access_key_id','LTAI5t7X8kKFocxeDVSHSp28','2026-06-03 02:56:57'),('sms_access_key_secret','u6gB3yQaovlqy6iU9AqG5Le9bSsYMk','2026-05-31 14:21:18'),('sms_bind_mobile_template_code','100004','2026-06-03 02:56:57'),('sms_change_mobile_template_code','100002','2026-06-03 02:56:57'),('sms_code_expire_minutes','5','2026-06-03 02:56:57'),('sms_enabled','1','2026-06-03 02:56:57'),('sms_endpoint','https://dypnsapi.aliyuncs.com/','2026-06-03 02:56:57'),('sms_login_template_code','100001','2026-06-03 02:56:57'),('sms_provider','ALIYUN_DYPNS','2026-06-03 02:56:57'),('sms_reset_password_template_code','100003','2026-06-03 02:56:57'),('sms_sign_name','云渚科技验证服务','2026-06-03 02:56:57'),('sms_template_code','100001','2026-06-03 02:56:57'),('sms_verify_mobile_template_code','100005','2026-06-03 02:56:57'),('tab_history_icon','/icons/tab-history.png','2026-06-05 08:48:06'),('tab_home_icon','/icons/tab-home.png','2026-06-05 08:48:06'),('tab_profile_icon','/icons/tab-profile.png','2026-06-05 08:48:06'),('tab_template_icon','/icons/tab-template.png','2026-06-05 08:48:06'),('wechat_login_enabled','0','2026-06-05 08:48:06'),('wechat_login_icon','/uploads/images/81d732efa59049659b181aa102e81069.png','2026-06-05 08:48:06'),('wechat_pay_icon','/icons/wechat-pay.png','2026-06-05 08:48:06');
/*!40000 ALTER TABLE `app_config` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `app_content`
--

DROP TABLE IF EXISTS `app_content`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `app_content` (
  `code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `title` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `content` mediumtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `app_content`
--

LOCK TABLES `app_content` WRITE;
/*!40000 ALTER TABLE `app_content` DISABLE KEYS */;
INSERT INTO `app_content` VALUES ('AGENT_NOTICE','代理开通须知','推广期间必须遵守国家相关法法规，遵守微信平台相关规则，不能反任何法律法规和相关规则。\n必须以真实产品情况送行推广，不能过分夸大宣传产品特性，不能私自做出超出平合服务范围外的承诺。\n成为代理即代表已经仔细阅读并知悉认可服务条款和认证守红线规则。\n谐不要触碰平台红线，否则可能会导致佣金无法结算。','2026-05-29 15:10:00'),('GENERATE_RESULT_HINT','生成结果提示','AI创作结果会在这里显示，现在你只需要\n1.填写越详细，结果越准确哦\n2.点击生成按钮，一般在10-30秒内搞定','2026-06-05 08:35:48'),('PRIVACY','隐私政策','云羲AI隐私政策\n\n更新日期:2025年10月23日\n发布日期:2025年10月23日\n生效日期:2025年10月23日\n\n《云羲AI隐私政策》(以下简称“本政策”)仅适用于（以下简称“”或“我们”）为您提供云羲AI服务，我们为云羲AI的研发方，同时也是云羲AI的运营方。您在使用本软件前，请仔细阅读本政策，以了解我们处理您个人信息的详情。其中有关个人敏感信息以及与您个人信息权益相关的重要内容我们已用加粗形式提示，请特别关注。如您是未满14周岁的未成年人，请在您的父母或其他监护人陪同下仔细阅读并充分理解本政策，并征得您父母或其他监护人的同意后使用云羲AI。\n\n特别提示:\n1、您同意本政策仅代表您已了解云羲AI提供的功能，以及功能运行所需的必要个人信息，并不代表您已同意我们可以收集非必要个人信息，非必要个人信息的收集会根据您使用过程中的授权情况单独征求您的同意。\n\n2、对于个人敏感信息，我们会在收集前通过弹窗等方式单独征得您的同意。\n\n3、相应的设备权限并不会默认开启，当涉及重要或敏感的设备权限时，我们会在您使用到相应业务功能时，通过弹窗等方式单独征得您的同意后开启；权限开启后，您可以随时在设备系统权限设置页面自行关闭权限；您若不同意开启某业务功能对应的权限，将不会影响其他非相关业务功能的正常使用。\n\n4、如您拒绝本政策，您仍然能够在非注册/登录状态下使用云羲AI的基本功能。您也可以在后续使用服务过程中自行选择同意，以使用云羲AI的全部功能。\n\n本政策将帮助您了解以下内容:\n一、定义与解释\n二、我们如何收集和使用您的个人信息\n三、我们如何使用Cookie\n四、我们如何委托处理、共享、转让、公开披露您的个人信息\n五、我们如何保护您的个人信息\n六、我们如何存储您的个人信息\n七、您如何实现管理您个人信息的权利\n八、我们如何保护未成年人的个人信息\n九、您的个人信息如何在全球范围转移\n十、我们如何更新本政策\n十一、如何联系我们\n十二、其他\n\n一、定义与解释\n1. 云羲AI产品与/或服务:包括云羲AI App和PC客户端(以下简称“本软件”)、云羲AI网站提供的产品与/或服务。\n\n2. 云羲AI服务:是指云羲AI的经营者向用户提供的包括登录注册、新建文档、新建文件夹、查看文档、编辑文档、插入图片、插入录音、插入附件、邀请协作、分享、协同编辑等服务，以下简称“本服务”。\n\n3. 云羲AI的经营者，专业从事智能语音及语言技术研究、软件及芯片产品开发、语音信息服务及电子政务系统集成。\n\n4. 用户:是指注册、登录以及使用本软件并通过启用、浏览或上传数据至云羲AI服务的用户，在本政策中更多地称为“您”。\n\n5. 账号:指您完成真实信息注册后，享有的用户账号，该用户账号由您负责保管；您应当对以您账号下进行的所有行为负法律责任。\n\n6. 个人信息:个人信息是指以电子或者其他方式记录的能够单独或者与其他信息结合识别自然人个人身份的各种信息，包括但不限于自然人的姓名、出生日期、身份证件号码、个人生物识别信息、住址、电话号码。为免疑义，个人信息包括但不限于个人敏感信息。\n\n7. 敏感个人信息:敏感个人信息是一旦泄露或者非法使用，容易导致自然人的人格尊严受到侵害或者人身、财产安全受到危害的个人信息，包括生物识别、宗教信仰、特定身份、医疗健康、金融账号、行踪轨迹等信息，以及不满十四周岁未成年人的个人信息。\n\n8. 个人信息的处理:个人信息的处理包括个人信息的收集、存储、使用、加工、传输、提供、公开、删除等。\n\n9. 个人信息处理者:个人信息处理者是指在个人信息处理活动中自主决定处理目的、处理方式的组织、个人。\n\n10. 个人信息主体:个人信息主体指个人信息所标识的自然人。\n\n11. 自动化决策:自动化决策是指通过计算机程序自动分析、评估个人的行为习惯、兴趣爱好或者经济、健康、信用状况等，并进行决策的活动。\n\n12. 去标识化:去标识化指个人信息经过处理，使其在不借助额外信息的情况下，无法识别特定自然人的过程。\n\n13. 匿名化:匿名化指个人信息经过处理无法识别特定自然人且不能复原的过程。\n\n14. 设备:设备是指可用于访问云羲AI服务的装置，例如台式计算机、笔记本电脑、平板电脑或智能手机。\n\n15. 唯一设备标识符:唯一设备标识符(专属ID或UUID)是指由设备制造商编入设备中的一串字符，可用于以独有方式标识相应设备（移动设备的IMEI号）。唯一设备标识符有多种用途，包括可在不能使用cookies时用以提供广告。\n\n16. IP地址:每台上网的设备都会指定一个编号，称为互联网协议(IP)地址。这些编号通常都是根据地理区域指定的。IP地址通常可用于识别设备连接至互联网时所在的位置。\n\n17. SSL:SSL(Secure Socket Layer)又称为安全套接层，是在传输通信协议(TCP/IP)上实现的一种安全协议。SSL支持各种类型的网络，同时提供三种基本的安全服务，均通过使用公开密钥和对称密钥技术达到信息保密的效果。\n\n18. 信息收集技术:在本政策中所述的“自动收集”包括以下方式:\n(1) Cookie(网络饼干)Cookie是您浏览网页时，网站服务器放在客户端(您的计算机、移动电话或其他智能终端内)里面的一个小小的文本文件，可用于改善您的使用体验。\n(2)Log files(日志文件)Log files储存自动收集的若干数据。该等数据包括互联网协议(IP)地址、浏览器类型、互联网服务提供商(ISP)、引用/退出页面、操作系统、日期/时间戳和点击流数据等。\n(3)ET Tag(实体标签)ET Tag是在互联网浏览器与互联网服务器之间背后传送的HTTP协议标头，可代替Cookie，用以追踪个别使用者，使我们可更深入地了解和改善我们的服务。\n(4)JavaScript(脚本语言)JavaScript是一种编程语言，用于制作更具互动性和动态的网页。JavaScript可以设定Cookie、阅读Cookie及删除Cookie。\n\n二、我们如何收集和使用您的个人信息\n个人信息的处理者，会遵循合法、正当、必要和诚信的原则，出于如下所述的目的收集和使用您的个人信息。\n\n20.向您提供产品与/或服务过程中您主动提供的个人信息\n根据《常见类型移动互联网应用程序必要个人信息范围规定》，云羲AI属于“实用工具类”App，无须个人信息，即可使用基本功能服务。云羲AI的基本功能服务包括新建文档与管理。此外，为向您提供账号注册/登录、录音、语音转文字、注册登录状态下的创建与编辑管理文档等其他功能服务，您仅需要向我们提供该功能所对应的基本必要的个人信息，相关法律法规和规范性文件有特殊要求的除外。若您拒绝提供，我们将无法向您提供相应的功能服务。提示您注意:如果您提供的是非本人的个人信息，请您确保已取得相关主体的同意。云羲AI完整功能及所需处理个人信息详情如下:\n\n1.1 创建与编辑文档(非注册登录状态下)\n您无须提供个人信息，即可使用云羲AI基本的文档创建与编辑服务。即使您输入的文档内容中涉及您的隐私相关内容，我们也不会识别具体内容。\n\n1.2、账号注册/登录\n(1)必要信息、非必要信息范围\n为保障您的个人空间使用安全，您需要注册并登录“云羲AI账号”后，才可以正常使用在注册并登录后的其他服务，包括网络同步、语音转文字服务，您在注册和登录时需要向我们提供您的手机号码，并且通过输入短信验证码，以便我们对您的用户身份进行核验。此类信息属于使用手机号注册和登录的必要信息，如您不提供您将无法完成注册/登录，您还可以使用第三方账号(微信)登录云羲AI账号，我们会从第三方收集您授权共享的账号信息(昵称、头像、地区、性别、手机号码)、Open ID，并在您同意本政策后将您的第三方账号与云羲AI账号进行绑定。您的账号、密码将被加密保存在我们的服务器上，只有您自己才能使用，建议您妥善保管好您的密码信息，谨防您的账号被他人盗用。您如果不选择注册并登录“云羲AI账号”，不影响您正常使用云羲AI的创建与编辑功能。\n\n(2)使用的第三方SDK\n第三方登录功能通过MobTech ShareSDK实现，将由其直接收集、处理您的终端用户信息并读取第三方登录权限，以实现第三方登录功能。\n\n一键登录功能分别通过移动、联通、电信号码认证SDK实现，将由其直接收集、处理您的设备参数及系统信息，用于登录产品时校验用户身份，读取一键登录权限以实现功能。\n\n图形验证功能通过极验SDK实现，将由其直接收集、处理您的设备参数及系统应用信息、传感器信息，用于登录时通过图形验证身份，以规避账号登录的安全风险。\n\n对于我们在您使用我们及我们关联公司为您提供的产品与/或服务时收集到的信息，我们会通过云羲AI账号系统将它们进行关联，以便为您提供更加便捷的服务。您可以使用该账号来访问/使用/购买我们及我们关联公司为您提供的各项应用产品、服务、网站和其他软硬一体设备。具体地，您可以通过点击并阅读我们的《云羲AI账号隐私政策》以了解云羲AI账号处理您个人信息的详情。\n\n1.3、录音\n(1)必要信息、非必要信息范围\n在您使用录音功能服务时，我们将收集您的语音信息与/或您提供的其他录音内容。此类信息属于录音功能服务的必要信息。请您知悉，在未联网的环境下，您自行录入的录音信息仅会存储在设备端，我们不会收集并上传云端服务器存储。\n\n(2)调用的权限范围\n在您使用录音功能服务时，我们需要调用您的麦克风权限以获取您的语音信息，此为该功能服务所必需的系统权限，若您拒绝，您将无法使用录音功能。\n\n在您使用录音存储功能服务时，我们需要调用您的存储权限以存储您的语音信息，此为该功能服务所必需的系统权限，若您拒绝，您将无法使用录音存储功能。\n\n1.4、语音转文字\n(1)必要信息、非必要信息范围\n在您使用语音转文字功能服务时，我们将收集您的语音信息与/或您提供的其他录音内容以在云端服务器进行语音转写。同时，我们会收集转写后的文本信息，判断您的需求并做出实时处理反馈给您，以方便您了解进行了哪些语音交互、便于为您提供记录查看和效果分析服务。此类信息属于语音转文字功能的必要信息，如您不能提供，您将无法使用语音转文字功能。\n\n您在上传录音音频并提交转文字订单的过程中，我们会收集您的订单相关信息(包括录音文件、订单号、订单来源、用户ID、订单价格、实际支付价格、支付渠道、支付方式、创建订单时间、订单支付时间、充值卡类型)，用于向您展示及便于您对订单进行管理。此类信息为您提交转文字订单并实现订单管理所必要的信息，如您不提供，您将无法提交转文字订单和支付服务。\n\n(2)调用的权限范围\n在您使用语音转文字功能服务时，我们需要调用您的麦克风权限以获取您的语音信息，此为该功能服务所必需的系统权限，若您拒绝，您将无法使用语音转文字功能。同时，我们需要调用您的存储权限以存储您的语音信息和文本信息，此为该功能服务所必需的系统权限，若您拒绝，您将无法使用语音转文字功能。\n\n(3)使用的第三方SDK\n订单支付功能通过微信支付SDK实现，将由其直接收集、处理您的设备信息并读取支付权限，以实现订单支付功能。\n\n1.5、创建与编辑文档(注册登录状态下)\n(1)必要信息、非必要信息范围\n在您使用创建文档服务时，我们将收集您编辑后的文本、图片、语音信息与/或您提供的其他录音内容信息，同时需获取您的网络状态，在您允许我们开启存储与网络权限后，我们可以获取到您的文档信息，这是为了方便您随时导出、存储、分享您的文档。此类信息属于云端存储、编辑与管理文档所必需的信息，如您拒绝提供，我们将无法为您提供云端存储、编辑、管理、分享、下载等服务，但不影响您使用本软件的其他功能。\n\n(2)调用的权限范围\n在您创建文档时，我们需要调用您的存储权限以存储您的文本信息，此为该功能服务所必需的系统权限，若您拒绝，您的作品内容将不会存储至本地端。\n\n在您使用相机拍照插入图片的服务时，我们需要调用您的相机权限，此为该功能服务所必需的系统权限，若您拒绝，您将无法使用相机功能。\n\n在您通过相册插入图片功能时，我们需要调用您的相册权限，此为该功能服务所必需的系统权限，若您拒绝，您将无法使用相册功能。\n\n在您使用速记文档悬浮窗服务时，我们需要调用您的悬浮窗权限，此为该功能服务所必需的系统权限，若您拒绝，您将无法使用悬浮窗功能。\n\n1.6、消息通知:\n(1)必要信息、非必要信息范围\n当您使用消息推送功能服务时，我们会将任务进程信息等与云羲AI App运行直接相关的系统消息发送到您的设备桌面，在使用时系统将自动获取。请您知悉，我们会坚持通知频次最小化的原则限制，仅会在您使用到具体功能或其他合理场景下向您发送通知。您随时可以依据本政策第七章的“限制自动化决策和关闭消息通知”小节中所示的方式关闭消息通知。\n\n(2)调用的权限范围\n在您使用消息推送功能服务时，第三方SDK将调用您的系统通知权限。\n\n(3)使用的第三方SDK\n在您使用消息推送功能服务时，友盟SDK需要收集您的设备信息、联网状态、运行进程信息，以实现设备的消息推送功能。\n\n1.7、剪切板:\n(1)必要信息、非必要信息范围\n当您使用剪贴板功能服务的复制粘贴功能时，我们会收集您剪贴板内的字符串与/或文本信息，以便我们为您提供更方便的文本内容粘贴和选取服务。在您仅使用剪贴板的内容粘贴上屏功能时，剪贴板内容不会上传到云端。此类信息属于该功能服务的必要信息，如您拒绝提供，您将无法使用该功能服务。\n\n1.8、分享:\n(1)必要信息、非必要信息范围\n当您使用分享功能服务时，您可以选择分享您的录音信息与/或语音转文字的文本信息至App外部。分享至微信好友依赖于第三方SDK实现，此类第三方SDK将收集您的设备状态信息、联网状态、运行进度信息和身份信息。\n\n(2)使用的第三方SDK\n\n分享功能使用MobTechSDK/WeChat SDK实现,该类SDK会收集您的设备信息和位置信息。\n\n为便于您进一步明晰本软件的权限调用涉及您的个人信息,我们将调用情况总结如下表:\n\n系统权限 对应业务功能 调用权限目的 请求权限时机\n\n无线数据 用户注册登录、同步上传文档、上传录音、上传图片、上传附件使用网络与服务器进行通信首次使用应用程序时弹窗询问\n\n存储读取及修改 用户插入图片、保存录音、保存附件、导出文档、外部录音转写、导出录音读取、修改并保存存储卡中的文档应用数据,读取、修改并保存文档编辑相关的数据首次使用插入图片/保存录音/保存附件/导出文档/外部录音转写/导出录音功能时弹窗询问\n\n位置信息 第三方分享校验地理位置信息 实现分享功能的来源追溯 调用分享功能时\n\n麦克风 录音 用户创建文档、编辑保存文档时添加音频信息 首次创建文档时弹框询问\n\n摄像头权限拍照、文字识别、扫码登录、创建文档、编辑文档 使用摄像头进行拍照、文字识别、扫码登录,使用本地图片创建文档首次使用摄像头时弹框询问\n\n相册权限 创建文档,编辑文档或更换头像等功能 选取相册照片 首次使用相册功能时弹框询问\n\n消息通知 在您同意并开启了消息通知功能,希望收到包括产品更新提醒和运营类消息在内的消息接收产品更新及运营类消息 应用启动时\n\n剪切板 用户唤起剪切板复制选取文字 获取剪贴板内容,提供更方便的文本内容粘贴和选取 系统默认授予访问权限\n\n请您注意,您开启任一权限即代表您授权我们可以收集和使用相关个人信息来为您提供对应服务,您一旦关闭任一权限即代表您取消了授权,我们将不再基于对应权限继续收集和使用相关个人信息,也无法为您提供该权限所对应的服务。但是,您关闭权限的决定不会\n影响此前基于您的授权所进行的信息收集及使用。\n\n21.向您提供产品与/或服务过程中我们主动收集的个人信息\n在符合法律法规的前提下，为了保障您的账号安全和更好地为您提供优质的服务，我们会收集和使用您在使用云羲AI产品与/或服务过程中产生的如下信息，相关场景如下:\n\n2.1保障运行安全与问题排查\n当您使用云羲AI产品与/或服务时，我们可能会根据您在软件安装及使用中，包括静默状态下、后台运行及运行中进程的具体权限，接收并记录您的相关设备信息，以进行安装冲突检测、问题排查与定位、保障您的账号与使用安全，相关必要信息包括手机屏幕信息、云羲AI App安装信息、匿名设备标识符OAID、唯一设备识别码(Android ID/IDFA/OPENUDID/GUID)、终端用户信息(SDK版本、设备固件信息、系统信息、应用包名及版本、应用前后置信息、运营商信息、iOS广告标识符(IDFA)、系统运营信息、网络状态信息、MAC地址、国际移动设备识别码(IMEI)、匿名设备标识符(OAID)、国际移动用户识别码(IMSI)、应用列表信息(应用安装列表)、传感器信息、基站信息、社交平台OpenID、地理位置、电池使用情况、WIFI状态信息)。此为进行问题排查与安全维护的必要信息，如您拒绝我们收集上述信息，我们将无法为本软件进行安全监测，可能会影响您的账号与软件使用安全和相关问题的及时排查。\n\n请您知悉，上述设备信息中终端用户信息SDK版本、设备固件信息、系统信息、应用包名及版本、应用前后置信息、运营商信息、iOS广告标识符(IDFA)、系统运营信息、网络状态信息、MAC地址、国际移动设备识别码(IMEI)、匿名设备标识符(OAID)、国际移动用户识别码(IMSI)、应用列表信息、基站信息、社交平台OpenID、地理位置、电池使用情况、WIFI状态信息。是由第三方SDK直接收集。具体地，您可以通过点击阅读《云羲AI第三方共享与SDK清单》以了解第三方SDK收集您设备信息的详情。\n\n2.2数据统计与产品优化\n当您使用云羲AI产品与/或服务时，我们会自动收集您在使用云羲AI产品与/或服务时的详细情况并作为网络日志信息进行保存，相关必要信息包括云羲AI App软件版本号、输入框类型、输入的文本类型、搜索查询内容、网络状态、运营商、使用的语言、访问日期和时间、设备崩溃、系统活动、浏览记录、下载记录和点击记录，以便我们统计云羲AI产品与/或服务的使用情况，进行问题排查，保障服务稳定和网络安全，并通过数据统计进行运营分析、改进和优化产品交互体验。此为进行数据统计与产品化的必要信息，如您拒绝我们收集上述信息，我们将无法为本软件进行运营统计与分析，可能会影响您的使用体验。\n\n2.3搜索记录展示\n当您使用本软件内的搜索服务时，我们不会收集您的搜索记录。搜索的关键词信息通常无法单独识别您的个人身份，不属于您的个人信息，不在本政策的限制范围内。但当您的搜索关键词信息与您的其他信息有联结并可识别您的个人身份时，在结合使用期间，我们会将您的搜索关键词信息作为您的个人信息按照本政策对其进行处理与保护。\n\n22.个人信息处理说明\n(1)根据适用的法律法规，我们可能会对您的个人信息进行技术处理，使得根据该信息无法精确识别到用户个人，并对技术处理后的信息进行匿名化或去标识化的学术研究或统计分析(包括使用匿名化或去标识化后的语音信息进行模型算法的训练)，以更好地提升产品功能和服务能力。\n\n(2)根据相关法律法规规定，以下情形中处理您的个人信息无需征得您的同意:\n1)为订立、履行个人作为一方当事人的合同所必需，或者按照依法制定的劳动规章制度和依法签订的集体合同实施人力资源管理所必需；\n2)为履行法定职责或者法定义务所必需；\n3)为应对突发公共卫生事件，或者紧急情况下为保护自然人的生命健康和财产安全所必需；\n4)为公共利益实施新闻报道、舆论监督等行为，在合理的范围内处理个人信息；\n5)依照本法规定在合理的范围内处理个人自行公开或者其他已经合法公开的个人信息；\n6)法律、行政法规规定的其他情形。\n\n(3)您可以通过点击查阅《云羲AI个人信息收集清单》以快速了解我们收集您个人信息的基本情况，包括信息种类、使用目的、使用场景等。\n\n 三、我们如何使用Cookie技术和同类技术\n23.Cookie技术的使用\n我们会通过cookies收集和使用您的信息，并将该等信息储存为日志信息。我们使用自己的cookies，目的是为您提供更优质的用户体验和服务，并用于以下用途:\n(1)记住您的身份。例如:cookies有助于我们辨认您作为我们的注册用户的身份，或保存您向我们提供的有关您的喜好或其他信息；\n(2)分析您使用我们服务的情况。例如，我们可利用cookies来了解您使用我们的服务进行什么活动，或哪些网页或服务最受您的欢迎；\n\n我们为上述目的使用cookies的同时，可能将通过cookies收集的非个人身份信息，经统计加工后提供给广告商或其他合作伙伴，用于分析用户如何使用我们的服务，并用于广告服务。\n\n24. Cookie的同类技术\n我们的产品和服务不会使用Cookie同类技术收集和使用您的信息。\n\n请您知晓，我们的产品和服务上可能会有广告商或其他第三方服务提供商放置的cookies及同类技术。这些cookies及同类技术可能会收集与您相关的非个人身份信息，以用于分析用户如何使用该等服务、向您发送您可能感兴趣的广告，或用于评估广告服务的效果。这些第三方cookies及同类技术收集和使用该等信息，不受本政策的约束，而是受相关使用者的隐私政策约束，我们不对第三方的cookies及同类技术承担责任。\n\n您可以通过浏览器设置拒绝或管理cookies及同类技术。具体地，您可以依据本政策第7条所述方式进行设置。但请注意，如果停用cookies或同类技术，您有可能无法享受最佳的服务体验，某些服务也可能无法正常使用。\n\n四、我们如何委托处理、共享、转让、公开披露您的个人信息\n1.委托处理\n为了向您提供更完善、更优质的产品和服务，我们可能会委托第三方(包括公司、组织和个人)处理您的某些个人信息。对我们委托处理您个人信息的第三方，我们会与其签署严格的数据处理协议，明确约定委托处理的目的、期限、处理方式、个人信息的种类、保护措施以及双方的权利和义务等，并对第三方的个人信息处理活动进行监督，要求第三方仅按照我们的要求、本政策的规定以及其他任何相关的保密和安全措施来处理个人信息，不得超出约定的处理目的、处理方式等处理个人信息。如果您拒绝我们的第三方在提供服务时收集为提供服务所必需的个人信息，将可能导致您在使用云羲AI产品与/或服务的过程中无法享受该第三方提供的服务。\n\n2.共享\n我们不会与本产品服务提供者以外的公司、组织和个人共享您的个人信息，但以下情况除外:\n(1)在获取明确同意的情况下共享:获得您的明确同意后，我们会与其他方共享您的个人信息。\n(2)在法定情形下的共享:我们可能会根据法律法规规定、诉讼争议解决需要，或按行政、司法机关依法提出的要求，对外共享您的个人信息。\n(3)与关联公司间共享:为了与我们的其他产品或服务所关联，为您提供更好的服务，或保护及关联公司或其他用户或公众的人身财产安全免遭侵害，您的信息可能会在云羲AI的关联公司内共享。我们仅会出于特定、明确而合法的且在本政策所声明的目的范围内，并且只会共享提供服务所必要的信息。例如:在注册云羲AI账号时为了避免重复注册，我们需要对拟注册的账号进行全球唯一性校验；但是对于与关联公司共享的信息，我们会要求关联公司对您的信息采取不低于本政策声明的保护措施，并且严格遵守相关法律法规与监管要求。关联公司如要改变个人信息的处理目的，将需要再次征求您的授权同意。\n\n(4)与授权合作伙伴共享仅为实现本政策中声明的目的，我们的某些服务将由我们和授权合作伙伴共同提供。我们可能会与合作伙伴共享您的某些个人信息，以提供更好的客户服务和用户体验。我们仅会出于合法、正当、必要、特定、明确的目的共享您的个人信息，并且只会共享提供服务所必要的个人信息。我们的合作伙伴无权将共享的个人信息用于任何其他用途。\n\n具体地，您可以通过点击阅读《云羲AI第三方共享与SDK清单》以了解我们共享您个人信息的详情。\n\n对我们与之共享个人信息的公司、组织和个人，我们会与其签署严格的保密协定，要求他们按照我们的说明、本政策以及其他任何相关的保密和安全措施来处理个人信息，不得超出约定的处理目的、处理方式等处理个人信息，并且要求他们的处理行为不得违反中华人民共和国个人信息保护和数据安全相关的法律、法规、国家标准和其他规范性文件。原则上，我们与之共享个人信息的公司、组织和个人无权将我们共享的个人信息用于本政策之外的任何其他用途。\n\n(5)第三方SDK云羲AI中的部分功能由我们合作的第三方机构(以下称“SDK技术服务提供方”)以SDK插件的形式提供，SDK技术服务提供方会基于向您提供功能或服务之必须获取相应权限及信息。我们对本软件中集成的SDK均进行了安全监测，确保这些SDK仅使用了实现其功能或服务的基本权限。当您点击同意本政策后，您同时授权并同意SDK技术服务提供方按照以下表格获取并处理您的权限及信息。具体地，您可以通过点击阅读《云羲AI第三方共享与SDK清单》以了解我们共享您个人信息的详情。\n\n25.转让\n\n我们不会将您的个人信息转让给任何第三方(包括公司、组织和个人)，但以下情况除外:\n(1)在获取明确同意的情况下转让；\n(2)根据适用的法律法规、法律程序的要求、强制性的行政或司法要求所必需的情况下进行转让；\n(3)在本产品服务提供者发生合并、收购或破产清算情形，或其他涉及合并、收购或破产清算情形时，如涉及个人信息转让，我们会要求新的持有您个人信息的公司、组织继续受本政策的约束，否则我们将要求该公司、组织和个人重新向您征求授权同意。\n\n26.公开披露\n我们仅会在以下情况下，公开披露您的个人信息:\n(1)获得您单独同意或基于您的主动选择，我们可能会公开披露您的个人信息；\n(2)在法律、法律程序、诉讼或政府主管部门强制性要求的情况下，我们可能会公开披露您的个人信息。\n(3)如果我们确定您出现违反法律法规或严重违反本产品相关协议规则的情况，或为保护本产品及其关联公司用户或公众的人身财产安全免遭侵害，我们可能依据法律法规或本产品相关协议规则披露关于您的个人信息，包括相关违规行为以及本产品已对您采取的措施。\n\n27.委托处理、共享、转让、公开披露个人信息时事先征得授权同意的例外\n以下情形中，委托处理、共享、转让、公开披露您的个人信息无需事先征得您的授权同意。\n(1)与我们履行法律法规规定的义务相关的；\n(2)与国家安全、国防安全直接相关的；\n(3)与公共安全、公共卫生、重大公共利益直接相关的；\n(4)与刑事侦查、起诉、审判和判决执行等直接相关的；\n(5)出于维护您或其他个人生命、财产等重大合法权益但又很难得到本人同意的；\n(6)您自行向社会公众公开的个人信息；\n(7)从合法公开披露的信息中收集个人信息的，如合法的新闻报道、政府信息公开等渠道。\n\n请您知悉:根据法律规定，共享、转让经去标识化处理的个人信息，且确保数据接收方无法复原并重新识别个人信息主体的，不属于个人信息的对外共享、转让及公开披露行为，对此类数据的保存及处理将无需另行向您通知并征得您的同意。\n\n五、我们如何保护您的个人信息\n\n28.我们非常重视用户的隐私和个人信息保护，也会采取合理的措施保护用户的个人信息。除法律法规规定或本政策另有约定的情形外，运用各种安全技术和程序建立完善的管理制度来保护您的个人信息，以免遭受未经授权的访问、使用或披露。未经用户许可我们不会向第三方公开、透露用户个人信息，我们会对相关信息采用专业加密存储与传输方式，保障用户个人信息的安全。\n\n29.您理解并同意，在不透露单个用户隐私资料的前提下，有权对整个用户数据库进行技术分析，只有对进行分析、整理后达到匿名化后的用户数据方才进行商业上的利用。\n\n30.数据安全措施\n(1)我们已采用符合业界标准的安全防护措施，包括建立合理的制度规范、安全技术来防止您的个人信息遭到未经授权的访问使用、修改，避免数据的损坏或丢失。例如，我们的网络服务采取了传输层安全协议等加密技术，通过https等方式提供浏览服务，确保用户数据在传输过程中的安全；我们采取加密技术(TLS、SSL)、匿名化处理和保护机制对用户个人信息进行加密保存，并通过隔离技术进行隔离；我们通过建立数据分类分级制度、数据安全管理规范、数据安全开发规范来管理规范个人信息的存储和使用；我们通过信息接触者保密协议等方式，仅允许有必要知晓这些信息的我们及我们关联方的员工、合作伙伴访问个人信息，并为此设置了严格的访问权限控制和监控机制，同时要求接触您个人信息的所有人员履行相应的保密义务。如果未能履行这些义务，会被追究法律责任或被中止与我们的合作关系；我们已举办安全和隐私保护培训课程，加强员工对于保护个人信息重要性的认识。\n\n(2)我们已采取一切合理可行的措施，确保未收集无关的个人信息。我们只会在达成本政策所述目的所需的期限内保留您的个人信息，除非需要延长保留期或受到法律的允许。\n\n(3)互联网并非绝对安全的环境，而且电子邮件、即时通讯及与其他用户的交流方式并未加密，我们强烈建议您不要通过此类方式发送个人信息。请使用复杂密码，协助我们保证您的账号安全。\n\n(4)互联网环境并非100%安全，将尽力确保或担保您发送的任何信息的安全性。如果的物理、技术或管理防护设施遭到破坏，导致信息被非授权访问、公开披露、篡改或毁坏，导致您的合法权益受损，我们将承担相应的法律责任。\n\n(5)在不幸发生个人信息安全事件后，将按照法律法规的要求，及时向您告知:安全事件发生的原因、可能造成的危害、涉及个人信息的种类、已采取或将要采取的处置措施、您可自主防范和降低风险的建议和可采取的措施等。将及时将事件相关情况以邮件、短信、电话、发送通知等方式告知您，难以逐一告知个人信息主体时，我们会采取合理、有效的方式发布公告。同时，还将按照监管部门要求，主动上报个人信息安全事件的处置情况。请您知悉，根据可适用法律法规的规定，如采取措施能够有效避免信息泄露、篡改、丢失造成危害的，可以不向您进行告知。\n\n六、我们如何存储您的个人信息\n本产品与/或服务仅限于中国大陆地区(仅为本政策之目的，不包含香港特别行政区、澳门特别行政区和中国台湾地区)使用。原则上，我们在中华人民共和国境内收集产生的个人信息，存储在中华人民共和国境内，不会进行跨境传输。\n\n31.我们如何存储信息\n(1)存储信息的地点\n遵守法律法规的规定，收集的有关您的信息和资料将保存在中华人民共和国境内大陆地区服务器上。以下情形除外:\n1)法律法规有明确规定；\n2)获得您的明确授权；\n3)您通过互联网进行跨境交易等个人主动行为。\n\n(2)存储信息的期限\n一般而言，我们将在您使用云羲AI期间，为实现本政策所述目的所必需的时间内保留您的个人信息，除非可适用的法律法规或国家规范性文件另有规定。具体参考法规包括:\n(1)《中华人民共和国网络安全法》第三章第二十一条规定:采取监测、记录网络运行状态、网络安全事件的技术措施，并按照规定留存相关的网络日志不少于六个月。\n(2)《中华人民共和国电子商务法》第二章第三十一条规定:商品和服务信息、交易信息保存时间自交易完成之日起不少于三年；法律、行政法规另有规定的，依照其规定。\n\n在超过上述期限，或您主动要求删除您的个人信息或注销您的账号后，我们将根据适用法律法规的要求尽快删除您的个人信息，除非可适用的法律法规或国家规范性文件要求在更长的期间内保留这些信息。但在下列情况下，我们将因需符合法律要求，更改个人信息的存储时间:\n1)为遵守适用的法律法规等有关规定；\n2)为遵守法院判决、裁定或其他法律程序的规定；\n3)为遵守相关政府机关或法定授权组织的要求；\n4)我们有理由确信需要遵守法律法规等有关规定；\n5)为执行相关服务协议或本政策、维护社会公共利益，为保护我们的客户、我们、其他用户或雇员的人身财产安全或其他合法权益所合理必需的用途。\n\n在您终止使用云羲AI后，我们会停止对您的信息的收集和使用，法律法规或监管部门另有规定的除外。如因文档内购买会员、转写时长、商城产品等存在交易订单信息，应用《中华人民共和国电子商务法》第二章第三十一条规定，商品和服务信息、交易信息保存时间自交易完成之日起不少于三年。\n\n当云羲AI的相关服务发生停止运营的情形时，我们将采取包括推送通知和公告形式通知您，并在合理的期限内删除服务器中留存的您的个人信息。\n\n七、您如何实现管理您个人信息的权利\n1.按照中国相关的法律、法规、标准，您在个人信息处理活动中享有若干权利，具体包括:\n2. 您对个人信息处理享有知情权、决定权，有权限制或者拒绝他人对您个人信息进行处理，法律、行政法规另有规定的除外；\n3. 您有权向个人信息处理者查阅、复制您的个人信息，法律另有规定情形的除外；\n4.您有权请求将您的个人信息转移至您指定的个人信息处理者；\n5.您发现您的个人信息不准确或不完整的，有权请求个人信息处理者更正、补充；\n6. 您有权请求删除您的个人信息；\n7. 您有权要求个人信息处理者对其个人信息处理规则进行解释说明。\n\n8.我们保障您对自己的个人信息行使前述权利，并为您提供相关操作路径，具体，您可以参考以下步骤进行相关操作:\n\n(1)访问您账户信息\n您可以通过以下步骤访问性别、生日、所在地、手机号、职业、地区、从事行业、公司等基本信息:\n1. 进入云羲AI App，点击“我的”；\n2.点击已登录的账号头像或账号设置；\n3. 查看所需信息。\n\n(2)更正您的个人信息\n您可以通过以下步骤更改性别、生日、所在地、手机号、职业、地区等基本信息:\n1.进入云羲AI App，点击“我的”；\n2.点击已登录的账号头像或账号设置；\n3.更改所需信息。\n\n(3)删除您的个人信息\n您可以通过以下步骤删除本地已经保存的文档:\n1.进入云羲AI App，点击切换到“我的空间”分类；\n2.点击单个文档或文件夹的更多，删除相关数据。\n\n(4)获取您的个人信息副本\n您有权获取您的个人信息副本，您可以通过根据本政策第十一条所述的方式联系我们的客服，我们将在15个工作日内对您的请求进行处理。\n\n(5)转移您的个人信息\n您有权请求将您的个人信息转移至您指定的个人信息处理者，符合国家网信部门规定条件的，我们会为您提供转移的途径。您可以通过根据本政策第十一条所述的方式联系我们的客服，我们将在15个工作日内对您的请求进行处理。\n\n(6)改变您授权同意的范围或撤回授权\n您可以通过在本软件中更改隐私设置的方式撤回您的授权。\n\n如要开启或关闭权限授予，请按照以下步骤操作:\n1.打开手机设置\n2.在应用列表内找到应用\n3. 点击进入，查看或修改权限设置\n\n请您理解，当您执行上述操作后，我们将无法继续为您提供撤回同意或授权所对应的服务，但不会影响此前基于您的授权而开展的个人信息处理。\n\n(7)注销账号\n您有权注销您的云羲AI账户，您可以根据本政策第十条所述的方式联系我们的客服协助您注销账号。我们收到您的请求后需要您提供账号(手机号码)以及短信验证码，以核对身份，核验成功后我们将在15个工作日内为您完成注销。为了保障安全，我们可能需要您提供相应方式证明您的身份和请求的正当性。您注销成功后，我们将根据法律法规的要求尽快删除您的个人信息或作匿名化处理。\n\n您也可以按照以下步骤自行注销:\n1.进入云羲AI APP\n2. 点击“我的—账号与安全”\n3.点击“注销账号”\n4.确认相关信息，并输入注销后的短信通知手机号\n5.点击“申请注销”\n\n提请您特别注意的是，为保障客服服务和线上/线下活动的安全和责任溯源，根据您参与的活动(包括但不限于主题活动、积分换礼活动)规定的时间要求(如某活动半年内同一用户不可重复参与)，我们会在半年或您参与的相关活动另行规定的时间范围内继续保留您在客服服务和参与活动中提供的个人信息。在达到前述时限后，我们将对这些信息进行删除或匿名化处理。\n\n(9)限制和关闭消息推送\n我们的产品与/或服务本身不涉及基于自动化决策(智能推荐算法)的消息通知。但我们的产品和服务上可能会有第三方广告商或其他服务提供商放置的Cookie或提供的消息推送，您有权进行关闭。具体地，您可以参考以下步骤进行相关操作:\n\n关闭推送功能:\n1.打开云羲AI APP\n2.进入“我的”页面，点击“账户与安全”\n3. 点击“消息推送”控制功能关闭\n\n我们将采取适当的技术手段，保证您对于自己的个人资料可以进行查询、补充、更正或删除，或通过云羲AI产品与/或服务发布的反馈或投诉渠道申请我们对相关信息进行补充、更正或删除；我们收到您的申请后将按流程予以处理，为保障安全，按照流程，我们可能会先要求您验证自己的身份，我们需要您提供账号(手机号码)以及短信验证码，待核验成功后再处理您的请求。我们将在15个工作日内作出答复，对于您合理的请求，我们原则上不收取费用，但对多次重复、超出合理限度的请求，我们将视情收取一定成本费用。对于那些无端重复、需要过多技术手段(例如，需要开发新系统或从根本上改变现行惯例)、给他人合法权益带来风险或者非常不切实际(例如，涉及备份磁带上存放的信息)的请求，我们可能会予以拒绝。\n\n如果您无法访问、更正或删除您的个人信息，或您需要访问、更正或删除您在使用云羲AI时所产生的其他个人信息，或您认为我们存在任何违反法律法规或与您关于个人信息的收集或使用的约定，您可通过我们对外公布的相关产品或服务的官方反馈渠道与我们联系。\n\n请您知悉:在以下情形中，我们将无法响应您的请求:\n(1)与我们履行法律法规规定的义务相关的；\n(2)与国家安全、国防安全直接相关的；\n(3)与公共安全、公共卫生、重大公共利益直接相关的；\n(4)与犯罪侦查、起诉、审判和执行判决等直接相关的；\n(5)我们有充分证据表明您存在主观恶意或滥用权利的；\n(6)出于您或其他个人的生命、财产等重大合法权益但又很难得到本人同意的；\n(7)响应您的请求将导致您或其他个人、组织的合法权益受到严重损害的；\n(8)涉及商业秘密的。\n\n## 八、我们如何保护未成年人的个人信息\n1.我们非常重视对未成年人个人信息保护，我们将根据国家相关法律法规的规定保护未成年人的个人信息。\n\n2.我们将不满18周岁的任何人均视为未成年人。根据相关法律法规的规定，若您是年满14周岁的未成年人，我们在收集您的个人信息之前，会征得您或您的监护人的同意，并且当您、父母或者其他监护人要求我们更正、删除未成年人个人信息的，我们将及时采取措施予以更正、删除，但法律、行政法规另有规定的除外。\n\n3.若您是不满14周岁的未成年人(下称儿童)，我们在收集您的个人信息之前，会征得您的父母或其他监护人的同意。\n\n4.我们在处理儿童个人信息时，将采取以下措施予以保障:对于收集到的儿童个人信息，我们除遵守本政策关于用户个人信息的约定外，还会秉持正当必要、知情同意、目的明确、安全保障、依法利用的原则，严格遵循《儿童个人信息网络保护规定》等法律法规的要求进行存储、使用、披露，且不会超过实现收集、使用目的所必需的期限，到期后我们会对儿童个人信息进行删除。具体地，请通过阅读《儿童隐私保护政策》以了解详情。\n\n5.若您是未成年人的父母或监护人，如您对本政策及《儿童隐私保护政策》中所述相关事宜有任何疑问、意见、建议或投诉、举报需求，请通过第十一章所述方式与我们进行反馈。\n\n九、您的个人信息如何在全球范围转移\n原则上，我们在中华人民共和国境内收集产生的个人信息，会存储在中华人民共和国境内，不会进行跨境传输。如因业务等需要，确需向境外提供您的个人信息的，我们会向您告知境外接收方的名称或者姓名、联系方式、处理目的、处理方式、个人信息的种类以及您向境外接收方行使本法规定权利的方式和程序等事项，并在获得您的单独同意和法律法规规定的跨境提供应具备的条件后，才会将您的个人信息转移到您使用产品与/或服务所在国家/地区的境外管辖区，或者使您的个人信息受到来自这些管辖区的访问。\n\n请您知悉，此类管辖区可能设有不同的个人信息保护相关法律法规，我们会遵守管辖区内相关法律法规的要求确保您的个人信息得到充分保护。如此类管辖区未设立个人信息保护相关的法律法规，我们会尽力保障您的个人信息得到在中华人民共和国境内足够同等的保护。\n\n十、我们如何更新本政策\n4.为给您提供更好的服务，云羲AI产品与/或服务将不时更新与变化，我们会适时对本政策进行修订，这些修订构成本政策的一部分。但是未经您明确同意，我们不会削减您按照本政策所应享有的权利。\n\n5.本政策更新后，我们会在云羲AI发出更新版本，通过应用市场新版本特性公告或弹窗等方式再次提醒您阅读更新后的隐私政策，以便您及时了解本政策的最新版本。如果您不同意本政策，或对本政策修改、更新的内容有异议，您可以选择停止使用云羲AI产品与/或服务或者注销云羲AI账号。但请您知悉，您账号注销之前、停止使用本服务之前的行为和活动仍受本政策的约束。\n\n6.对于重大变更，我们还会提供更为显著的通知(我们会通过包括但不限于邮件、短信或在浏览页面做特别提示等方式，说明本政策的具体变更内容)。\n\n本政策所指的重大变更包括但不限于:\n(1)我们的服务模式发生重大变化。如处理个人信息的目的、处理的个人信息的类型、个人信息的使用方式等；\n(2)我们在所有权结构、组织架构等方面发生重大变化。如业务调整、破产并购等引起的所有变更等；\n(3)个人信息共享、转让或公开披露的主要对象发生变化；\n(4)您参与个人信息处理方面的权利及其行使方式发生重大变化；\n(5)我们负责处理个人信息安全的责任部门、联络方式及投诉渠道发生变化时；\n(6)个人信息安全影响评估报告表明存在高风险时；\n(7)伴随政策或法律发布实施，为响应国家政策或者法律规范，做出变更。\n\n7.我们鼓励您在使用我们产品的过程中查阅本政策。具体地，您可以通过“我的—关于我们—隐私政策”中查看本政策。\n\n十一、其他\n与本政策相关的任何纠纷，双方应经友好协商解决；若不能协商解决，您在此同意向河南省郑州市新郑市人民法院提起诉讼。\n\n如果有管辖权的任何法院裁定或判决本政策的任何条款无效，则该条款将从本政策中移除，但该条款的无效不影响本政策其余条款的效力。本政策的其余条款将继续执行。\n\n生效时间:2026-05-08 14:01:17','2026-05-27 13:13:12'),('TERMS','服务协议','亲爱的用户,欢迎来到云羲AI!\n在使用本服务前,请您务必仔细阅读并理解本《云羲AI用户协议》(以下简称“本协议”)。\n请您知悉,无论您是否已实际阅读本协议,当您通过网络页面点击确认同意本协议或实际使用云羲AI(以下称“本服务”)时,均表示您与工作室(以下称“我们”或“工作室”)已就本协议达成一致,本协议具有合同效力。如果您不同意本协议的任一内容,或者无法准确理解我方对本协议条款的解释,请点击不同意或停止使用本服务。否则,即表示您已接受本协议所述的所有条款及其适用条件,同意受本协议约束。\n\n特别提示:本服务提供的所有内容均由人工智能模型答复,可能出现错误或遗漏,本服务对其答复内容的准确性、完整性和功能性不作任何保证,并且其输出的内容均不代表本服务提供者的态度或观点。特别提示,您在使用本服务创作医疗、法律等相关专业问题时,\n本服务仅提供参考,不代表医疗诊断或法律服务等专业意见。若您需要创作医疗诊断、法律服务等专业内容,请咨询医生和相关法律专业人士。总之,本服务提供的内容,应仅供您参考,不构成任何建议或承诺,我们不承担您因使用本服务给您或任何第三方产生的任何损害或责任。\n\n第一条 账号注册与管理\n1.1本平台可以为您提供以下服务:\n(1)选题生成能力:可以根据创作偏好、创作指令,生成多元选题方向,并可选择结合社会热点与营销日历;\n(2)要点提炼能力:可以对热点话题进行简明清晰的要点提炼,快速梳理热点事件的来龙去脉;\n(3)文字创作能力:可以根据主题描述生成文案;此外,还具备改写、续写、扩写、简写的能力;\n(4)图片创作能力:可以根据选中文案生成插图;\n(5)排版能力:提供多种排版模板,可以对文案进行智能排版;\n(6)智能审查能力:可以对文本进行纠错校对以及风险审查,识别各类场景中的风险文本内容,保障内容清晰、连贯,符合各类平台的审查规则;\n(7)一键分发能力:可以支持微信公众号和今日头条两个平台的同步发布,此外,可以根据平台自动生成标题、摘要等;\n(8)数据分析与反馈收集能力:可以对发布内容及用户行为数据进行辅助分析,包括点赞量、阅读量等。\n\n1.2本服务主要面向成年人,因此,在您开始注册程序或以其他被允许的形式实际使用本服务时,您应当具备完全民事行为能力。如果您未满18周岁,或者不具备完全民事行为能力,请在监护人陪同下阅读本协议,并在征得监护人的同意后使用本服务。\n\n1.3您在使用本服务前,应根据页面提示注册账号,并按要求填写真实、准确、合法、有效的相关信息,并确认同意本协议。若你提交的材料或提供的信息不准确、不真实、不规范或公司有理由怀疑为错误、不实、不合法的资料,则我们有权拒绝为您提供相关功能,您可能无法使用本软件及相关服务或在使用过程中部分功能受到限制。您的账号是您登录及使用本服务的凭证,该账号不可转让、不可赠与、不可继承。\n\n1.4在您注册和使用账号时,您须承诺和保证:\n(1)对注册信息的真实性、合法性、有效性承担全部责任,及时更新注册信息,不得冒用他人的名义注册账号或使用本服务;\n(2)妥善保管账号及密码,并对该账号项下的所有行为承担法律责任;\n(3)不得恶意注册账号,包括但不限于频繁注册、批量注册等行为。\n(4)仅限于您本人使用账号,不得以任何形式将账户转让、出借、出租或提供给他人使用。\n\n1.5如我们发现您存在以虚假信息骗取账号注册等违法违规以及违反本协议约定的行为,我们有权不经通知单方采取限期改正、暂停使用、注销账号等措施。\n\n1.6用户发现任何非法使用用户账号的情况,应立即通知我们,我们将给予最大限度地配合和处理。但对于用户因账号或密码泄露造成的各种损失,我们不承担任何责任。\n\n1.7如用户向我们提出注销账户,经我们审核同意,由我们注销该注册用户,用户即解除与我们的合同关系。但用户注销账号后,我们仍有权:\n(1)保留该用户的注册数据及以前的行为记录,但属于个人信息的除外;\n(2)对用户在注销前在使用本服务过程中存在违法行为或违反本协议的行为,行使本协议所约定的权利。\n\n第二条 用户的权利和义务\n2.1您有权依据本协议的约定使用本平台提供的服务,我们亦有权根据技术和业务的发展增加或减少服务内容。\n\n2.2您充分理解并同意,依据本协议,我们授予您一项个人的、可撤销的、不可转让的、非独占和非商业的合法使用本平台及相关服务的权利。未经我们书面同意,您无权复制、传播、转让、出售、出租、出借、许可、转让、提供他人使用或以任何商业化方式使用本服务生成的内容(输出内容)。\n\n2.3在法律允许的范围内,您输入云羲AI的文字、图片、音频、视频等内容(输入内容)的全部权利均仅归您或原作者所有,输入内容均不会因上传、发布等行为发生知识产权等权利的转移。若您输入他人享有知识产权等合法权利的内容,应当取得合法授权,确保不得侵害他人合法权利。\n\n2.4您应遵守所有适用的法律法规,遵守本协议、《云羲AI隐私政策》等相关规则、政策的约定,您不得以任何违法、侵害他人权利等方式使用本服务,包括但不限于:\n(1)对我们已标注的人工智能生成标识进行删除、篡改或隐匿;\n(2)对云羲AI反汇编、反编译、翻译或以其他方式试图发现服务的模型、算法和系统的源代码或底层组件;\n(3)使用任何自动化或程序化方法从本服务中提取数据或输出,包括抓取、收集或提取数据;\n(4)使用本服务的输出来研发与云羲AI相竞争的模型,包括开发或训练任何人工智能或机器学习算法或模型等;\n(5)使用任何技术手段重现或复制本服务或本平台;\n(6)删除、修改、遮掩或以其他任何方式替换提供本服务过程中可能包含的我们相关的商业名称、商标、服务标记、域名或其合作伙伴其他明显的标志,删除本服务平台中包含的任何版权声明、商标声明或其他所有权声明等;\n(7)任何非法侵入、干扰、破坏或限制本平台或本服务正常运行的行为;\n(8)企图规避本平台的安全设置或网络系统,登录未经明确授权的服务器或账号,或采用运行端口扫描等方式窥探其他网络的安全措施;\n(9)利用或针对本软件及相关服务从事诈骗、欺诈、误导或欺骗性活动,包括但不限于假冒或将本服务输出内容表示为人工生成、剽窃或学术不诚实或网络钓鱼;\n(10)其他任何违反法律法规规定或损害工作室、云羲AI的行为。\n\n2.5您在从事与本服务相关的所有行为(包括但不限于访问浏览、利用、转载、宣传介绍)时,必须以善意且谨慎的态度行事;不得利用本服务从事危害国家安全和社会公共利益、扰乱经济秩序和社会秩序、侵犯他人合法权益等法律、行政法规禁止的活动;您不得输入、诱导本服务生成或传播以下违反法律法规、政治相关、侵害他人合法权益的内容:\n(1)反对宪法所确定的基本原则的;\n(2)危害国家安全,泄露国家秘密,颠覆国家政权,破坏国家统一的;\n(3)损害国家荣誉和利益的;\n(4)歪曲、丑化、亵渎、否定英雄烈士事迹和精神,以侮辱、诽谤或者其他方式侵害英雄烈士的姓名、肖像、名誉、荣誉的;\n(5)宣扬恐怖主义、极端主义或者煽动实施恐怖活动、极端主义活动的;\n(6)煽动民族仇恨、民族歧视,破坏民族团结的;\n(7)破坏国家宗教政策,宣扬邪教和封建迷信的;\n(8)散布谣言,扰乱经济秩序和社会秩序的;\n(9)散布淫秽、色情、赌博、暴力、凶杀、恐怖或者教唆犯罪的;\n(10)侮辱或者诽谤他人,侵害他人名誉、隐私、肖像、知识产权、商业秘密和其他合法权益的;\n(11)含有虚假、有害、胁迫、骚扰、侵害、中伤、粗俗、猥亵或其他道德上令人反感的内容;\n(12)中国法律、法规、规章、条例以及任何具有法律效力之规范所限制或禁止的其他内容。\n\n2.6您在使用本服务中由第三方(比如通过插件、链接等)提供的产品或服务时,请您遵守第三方公布的用户协议、使用规则、隐私政策等。\n\n2.7请您知悉,如我们发现您违反本协议的约定或利用本服务从事违法犯罪活动的,我们有权依据自己的合理判断不经通知,采取警示、限制功能、暂停或者终止服务、封禁账号、删除相关内容等处置措施,保存有关记录,并向有关主管部门报告。由此而导致或产生的法律责任或第三方主张的任何索赔、要求或损失,您应当自行承担责任;因此给我们造成任何损失的,您也应当一并赔偿(包括我们维权所支出的诉讼费、公证费、公告费、律师费等费用)。\n\n2.8我们非常重视未成年人的保护,将持续根据法律法规的要求及行业的发展采取合理措施,帮助未成年人合理使用本服务。若您是未成年人,请监护人合理引导和约束未成年人对本服务的使用,帮助未成年人养成良好上网习惯,避免未成年人过度依赖或者沉迷本服务。\n\n第三条 我们的权利和义务\n3.1我们将尽力保障在现有技术上维护本服务的正常运行,并努力提升和改进技术,使用户的使用活动得以顺利进行;我们将本着诚实信用的原则,向用户提供安全、稳定、持续的服务,保障用户正常使用,不随意中断或停止提供该项服务。\n\n3.2我们有权对您的注册申请进行审查,并决定是否接受您成为本服务的用户。我们有权对您违反有关法律法规或本协议规定的行为进行处理,包括但不限于中止服务、限制使用、终止服务、删除信息,对您的违法违规行为采取适当的法律行动,并依据法律法规保存有关信息、向有关部门报告等。\n\n3.3我们将积极采取有效措施履行可适用的所有法律法规所规定的义务,包括但不限于:\n(1)输出内容体现社会主义核心价值观,不得含有颠覆国家政权、制度,煽动分裂国家、破坏国家统一,宣扬恐怖主义、极端主义,宣扬民族仇恨、民族歧视,暴力、淫秽色情信息,虚假信息,以及可能扰乱经济秩序和社会秩序的内容。\n(2)在算法设计、训练数据选择、模型答复和优化提供服务等过程中,采取措施防止出现种族、民族、信仰、国别、地域、性别、年龄、职业等歧视。\n(3)尊重知识产权、商业道德,不利用算法、数据、平台等优势实施不公平竞争。\n(4)采取有效措施防止输出虚假有害信息。\n(5)尊重他人合法权益,防止伤害他人身心健康,损害肖像权、名誉权和个人隐私,侵犯知识产权。禁止非法获取、披露、利用个人信息和隐私、商业秘密。\n\n3.4一经发现上述违法内容的,我们将及时采取停止生成、停止传输、消除等合理处置措施。欢迎您通过投诉与举报渠道向我们反馈!我们将对您的意见高度重视并依法采取处理措施。\n\n3.5依据有关规定,云羲AI将对基于用户输入内容而生成的图片在其右下角添加水印标识“AI生成”。\n\n第四条 知识产权\n4.1与本平台相关的一切著作权、商标权、专利权、商业秘密等知识产权,以及本服务输出的相关所有信息内容(包括但不限于文字、图片、音频、视频、图表、界面设计、版面框架、有关数据或电子文档等)均受法律法规保护,由工作室及其关联方享有完整的知识产权、所有权等合法权利。用户仅有权依照本协议约定合法使用本服务及本服务相关内容的权利。\n\n4.2您理解并且同意,除非有相反证明,您使用本平台服务上传、发布或传输内容即代表了您不可撤销地授予工作室及关联方非排他的、无地域限制的、永久的、免费的许可使用(包括存储、使用、复制、修订、编辑、发布、展示、翻译、分发上述内容或制作派生作品等商业或非商业使用)及可再许可第三方使用的权利,以及可以自身名义对第三方侵权行为取证及提起诉讼的权利。\n\n4.3除非法律另有规定,本服务运行过程中所产生的一切数据由我们享有合法权利,未经我们事先同意,任何人不得为本协议约定之外的目的获取、使用前述数据,亦不得以任何形式将前述数据提供给他人。\n\n4.4未经我们许可,请不要擅自使用本平台相关的包括但不限于“云羲AI”等在内的任何商标、服务标记、商号、域名、网站名称、公司徽标(LOGO)、URL或其他显著品牌特征等,不得将本条款前述标识以单独或结合任何方式展示、使用或申请注册商标、进行域名注册等,也不得实施向他人明示或暗示有权展示、使用或其他有权处理该些标识的行为。\n\n第五条 免责声明\n5.1您对自己使用本服务的一切行为及由此产生的一切结果负责,包括但不限于您所提供的任何服务、发表的任何内容,以及由此产生的任何后果。您应承担因使用本服务及其相关内容而引起的所有风险,包括因对本服务及其内容的真实性、完整性、准确性、及时性等存有的疑虑。本服务提供的内容,仅供您参考,不构成任何建议或承诺,我们不承担您因使用本服务给您或任何第三方产生的任何损害或责任。\n\n5.2本服务是按照现有技术和条件所能达到的现状提供的。我们尽最大努力确保服务的连贯性和安全性,但并不能保证其所提供的服务毫无瑕疵,也无法随时预见和防范法律、技术以及其他风险。不论在何种情况下,本服务均不对由于网络连接故障,电力故障,罢工,劳动争议,暴乱,起义,骚乱,火灾,洪水,风暴,爆炸,不可抗力,战争,政府行为,国际、国内法院的命令,黑客攻击,互联网病毒,网络运营商技术调整,政府临时管制或任何其他不能合理控制的原因而造成的本服务不能访问、服务中断、信息及数据的泄露、延误、停滞或错误,不能提供或延迟提供服务而承担责任。\n\n5.3当本服务提供的内容包含来自插件、第三方网站等内容时,我们并不对这些内容的有效性负责,且不保证从这些途径获取的任何内容、产品、服务或其他材料的真实性、合法性、安全性。您应慎重辨别这些内容的合法性、准确性、真实性、适用性、完整性和安全性,并采取谨慎的预防措施。如您不确定这些内容是否合法、准确、真实、实用、完整和安全,建议您先咨询专业人士。在法律允许的范围内,我们不承担您使用任何第三方信息或链接所引致的任何人身和财产损失(包括但不限于因下载而感染电脑病毒、名誉或商誉诽谤、版权或知识产权等权利的损失)。\n\n第六条 个人信息保护\n我们尊重并保护您及所有使用本服务用户的个人隐私、商业秘密。在此提醒您:请您确认使用本服务时输入的内容将不包含您或他人的个人信息、商业秘密等敏感内容。我们理解您输入的文本对话信息、提交的信息反馈中可能包含他人的个人信息,如包含,请您务必取得他人的合法授权,避免造成他人个人信息的不当泄露。关于我们如何收集、保护和使用个人信息的具体规则,请您仔细阅读《云羲AI隐私政策》。\n\n第七条 意见反馈(投诉与举报)\n7.1本服务所涉及的数据来自法律法规允许的范围,包括但不限于公开互联网等信息积累,并已经过不断地自动及人工敏感数据过滤,但仍不排除其中部分信息具有瑕疵、不合理或引人不适的问题存在。\n\n7.2我们尊重知识产权及其他权利人的合法权益,积极采取有效措施保护他人的知识产权权等合法权益。如知识产权等权利人认为本平台侵犯其合法权益的,可以通过点击右上角“帮助” -- “意见反馈”按钮进行举报,向我们进行如实反馈,并提供相应的证明材料。我们将对您的意见高度重视并依法采取处理措施。\n\n第八条 本协议的修改\n我们有权根据需要不时地制定、修改本协议,如本协议有任何变更,我们将在云羲AI上更新并以合理方式通知用户。如用户不同意相关变更,请停止使用本服务。经修订的协议一经在应用公布后,立即自动生效。用户继续使用本服务将被视为已接受了修改后的协议。\n\n第九条 法律与管辖\n本协议根据中华人民共和国法规制定,受中华人民共和国法规管辖。因本协议而发生的任何争议应向本协议签订地有管辖权的人民法院提起诉讼。\n\n(完)','2026-05-27 08:36:23'),('TUTORIAL','平台使用教程&技巧','欢迎使用云羲AI。\n\n您可以在后台内容配置中编辑平台使用教程、工具技巧、常见问题等内容。',NULL),('WITHDRAWAL_RULES','提现规则','1、请仔细核对您的提现信息，如果因信息填写错误导致转账失败或转给他人，责任自负；\n2、提现金额需大于等于1.0小于等于1000元之间的整数；\n3、提现需工作日1天的审核周期，审核通过后立即到账；\n4、提现手续费:3%；','2026-06-04 10:56:11');
/*!40000 ALTER TABLE `app_content` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `article_channel`
--

DROP TABLE IF EXISTS `article_channel`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `article_channel` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `hot` tinyint(4) NOT NULL DEFAULT '0',
  `sort_order` int(11) NOT NULL DEFAULT '0',
  `enabled` tinyint(4) NOT NULL DEFAULT '1',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_enabled_sort` (`enabled`,`sort_order`,`id`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `article_channel`
--

LOCK TABLES `article_channel` WRITE;
/*!40000 ALTER TABLE `article_channel` DISABLE KEYS */;
INSERT INTO `article_channel` VALUES (1,'全部',0,10,1,'2026-05-29 06:55:13',NULL),(2,'综艺',1,20,1,'2026-05-29 06:55:13',NULL),(3,'科普',1,30,1,'2026-05-29 06:55:13',NULL),(4,'养老',1,40,1,'2026-05-29 06:55:13',NULL),(5,'法律',1,50,1,'2026-05-29 06:55:13',NULL),(6,'汽车',1,60,1,'2026-05-29 06:55:13',NULL),(7,'搞笑',1,70,1,'2026-05-29 06:55:13',NULL),(8,'情感',1,80,1,'2026-05-29 06:55:13',NULL),(9,'影视',1,90,1,'2026-05-29 06:55:13',NULL),(10,'生活',1,100,1,'2026-05-29 06:55:13',NULL),(11,'热点',1,110,1,'2026-05-29 06:55:13',NULL),(12,'科技',1,120,1,'2026-05-29 06:55:13',NULL),(13,'娱乐',1,130,1,'2026-05-29 06:55:13',NULL),(14,'财经',1,140,1,'2026-05-29 06:55:13',NULL),(15,'国际',1,150,1,'2026-05-29 06:55:13',NULL),(16,'体育',1,160,1,'2026-05-29 06:55:13',NULL);
/*!40000 ALTER TABLE `article_channel` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `auth_token`
--

DROP TABLE IF EXISTS `auth_token`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `auth_token` (
  `token` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `expires_at` datetime NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`token`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_expires_at` (`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `auth_token`
--

LOCK TABLES `auth_token` WRITE;
/*!40000 ALTER TABLE `auth_token` DISABLE KEYS */;
INSERT INTO `auth_token` VALUES ('017b6b31179444768b706019c0e3581e',588,'2026-06-11 01:17:11','2026-06-03 17:17:11',NULL),('091ef9d12f114a8ca189dffed8ea0fb9',587,'2026-06-11 01:17:11','2026-06-03 17:17:11',NULL),('0b90f14e55d843e9af46b97ae8f32ac4',568,'2026-06-11 00:25:08','2026-06-03 16:25:08',NULL),('0d7419839ce8401db95ac6390c6f92a8',519,'2026-06-11 00:28:54','2026-06-03 16:28:54',NULL),('103d40a3d4d94e24a4cf4840049478e7',573,'2026-06-11 00:25:08','2026-06-03 16:25:08',NULL),('23a6ca00a35841a69c620143a79e8ac2',570,'2026-06-11 00:25:08','2026-06-03 16:25:08',NULL),('2c2e0f40091c4758aaa2800dd4e93e4c',583,'2026-06-11 01:17:11','2026-06-03 17:17:11',NULL),('3688edd9d20d426e8d2908cc5c96f9d9',519,'2026-06-11 00:36:29','2026-06-03 16:36:29',NULL),('3758b9a8504b4a57b5df2c584106766e',586,'2026-06-11 01:17:11','2026-06-03 17:17:11',NULL),('3feaff26973d4ddaaa57eecdd68cf874',572,'2026-06-11 00:25:08','2026-06-03 16:25:08',NULL),('4983274e9c024928a5254b80f0b0c8af',519,'2026-06-11 23:20:39','2026-06-04 15:20:39',NULL),('4eec1e2e7264412fb9ab8c384958f1cc',519,'2026-06-11 00:30:48','2026-06-03 16:30:48',NULL),('582153ae655f4facb843c74f41db85bd',584,'2026-06-11 01:17:11','2026-06-03 17:17:11',NULL),('5ed836b8036b476daffcabdb1a446613',581,'2026-06-11 00:32:32','2026-06-03 16:32:32',NULL),('624ccadceece4ba29ac848bb0d40390a',569,'2026-06-11 00:25:08','2026-06-03 16:25:08',NULL),('7ccce38d4f80490cb131f48b72c3d59d',582,'2026-06-11 01:17:11','2026-06-03 17:17:11',NULL),('91e4783dba424d6a950c437d47062672',519,'2026-06-11 00:29:12','2026-06-03 16:29:12',NULL),('98aad608723a4b4d9d5edd543ce83c7a',571,'2026-06-11 00:25:08','2026-06-03 16:25:08',NULL),('a5a88501d75a4e1c8e1ada0fc5986b54',576,'2026-06-11 00:32:32','2026-06-03 16:32:32',NULL),('abae578e267e4737bbb936eedf6c68f0',575,'2026-06-11 00:32:31','2026-06-03 16:32:31',NULL),('bbc90d45ce85421592ad1f8465a7de94',574,'2026-06-11 00:25:08','2026-06-03 16:25:08',NULL),('bca78ee9172b40aa8e53fa75495b9b5d',585,'2026-06-11 01:17:11','2026-06-03 17:17:11',NULL),('c9682d00553f469da8df12aea1f59a1a',416,'2026-06-11 23:20:03','2026-06-04 15:20:03',NULL),('ce095e3e67804a3996ca58873988faed',578,'2026-06-11 00:32:32','2026-06-03 16:32:32',NULL),('d7b1976059af4203b73ef70a66e1c1f8',577,'2026-06-11 00:32:32','2026-06-03 16:32:32',NULL),('dc350da2345a4afaa459146038086038',579,'2026-06-11 00:32:32','2026-06-03 16:32:32',NULL),('deb72957379d4473a777ad545983055d',580,'2026-06-11 00:32:32','2026-06-03 16:32:32',NULL),('eb66b11a686b46f4b2af8e0ad06e6e97',519,'2026-06-11 00:28:41','2026-06-03 16:28:41',NULL);
/*!40000 ALTER TABLE `auth_token` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `email_verification_code`
--

DROP TABLE IF EXISTS `email_verification_code`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `email_verification_code` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `scene` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `code_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `expires_at` datetime NOT NULL,
  `used_at` datetime DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_email_scene_created` (`email`,`scene`,`created_at`),
  KEY `idx_expires_at` (`expires_at`)
) ENGINE=InnoDB AUTO_INCREMENT=37 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `email_verification_code`
--

LOCK TABLES `email_verification_code` WRITE;
/*!40000 ALTER TABLE `email_verification_code` DISABLE KEYS */;
INSERT INTO `email_verification_code` VALUES (1,'3040338722@qq.com','REGISTER','$2a$10$m/6LPY70ym.WJR0eLiFQV.z0LwWwMoOJVV.npHQE5RjUnKS7QR1ZC','2026-05-28 15:58:13','2026-05-28 15:48:54','2026-05-28 07:48:14'),(2,'2718600025@qq.com','REGISTER','$2a$10$prw37MKFtOP.eKRHwgniqOkcsIpW34wb52WOfH8NdVd3OwTEOkpKS','2026-05-28 17:14:45','2026-05-28 17:05:11','2026-05-28 09:04:47'),(3,'m19912916510@163.com','BIND_EMAIL','$2a$10$H5Wd.qzj49fseYqkz5ag3.pgRcz69qSm0QXmW4v.8y/F8vt6XojWu','2026-05-28 22:00:17',NULL,'2026-05-28 13:50:18'),(4,'m19912916510@163.com','BIND_EMAIL','$2a$10$OOOdoy9Bimgel47/xZeate0ncsR2vTxo093y5l8k.C6.9lrBgHPga','2026-05-28 22:06:00','2026-05-28 21:56:21','2026-05-28 13:56:01'),(5,'3040338722@qq.com','RESET_PASSWORD','$2a$10$fkWekAirnnHZv8k9DT/IjufCp.9sAOdBnldPdnh/tz7DvRZ428RDu','2026-05-28 23:34:29',NULL,'2026-05-28 15:24:31'),(6,'zhouguochengmail@163.com','BIND_EMAIL','$2a$10$YPRNRvtUoiPl5XNjzFCti.fNc5A5Iick2QRyYk2e/eIoseSMjcjBi','2026-05-29 00:25:30',NULL,'2026-05-28 16:15:32'),(7,'zhouguochengmail@163.com','BIND_EMAIL','$2a$10$2IReA.c2biNLkYVlnYjK5e3ce5lnPjLdQ07mzu2.jeQXIDmXmdHO2','2026-05-29 00:27:38',NULL,'2026-05-28 16:22:39'),(8,'zhouguochengmail@163.com','BIND_EMAIL','$2a$10$dwKfVGHvTrwwVYeXinreoONyOTGiNLUKaUvAPoEmEVKz0PWvXc//K','2026-05-29 00:35:22',NULL,'2026-05-28 16:30:23'),(9,'3040338722@qq.com','BIND_EMAIL','$2a$10$NEr10BgS.S.tTswgKkAcouYf8vWnO6igL8ftaDherg6tO3oeKJfRi','2026-05-29 00:36:38',NULL,'2026-05-28 16:31:40'),(10,'3040338722@qq.com','BIND_EMAIL','$2a$10$P.NuHFO0VMIChSDFUVoNlO6y6B9UkjJH1df9II3TCziJitrRBRSam','2026-05-29 10:34:40',NULL,'2026-05-29 02:29:41'),(11,'3040338722@qq.com','BIND_EMAIL','$2a$10$YPN488LW5r3a3gt5jlBTheLhjliUj9KFaJ9qKpubraWQHjl3bf2I.','2026-05-29 10:35:49',NULL,'2026-05-29 02:30:50'),(12,'3040338722@qq.com','BIND_EMAIL','$2a$10$U9asfrhELhLxTzK0UJQTluP0liqjqNVgjDEPfU3X3M5QxHa3KMoKC','2026-05-29 10:43:19',NULL,'2026-05-29 02:38:20'),(13,'zhouguochengmail@163.com','BIND_EMAIL','$2a$10$MCcBKk/hkle3FbBwz3NdUOlcyHoMKFkpVIcJV./x5.mCxUtKXOAg.','2026-05-29 10:44:56',NULL,'2026-05-29 02:39:57'),(14,'zhouguochengmail@163.com','BIND_EMAIL','$2a$10$eH2gioCPTW.fOBGTlizZPOzpUDEqd2YlYbsYJjpQkCyEJvG9cujyG','2026-05-29 10:47:27',NULL,'2026-05-29 02:42:28'),(15,'3040338722@qq.com','BIND_EMAIL','$2a$10$QqBitVL3J3kDoV/mLV1GJeEk96Wo27/vmkjKBFs.Jx3Go1JyhwQ6.','2026-05-29 10:48:36',NULL,'2026-05-29 02:43:37'),(16,'3040338722@qq.com','BIND_EMAIL','$2a$10$syg1qT3cmRibAJl6DYCcI.eZO2Inq4PsJJ50m5kxqKsbSKPnChwha','2026-05-29 10:51:10',NULL,'2026-05-29 02:46:11'),(17,'3040338722@qq.com','REGISTER','$2a$10$ie04i7hv8C.HTOZOqj6suOxSpq3QUQIQDtGKuZkt2oLorqkRre02q','2026-05-31 22:33:29',NULL,'2026-05-31 14:28:30'),(18,'3040338722@qq.com','REGISTER','$2a$10$GJ9k1hM1ljs1urSMa3m/TeJz07hmv0VMkpoLmX1SdGguWbFb/nUtu','2026-05-31 22:43:15',NULL,'2026-05-31 14:38:16'),(19,'3040338722@qq.com','REGISTER','$2a$10$b1R.cLHTJi59IYkFrKszAOXFipRDdyM6DA2IWt28orHoUG3VaVtGy','2026-05-31 22:54:56','2026-05-31 22:50:07','2026-05-31 14:49:57'),(20,'3040338722@qq.com','REGISTER','$2a$10$4Zt4ckJJZhLcdOuVl85DRui3RrVbvc0xkxMBczfzTEj6344dtP6Jy','2026-06-01 01:19:15',NULL,'2026-05-31 17:14:17'),(21,'3040338722@qq.com','REGISTER','$2a$10$67KOlziY0FMhSU2JPHv35.Ki5KY5Ypv1b/DSGUTTSK0m73W2dTaKC','2026-06-01 01:24:32',NULL,'2026-05-31 17:19:33'),(22,'3040338722@qq.com','REGISTER','$2a$10$TpcfuF03Xw8WplWsrdxy1O5f5RDRB3vV0SdDPlhUBKWyL0rd9qMZO','2026-06-01 01:25:47',NULL,'2026-05-31 17:20:50'),(23,'3040338722@qq.com','REGISTER','$2a$10$GJUncnA.dF0pNTlRDYaBceuU1MASl/cuOjK/Bfdv5TuD3hYTd7gaK','2026-06-01 01:44:01',NULL,'2026-05-31 17:39:03'),(24,'3040338722@qq.com','REGISTER','$2a$10$0jc/GpJwxSMsjd/MdWZx0OfAyQEyXq7Kvtl6F/0PNdW.Ydz9y8YOS','2026-06-01 01:46:30',NULL,'2026-05-31 17:41:31'),(25,'3040338722@qq.com','REGISTER','$2a$10$AXLtRKlc06m/Rcv7bVa5BOm8vISSTjE9vVDr6ict0.A9v9Z.0MGg.','2026-06-01 01:56:24',NULL,'2026-05-31 17:51:26'),(26,'3040338722@qq.com','REGISTER','$2a$10$.I.NJd.iSnulXkmIqP3ZreVQVuFv/phihvyQxxQJJ.G62RGoz6WQG','2026-06-01 02:06:52',NULL,'2026-05-31 18:01:54'),(27,'3040338722@qq.com','REGISTER','$2a$10$.6ZTjS0px6.rYx1ldmm.xezY6K/RhsvgCw794s1lTXQXq/QTX445G','2026-06-01 02:09:58',NULL,'2026-05-31 18:05:00'),(28,'3040338722@qq.com','REGISTER','$2a$10$kyCOnPG0egr49YxPa8lvXebWLfJlnFp1LAbOTLX7jVfAqJz7.v75S','2026-06-01 02:11:01',NULL,'2026-05-31 18:06:04'),(29,'3040338722@qq.com','REGISTER','$2a$10$KzpfbNZm0BkwV6f9difQ2OLMRXFZt1bkpBs/RLSKYz6jzM.rrh6wS','2026-06-01 02:12:19',NULL,'2026-05-31 18:07:23'),(30,'3040338722@qq.com','REGISTER','$2a$10$3/O8YPTB.R38H0YZZ7QNBehQBXEYP2ezCbtaQdKzHtXeVHUeBlAO6','2026-06-01 02:13:32',NULL,'2026-05-31 18:08:37'),(31,'3040338722@qq.com','REGISTER','$2a$10$iGvRHXIQyoVSMgBkvk9V6ukQcWiKNXcp9saSW1T7CwihyUwUbpMNm','2026-06-01 02:14:44',NULL,'2026-05-31 18:09:45'),(32,'3040338722@qq.com','REGISTER','$2a$10$cQ5Kvsq5FU3GvHLiPUVKPOP1jTHei2hZa6TOJwBYJ3saCfhqabeFC','2026-06-01 12:53:12',NULL,'2026-06-01 04:48:15'),(33,'3040338722@qq.com','REGISTER','$2a$10$sizupjyYcdfNcV6EoUmGVOJh9HJdcePJ7pDgTlsGp/Eul27NJLLxe','2026-06-01 12:54:25',NULL,'2026-06-01 04:49:25'),(34,'3040338722@qq.com','REGISTER','$2a$10$zLdeX8qXorYUT0MC07abPeMJqI7MTLd/IUhkoYsg7ItqBdKkzUMh.','2026-06-01 12:55:31',NULL,'2026-06-01 04:50:32'),(35,'3040338722@qq.com','REGISTER','$2a$10$/VC4Otf65lMf78jUC/HpZOlfOEH0NcDoVswAAREKWwKglT09u1sI2','2026-06-01 12:59:35','2026-06-01 12:55:03','2026-06-01 04:54:36'),(36,'2718600025@qq.com','BIND_EMAIL','$2a$10$gk74N0KNyFLfuQ.3bXFTfu2aCx4gCu4tl96zw16UrdeD/rtg1bNsO','2026-06-01 15:10:05','2026-06-01 15:05:26','2026-06-01 07:05:06');
/*!40000 ALTER TABLE `email_verification_code` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `mail_template`
--

DROP TABLE IF EXISTS `mail_template`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `mail_template` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `template_type` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `subject` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `content` mediumtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `enabled` tinyint(4) NOT NULL DEFAULT '0',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_type_enabled` (`template_type`,`enabled`),
  KEY `idx_type_created` (`template_type`,`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `mail_template`
--

LOCK TABLES `mail_template` WRITE;
/*!40000 ALTER TABLE `mail_template` DISABLE KEYS */;
INSERT INTO `mail_template` VALUES (1,'默认通知模板','CUSTOM','云羲AI通知','<p>您好，{{用户名}}：</p><p>这里是云羲AI给您的通知内容。</p>',1,'2026-05-29 03:13:15',NULL),(2,'默认验证码模板','VERIFY','{{发件名称}}{{验证码类型}}','<div style=\"max-width:640px;margin:0 auto;padding:72px 48px 48px;box-sizing:border-box;font-family:-apple-system,BlinkMacSystemFont,\'Segoe UI\',\'PingFang SC\',\'Microsoft YaHei\',Arial,sans-serif;color:#111111;background:#ffffff;\"><div style=\"font-size:44px;line-height:1.1;font-weight:800;letter-spacing:-.5px;color:#000000;margin:0 0 64px;\">{{发件名称}}</div><div style=\"font-size:22px;line-height:1.6;color:#222222;margin:0 0 24px;\">输入此临时验证码以继续：</div><div style=\"background:#f3f3f3;border-radius:14px;padding:22px 30px;margin:0 0 42px;width:360px;max-width:100%;box-sizing:border-box;\"><span style=\"display:block;font-size:38px;line-height:1.2;font-weight:400;letter-spacing:7px;color:#5f6368;\">{{验证码}}</span></div><div style=\"font-size:20px;line-height:1.75;color:#2f3437;margin:0 0 78px;\">如果并非你本人正在进行{{验证码场景}}，请忽略此电子邮件。验证码将在 {{有效分钟}} 分钟后失效，请勿泄露给他人。</div><div style=\"font-size:20px;line-height:1.7;color:#8a8f94;margin:0 0 58px;\">谨致问候<br><span style=\"display:inline-block;margin-top:6px;font-size:26px;font-weight:500;color:#8a8f94;\">{{发件名称}}团队</span></div><div style=\"height:1px;background:#e6e6e6;margin:0 0 52px;\"></div><div style=\"font-size:28px;line-height:1.2;font-weight:800;color:#000000;margin:0 0 24px;\">{{发件名称}}</div><div style=\"font-size:16px;line-height:1.75;color:#8a8f94;\"><span style=\"text-decoration:underline;\">验证码邮件</span><br><span style=\"text-decoration:underline;\">帮助中心</span></div></div>',0,'2026-05-29 03:13:15','2026-06-01 04:49:38'),(3,'默认验证码模板','VERIFY','{{发件名称}}{{验证码类型}}','<div style=\"max-width:600px;margin:0 auto;padding:40px 24px;font-family:-apple-system,BlinkMacSystemFont,\'Segoe UI\',\'PingFang SC\',\'Microsoft YaHei\',Arial,sans-serif;color:#111111;background:#ffffff;\">\n  <!-- 顶部品牌名 -->\n  <div style=\"font-size:48px;font-weight:500;color:#000000;margin:0 0 48px;font-family:Georgia, \'Times New Roman\', serif;\">云羲AI</div>\n\n  <!-- 提示文字 -->\n  <div style=\"font-size:20px;line-height:1.6;color:#222222;margin:0 0 32px;\">输入此临时验证码以继续：</div>\n\n  <!-- 缩小后的验证码框 -->\n  <div style=\"background:#f3f3f3;border-radius:16px;padding:24px 16px;margin:0 0 48px;\">\n    <span style=\"display:block;font-size:40px;letter-spacing:6px;color:#555555;text-align:center;\">{{验证码}}</span>\n  </div>\n\n  <!-- 安全提示 -->\n  <div style=\"font-size:18px;line-height:1.8;color:#333333;margin:0 0 64px;\">\n    如果并非你本人正在进行{{验证码场景}}，请忽略此电子邮件。验证码将在 {{有效分钟}} 分钟后失效，请勿泄露给他人。\n  </div>\n\n  <!-- 落款 -->\n  <div style=\"font-size:18px;line-height:1.7;color:#666666;margin:0 0 40px;\">\n    谨致问候<br>\n    <span style=\"display:inline-block;margin-top:8px;font-size:20px;color:#666666;\">云羲AI团队</span>\n  </div>\n</div>',1,'2026-05-31 17:13:40','2026-06-01 04:50:19'),(5,'logo','VERIFY','{{发件名称}}{{验证码类型}}','<div style=\"max-width:600px;margin:0 auto;padding:40px 24px;font-family:-apple-system,BlinkMacSystemFont,\'Segoe UI\',\'PingFang SC\',\'Microsoft YaHei\',Arial,sans-serif;color:#111111;background:#ffffff;\">\n  <!-- 顶部品牌LOGO + 名称（优化比例版） -->\n  <div style=\"text-align:center;margin:0 0 36px;\">\n    <!-- Logo尺寸缩小到90px，和文字更协调，同时保留清晰度 -->\n    <img src=\"https://yunxi--ai.oss-cn-hangzhou.aliyuncs.com/image/aaa?Expires=1780251107&OSSAccessKeyId=TMP.3KzgbH3D4zrRmhpGXUpBg7dM9iHEyWX7EFQrkc5AJuaXghh5XurUuWvFYymuBjUmc2CH6a4qdFF6vQwXT2ZUNMEqcJcokK&Signature=yAsC9jP0PPrUD6nnNE2F4aJDq5M%3D\" \n         alt=\"云羲AI\" \n         style=\"width:90px;height:auto;display:block;margin:0 auto 12px;border:0;\">\n    <!-- 品牌文字缩小到36px，和Logo比例匹配，同时加粗提升识别度 -->\n    <div style=\"font-size:36px;font-weight:600;color:#000000;margin:0;font-family:Georgia, \'Times New Roman\', serif;\">云羲AI</div>\n  </div>\n\n  <!-- 提示文字 -->\n  <div style=\"font-size:20px;line-height:1.6;color:#222222;margin:0 0 32px;\">输入此临时验证码以继续：</div>\n\n  <!-- 验证码框 -->\n  <div style=\"background:#f3f3f3;border-radius:16px;padding:24px 16px;margin:0 0 48px;\">\n    <span style=\"display:block;font-size:40px;letter-spacing:6px;color:#555555;text-align:center;\">{{验证码}}</span>\n  </div>\n\n  <!-- 安全提示 -->\n  <div style=\"font-size:18px;line-height:1.8;color:#333333;margin:0 0 64px;\">\n    如果并非你本人正在进行{{验证码场景}}，请忽略此电子邮件。验证码将在 {{有效分钟}} 分钟后失效，请勿泄露给他人。\n  </div>\n\n  <!-- 落款 -->\n  <div style=\"font-size:18px;line-height:1.7;color:#666666;margin:0 0 40px;\">\n    谨致问候<br>\n    <span style=\"display:inline-block;margin-top:8px;font-size:20px;color:#666666;\">云羲AI团队</span>\n  </div>\n</div>',0,'2026-05-31 17:50:50','2026-06-01 04:49:38'),(6,'logo并排','VERIFY','{{发件名称}}{{验证码类型}}','<div style=\"max-width:600px;margin:0 auto;padding:40px 24px;font-family:-apple-system,BlinkMacSystemFont,\'Segoe UI\',\'PingFang SC\',\'Microsoft YaHei\',Arial,sans-serif;color:#111111;background:#ffffff;\">\n  <!-- 顶部品牌LOGO + 名称（左右并排版） -->\n  <div style=\"display:flex;align-items:center;justify-content:center;gap:12px;margin:0 0 36px;\">\n    <img src=\"https://yunxi--ai.oss-cn-hangzhou.aliyuncs.com/image/aaa?Expires=1780251107&OSSAccessKeyId=TMP.3KzgbH3D4zrRmhpGXUpBg7dM9iHEyWX7EFQrkc5AJuaXghh5XurUuWvFYymuBjUmc2CH6a4qdFF6vQwXT2ZUNMEqcJcokK&Signature=yAsC9jP0PPrUD6nnNE2F4aJDq5M%3D\" \n         alt=\"云羲AI\" \n         style=\"width:48px;height:auto;border:0;\">\n    <div style=\"font-size:32px;font-weight:600;color:#000000;margin:0;font-family:Georgia, \'Times New Roman\', serif;\">云羲AI</div>\n  </div>\n\n  <!-- 提示文字 -->\n  <div style=\"font-size:20px;line-height:1.6;color:#222222;margin:0 0 32px;\">输入此临时验证码以继续：</div>\n\n  <!-- 验证码框 -->\n  <div style=\"background:#f3f3f3;border-radius:16px;padding:24px 16px;margin:0 0 48px;\">\n    <span style=\"display:block;font-size:40px;letter-spacing:6px;color:#555555;text-align:center;\">{{验证码}}</span>\n  </div>\n\n  <!-- 安全提示 -->\n  <div style=\"font-size:18px;line-height:1.8;color:#333333;margin:0 0 64px;\">\n    如果并非你本人正在进行{{验证码场景}}，请忽略此电子邮件。验证码将在 {{有效分钟}} 分钟后失效，请勿泄露给他人。\n  </div>\n\n  <!-- 落款 -->\n  <div style=\"font-size:18px;line-height:1.7;color:#666666;margin:0 0 40px;\">\n    谨致问候<br>\n    <span style=\"display:inline-block;margin-top:8px;font-size:20px;color:#666666;\">云羲AI团队</span>\n  </div>\n</div>',0,'2026-05-31 18:05:36','2026-06-01 04:49:38');
/*!40000 ALTER TABLE `mail_template` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `member_order`
--

DROP TABLE IF EXISTS `member_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `member_order` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) NOT NULL,
  `package_id` bigint(20) NOT NULL DEFAULT '0',
  `package_type` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MEMBER',
  `order_no` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `package_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `amount` decimal(10,2) NOT NULL,
  `pay_channel` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `pay_status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `paid_at` datetime DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  `pay_method` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `pay_url` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `third_trade_no` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status_created` (`status`,`created_at`),
  KEY `idx_user_created` (`user_id`,`created_at`),
  CONSTRAINT `fk_order_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会员订单表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `member_order`
--

LOCK TABLES `member_order` WRITE;
/*!40000 ALTER TABLE `member_order` DISABLE KEYS */;
INSERT INTO `member_order` VALUES (13,519,1,'MEMBER','ALI20260603173341D0E78FDCC9','一天体验会员',0.10,'','PENDING',NULL,'2026-06-03 09:33:41','2026-06-03 09:33:41','ALIPAY','PENDING','/api/payment/alipay/h5/pay/ALI20260603173341D0E78FDCC9?returnUrl=http%3A%2F%2Flocalhost%3A5173%2Fmember',NULL);
/*!40000 ALTER TABLE `member_order` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `member_package`
--

DROP TABLE IF EXISTS `member_package`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `member_package` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `package_type` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MEMBER',
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `price` decimal(10,2) NOT NULL,
  `original_price` decimal(10,2) DEFAULT NULL,
  `generate_count` int(11) NOT NULL DEFAULT '0' COMMENT '套餐包含生成次数，-1表示不限次数',
  `valid_days` int(11) NOT NULL DEFAULT '30',
  `gift_member_days` int(11) DEFAULT NULL,
  `commission_rate` decimal(5,2) DEFAULT NULL,
  `badge_text` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `sort_order` int(11) NOT NULL DEFAULT '0',
  `enabled` tinyint(4) NOT NULL DEFAULT '1',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`),
  KEY `idx_enabled_sort` (`enabled`,`sort_order`),
  KEY `idx_type_enabled_sort` (`package_type`,`enabled`,`sort_order`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会员套餐表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `member_package`
--

LOCK TABLES `member_package` WRITE;
/*!40000 ALTER TABLE `member_package` DISABLE KEYS */;
INSERT INTO `member_package` VALUES (1,'MEMBER','一天体验会员','适合轻度体验 AI 改写',0.10,19.90,0,1,NULL,NULL,'体验',1,1,'2026-05-26 13:11:57','2026-06-02 04:40:37'),(2,'MEMBER','月度会员','适合日常自媒体创作',29.90,59.90,300,30,NULL,NULL,'推荐',2,1,'2026-05-26 13:11:57','2026-05-27 11:22:52'),(3,'MEMBER','年度会员','适合长期稳定内容生产',199.00,399.00,5000,365,NULL,NULL,'划算',4,1,'2026-05-26 13:11:57','2026-05-27 11:22:56'),(5,'MEMBER','季度会员','',99.00,169.00,0,90,NULL,NULL,'',3,1,'2026-05-27 11:21:27','2026-05-27 11:22:43'),(6,'MEMBER','永久会员','',599.00,1999.00,0,0,NULL,NULL,'',5,1,'2026-05-29 08:33:27','2026-05-29 09:24:14'),(7,'AGENT','初级代理','永久享受下级消费30%奖励；赠送三个月会员',99.00,196.00,0,0,1,30.00,'限时特惠',10,1,'2026-05-29 14:34:57','2026-06-03 14:14:02'),(8,'AGENT','高级代理','永久享受下级消费50%奖励；赠送永久会员；联系客服领取引流获客教程',598.00,980.00,0,0,0,50.00,'限时特惠',20,1,'2026-05-29 14:34:57','2026-06-03 13:52:00');
/*!40000 ALTER TABLE `member_package` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `profile_menu`
--

DROP TABLE IF EXISTS `profile_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `profile_menu` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `icon` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `action_type` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'ROUTE/LINK/CUSTOMER_SERVICE',
  `action_value` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `sort_order` int(11) NOT NULL DEFAULT '0',
  `enabled` tinyint(4) NOT NULL DEFAULT '1',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_enabled_sort` (`enabled`,`sort_order`)
) ENGINE=InnoDB AUTO_INCREMENT=82 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='个人中心菜单配置表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `profile_menu`
--

LOCK TABLES `profile_menu` WRITE;
/*!40000 ALTER TABLE `profile_menu` DISABLE KEYS */;
INSERT INTO `profile_menu` VALUES (1,'CUSTOMER_SERVICE','联系客服','/icons/customer-service.svg','ROUTE','/customer-service',10,1,'2026-05-26 13:11:57','2026-06-05 08:48:06'),(2,'SETTINGS','个人设置','/uploads/images/cdae1795f6d64bea837e96efd8100b84.png','ROUTE','/settings',20,1,'2026-05-26 13:11:57','2026-06-05 08:48:06'),(3,'FEEDBACK','意见反馈','/icons/feedback.svg','ROUTE','/feedback',30,1,'2026-05-26 13:11:57','2026-06-05 08:48:06');
/*!40000 ALTER TABLE `profile_menu` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sms_verification_code`
--

DROP TABLE IF EXISTS `sms_verification_code`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sms_verification_code` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `mobile` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `scene` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `code_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `expires_at` datetime NOT NULL,
  `used_at` datetime DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_mobile_scene_created` (`mobile`,`scene`,`created_at`),
  KEY `idx_expires_at` (`expires_at`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sms_verification_code`
--

LOCK TABLES `sms_verification_code` WRITE;
/*!40000 ALTER TABLE `sms_verification_code` DISABLE KEYS */;
INSERT INTO `sms_verification_code` VALUES (1,'19912916510','LOGIN','$2a$10$W0iwdm.0RJNVzN350.aDEeso55w2H5d/LbvyF5gUd.ewAKwQu.Hwa','2026-05-31 16:11:40',NULL,'2026-05-31 08:01:40'),(2,'19912916510','LOGIN','$2a$10$0dn3Oz8k9vXG7vmA..NGEur9gzSroTsLF1H7pyLQJ4kfW2to0CQPC','2026-05-31 22:26:33','2026-05-31 22:21:50','2026-05-31 14:21:33'),(3,'19912916510','LOGIN','$2a$10$Tp/JlUs3UKMD1xuNLD1lK.OPqd.Hu63fD/m9SVCyp7NlEaGRraJEW','2026-05-31 22:28:16',NULL,'2026-05-31 14:23:17'),(4,'19912916510','LOGIN','$2a$10$Ec/9oaAPMwg7.94Lc0B2muyuxFv4LKyBybknnJp103tE/LO3AawCm','2026-05-31 22:34:16',NULL,'2026-05-31 14:29:17'),(5,'19912916510','LOGIN','$2a$10$RLJf5c2Sh2c5F6TYjy7GKOlnzUO6HPUyQlxq6A29gKvS7RHJfBvwy','2026-05-31 22:42:51','2026-05-31 22:38:00','2026-05-31 14:37:52'),(6,'19912916510','LOGIN','$2a$10$5ToUyPbH4wGQQx3mzczZDOW0nneS3/oWjRm7NHp7wsxUkufduBH76','2026-06-01 13:02:04','2026-06-01 12:57:15','2026-06-01 04:57:05'),(7,'19912916510','BIND_MOBILE','$2a$10$vgPwcWTMZoM6RMaQVU.6..LbjCd8BAbaJC6rdnAJt53VCSaweG3LW','2026-06-01 15:07:41',NULL,'2026-06-01 07:02:42'),(8,'19912916510','LOGIN','$2a$10$A1Nq114wlRGamEMRUvfPY.poH3UGWVI6Kf6sITAxc0fc7YpOgjzvy','2026-06-01 15:08:52','2026-06-01 15:04:04','2026-06-01 07:03:53'),(9,'19278710684','CHANGE_MOBILE','$2a$10$YAZl9tIKaxsP92lawK3yq.HO/UooC5BeL3l.BHKSu.MzL9dW0H.pq','2026-06-01 15:09:21','2026-06-01 15:04:30','2026-06-01 07:04:21'),(10,'19912916510','LOGIN','$2a$10$Jv0e2xta.CPvpIByr77pbOp.wXjtNJPMiHrc6WnAFP9GyCLKS3ADa','2026-06-03 11:12:09',NULL,'2026-06-03 03:07:10'),(11,'19912916510','LOGIN','$2a$10$IA.9ZNdFHVVZGkb17VaBz.FM/9MIbPtxorHxPh.qjK0LcsQBmnQzq','2026-06-03 17:37:42','2026-06-03 17:33:05','2026-06-03 09:32:43');
/*!40000 ALTER TABLE `sms_verification_code` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user`
--

DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '登录用户名',
  `mobile` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '手机号，后续可选绑定',
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `open_id` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '微信 openId，后续可选绑定',
  `nickname` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '昵称，默认可等于用户名',
  `avatar_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `member_level` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'FREE',
  `member_expire_time` datetime DEFAULT NULL,
  `agent_level` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `agent_expire_time` datetime DEFAULT NULL,
  `invite_code` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `inviter_user_id` bigint(20) DEFAULT NULL,
  `alipay_real_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `alipay_account` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `total_generate_count` int(11) NOT NULL DEFAULT '0',
  `remain_generate_count` int(11) NOT NULL DEFAULT '0',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '1正常 0禁用',
  `last_login_at` datetime DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_mobile` (`mobile`),
  UNIQUE KEY `uk_open_id` (`open_id`),
  UNIQUE KEY `uk_email` (`email`),
  UNIQUE KEY `uk_invite_code` (`invite_code`),
  KEY `idx_agent_expire_time` (`agent_expire_time`),
  KEY `idx_inviter_user_id` (`inviter_user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=520 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user`
--

LOCK TABLES `sys_user` WRITE;
/*!40000 ALTER TABLE `sys_user` DISABLE KEYS */;
INSERT INTO `sys_user` VALUES (105,'u2iwdx15nbc',NULL,NULL,NULL,'u2iwdx15nbc',NULL,'$2a$10$Q2ISODnB5kfASNW5687eAOjEgTftsBKgM7lKKABc3rNRw05XgTonG','PACKAGE_7','2026-09-01 22:13:51','初级代理',NULL,NULL,NULL,NULL,NULL,0,100,1,NULL,'2026-05-27 10:57:34','2026-06-03 14:13:51'),(131,'u2nxkjcwmno',NULL,NULL,NULL,'u2nxkjcwmno',NULL,'$2a$10$XNvNn9r6HAIAOQkCaXBTveCOE3j//BvO/3tCXZJRpp2ny8EYd.pQe','FREE',NULL,NULL,NULL,NULL,NULL,NULL,NULL,1,100,1,NULL,'2026-05-27 14:54:13','2026-06-01 12:25:17'),(133,'u2nxkqrr3ww',NULL,NULL,NULL,'u2nxkqrr3ww',NULL,'$2a$10$itIza.T6SJjlxdcht2DOV.SwAmfNHbqA6IBQIHU9E3ijlpNWO7VqG','FREE',NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,100,1,NULL,'2026-05-27 14:54:13','2026-06-01 12:25:17'),(403,'3040338722',NULL,'3040338722@qq.com',NULL,'3040338722',NULL,'$2a$10$kMt/or6SQ2T7tURIezEbvOMoNfEYXPcYYtIjJqXZbZiyvDqiSZ.e6','FREE',NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,100,1,'2026-06-03 22:15:15','2026-06-01 04:55:03','2026-06-03 14:15:15'),(416,'m19912916510','19278710684','2718600025@qq.com',NULL,'m19912916510',NULL,'$2a$10$6H9.zDOmV.TT3IW55HmzW.4P6W7fk3x.4W4gMPzTC3dVwWsK3c0WK','PACKAGE_7','2026-06-04 22:14:19','初级代理',NULL,'YXBK02E2D3',NULL,NULL,NULL,0,100,1,'2026-06-04 23:20:03','2026-06-01 07:04:04','2026-06-04 15:20:28'),(479,'u85zzqa4bfg',NULL,NULL,NULL,'u85zzqa4bfg',NULL,'$2a$10$bzKN9.oKCwVmk2u4R85eJ.nsUNkxlzDQzPgwSuWTP/0PiH.eIJdB2','PACKAGE_6',NULL,NULL,NULL,NULL,NULL,NULL,NULL,0,100,1,NULL,'2026-06-03 02:06:39','2026-06-03 14:31:14'),(519,'m19912916510_1','19912916510',NULL,NULL,'m19912916510_1','/uploads/images/avatar-38f787a6a45345518ee26495b039a2e4.jpg','$2a$10$IVCA.AC9p0MUgPyyGro7..lpztTVeI8QArsDcPs3c5cY6p8b8G6V2','PACKAGE_8',NULL,'高级代理',NULL,'YXEF18493D',NULL,'周国程','19912916510',2,98,1,'2026-06-04 23:20:39','2026-06-03 09:33:05','2026-06-05 06:13:02');
/*!40000 ALTER TABLE `sys_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tutorial_article`
--

DROP TABLE IF EXISTS `tutorial_article`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tutorial_article` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `category_id` bigint(20) DEFAULT NULL,
  `title` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `summary` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `cover_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `content` mediumtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `view_count` bigint(20) NOT NULL DEFAULT '0',
  `enabled` tinyint(4) NOT NULL DEFAULT '1',
  `sort_order` int(11) NOT NULL DEFAULT '0',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_category_enabled` (`category_id`,`enabled`,`sort_order`,`id`),
  KEY `idx_enabled_sort` (`enabled`,`sort_order`,`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tutorial_article`
--

LOCK TABLES `tutorial_article` WRITE;
/*!40000 ALTER TABLE `tutorial_article` DISABLE KEYS */;
INSERT INTO `tutorial_article` VALUES (1,1,'平台使用方法','平台使用方法','','欢迎使用云羲AI。&nbsp;',16,1,10,'2026-05-29 05:44:12','2026-05-30 15:53:39');
/*!40000 ALTER TABLE `tutorial_article` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tutorial_category`
--

DROP TABLE IF EXISTS `tutorial_category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tutorial_category` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `sort_order` int(11) NOT NULL DEFAULT '0',
  `enabled` tinyint(4) NOT NULL DEFAULT '1',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_enabled_sort` (`enabled`,`sort_order`,`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tutorial_category`
--

LOCK TABLES `tutorial_category` WRITE;
/*!40000 ALTER TABLE `tutorial_category` DISABLE KEYS */;
INSERT INTO `tutorial_category` VALUES (1,'使用教程',10,1,'2026-05-29 05:44:12',NULL);
/*!40000 ALTER TABLE `tutorial_category` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_feedback`
--

DROP TABLE IF EXISTS `user_feedback`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_feedback` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) DEFAULT NULL,
  `feedback_type` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `content` varchar(1000) COLLATE utf8mb4_unicode_ci NOT NULL,
  `contact` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_status_created` (`status`,`created_at`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_feedback`
--

LOCK TABLES `user_feedback` WRITE;
/*!40000 ALTER TABLE `user_feedback` DISABLE KEYS */;
INSERT INTO `user_feedback` VALUES (2,NULL,'FAULT','111','3040338722@qq.com','HANDLED','2026-05-27 08:50:48','2026-05-28 18:13:42'),(3,124,'FAULT','55555','3040338722@qq.com','HANDLED','2026-05-28 18:13:20','2026-05-28 18:13:41');
/*!40000 ALTER TABLE `user_feedback` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'yunxi_ai'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-06-05 22:53:56
