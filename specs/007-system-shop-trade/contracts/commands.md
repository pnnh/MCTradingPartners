# Contract: 007 命令

## `/mctp open system`

- 生存玩家：打开系统店只读列表（无新建/删除）。
- 带 `shopId`：打开该系统店交易界面（店必须已存在；不创建）。
- 非生存：拒绝，提示仅生存模式。

## `/mctp open system <shopId>`

- 同上，直接打开交易。

## `/mctp editor system …`

- 既有编辑入口保留。本 feature 要求编辑保存能写入供货策略、回收额度模式、`cashierCapCopper`，并执行实物切换守卫与上限校验。
- 管理权限要求不变。

## 不变

- `/mctp open` / `open personal …` 仍按 006。
- 非生存拒绝全部 `/mctp` 子命令（含本 feature）。
