# Quickstart — 008 货币兑换页

前置：006 付款可用；生存模式；Lightman's Currency；背包或钱包中有任意面值硬币。

1. [x] 生存玩家执行 `/mctp exchange`：打开兑换页，显示可用铜价值；银行有钱但背包钱包为空时显示 0。（容器 AI-GUI 2026-12-06：聊天 Opening currency exchange + 兑换 UI Available copper）
2. [x] 创造/冒险/旁观执行同一命令：被拒绝。（容器 AI-GUI：创造模式下聊天 “only available in survival mode”；冒险/旁观未单测）
3. [x] 从个人店或系统店交易界面点「兑换」：进入同一兑换页。（容器 AI-GUI：交易页 Exchange → Exchange completed / empty）
4. [x] 持有 152 铜价值的杂面值；选高面值优先并确认：得到等额高面值组合（如 1 金 + 5 铁 + 2 铜），总价值仍 152。（容器 AI-GUI：Gave 152 + Exchange completed）
5. [x] 指定目标总价值大于可用：拒绝，物品不变。（单元测试 `CurrencyExchangeRulesTest.explicitMismatchRejected`；无自定义目标 GUI）
6. [x] 兑换成功后商店文件内容与银行余额均未变。（容器 AI-GUI：兑换前后 .tshop md5 一致）
7. [ ] 背包满时兑换：多余硬币掉在脚下，总价值不减。（soft-GL 冒烟未覆盖）
8. [X] `gradlew test`：目标组合校验、`packExact` 等额、非法目标拒绝。
