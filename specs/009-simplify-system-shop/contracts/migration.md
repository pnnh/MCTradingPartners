# Contract: 系统店迁移

触发点：`ServerShopStore.loadOrCreate(SYSTEM, …)` 以及目录重新加载系统店文件时。

1. 解析文件。
2. 若不需要迁移，原样返回。
3. 备份路径为同目录文件名加 `.back`（`market.tshop` → `market.tshop.back`）。
4. 备份不存在时复制当前文件字节。已存在则跳过复制。
5. 复制抛错时不修改商店对象、不写回。
6. 成功后：清空 `received`；售卖 `physical` 改为 `static`；清空全部 `stacks`；回收 `autoList` 置 false。
7. 写回 `.tshop`。
8. 个人店文件不进入此流程。

列表枚举继续要求文件名以 `.tshop` 结尾，因此 `.tshop.back` 不是店。
