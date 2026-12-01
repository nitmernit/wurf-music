(() => {
  const nav = document.querySelector('#nav-principal');
  const toggle = document.querySelector('.menu-toggle');
  const mark = document.querySelector('.brand-mark');

  if (!nav || !toggle) return;

  const closeNav = () => {
    nav.classList.remove('is-open');
    toggle.setAttribute('aria-expanded', 'false');
  };

  toggle.addEventListener('click', () => {
    const isOpen = nav.classList.toggle('is-open');
    toggle.setAttribute('aria-expanded', String(isOpen));
  });

  nav.querySelectorAll('a').forEach((link) => {
    link.addEventListener('click', closeNav);
  });

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') closeNav();
  });

  document.addEventListener('click', (event) => {
    if (!nav.contains(event.target) && !toggle.contains(event.target)) closeNav();
  });

  if (mark) mark.addEventListener('error', () => { mark.style.display = 'none'; });

  // Enlace opcional de MediaFire. Pega la URL cuando la tengas.
  const MEDIAFIRE_URL = '';
  const mediafire = document.querySelector('#mediafire-link');
  if (mediafire && MEDIAFIRE_URL) {
    mediafire.href = MEDIAFIRE_URL;
    mediafire.hidden = false;
  }
})();

/* Reveal only if the browser supports IntersectionObserver. */
(() => {
  const items = document.querySelectorAll('.reveal');
  if (!items.length) return;

  if (!('IntersectionObserver' in window)) {
    items.forEach((item) => item.classList.add('is-visible'));
    return;
  }

  const observer = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (entry.isIntersecting) {
        entry.target.classList.add('is-visible');
        observer.unobserve(entry.target);
      }
    });
  }, { rootMargin: '0px 0px -8% 0px', threshold: 0.08 });

  items.forEach((item) => observer.observe(item));
})();
