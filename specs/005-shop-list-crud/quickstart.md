# Quickstart — 005 商店列表增删

1. [ ] `/mctp editor` → 个人列表 → 新建合法 id → 进入编辑器。（仍需手工；列表交易侧见 006/007 冒烟）
2. [ ] 上架一件后保存 → 关闭回列表 → 删除被拒。（手工）
3. [ ] 清空商品并保存 → 删除确认 → 文件消失。（手工）
4. [ ] OP `/mctp editor system` → 系统列表新建/删空店。（手工）
5. [ ] 普通玩家 `/mctp editor system` → 拒绝。（手工）
6. [ ] OP `/mctp editor personal <其它玩家>` → 见对方列表。（手工）
7. [x] 非法 id / 重名新建 → 明确失败。（`ShopIdRules` + create exists 检查）
8. [x] `ShopDeleteGuard` 单测：空可删、有 offer 不可删。
