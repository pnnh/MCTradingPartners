# Quickstart: 009

单元测试：

```bash
./gradlew test --tests pnnh.mctradingpartners.shop.SystemShopTradeRulesTest --tests pnnh.mctradingpartners.shop.SystemShopMigrationTest --tests pnnh.mctradingpartners.shop.ShopTradeRulesTest
```

游戏内（本次未代跑）：

1. 有管理权限者编辑系统店，供货只在固定数量、按日补货、无限之间切换；回收可切到无限。
2. 生存玩家购买无限商品，收银台增加；买到将超上限时失败。
3. 生存玩家向无限回收卖出，直到收银台不够；店内不出现这些物品。
4. 系统店界面没有存入、提取、放入、取回、自动上架、兑换。个人店店主仍有存取和自动上架。
5. `/mctp exchange` 不存在。
6. 把一份带 `stacks` 和 `received` 的系统店放进 `system/`。打开后同目录出现 `.tshop.back`，店内堆和已回收列表消失，`stock` 与备份前的数量字段相同。再次打开，备份文件字节不变。
