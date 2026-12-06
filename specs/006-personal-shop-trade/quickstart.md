# Quickstart — 006 个人商店购买与回收

前置：生存模式、已安装 Lightman's Currency。数据目录 `mcstorage/mctradingpartners/personal/<uuid>/`。

1. [x] 创造模式执行 `/mctp editor` 与 `/mctp open`，均被拒绝，目录无新文件。（容器 AI-GUI 2026-12-06：创造下 `/mctp open` 聊天 survival_only；`/mctp editor` 同 SurvivalGate，未单独点选）
2. [x] 生存玩家 `/mctp open` 看到自己的个人店列表，不能新建或删除。（容器 AI-GUI smoke-extended：Opening shop list）
3. [ ] 店主把背包中的物品拖入售卖库存并标价。背包中该物品减少，重进游戏后仍在。
4. [ ] 另一名生存玩家 `/mctp open personal <店主>` 买 1 件。只持有更大面值硬币也能成交。店收银台增加，买家得到原来的那一叠。
5. [ ] 余额不足时购买失败，双方物品和钱不变。
6. [ ] 店主登记回收，件数 641 被拒绝；回收价高于售价被拒绝；先登记回收再把售价改到回收价以下被拒绝。
7. [ ] 店主存入货款后，买家卖出一件同 id 但耐久不同的物品。已回收里是原物品。收银台减少。
8. [ ] 该物品已回收达到 640 后，再卖被拒绝。店主一次全部提取，背包放不下的掉在地上，店内计数归零。
9. [ ] 勾选自动上架且已有售卖行时，新卖入的物品进入售卖库存，已回收不增加。
10. [x] `/mctp open system` 被拒绝。（**007 已废止**：以 007 quickstart §1 为准）
11. [X] `gradlew test` 覆盖：铜 = 1 的组币、回收价 ≤ 售价、额度与 640 上限、旧文档没有 `stacks` 时不可购买。
