## Xposed module template with api 100

## Introduction
- 使用 [EzXHelper](https://github.com/KyuubiRan/EzXHelper)
- resources/META-INF/xposed/java_init.list 内为 xposed 入口点的 hook 类
- resources/META-INF/xposed/scope.list 内为 LSPosed 框架的推荐作用域
- app/src/main/res/values/strings.xml 为包名和模块描述
- 使用 [lsparanoid](https://github.com/LSPosed/LSParanoid) 混淆
- 编译 release 版本后生成的 apk 自动复制到项目根目录的 release 文件夹
- 内置特殊优化的反射缓存工具类
## Thanks to
- [MyInjector](https://github.com/5ec1cff/MyInjector)
