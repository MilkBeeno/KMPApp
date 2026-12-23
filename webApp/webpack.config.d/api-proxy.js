// 本地开发时把 /api 转发到后端，绕过浏览器的跨域限制。只影响开发服务器，不进发布产物。
// 地址与应用用同一个配置：local.properties 的 kmpapp.api.baseUrl，或环境变量 KMPAPP_API_BASE_URL。
if (config.devServer) {
    const fs = require('fs');
    const path = require('path');

    // 本文件会被合并进 build/wasm/packages/webApp/webpack.config.js，从那里往上找项目根目录
    const findLocalProperties = (dir) => {
        const file = path.join(dir, 'local.properties');
        if (fs.existsSync(file)) return file;
        if (fs.existsSync(path.join(dir, 'settings.gradle.kts')) || path.dirname(dir) === dir) return null;
        return findLocalProperties(path.dirname(dir));
    };
    const file = findLocalProperties(__dirname);
    const line = file && fs.readFileSync(file, 'utf8').match(/^\s*kmpapp\.api\.baseUrl\s*[=:]\s*(.*?)\s*$/m);
    // properties 文件允许把冒号写成 \:
    const target = line ? line[1].replace(/\\(.)/g, '$1') : process.env.KMPAPP_API_BASE_URL;

    if (target) {
        config.devServer.proxy = [
            { context: ['/api'], target, changeOrigin: true, cookieDomainRewrite: '' },
        ];
    }
}
