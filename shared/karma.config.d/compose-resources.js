// Web 浏览器测试默认只提供测试脚本，界面测试里的 stringResource 取不到字符串。
// 这里把编译产物里的 composeResources 交给 karma 提供，并让页面请求的 /composeResources/ 指过去。
config.files.push({
  pattern: config.basePath + "/kotlin/composeResources/**",
  included: false,
  served: true,
  watched: false,
  nocache: true,
});
config.proxies["/composeResources/"] = "/base/kotlin/composeResources/";

// 界面测试要等资源加载，慢的 CI 机器上会超过 mocha 默认的 2 秒单测上限。
config.client.mocha = Object.assign({}, config.client.mocha, { timeout: 10000 });
