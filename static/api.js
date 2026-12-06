/**
 * AI Career Intelligence Engine - Centralized REST API Client
 * 100% Core Java REST API integration (Zero Flask/Python dependencies).
 */
(function (window) {
    'use strict';

    // 1. Configurable API Base URL (defaults to origin if port 8081 or same-host, otherwise localhost:8081)
    const API_BASE_URL = window.API_BASE_URL || (
        (window.location && window.location.origin && window.location.origin.startsWith('http'))
            ? window.location.origin
            : 'http://localhost:8081'
    );

    // Helper: unified fetch wrapper
    async function request(endpoint, options = {}) {
        const url = `${API_BASE_URL}${endpoint}`;
        const headers = {
            'Accept': 'application/json',
            ...(options.headers || {})
        };

        const token = localStorage.getItem('auth_token');
        if (token && !headers['Authorization']) {
            headers['Authorization'] = 'Bearer ' + token;
        }

        if (options.body && typeof options.body === 'object' && !(options.body instanceof FormData)) {
            headers['Content-Type'] = 'application/json';
            options.body = JSON.stringify(options.body);
        }

        try {
            const response = await fetch(url, {
                ...options,
                headers,
                credentials: 'omit' // prevent cookie clashes across ports
            });

            let data = null;
            const text = await response.text();
            if (text) {
                try {
                    data = JSON.parse(text);
                } catch (e) {
                    data = { raw: text };
                }
            }

            return {
                ok: response.ok,
                status: response.status,
                data: data,
                error: response.ok ? null : (data && (data.error || data.message)) || `HTTP ${response.status}`
            };
        } catch (networkError) {
            console.warn(`[AIJobScreeningApi] Network error contacting ${url}:`, networkError.message);
            return {
                ok: false,
                status: 0,
                data: null,
                error: `Core Java REST server unavailable at ${API_BASE_URL}. Ensure Java server is running.`
            };
        }
    }

    // 2. Public API Surface
    const AIJobScreeningApi = {
        baseUrl: API_BASE_URL,

        // ==================== AUTH & SESSION ====================
        getToken: function () {
            return localStorage.getItem('auth_token');
        },
        getUser: function () {
            const raw = localStorage.getItem('auth_user');
            if (!raw) return null;
            try { return JSON.parse(raw); } catch (e) { return null; }
        },
        setSession: function (token, user) {
            if (token) localStorage.setItem('auth_token', token);
            if (user) localStorage.setItem('auth_user', JSON.stringify(user));
        },
        clearSession: function () {
            localStorage.removeItem('auth_token');
            localStorage.removeItem('auth_user');
        },
        isAuthenticated: function () {
            return !!localStorage.getItem('auth_token');
        },
        login: async function (username, password) {
            const res = await request('/api/auth/login', {
                method: 'POST',
                body: { username, password }
            });
            if (res.ok && res.data && res.data.token) {
                this.setSession(res.data.token, res.data.user);
            }
            return res;
        },
        register: async function (payload) {
            const res = await request('/api/auth/register', {
                method: 'POST',
                body: payload
            });
            if (res.ok && res.data && res.data.token) {
                this.setSession(res.data.token, res.data.user);
            }
            return res;
        },
        logout: async function () {
            try {
                await request('/api/auth/logout', { method: 'POST' });
            } finally {
                this.clearSession();
            }
        },
        getMe: async function () {
            const res = await request('/api/auth/me', { method: 'GET' });
            if (res.ok && res.data && res.data.user) {
                this.setSession(null, res.data.user);
            }
            return res;
        },

        // ==================== SERVER HEALTH & AI STATUS ====================
        checkHealth: function () {
            return request('/api/test', { method: 'GET' });
        },
        getAiStatus: function () {
            return request('/api/ai/status', { method: 'GET' });
        },

        // ==================== JOBS ====================
        getJobs: function (params = {}) {
            const query = new URLSearchParams(params).toString();
            return request('/api/jobs' + (query ? '?' + query : ''), { method: 'GET' });
        },
        getJob: function (jobId) {
            return request(`/api/jobs/${jobId}`, { method: 'GET' });
        },
        getCompanies: function () {
            return request('/api/jobs/companies', { method: 'GET' });
        },
        getMyJobs: function () {
            return request('/api/jobs/my', { method: 'GET' });
        },
        createJob: function (jobData) {
            return request('/api/jobs', {
                method: 'POST',
                body: jobData
            });
        },

        // ==================== APPLICATIONS ====================
        applyJob: function (payload) {
            return request('/api/applications/apply', {
                method: 'POST',
                body: payload
            });
        },
        getMyApplications: function () {
            return request('/api/applications/my', { method: 'GET' });
        },
        getApplication: function (applicationId) {
            return request(`/api/applications/${applicationId}`, { method: 'GET' });
        },

        // ==================== PROFILES ====================
        getProfile: function () {
            return request('/api/profile', { method: 'GET' });
        },
        updateProfile: function (profileData) {
            return request('/api/profile', {
                method: 'PUT',
                body: profileData
            });
        },
        uploadResume: function (payload) {
            return request('/api/profile/upload-resume', {
                method: 'POST',
                body: payload
            });
        },
        getFreelancerProfile: function (freelancerId) {
            return request(`/api/profile/freelancer/${freelancerId}`, { method: 'GET' });
        },

        // ==================== CAREER INTELLIGENCE ====================
        getCareerReport: function (applicationId) {
            return request(`/api/career/report/${applicationId}`, { method: 'GET' });
        },
        simulateCareer: function (applicationId, newSkills) {
            return request(`/api/career/simulate/${applicationId}`, {
                method: 'POST',
                body: { new_skills: newSkills }
            });
        },
        regenerateQuestions: function (applicationId) {
            return request(`/api/career/regenerate-questions/${applicationId}`, {
                method: 'POST',
                body: {}
            });
        },
        getMyReports: function () {
            return request('/api/career/my-reports', { method: 'GET' });
        },

        // ==================== AI SCREENING ====================
        evaluateScreening: function (payload) {
            return request('/api/screening/evaluate', {
                method: 'POST',
                body: payload
            });
        },
        getScreeningResult: function (applicationId, userId) {
            const query = userId ? `?user_id=${encodeURIComponent(userId)}` : '';
            return request(`/api/screening/result/${applicationId}${query}`, { method: 'GET' });
        },
        getShortlistedCandidates: function (jobId, clientId) {
            const query = clientId ? `?client_id=${encodeURIComponent(clientId)}` : '';
            return request(`/api/screening/job/${jobId}/candidates${query}`, { method: 'GET' });
        },

        // ==================== ADMIN ====================
        getAdminMetrics: function () {
            return request('/api/admin/metrics', { method: 'GET' });
        },
        getAdminAuditLogs: function () {
            return request('/api/admin/audit-logs', { method: 'GET' });
        }
    };

    // Expose globally
    window.AIJobScreeningApi = AIJobScreeningApi;

    // Self-diagnostic log and UI badge update upon initialization
    document.addEventListener('DOMContentLoaded', function () {
        const badge = document.getElementById('javaEngineBadge');
        AIJobScreeningApi.checkHealth().then(res => {
            if (res.ok) {
                console.log(`%c[AIJobScreening] Connected to Core Java REST Server at ${API_BASE_URL}`, 'color: #14b8a6; font-weight: bold;');
                if (badge) {
                    badge.className = 'badge bg-success ms-2';
                    badge.innerHTML = '<i class="bi bi-cpu me-1"></i> Core Java Engine: Live (Port 8081)';
                }
            } else {
                console.warn(`[AIJobScreening] Core Java REST Server offline (${res.error})`);
                if (badge) {
                    badge.className = 'badge bg-danger ms-2';
                    badge.innerHTML = '<i class="bi bi-exclamation-circle me-1"></i> Java Engine Offline';
                    badge.title = res.error || 'Server unreachable';
                }
            }
        });
    });

})(window);
