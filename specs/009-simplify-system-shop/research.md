# Research: 009 简化系统店

## 回收无限与件数策略并存

**Decision**: `QuotaMode` 增加 `unlimited`。系统店回收为 `static`、`timed`、`unlimited` 三选一。收银台检查在三种模式下都执行。

**Rationale**: 「也支持无限」是追加，不是删掉固定额度和按日补货。件数策略仍能限制某一种物品；水池限制短时间的总金额。

**Alternatives considered**: 系统店回收只留无限。更短，但管理员无法再把某物品收满即止。规格要求保留另外两种。

## 旧档件数

**Decision**: `physical` 改为 `static`，`stock` 原值不动，`stacks` 清空，`received` 清空。堆内件数不加入 `stock`。

**Rationale**: 用户选定方案 A。备份保留原件。

**Alternatives considered**: 把堆件数写入 `stock`。会把预上架库存变成可凭空出售的数量，和「丢弃实物」不一致。

## 备份文件名

**Decision**: `<shopId>.tshop.back`，与店文件同目录。已存在则 `Files.copy` 不执行。列表过滤仍是以 `.tshop` 结尾，`.tshop.back` 不匹配。

**Rationale**: 用户指定同目录 `.back`。不覆盖才能保证第二次加载不毁掉第一份原件。

**Alternatives considered**: 带时间戳的多份备份。用户要的是一份原件，多份会让恢复目标不唯一。

## 兑换

**Decision**: 删除命令、交易按钮、兑换屏、三条 payload 与规则类。`PaymentPacker` 保留给标价。网络协议版本从 `6` 调到 `7`。

**Rationale**: 入口删除后旧客户端若仍发送兑换包，应在版本上与新服务端分开，而不是静默忽略半套协议。

**Alternatives considered**: 留下命令但提示去用 ATM。规格要求入口不存在。
