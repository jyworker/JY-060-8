# 匹配系统功能扩展对话记录

## 日期
2026-06-07

## 需求
在 matchingsystem 现有 `MatchingPool.checkMatch` 基础上扩展：
1. 引入青铜/白银/黄金等分段约束（同段内匹配，跨段需更长等待时间）
2. 对前 10 局新手账号启用"新手保护池"，仅与同样新手匹配
3. 兼容现有 difficulty 维度
4. 复用 ReentrantLock，不能引入死锁
5. 补充策略可热更新（通过 game_parameter 表）的方案

---

## 实现内容

### 1. Player 类扩展
**文件**: `backendcloud/matchingsystem/src/main/java/com/myweb/matchingsystem/service/impl/utils/Player.java`

新增字段：
- `rank`: 玩家段位等级（根据 rating 自动计算）
- `gamesPlayed`: 玩家总游戏局数（用于判断新手）

### 2. MatchingStrategyConfig 配置类
**文件**: `backendcloud/matchingsystem/src/main/java/com/myweb/matchingsystem/config/MatchingStrategyConfig.java`

支持热更新的匹配策略参数：
- `newbieGamesThreshold`: 新手保护局数阈值（默认10）
- `bronzeRankMax`: 青铜段位最大 rating（默认1000）
- `silverRankMax`: 白银段位最大 rating（默认2000）
- `goldRankMax`: 黄金段位最大 rating（默认3000）
- `crossRankWaitMultiplier`: 跨段等待时间倍率（默认2）
- `baseRatingTolerance`: 基础允许 rating 差值（默认50）
- `ratingTolerancePerSecond`: 每秒增加的允许 rating 差值（默认10）

热更新机制：每 30 秒从 game_parameter 表刷新配置

### 3. MatchingPool 核心逻辑扩展
**文件**: `backendcloud/matchingsystem/src/main/java/com/myweb/matchingsystem/service/impl/utils/MatchingPool.java`

`checkMatch` 方法实现：
- **新手保护池**: 游戏局数 < 阈值的玩家只能匹配同样是新手的玩家
- **同段位优先**: 同段位玩家直接匹配
- **跨段等待加成**: 跨1个段位匹配时，等待时间系数翻倍
- **跨段限制**: 最多只允许跨1个段位匹配
- **兼容 difficulty**: 难度维度作为第一过滤条件

### 4. GameParameter 实体扩展
**文件**: `backendcloud/backend/src/main/java/com/myweb/backend/pojo/GameParameter.java`

添加匹配策略相关数据库字段

### 5. API 接口更新
**文件**: `backendcloud/matchingsystem/src/main/java/com/myweb/matchingsystem/controller/MatchingController.java`

`/player/add/` 接口新增可选参数 `games_played`

### 6. Spring 依赖重构
- 使用 `@PostConstruct` 自动启动匹配线程
- MatchingPool 由 Spring 容器管理，通过 @Autowired 注入依赖

---

## 并发安全保证
- 复用原有的 ReentrantLock 保护 players 列表
- MatchingStrategyConfig 使用 AtomicReference 实现无锁配置读取
- 无嵌套锁，不会引入死锁

## 编译验证
- matchingsystem 模块编译通过
- backend 模块编译通过
