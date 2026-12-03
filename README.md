# oss-hub

OSSHub 单仓库：Android App 源码 + 项目清单数据 + GitHub 自动化。

## 目录结构

- projects.json：App 启动时拉取的唯一数据源
- .github/workflows/add-project.yml：Issue 收录自动合并进 projects.json
- .github/workflows/build-apk.yml：push 到 main 自动构建 APK 并发布 Latest Release
- app/：Android 应用源码（包名 com.libuy.osshub）

## 部署前

仓库 Settings → Actions → General → Workflow permissions 选 Read and write permissions。
两个 workflow 都需要写权限（一个提 PR，一个发 Release）。

## 构建

本地：

    gradle wrapper --gradle-version 9.6.0
    ./gradlew assembleDebug

CI：push 到 main 后到 Actions 或 Releases → latest 下载 APK。
