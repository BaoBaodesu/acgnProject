<template>
  <div class="footer-wrapper">
    <div class="footer-spacer" aria-hidden="true"></div>
    <footer class="footer">
      <div class="footer-left">
        <p>&copy; 2025 ACGN</p>
      </div>

      <div class="footer-center">
        <a href="#">关于我们</a>
        <a href="#">联系我们</a>
        <a href="#">隐私政策</a>
      </div>

      <div class="footer-right">
        <a href="#">
          <img src="https://cdn.jsdelivr.net/gh/simple-icons/simple-icons/icons/github.svg" alt="GitHub" />
        </a>
        <a href="#">
          <img src="https://cdn.jsdelivr.net/gh/simple-icons/simple-icons/icons/x.svg" alt="X" />
        </a>
        <a href="#">
          <img src="https://cdn.jsdelivr.net/gh/simple-icons/simple-icons/icons/wechat.svg" alt="WeChat" />
        </a>
      </div>
    </footer>
  </div>
  </template>

  <script setup>

  </script>

  <style scoped>
  .footer-wrapper {
    --footer-height: 64px;
  }
  .footer {
    background: #000;
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 32px;
    gap: 20px;
    width: 100%;
    font-size: 14px;
    box-sizing: border-box;
    min-height: var(--footer-height);
    z-index: 1000;
  }

  .footer-spacer {
    height: var(--footer-height);
    pointer-events: none;
  }

  /* 左边版权 */
  .footer-left p {
    margin: 0;
  }

  /* 中间链接 */
  .footer-center {
    display: flex;
    gap: 15px;
  }

  .footer-center a {
    color: #fff;
    text-decoration: none;
    transition: color 0.2s;
  }

  .footer-center a:hover {
    color: #409eff;
  }

  /* 右边社交图标 */
  .footer-right {
    display: flex;
    gap: 10px;
  }

  .footer-right img {
    width: 20px;
    height: 20px;
    filter: invert(1); /* 白色图标 */
    transition: opacity 0.2s;
  }

  .footer-right img:hover {
    opacity: 0.7;
  }
  </style>
