# Contract: 购买页预估

- 预估位置：数量 EditBox 左侧，硬币图标行（同价展示风格）。
- 值：`priceUnits * qty` → `PaymentPacker.packExact`；非法/未选中 → 文本「—」。
- 购买禁用：未选中在售，或 qty 非法，或 `cashier + cost > cap`。
- 回收禁用：未选中回收，或 qty 非法，或 `cashier < cost`。
- 提示文案：收银台满 / 收银台不足（语言键）。
