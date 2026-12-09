const menuButton = document.querySelector('#mainNav .navbar-toggler');
const menu = document.getElementById('navbarResponsive');

menuButton.addEventListener('click', () => {
    const isOpen = menu.classList.toggle('show');
    menuButton.setAttribute('aria-expanded', String(isOpen));
});
