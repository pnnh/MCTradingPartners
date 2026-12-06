# Quickstart — 004 服务端权威编辑

## 前提

- `gradlew.bat build` / `test` 绿。
- `runClient`（单机作弊可测 system）与可选 `runServer`+客户端（测普通玩家 personal）。

## 路径

实例目录下应出现：

```text
mcstorage/mctradingpartners/system/{shopId}.tshop
mcstorage/mctradingpartners/personal/<uuid>/{shopId}.tshop
```

## 清单

1. [ ] 普通玩家（无作弊）：`/mctp editor personal demo` → 上架 → **保存** → 关闭再开，商品仍在；磁盘在 `personal/<自己uuid>/demo.tshop`。（仍需手工 runClient；AI-GUI 未覆盖编辑器保存）
2. [ ] 同上玩家：`/mctp editor system x` → 被拒绝；`personal/<uuid>/` 外无 system 写入。（手工）
3. [ ] OP/作弊：`/mctp editor system catalog` → 保存 → `system/catalog.tshop` 存在。（手工）
4. [ ] OP：`/mctp editor personal <其它玩家名或UUID> shop1` → 写入对方 personal 目录。（手工）
5. [ ] 普通玩家尝试代管他人 → 拒绝。（手工）
6. [x] 非法 shopId（如 `a/b`）→ 拒绝。（`ShopIdRulesTest`）
7. [x] `/mctp_client` 不可用；编辑器无 Upload。（代码已移除）
8. [x] README 指向 `mcstorage/mctradingpartners`，无「本地 Upload」主路径。

## 非本 feature

- 无 shopId 的商店列表增删。
- `/mctp open` 购买兑换。
- 保存历史备份。
