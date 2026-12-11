# Contract: 命令（仅系统店）

## `/mctp open`

- 无参数：系统店交易列表（生存）。
- `<shopId>`：打开该系统店交易（生存）。
- 无 `personal` / `system` 子命令。

## `/mctp editor`

- 需要管理权限。
- 无参数：系统店编辑列表。
- `<shopId>`：打开或创建该系统店编辑。
- 无 `personal` / `system` 子命令；无玩家引用参数。

## `/mctp reloadshops`

- 管理权限；仅重载系统店目录。
