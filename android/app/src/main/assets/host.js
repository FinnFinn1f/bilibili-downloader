// 安卓壳的保存通道。
// 用户脚本通过 window.__biliDownloaderHost 把合并好的文件交给这里，
// 这里把 Blob 切成块传给原生代码（MainActivity.Bridge），写进“下载/MediaDownloader”。
(() => {
  'use strict';
  const bridge = window.__android;
  if (!bridge || window.__biliDownloaderHost) return;
  const saved = new WeakMap(); // 同一个文件只保存一次，再点“保存”只提示位置
  const CHUNK = 2 * 1048576;

  const toBase64 = (buffer) => {
    const bytes = new Uint8Array(buffer);
    let text = '';
    for (let i = 0; i < bytes.length; i += 0x8000) text += String.fromCharCode.apply(null, bytes.subarray(i, i + 0x8000));
    return btoa(text);
  };

  async function save(name, blob) {
    if (saved.has(blob)) return saved.get(blob);
    if (!bridge.begin(name, blob.size)) throw new Error('cannot create the file');
    for (let start = 0; start < blob.size; start += CHUNK) {
      const piece = await blob.slice(start, start + CHUNK).arrayBuffer();
      if (!bridge.chunk(toBase64(piece))) throw new Error('write failed');
    }
    const where = bridge.finish(blob.type);
    if (!where) throw new Error('save failed');
    saved.set(blob, where);
    return where;
  }

  const zh = String(navigator.language || '').toLowerCase().startsWith('zh');
  window.__biliDownloaderHost = {
    // 面板里关于单文件的提示，换成安卓上的说法
    hint: zh ? '单文件会直接下载到“下载/MediaDownloader”文件夹，最省内存，也最稳妥。'
             : 'The single file is downloaded straight into Download/MediaDownloader. It uses the least memory and is the most reliable option.',
    save: (name, blob) => save(name, blob),
    open: (url, name) => { console.log('[bili] single file → app downloader:', name); bridge.downloadUrl(url, name); return true; },
  };
})();
