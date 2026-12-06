/**
 * SemantiHire - Global Frontend Layout & Authentication Controller
 * Manages dynamic sidebar, mobile offcanvas, session state, alerts, and navigation.
 */
(function (window) {
    'use strict';

    function initLayout() {
        const user = window.AIJobScreeningApi ? window.AIJobScreeningApi.getUser() : null;
        const currentPath = window.location.pathname.toLowerCase();
        const currentPage = currentPath.substring(currentPath.lastIndexOf('/') + 1) || 'index.html';

        // 1. Render Sidebar Container (if present)
        const sidebarContainer = document.getElementById('sidebar-container');
        if (sidebarContainer) {
            sidebarContainer.innerHTML = buildSidebarHtml(user, currentPage);
        }

        // 2. Render Mobile Navbar (if present)
        const mobileNavContainer = document.getElementById('mobile-nav-container');
        if (mobileNavContainer) {
            mobileNavContainer.innerHTML = buildMobileNavHtml(user, currentPage);
        }

        // 3. Render Footer (if present)
        const footerContainer = document.getElementById('footer-container');
        if (footerContainer) {
            footerContainer.innerHTML = `
                <footer class="footer text-center mt-auto">
                    <div class="container">
                        <p class="mb-1 font-outfit fw-bold">&copy; 2026 AI Recruiting MVP <span id="javaEngineBadge" class="badge bg-secondary ms-2" style="font-size: 0.75rem;"><i class="bi bi-cpu"></i> Java API: Checking...</span></p>
                        <small style="color: var(--text-muted);">Disclaimer: This platform performs only first-level AI-based resume screening. Final hiring decisions are made strictly by the client team.</small>
                    </div>
                </footer>
            `;
            if (window.AIJobScreeningApi && window.AIJobScreeningApi.checkHealth) {
                window.AIJobScreeningApi.checkHealth().then(res => {
                    const badge = document.getElementById('javaEngineBadge');
                    if (badge) {
                        if (res.ok) {
                            badge.className = 'badge bg-success ms-2';
                            badge.innerHTML = '<i class="bi bi-cpu me-1"></i> Core Java Engine: Live (Port 8081)';
                        } else {
                            badge.className = 'badge bg-danger ms-2';
                            badge.innerHTML = '<i class="bi bi-exclamation-circle me-1"></i> Java Engine Offline';
                        }
                    }
                });
            }
        }

        // 4. Render Global Modals & AI Loader
        const modalsContainer = document.getElementById('modals-container');
        if (modalsContainer) {
            modalsContainer.innerHTML = `
                <!-- AI Loader Overlay (Hidden by default, shown during AI operations) -->
                <div id="aiLoaderOverlay" style="display: none;">
                    <div class="spinner-border spinner-ai mb-3" role="status"></div>
                    <h4 class="font-poppins">AI is analyzing document...</h4>
                    <p class="text-muted small">Extracting keywords & calculating semantic match score.</p>
                </div>

                <!-- Logout Modal -->
                <div class="modal fade" id="logoutModal" tabindex="-1" aria-labelledby="logoutModalLabel" aria-hidden="true">
                    <div class="modal-dialog modal-dialog-centered">
                        <div class="modal-content" style="background: rgba(23, 23, 23, 0.95); backdrop-filter: blur(15px); border: 1px solid var(--glass-border); color: white; border-radius: 16px;">
                            <div class="modal-header border-0">
                                <h5 class="modal-title font-poppins" id="logoutModalLabel">Confirm Logout</h5>
                                <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Close"></button>
                            </div>
                            <div class="modal-body text-muted">
                                Are you sure you want to log out of the platform? You will need to sign in again to access your dashboard.
                            </div>
                            <div class="modal-footer border-0">
                                <button type="button" class="btn btn-outline-light px-4" data-bs-dismiss="modal">Cancel</button>
                                <button type="button" class="btn btn-danger px-4" id="confirmLogoutBtn" style="box-shadow: 0 4px 15px rgba(239, 68, 68, 0.4);">Yes, Log Out</button>
                            </div>
                        </div>
                    </div>
                </div>
            `;

            const confirmBtn = document.getElementById('confirmLogoutBtn');
            if (confirmBtn) {
                confirmBtn.addEventListener('click', async function () {
                    if (window.AIJobScreeningApi) {
                        await window.AIJobScreeningApi.logout();
                    }
                    window.location.href = 'login.html';
                });
            }
        }
    }

    function buildSidebarHtml(user, currentPage) {
        const isAuth = !!user;
        const role = user ? (user.role || '').toLowerCase() : '';
        const name = user ? (user.name || user.username || 'User') : '';

        const activeHome = (currentPage === '' || currentPage === 'index.html' || currentPage === 'index') ? 'active text-white' : '';
        const activeAbout = (currentPage === 'about.html' || currentPage === 'about') ? 'active text-white' : '';
        const activeContact = (currentPage === 'contact.html' || currentPage === 'contact') ? 'active text-white' : '';
        const activeClient = (currentPage === 'client_dashboard.html' || currentPage === 'client_dashboard') ? 'active text-white' : '';
        const activePostJob = (currentPage === 'post_job.html' || currentPage === 'post_job') ? 'active text-white' : '';
        const activeFreelancer = (currentPage === 'freelancer_dashboard.html' || currentPage === 'freelancer_dashboard') ? 'active text-white' : '';
        const activeCareer = (currentPage === 'career_intelligence.html' || currentPage === 'career_intelligence' || currentPage === 'career_report.html') ? 'active text-white' : '';
        const activeCompanies = (currentPage === 'companies.html' || currentPage === 'companies') ? 'active text-white' : '';
        const activeAdmin = (currentPage === 'admin_dashboard.html' || currentPage === 'admin_dashboard') ? 'active text-white' : '';

        return `
        <div class="d-none d-lg-flex flex-column flex-shrink-0 p-3 text-white" style="width: 280px; position: fixed; top: 0; left: 0; height: 100vh; background-color: var(--secondary-bg); border-right: 1px solid var(--glass-border); z-index: 1000;">
            <a href="index.html" class="d-flex align-items-center mb-4 me-md-auto text-white text-decoration-none px-2">
                <span class="premium-logo">Semanti<span class="premium-logo-alt">Hire</span></span>
            </a>
            
            <ul class="nav nav-pills flex-column mb-auto w-100">
                <li class="nav-item"><a class="sidebar-link ${activeHome}" href="index.html"><i class="bi bi-house me-2"></i> Home</a></li>
                <li class="nav-item"><a class="sidebar-link ${activeAbout}" href="about.html"><i class="bi bi-info-circle me-2"></i> About</a></li>
                <li class="nav-item"><a class="sidebar-link ${activeContact}" href="contact.html"><i class="bi bi-envelope me-2"></i> Contact</a></li>
                
                <li class="my-2"><hr class="border-secondary mt-1 mb-1"></li>
                <h6 class="sidebar-heading px-3 mt-1 mb-1 text-muted font-poppins text-uppercase" style="font-size: 0.75rem; letter-spacing: 1px;">Modules</h6>
                
                <li class="nav-item"><a class="sidebar-link mb-0 ${activeClient}" href="client_dashboard.html"><i class="bi bi-building me-2"></i> Client Module</a></li>
                ${role === 'client' ? `<li class="nav-item ms-3"><a class="sidebar-link mb-0 py-1 ${activePostJob}" style="font-size: 0.9rem;" href="post_job.html"><i class="bi bi-briefcase me-2"></i> Post Job</a></li>` : ''}
                
                <li class="nav-item"><a class="sidebar-link mb-0 ${activeFreelancer}" href="freelancer_dashboard.html"><i class="bi bi-person-workspace me-2"></i> Freelancer Module</a></li>
                ${role === 'freelancer' ? `<li class="nav-item ms-3"><a class="sidebar-link mb-0 py-1 ${activeCareer}" style="font-size: 0.9rem;" href="career_intelligence.html"><i class="bi bi-graph-up-arrow me-2"></i> Career Intelligence</a></li>` : ''}
                
                <li class="nav-item"><a class="sidebar-link mb-0 ${activeCompanies}" href="companies.html"><i class="bi bi-buildings me-2"></i> Companies</a></li>
                ${role === 'admin' ? `<li class="nav-item"><a class="sidebar-link mb-0 ${activeAdmin}" href="admin_dashboard.html"><i class="bi bi-shield-lock me-2" style="color: #fbbf24;"></i> Admin Dashboard</a></li>` : ''}
            </ul>

            <div class="mt-auto">
                ${isAuth ? `
                    <hr class="border-secondary">
                    <a href="profile.html" class="text-decoration-none w-100 d-block mb-3">
                        <div class="d-flex align-items-center px-3 py-2" style="background: rgba(255,255,255,0.05); border: 1px solid var(--glass-border); border-radius: 8px; transition: all 0.2s ease;">
                            <img src="https://api.dicebear.com/9.x/initials/svg?seed=${encodeURIComponent(name)}&backgroundColor=14b8a6,0f766e,0ea5e9,3b82f6,6366f1,8b5cf6&textColor=ffffff" alt="Avatar" class="rounded-circle me-2" style="width: 32px; height: 32px; object-fit: cover; background-color: var(--secondary-bg);">
                            <div class="d-flex flex-column text-truncate">
                                <span class="text-white font-poppins small fw-bold">${escapeHtml(name)}</span>
                                <span class="text-muted small" style="font-size: 0.75rem; text-transform: capitalize;">${escapeHtml(role)}</span>
                            </div>
                        </div>
                    </a>
                    <a class="btn btn-outline-danger w-100 btn-logout" href="#" data-bs-toggle="modal" data-bs-target="#logoutModal"><i class="bi bi-box-arrow-right me-2"></i> Logout</a>
                ` : `
                    <hr class="border-secondary">
                    <a class="btn btn-outline-light w-100 mb-2" href="login.html"><i class="bi bi-box-arrow-in-right me-2"></i> Login</a>
                    <a class="btn btn-primary w-100" href="register.html"><i class="bi bi-person-plus me-2"></i> Register</a>
                `}
            </div>
        </div>
        `;
    }

    function buildMobileNavHtml(user, currentPage) {
        const isAuth = !!user;
        const role = user ? (user.role || '').toLowerCase() : '';
        const name = user ? (user.name || user.username || 'User') : '';

        return `
        <!-- Mobile Top Navbar -->
        <nav class="navbar navbar-dark d-lg-none w-100" style="background-color: var(--secondary-bg); border-bottom: 1px solid var(--glass-border);">
            <div class="container-fluid">
                <a class="navbar-brand premium-logo" href="index.html">Semanti<span class="premium-logo-alt">Hire</span></a>
                <button class="navbar-toggler" type="button" data-bs-toggle="offcanvas" data-bs-target="#offcanvasSidebar">
                    <span class="navbar-toggler-icon"></span>
                </button>
            </div>
        </nav>

        <!-- Mobile Offcanvas Sidebar -->
        <div class="offcanvas offcanvas-start text-white d-lg-none" tabindex="-1" id="offcanvasSidebar" style="background-color: var(--secondary-bg);">
            <div class="offcanvas-header border-bottom" style="border-color: var(--glass-border) !important;">
                <h5 class="offcanvas-title premium-logo">Semanti<span class="premium-logo-alt">Hire</span></h5>
                <button type="button" class="btn-close btn-close-white" data-bs-dismiss="offcanvas" aria-label="Close"></button>
            </div>
            <div class="offcanvas-body d-flex flex-column p-3">
                <ul class="nav nav-pills flex-column mb-auto w-100">
                    <li class="nav-item"><a class="sidebar-link" href="index.html"><i class="bi bi-house me-2"></i> Home</a></li>
                    <li class="nav-item"><a class="sidebar-link" href="about.html"><i class="bi bi-info-circle me-2"></i> About</a></li>
                    <li class="nav-item"><a class="sidebar-link" href="contact.html"><i class="bi bi-envelope me-2"></i> Contact</a></li>
                    <li class="my-2"><hr class="border-secondary mt-1 mb-1"></li>
                    <h6 class="sidebar-heading px-3 mt-1 mb-1 text-muted font-poppins text-uppercase" style="font-size: 0.75rem; letter-spacing: 1px;">Modules</h6>
                    <li class="nav-item"><a class="sidebar-link mb-0" href="client_dashboard.html"><i class="bi bi-building me-2"></i> Client Module</a></li>
                    ${role === 'client' ? `<li class="nav-item ms-3"><a class="sidebar-link mb-0 py-1" style="font-size: 0.9rem;" href="post_job.html"><i class="bi bi-briefcase me-2"></i> Post Job</a></li>` : ''}
                    <li class="nav-item"><a class="sidebar-link mb-0" href="freelancer_dashboard.html"><i class="bi bi-person-workspace me-2"></i> Freelancer Module</a></li>
                    ${role === 'freelancer' ? `<li class="nav-item ms-3"><a class="sidebar-link mb-0 py-1" style="font-size: 0.9rem;" href="career_intelligence.html"><i class="bi bi-graph-up-arrow me-2"></i> Career Intelligence</a></li>` : ''}
                    <li class="nav-item"><a class="sidebar-link mb-0" href="companies.html"><i class="bi bi-buildings me-2"></i> Companies</a></li>
                    ${role === 'admin' ? `<li class="nav-item"><a class="sidebar-link mb-0" href="admin_dashboard.html"><i class="bi bi-shield-lock me-2" style="color: #fbbf24;"></i> Admin Dashboard</a></li>` : ''}
                </ul>
                <div class="mt-auto">
                    ${isAuth ? `
                        <hr class="border-secondary">
                        <a href="profile.html" class="text-decoration-none w-100 d-block mb-3">
                            <div class="d-flex align-items-center px-3 py-2" style="background: rgba(255,255,255,0.05); border: 1px solid var(--glass-border); border-radius: 8px;">
                                <img src="https://api.dicebear.com/9.x/initials/svg?seed=${encodeURIComponent(name)}&backgroundColor=14b8a6,0f766e,0ea5e9,3b82f6,6366f1,8b5cf6&textColor=ffffff" alt="Avatar" class="rounded-circle me-2" style="width: 32px; height: 32px; object-fit: cover; background-color: var(--secondary-bg);">
                                <div class="d-flex flex-column text-truncate">
                                    <span class="text-white font-poppins small fw-bold">${escapeHtml(name)}</span>
                                    <span class="text-muted small" style="font-size: 0.75rem; text-transform: capitalize;">${escapeHtml(role)}</span>
                                </div>
                            </div>
                        </a>
                        <a class="btn btn-outline-danger w-100 btn-logout" href="#" data-bs-toggle="modal" data-bs-target="#logoutModal"><i class="bi bi-box-arrow-right me-2"></i> Logout</a>
                    ` : `
                        <hr class="border-secondary">
                        <a class="btn btn-outline-light w-100 mb-2" href="login.html"><i class="bi bi-box-arrow-in-right me-2"></i> Login</a>
                        <a class="btn btn-primary w-100" href="register.html"><i class="bi bi-person-plus me-2"></i> Register</a>
                    `}
                </div>
            </div>
        </div>
        `;
    }

    function escapeHtml(str) {
        if (!str) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }

    // Global Alert helper
    window.showAlert = function (message, type = 'success') {
        const container = document.getElementById('alert-container');
        if (!container) return;
        const alertEl = document.createElement('div');
        alertEl.className = `alert alert-${type === 'success' ? 'success alert-success-custom' : 'danger alert-danger-custom'} alert-dismissible fade show`;
        alertEl.innerHTML = `
            ${escapeHtml(message)}
            <button type="button" class="btn-close btn-close-white" data-bs-dismiss="alert"></button>
        `;
        container.appendChild(alertEl);
        setTimeout(() => {
            try {
                const bsAlert = new bootstrap.Alert(alertEl);
                bsAlert.close();
            } catch (e) {
                alertEl.remove();
            }
        }, 4000);
    };

    window.showAILoader = function () {
        const loader = document.getElementById('aiLoaderOverlay');
        if (loader) {
            loader.classList.add('active');
            loader.style.display = 'flex';
        }
    };

    window.hideAILoader = function () {
        const loader = document.getElementById('aiLoaderOverlay');
        if (loader) {
            loader.classList.remove('active');
            loader.style.display = 'none';
        }
    };

    // Route Protection Guard
    window.protectRoute = function (requiredRole = null) {
        if (!window.AIJobScreeningApi || !window.AIJobScreeningApi.isAuthenticated()) {
            window.location.href = 'login.html?redirect=' + encodeURIComponent(window.location.pathname);
            return false;
        }
        const user = window.AIJobScreeningApi.getUser();
        if (requiredRole && user && user.role && user.role.toLowerCase() !== requiredRole.toLowerCase()) {
            if (user.role.toLowerCase() === 'client') {
                window.location.href = 'client_dashboard.html';
            } else if (user.role.toLowerCase() === 'admin') {
                window.location.href = 'admin_dashboard.html';
            } else {
                window.location.href = 'freelancer_dashboard.html';
            }
            return false;
        }
        return true;
    };

    // Initialize layout on DOM load
    document.addEventListener('DOMContentLoaded', initLayout);

})(window);
