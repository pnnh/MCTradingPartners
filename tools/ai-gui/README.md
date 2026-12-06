# 容器内 GUI 自动化（参考 MCFloatingBackpack `scripts/ai-gui`）

在 Linux 容器里用 **Xvfb + llvmpipe + xdotool** 跑 NeoForge `runClient`，截图并用聊天日志判定结果。软件渲染够慢，但足以做命令/门槛类冒烟。

**限制**：帧率与手感不可信；复杂商店 UI（拖拽上架、双人交易、游戏日补货）仍需人工或后续加脚本。判定优先看 `latest.log` 的 `[CHAT]`，不靠 OCR。

## 前提

- Docker 在运行；宿主机不要同时开本模组的 `runClient`。
- 命名卷：`mctp-gradle`（Gradle 缓存）、`mctp-run`（容器内 `run/`）。
- Windows 宿主请用 **Git Bash** 或 `.\tools\ai-gui\invoke.ps1 …`。

## 用法

```bash
tools/ai-gui/setup.sh                 # 建镜像/容器/Xvfb，同步仓库到 /work
tools/ai-gui/launch.sh A              # 启动客户端到标题界面
tools/ai-gui/create-world.sh          # 首次：生存世界
# 或
tools/ai-gui/enter.sh                 # 已有世界：进第一个
tools/ai-gui/gui.sh key slash
tools/ai-gui/chat.sh "mctp exchange"
tools/ai-gui/smoke.sh                 # 冒烟：生存门槛 / exchange / open system
CREATE=1 tools/ai-gui/smoke.sh        # 无世界时一并创建
tools/ai-gui/smoke-extended.sh        # 扩展：种子店、兑换 152、交易页兑换、系统无限购
tools/ai-gui/apply-smoke-checkboxes.sh  # 按 PASS 勾选部分 quickstart（含扩展 + 过时项标注）
tools/ai-gui/sync.sh                  # 改代码后同步
tools/ai-gui/run-unit.sh              # 仅单元测试（同镜像，无 GUI）
docker rm -f mctp-gui                 # 用完删容器（卷保留）
```

PowerShell：

```powershell
.\tools\ai-gui\invoke.ps1 setup.sh
.\tools\ai-gui\invoke.ps1 smoke.sh
```

截图目录：`$AIGUI_SHOTS`（默认 `%TEMP%/mctp-ai-gui/shots` 或 `/tmp/mctp-ai-gui/shots`），不进仓库。冒烟结果：`tools/ai-gui/results/`。

## 坐标（1280×720 虚拟屏）

游戏窗口约 854×480，左上角约 (210,124)；**GUI scale 2**（逻辑 427×240，绝对 ≈ origin + 2×逻辑）。标题：Singleplayer (638,323)；世界列表第一项 (600,255)，Play (480,515)；Create New World (480,567)；欢迎页 Continue (638,567)；暂停 Back to Game (638,250)。

交易页（实测）：报价行 (~280,230)；Buy (477,520)；Exchange (785,520)。兑换页 High-first (~557,520)。关闭 GUI 后若进了暂停，点一次 Back to Game，勿连按两次 Escape。

## 与根目录 Dockerfile

根 `Dockerfile` 即本套件的镜像配方（`mctp-gui-test`）。`docker compose -f docker-compose.test.yml` 用于挂源码跑 `test`；完整 GUI 流程始终走本目录脚本。
