<template>
  <footer class="site-footer" aria-label="사이트 운영 정보">
    <div class="footer-inner">
      <div class="footer-info">
        <strong>MediMeal</strong>
        <span>운영자: MediMeal 운영팀</span>
        <a href="mailto:wise7hanho48@gmail.com">문의: wise7hanho48@gmail.com</a>
      </div>
      <p>© 2026 MediMeal. All rights reserved.</p>
    </div>
  </footer>
</template>

<style scoped>
.site-footer {
  border-top: 1px solid #dfe8e3;
  background: var(--color-white);
  color: #66756d;
}

.footer-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  width: min(100%, 1160px);
  margin: 0 auto;
  padding: 1rem 1.4rem;
  box-sizing: border-box;
  font-size: 0.75rem;
}

.footer-info {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.45rem 1rem;
}

.footer-info strong {
  color: #147d65;
  font-size: 0.82rem;
}

.footer-info a {
  color: #52655b;
  text-decoration: none;
}

.footer-info a:hover {
  color: #147d65;
  text-decoration: underline;
}

.footer-inner p {
  margin: 0;
  white-space: nowrap;
}

@media (max-width: 680px) {
  .footer-inner {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
